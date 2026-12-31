package openworld.ui;

import openworld.audio.SoundEngine;
import openworld.core.Inventory;
import openworld.core.Item;
import openworld.core.ItemStack;
import openworld.core.Items;
import openworld.core.Recipe;
import openworld.core.Recipes;
import openworld.core.Tiles;
import openworld.core.World;
import openworld.render.Renderer;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.HashMap;
import java.util.Map;

/** Inventory, armor, crafting grid, recipe book and creative item catalog. */
public final class InventoryScreen extends JPanel {
    private static final int SLOT = 48;
    private static final int STATION_RADIUS = 4;
    private static final String[] ARMOR_NAMES = {"Helmet", "Chestplate", "Leggings", "Boots"};

    private final GameWindow window;
    private final World world;
    private final Inventory inv;
    private final Renderer renderer = new Renderer();
    private final SlotButton[] mainSlots = new SlotButton[Inventory.MAIN_SIZE];
    private final SlotButton[] armorSlots = new SlotButton[4];
    private final SlotButton[] craftSlots2 = new SlotButton[4];
    private final SlotButton[] craftSlots3 = new SlotButton[9];
    private final JPanel craftGridHolder = new JPanel(new CardLayout());
    private JLabel craftHint;
    private final SlotButton resultSlot;
    private final JLabel cursorLabel = new JLabel();
    private final JPanel recipeList = new JPanel();
    private final JCheckBox craftableOnly = new JCheckBox("Can craft now");
    private final JLabel status = UITheme.label("", UITheme.SMALL, UITheme.GOLD);
    private final Map<Integer, javax.swing.ImageIcon> iconCache = new HashMap<>();
    private ItemStack cursor = ItemStack.empty();

    public InventoryScreen(GameWindow window, World world) {
        this.window = window;
        this.world = world;
        this.inv = world.player.inventory;
        setBackground(UITheme.BG);
        setBorder(new javax.swing.border.EmptyBorder(18, 24, 18, 24));
        setLayout(new BorderLayout(14, 12));

        resultSlot = new SlotButton("result", 0);

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(UITheme.label("Inventory & Crafting", UITheme.HEADING, UITheme.ACCENT), BorderLayout.WEST);
        JPanel cursorArea = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        cursorArea.setOpaque(false);
        cursorArea.add(UITheme.label("On cursor:", UITheme.SMALL, UITheme.MUTED));
        cursorArea.add(cursorLabel);
        JButton back = UITheme.button("Back to Game (Esc)");
        back.addActionListener(e -> returnToGame());
        cursorArea.add(back);
        header.add(cursorArea, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.add(buildCraftSection());
        left.add(buildInventorySection());
        add(left, BorderLayout.WEST);

        add(buildRightPanel(), BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);

        addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ESCAPE || e.getKeyCode() == KeyEvent.VK_E) {
                    returnToGame();
                }
            }
        });
        refresh();
    }

    private void updateCraftHint() {
        boolean furnace = countNearbyTile(world, Tiles.FURNACE, STATION_RADIUS) > 0;
        boolean table = hasTableNearby();
        String text;
        if (inv.craftSize == 3) {
            text = "3x3 grid active" + (table ? " (station nearby)" : "") + (furnace ? " • Furnace ready" : "");
        } else {
            text = "2x2 grid — stand near a Crafting Table for 3x3" + (furnace ? " • Furnace ready" : "");
        }
        craftHint.setText(text);
    }

    private void returnToGame() {
        // Return any cursor stack to the inventory; drop overflow at the player's position.
        if (!cursor.isEmpty()) {
            int left = inv.addItem(cursor.itemId, cursor.count);
            if (left > 0) {
                world.spawnDropAt(world.player.x, world.player.y,
                        new ItemStack(cursor.itemId, left, cursor.durability));
            }
            cursor = ItemStack.empty();
        }
        window.resumeGame();
    }

    private JPanel buildCraftSection() {
        JPanel panel = UITheme.card();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setMaximumSize(new Dimension(360, 420));
        panel.add(UITheme.label("Crafting", UITheme.NORMAL, UITheme.TEXT));

        craftHint = UITheme.label("", UITheme.SMALL, UITheme.MUTED);
        panel.add(craftHint);

        JPanel gridWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 8));
        gridWrap.setOpaque(false);

        craftGridHolder.setOpaque(false);
        JPanel card2 = centeredGrid(2, 2, craftSlots2);
        JPanel card3 = centeredGrid(3, 3, craftSlots3);
        craftGridHolder.add(card2, "2x2");
        craftGridHolder.add(card3, "3x3");
        gridWrap.add(craftGridHolder);
        gridWrap.add(new JLabel(" ➜ "));
        gridWrap.add(resultSlot);
        panel.add(gridWrap);

        panel.add(UITheme.label("Equipment  (Helmet / Chest / Legs / Boots)", UITheme.NORMAL, UITheme.TEXT));
        JPanel armor = new JPanel(new GridLayout(1, 4, 4, 4));
        armor.setOpaque(false);
        for (int i = 0; i < 4; i++) {
            armorSlots[i] = new SlotButton("armor", i);
            armorSlots[i].setToolTipText(ARMOR_NAMES[i] + " slot");
            armor.add(armorSlots[i]);
        }
        panel.add(armor);
        return panel;
    }

    private JPanel centeredGrid(int rows, int cols, SlotButton[] targets) {
        JPanel grid = new JPanel(new GridLayout(rows, cols, 3, 3));
        grid.setOpaque(false);
        for (int i = 0; i < rows * cols; i++) {
            targets[i] = new SlotButton("craft", i);
            grid.add(targets[i]);
        }
        JPanel wrap = new JPanel(new GridBagLayout());
        wrap.setOpaque(false);
        wrap.add(grid);
        return wrap;
    }

    private JPanel buildInventorySection() {
        JPanel panel = UITheme.card();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setMaximumSize(new Dimension(360, 360));
        panel.add(UITheme.label("Backpack & Hotbar", UITheme.NORMAL, UITheme.TEXT));
        JPanel grid = new JPanel(new GridLayout(4, 9, 3, 3));
        grid.setOpaque(false);
        for (int i = 0; i < Inventory.MAIN_SIZE; i++) {
            mainSlots[i] = new SlotButton("main", i);
            grid.add(mainSlots[i]);
        }
        panel.add(grid);
        panel.add(UITheme.label("Left-click: pick up / place   •   Right-click: split / place one",
                UITheme.SMALL, UITheme.MUTED));
        panel.add(UITheme.label("Tip: Right-click armor in backpack to equip it quickly",
                UITheme.SMALL, UITheme.MUTED));
        return panel;
    }

    private JTabbedPane buildRightPanel() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.setBackground(UITheme.PANEL);
        tabs.setForeground(UITheme.TEXT);

        JPanel recipes = UITheme.card();
        recipes.setLayout(new BorderLayout(8, 8));
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(UITheme.label("Recipe Book  (click Craft to quick-craft)", UITheme.NORMAL, UITheme.TEXT),
                BorderLayout.WEST);
        craftableOnly.setOpaque(false);
        craftableOnly.setForeground(UITheme.MUTED);
        craftableOnly.setFont(UITheme.SMALL);
        craftableOnly.addActionListener(e -> rebuildRecipes());
        top.add(craftableOnly, BorderLayout.EAST);
        recipes.add(top, BorderLayout.NORTH);
        recipeList.setLayout(new BoxLayout(recipeList, BoxLayout.Y_AXIS));
        JScrollPane scroll = new JScrollPane(recipeList);
        scroll.getViewport().setBackground(UITheme.PANEL);
        recipes.add(scroll, BorderLayout.CENTER);
        tabs.addTab("Recipes", recipes);
        rebuildRecipes();

        if (world.mode.infiniteItems) {
            JPanel catalog = UITheme.card();
            catalog.setLayout(new BorderLayout(6, 6));
            catalog.add(UITheme.label("Creative Catalog  (click an item to take a stack)",
                    UITheme.NORMAL, UITheme.GOLD), BorderLayout.NORTH);
            JPanel grid = new JPanel(new GridLayout(0, 7, 4, 4));
            grid.setOpaque(false);
            for (Item item : Items.all().values()) {
                JButton b = new JButton();
                b.setToolTipText(item.name);
                b.setBackground(UITheme.PANEL_LIGHT);
                b.setForeground(UITheme.TEXT);
                b.setFocusPainted(false);
                b.setBorderPainted(false);
                b.setIcon(icon(item.id, 32));
                b.addActionListener(e -> {
                    stashCursor();
                    int count = item.maxStack == 1 ? 1 : 64;
                    cursor = new ItemStack(item.id, count);
                    SoundEngine.play("pickup");
                    refresh();
                });
                grid.add(b);
            }
            catalog.add(new JScrollPane(grid), BorderLayout.CENTER);
            tabs.addTab("Creative Items", catalog);
        }
        return tabs;
    }

    private void stashCursor() {
        if (cursor.isEmpty()) return;
        int left = inv.addItem(cursor.itemId, cursor.count);
        if (left > 0) {
            world.spawnDropAt(world.player.x, world.player.y,
                    new ItemStack(cursor.itemId, left, cursor.durability));
        }
        cursor = ItemStack.empty();
    }

    private javax.swing.ImageIcon icon(int itemId, int size) {
        int key = itemId * 100 + size;
        return iconCache.computeIfAbsent(key, k -> new javax.swing.ImageIcon(renderer.atlas.icon(itemId, size)));
    }

    private void rebuildRecipes() {
        recipeList.removeAll();
        for (Recipe r : Recipes.ALL) {
            boolean station = stationReady(r);
            boolean items = hasIngredients(r);
            boolean space = inv.canFit(r.outputId, r.outputCount);
            boolean can = items && space && station;
            if (craftableOnly.isSelected() && !can) continue;

            JPanel row = new JPanel(new BorderLayout(8, 4));
            row.setBackground(can ? UITheme.PANEL_LIGHT : UITheme.BG);
            row.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
            row.setMaximumSize(new Dimension(600, 42));
            JLabel icon = new JLabel(icon(r.outputId, 28));
            row.add(icon, BorderLayout.WEST);
            String tag = r.requiresFurnace ? "  [Furnace]" : (Recipes.needsCraftingTable(r) ? "  [Table]" : "");
            row.add(UITheme.label(r.description() + tag, UITheme.SMALL, can ? UITheme.TEXT : UITheme.MUTED),
                    BorderLayout.CENTER);
            String label = !station ? (r.requiresFurnace ? "Need Furnace" : "Need Table")
                    : !items ? "Need items"
                    : !space ? "Backpack full"
                    : "Craft";
            JButton craft = UITheme.button(label);
            craft.setEnabled(can);
            craft.addActionListener(e -> craftDirect(r));
            row.add(craft, BorderLayout.EAST);
            recipeList.add(row);
        }
        recipeList.revalidate();
        recipeList.repaint();
    }

    private Map<Integer, Integer> ingredients(Recipe r) {
        Map<Integer, Integer> need = new HashMap<>();
        if (r.shapeless) {
            for (int id : r.ingredients) need.merge(id, 1, Integer::sum);
        } else {
            for (String row : r.pattern) {
                for (char ch : row.toCharArray()) {
                    if (ch == ' ') continue;
                    int id = Recipes.itemForChar(ch);
                    if (id > 0) need.merge(id, 1, Integer::sum);
                }
            }
        }
        return need;
    }

    private boolean hasIngredients(Recipe r) {
        for (Map.Entry<Integer, Integer> e : ingredients(r).entrySet()) {
            if (inv.count(e.getKey()) < e.getValue()) return false;
        }
        return true;
    }

    /** Recipe-book quick crafting respects stations: smelting needs a Furnace, 3x3 recipes a Table. */
    private boolean stationReady(Recipe r) {
        if (r.requiresFurnace) return countNearbyTile(world, Tiles.FURNACE, STATION_RADIUS) > 0;
        if (Recipes.needsCraftingTable(r)) return hasTableNearby();
        return true;
    }

    private boolean hasTableNearby() {
        int px = (int) Math.floor(world.player.x), py = (int) Math.floor(world.player.y);
        for (int y = py - STATION_RADIUS; y <= py + STATION_RADIUS; y++) {
            for (int x = px - STATION_RADIUS; x <= px + STATION_RADIUS; x++) {
                int t = world.getTile(x, y);
                if (t == Tiles.CRAFTING_TABLE || t == Tiles.FURNACE) return true;
            }
        }
        return false;
    }

    /** Pure helper (also used by tests): counts tiles of a type in a square around the player. */
    static int countNearbyTile(World world, int tileId, int radius) {
        int px = (int) Math.floor(world.player.x), py = (int) Math.floor(world.player.y);
        int count = 0;
        for (int y = py - radius; y <= py + radius; y++) {
            for (int x = px - radius; x <= px + radius; x++) {
                if (world.getTile(x, y) == tileId) count++;
            }
        }
        return count;
    }

    private void craftDirect(Recipe r) {
        if (!canCraftQuick(r)) {
            if (!stationReady(r)) {
                status.setText(r.requiresFurnace
                        ? "Place a Furnace within 4 blocks to smelt " + r.description()
                        : "Stand near a Crafting Table to craft " + r.description());
            } else if (!hasIngredients(r)) {
                status.setText("Not enough ingredients for " + r.description());
            } else {
                status.setText("Backpack is full — make room for " + r.description());
            }
            return;
        }
        for (Map.Entry<Integer, Integer> e : ingredients(r).entrySet()) {
            inv.consume(e.getKey(), e.getValue());
        }
        int left = inv.addItem(r.outputId, r.outputCount);
        if (left > 0) {
            // Guaranteed not to happen when canFit() is true, but never lose items regardless.
            world.spawnDropAt(world.player.x, world.player.y, new ItemStack(r.outputId, left));
        }
        SoundEngine.play("craft");
        onCrafted(r.outputId);
        status.setText("Crafted " + r.description());
        refresh();
    }

    private boolean canCraftQuick(Recipe r) {
        return hasIngredients(r) && stationReady(r) && inv.canFit(r.outputId, r.outputCount);
    }

    private void onCrafted(int outputId) {
        if (outputId == Items.WOOD_PICKAXE || outputId == Items.STONE_PICKAXE
                || outputId == Items.IRON_PICKAXE || outputId == Items.DIAMOND_PICKAXE) {
            world.quests.event("craft_pickaxe", 1);
        }
    }

    private ItemStack getStack(String area, int idx) {
        switch (area) {
            case "main": return inv.slots[idx];
            case "armor": return inv.armor[idx];
            case "craft": return inv.craft[idx];
            case "result":
                Recipe r = inv.findRecipe();
                return r == null ? ItemStack.empty() : new ItemStack(r.outputId, r.outputCount);
            default: return ItemStack.empty();
        }
    }

    private void setStack(String area, int idx, ItemStack stack) {
        switch (area) {
            case "main": inv.slots[idx] = stack; break;
            case "armor": inv.armor[idx] = stack; break;
            case "craft": inv.craft[idx] = stack; break;
            default: break;
        }
    }

    private void clickSlot(String area, int idx, boolean rightClick) {
        if (area.equals("result")) {
            Recipe r = inv.findRecipe();
            if (r == null) return;
            ItemStack out = new ItemStack(r.outputId, r.outputCount);
            if (!cursor.isEmpty() && (cursor.itemId != out.itemId
                    || cursor.count + out.count > cursor.item().maxStack)) {
                status.setText("Clear space on your cursor before taking the crafted item");
                refresh();
                return;
            }
            ItemStack applied = inv.applyCraft(r);
            if (!applied.isEmpty()) {
                if (cursor.isEmpty()) cursor = applied;
                else cursor.add(applied.count);
                SoundEngine.play("craft");
                onCrafted(applied.itemId);
                status.setText("Crafted " + r.description());
            }
            refresh();
            return;
        }
        ItemStack slot = getStack(area, idx);
        if (area.equals("armor")) {
            if (!rightClick) {
                // Left-click swaps cursor with slot only when the cursor is empty or holds matching armor.
                if (!cursor.isEmpty() && !Inventory.fitsArmorSlot(cursor, idx)) {
                    status.setText(ARMOR_NAMES[idx] + " slot only accepts matching armor");
                    refresh();
                    return;
                }
                setStack(area, idx, cursor);
                cursor = slot;
                SoundEngine.play("click");
                refresh();
                return;
            }
            if (!cursor.isEmpty()) {
                // Right-click placement: only into an empty armor slot with matching armor type.
                if (slot.isEmpty() && Inventory.fitsArmorSlot(cursor, idx)) {
                    setStack(area, idx, new ItemStack(cursor.itemId, 1, cursor.durability));
                    cursor.count--;
                    if (cursor.count <= 0) cursor = ItemStack.empty();
                    SoundEngine.play("click");
                    refresh();
                } else if (!slot.isEmpty() && cursor.itemId == slot.itemId && slot.count < slot.item().maxStack) {
                    slot.count++;
                    cursor.count--;
                    if (cursor.count <= 0) cursor = ItemStack.empty();
                    SoundEngine.play("click");
                    refresh();
                } else {
                    status.setText(ARMOR_NAMES[idx] + " slot only accepts matching armor");
                }
                return;
            }
        }
        if (!rightClick) {
            setStack(area, idx, cursor);
            cursor = slot;
        } else {
            if (cursor.isEmpty()) {
                if (!slot.isEmpty()) {
                    int take = (slot.count + 1) / 2;
                    cursor = new ItemStack(slot.itemId, take, slot.durability);
                    slot.count -= take;
                    if (slot.count <= 0) setStack(area, idx, ItemStack.empty());
                }
            } else {
                if (slot.isEmpty()) {
                    setStack(area, idx, new ItemStack(cursor.itemId, 1, cursor.durability));
                    cursor.count--;
                    if (cursor.count <= 0) cursor = ItemStack.empty();
                } else if (slot.itemId == cursor.itemId && slot.count < slot.item().maxStack) {
                    slot.count++;
                    cursor.count--;
                    if (cursor.count <= 0) cursor = ItemStack.empty();
                }
            }
        }
        SoundEngine.play("click");
        refresh();
    }

    public void refresh() {
        if (craftHint != null) updateCraftHint();
        for (int i = 0; i < Inventory.MAIN_SIZE; i++) mainSlots[i].update(getStack("main", i));
        for (int i = 0; i < 4; i++) armorSlots[i].update(getStack("armor", i));
        CardLayout cl = (CardLayout) craftGridHolder.getLayout();
        cl.show(craftGridHolder, inv.craftSize == 3 ? "3x3" : "2x2");
        for (int i = 0; i < 4; i++) craftSlots2[i].update(getStack("craft", i));
        for (int i = 0; i < 9; i++) craftSlots3[i].update(getStack("craft", i));
        resultSlot.update(getStack("result", 0));
        if (cursor.isEmpty()) {
            cursorLabel.setIcon(null);
            cursorLabel.setText("(empty)");
        } else {
            cursorLabel.setIcon(icon(cursor.itemId, 28));
            cursorLabel.setText(cursor.toString());
        }
        rebuildRecipes();
    }

    private final class SlotButton extends JButton {
        private final String area;
        private final int index;

        SlotButton(String area, int index) {
            this.area = area;
            this.index = index;
            setPreferredSize(new Dimension(SLOT, SLOT));
            setBackground(UITheme.PANEL_LIGHT);
            setFocusPainted(false);
            setBorderPainted(false);
            setMargin(new Insets(2, 2, 2, 2));
            setHorizontalAlignment(CENTER);
            setVerticalAlignment(CENTER);
            addActionListener(e -> clickSlot(area, index, false));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (e.getButton() == MouseEvent.BUTTON3) clickSlot(area, index, true);
                }
            });
        }

        void update(ItemStack stack) {
            if (stack.isEmpty()) {
                setIcon(null);
                setText("");
                if (area.equals("armor")) setToolTipText(ARMOR_NAMES[index] + " slot (empty)");
                else setToolTipText("Empty");
            } else {
                setIcon(icon(stack.itemId, 34));
                setText(stack.count > 1 ? String.valueOf(stack.count) : "");
                setToolTipText(stack.toString()
                        + (stack.durability >= 0 ? "  [" + stack.durability + "/" + stack.item().durability + "]" : ""));
            }
            if (area.equals("main") && index < Inventory.HOTBAR_SIZE) {
                setBorder(BorderFactory.createLineBorder(UITheme.ACCENT, 1));
            } else {
                setBorder(BorderFactory.createLineBorder(UITheme.BORDER, 1));
            }
        }

        @Override
        protected void paintComponent(java.awt.Graphics g) {
            super.paintComponent(g);
            if (!area.equals("result")) return;
            ItemStack s = getStack("result", 0);
            if (!s.isEmpty()) {
                g.setColor(new Color(0xF2C94C));
                g.fillRect(1, getHeight() - 4, getWidth() - 2, 3);
            }
        }
    }
}
