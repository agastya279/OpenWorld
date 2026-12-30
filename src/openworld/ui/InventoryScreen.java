package openworld.ui;

import openworld.audio.SoundEngine;
import openworld.core.Inventory;
import openworld.core.Item;
import openworld.core.ItemStack;
import openworld.core.Items;
import openworld.core.Recipe;
import openworld.core.Recipes;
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
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.HashMap;
import java.util.Map;

/** Inventory, armor, crafting grid, recipe book and creative item catalog. */
public final class InventoryScreen extends JPanel {
    private static final int SLOT = 48;
    private final GameWindow window;
    private final World world;
    private final Inventory inv;
    private final Renderer renderer = new Renderer();
    private final SlotButton[] mainSlots = new SlotButton[Inventory.MAIN_SIZE];
    private final SlotButton[] armorSlots = new SlotButton[4];
    private final SlotButton[] craftSlots = new SlotButton[Inventory.CRAFT_MAX];
    private final SlotButton resultSlot;
    private final JLabel cursorLabel = new JLabel();
    private final JPanel recipeList = new JPanel();
    private final JCheckBox craftableOnly = new JCheckBox("Can craft now");
    private final JLabel status = UITheme.label("", UITheme.SMALL, UITheme.GOLD);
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

    private void returnToGame() {
        // Return any cursor stack to the inventory
        if (!cursor.isEmpty()) {
            int left = inv.addItem(cursor.itemId, cursor.count);
            if (left > 0) world.spawnDropAt(world.player.x, world.player.y - 1, new ItemStack(cursor.itemId, left));
            cursor = ItemStack.empty();
        }
        window.resumeGame();
    }

    private JPanel buildCraftSection() {
        JPanel panel = UITheme.card();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setMaximumSize(new Dimension(340, 400));
        panel.add(UITheme.label("Crafting", UITheme.NORMAL, UITheme.TEXT));
        panel.add(UITheme.label(inv.craftSize == 3
                ? "Crafting Table / Furnace nearby: 3x3 grid + smelting"
                : "2x2 grid — stand near a Crafting Table for 3x3",
                UITheme.SMALL, UITheme.MUTED));

        JPanel gridWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 8));
        gridWrap.setOpaque(false);
        JPanel grid = new JPanel(new GridLayout(3, 3, 3, 3));
        grid.setOpaque(false);
        for (int i = 0; i < 9; i++) {
            craftSlots[i] = new SlotButton("craft", i);
            grid.add(craftSlots[i]);
        }
        gridWrap.add(grid);
        gridWrap.add(new JLabel(" ➜ "));
        gridWrap.add(resultSlot);
        panel.add(gridWrap);

        panel.add(UITheme.label("Equipment", UITheme.NORMAL, UITheme.TEXT));
        JPanel armor = new JPanel(new GridLayout(1, 4, 4, 4));
        armor.setOpaque(false);
        String[] names = {"Helm", "Chest", "Legs", "Boots"};
        for (int i = 0; i < 4; i++) {
            armorSlots[i] = new SlotButton("armor", i);
            armorSlots[i].setToolTipText(names[i]);
            armor.add(armorSlots[i]);
        }
        panel.add(armor);
        return panel;
    }

    private JPanel buildInventorySection() {
        JPanel panel = UITheme.card();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setMaximumSize(new Dimension(340, 360));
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
        top.add(UITheme.label("Recipe Book  (click to craft)", UITheme.NORMAL, UITheme.TEXT), BorderLayout.WEST);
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
                b.setIcon(new javax.swing.ImageIcon(renderer.atlas.icon(item.id, 32)));
                b.addActionListener(e -> {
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

    private void rebuildRecipes() {
        recipeList.removeAll();
        for (Recipe r : Recipes.ALL) {
            if (craftableOnly.isSelected() && !canCraft(r)) continue;
            boolean can = canCraft(r);
            JPanel row = new JPanel(new BorderLayout(8, 4));
            row.setBackground(can ? UITheme.PANEL_LIGHT : UITheme.BG);
            row.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
            row.setMaximumSize(new Dimension(600, 42));
            JLabel icon = new JLabel(new javax.swing.ImageIcon(renderer.atlas.icon(r.outputId, 28)));
            row.add(icon, BorderLayout.WEST);
            row.add(UITheme.label(r.description() + (r.requiresFurnace ? "  [Furnace]" : ""),
                    UITheme.SMALL, can ? UITheme.TEXT : UITheme.MUTED), BorderLayout.CENTER);
            JButton craft = UITheme.button(can ? "Craft" : "Need items");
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

    private boolean canCraft(Recipe r) {
        for (Map.Entry<Integer, Integer> e : ingredients(r).entrySet()) {
            if (inv.count(e.getKey()) < e.getValue()) return false;
        }
        return true;
    }

    private void craftDirect(Recipe r) {
        if (!canCraft(r)) return;
        for (Map.Entry<Integer, Integer> e : ingredients(r).entrySet()) inv.consume(e.getKey(), e.getValue());
        inv.addItem(r.outputId, r.outputCount);
        SoundEngine.play("craft");
        onCrafted(r.outputId);
        status.setText("Crafted " + r.description());
        refresh();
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
            ItemStack out = inv.applyCraft(r);
            if (!out.isEmpty()) {
                if (cursor.isEmpty()) cursor = out;
                else if (cursor.itemId == out.itemId && cursor.count + out.count <= cursor.item().maxStack)
                    cursor.add(out.count);
                else {
                    int left = inv.addItem(out.itemId, out.count);
                    if (left > 0) cursor = new ItemStack(out.itemId, left);
                }
                SoundEngine.play("craft");
                onCrafted(out.itemId);
            }
            refresh();
            return;
        }
        ItemStack slot = getStack(area, idx);
        if (area.equals("armor") && !cursor.isEmpty() && !cursor.item().isArmor()) return;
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
        for (int i = 0; i < Inventory.MAIN_SIZE; i++) mainSlots[i].update(getStack("main", i));
        for (int i = 0; i < 4; i++) armorSlots[i].update(getStack("armor", i));
        for (int i = 0; i < 9; i++) {
            craftSlots[i].setVisible(i < inv.craftSize * inv.craftSize);
            craftSlots[i].update(getStack("craft", i));
        }
        resultSlot.update(getStack("result", 0));
        if (cursor.isEmpty()) {
            cursorLabel.setIcon(null);
            cursorLabel.setText("(empty)");
        } else {
            cursorLabel.setIcon(new javax.swing.ImageIcon(renderer.atlas.icon(cursor, 28)));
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
                setToolTipText(area.equals("armor") ? "Armor slot" : "Empty");
                return;
            }
            setIcon(new javax.swing.ImageIcon(renderer.atlas.icon(stack, 34)));
            setText(stack.count > 1 ? String.valueOf(stack.count) : "");
            setToolTipText(stack.toString()
                    + (stack.durability >= 0 ? "  [" + stack.durability + "]" : ""));
            if (area.equals("main") && index < Inventory.HOTBAR_SIZE) setBorder(BorderFactory.createLineBorder(UITheme.ACCENT, 1));
        }

        @Override
        protected void paintComponent(java.awt.Graphics g) {
            super.paintComponent(g);
            if (!area.equals("result")) return;
            ItemStack s = getStack("result", 0);
            if (!s.isEmpty()) {
                g.setColor(Color.YELLOW);
                g.fillRect(1, getHeight() - 4, getWidth() - 2, 3);
            }
        }
    }
}
