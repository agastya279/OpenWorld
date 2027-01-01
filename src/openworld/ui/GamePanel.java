package openworld.ui;

import openworld.audio.SoundEngine;
import openworld.core.InputState;
import openworld.core.Inventory;
import openworld.core.Item;
import openworld.core.ItemStack;
import openworld.core.Items;
import openworld.core.SaveManager;
import openworld.core.Settings;
import openworld.core.Tile;
import openworld.core.Tiles;
import openworld.core.World;
import openworld.entity.Mob;
import openworld.entity.MobType;
import openworld.render.Hud;
import openworld.render.RenderState;
import openworld.render.Renderer;
import openworld.util.MathUtil;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.image.BufferedImage;

/** Interactive canvas and fixed-timestep game loop. */
public final class GamePanel extends JPanel {
    private static final double STEP = 1.0 / 60.0;
    private static final double REACH = 5.8;

    private final GameWindow window;
    private final World world;
    private final Renderer renderer = new Renderer();
    private final Hud hud;
    private final RenderState state = new RenderState();
    private final InputState input = new InputState();
    private final Timer timer;
    private BufferedImage frame;
    private boolean paused, leftDown;
    private long lastNanos, lastSpaceTap;
    private double accumulator, fps = 60, frameDt = 0.016, autosaveTimer, mineProgress;
    private int mineX = Integer.MIN_VALUE, mineY, lastLevel;
    private boolean deathShown;

    public GamePanel(GameWindow window, World world) {
        this.window = window;
        this.world = world;
        this.hud = new Hud(renderer);
        setBackground(Color.BLACK);
        setFocusable(true);
        lastNanos = System.nanoTime();
        lastLevel = world.player.level;
        state.camX = world.player.x - getWidth() / (2.0 * Renderer.TILE_PX);
        state.camY = world.player.y - getHeight() / (2.0 * Renderer.TILE_PX);
        world.listener = this::onWorldEvent;
        timer = new Timer(16, e -> tick());
        attachInput();
    }

    public void start() {
        lastNanos = System.nanoTime();
        timer.start();
    }

    public void stop() {
        timer.stop();
        saveWorld();
    }

    public void setPaused(boolean p) {
        paused = p;
        clearInput();
    }

    public void saveWorld() {
        if (world.gameOver) return;
        try { SaveManager.save(world); } catch (Exception ignored) {}
    }

    private void clearInput() {
        input.left = input.right = input.up = input.down = input.jump = input.sprint = input.flyDown = false;
        leftDown = false;
        mineProgress = 0;
        mineX = Integer.MIN_VALUE;
    }

    private void toggleFlight() {
        if (!world.mode.flight) return;
        world.player.flying = !world.player.flying;
        state.toast(world.player.flying ? "Flight enabled" : "Flight disabled", 0x8AD8FF);
    }

    private void attachInput() {
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                int code = e.getKeyCode();
                if (state.commandOpen) {
                    if (code == KeyEvent.VK_ENTER) {
                        executeCommand(state.commandText.trim());
                        state.commandOpen = false;
                        state.commandText = "";
                    } else if (code == KeyEvent.VK_ESCAPE) {
                        state.commandOpen = false;
                        state.commandText = "";
                    } else if (code == KeyEvent.VK_BACK_SPACE) {
                        if (!state.commandText.isEmpty())
                            state.commandText = state.commandText.substring(0, state.commandText.length() - 1);
                    } else if (e.getKeyChar() >= 32 && e.getKeyChar() < 127
                            && state.commandText.length() < 120) {
                        state.commandText += e.getKeyChar();
                    }
                    return;
                }
                if (paused) return;
                switch (code) {
                    case KeyEvent.VK_ESCAPE:
                        window.showOverlay(new PausePanel(window));
                        return;
                    case KeyEvent.VK_E:
                        window.showOverlay(new InventoryScreen(window, world));
                        return;
                    case KeyEvent.VK_C:
                        window.showOverlay(new QuestScreen(window, world));
                        return;
                    case KeyEvent.VK_T:
                        state.commandOpen = true;
                        state.commandText = "";
                        clearInput();
                        return;
                    case KeyEvent.VK_F:
                        toggleFlight();
                        return;
                    case KeyEvent.VK_Q:
                        dropHeld();
                        return;
                    case KeyEvent.VK_B:
                        world.addWaypoint("Point " + (world.waypoints.size() + 1),
                                world.player.x, world.player.y);
                        SoundEngine.play("click");
                        return;
                    case KeyEvent.VK_N:
                        world.cycleWaypoint();
                        SoundEngine.play("click");
                        return;
                    case KeyEvent.VK_F5:
                        saveWorld();
                        state.toast("World saved", 0x9BE86B);
                        return;
                    case KeyEvent.VK_F3:
                        Settings.showFps = !Settings.showFps;
                        Settings.save();
                        state.toast("FPS: " + (Settings.showFps ? "on" : "off"), 0x9BD7FF);
                        return;
                    default: break;
                }
                if (code >= KeyEvent.VK_1 && code <= KeyEvent.VK_9) {
                    world.player.inventory.select(code - KeyEvent.VK_1);
                    SoundEngine.play("click");
                    return;
                }
                setMovement(code, true);
            }

            @Override
            public void keyReleased(KeyEvent e) {
                if (state.commandOpen) return;
                setMovement(e.getKeyCode(), false);
            }
        });

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                if (paused || state.commandOpen || world.player.dead) return;
                if (e.getButton() == MouseEvent.BUTTON1) {
                    leftDown = true;
                    if (!tryAttackMob() && world.mode.instantBreak) {
                        if (state.hoverX != Integer.MIN_VALUE) world.breakTile(state.hoverX, state.hoverY, true);
                    }
                } else if (e.getButton() == MouseEvent.BUTTON3) {
                    handleRightClick();
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (e.getButton() == MouseEvent.BUTTON1) {
                    leftDown = false;
                    mineProgress = 0;
                    mineX = Integer.MIN_VALUE;
                }
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                state.mouseX = e.getX();
                state.mouseY = e.getY();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                state.mouseX = e.getX();
                state.mouseY = e.getY();
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                if (paused) return;
                int dir = e.getWheelRotation() > 0 ? 1 : -1;
                int sel = (world.player.inventory.selected + dir + 9) % 9;
                world.player.inventory.select(sel);
                SoundEngine.play("click");
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseWheelListener(mouse);
    }

    private void setMovement(int code, boolean pressed) {
        switch (code) {
            case KeyEvent.VK_A: case KeyEvent.VK_LEFT: input.left = pressed; break;
            case KeyEvent.VK_D: case KeyEvent.VK_RIGHT: input.right = pressed; break;
            case KeyEvent.VK_W: case KeyEvent.VK_UP: input.up = pressed; break;
            case KeyEvent.VK_S: case KeyEvent.VK_DOWN: input.down = pressed; break;
            case KeyEvent.VK_SHIFT: input.sprint = pressed; break;
            case KeyEvent.VK_SPACE:
                if (pressed && world.mode.flight && System.currentTimeMillis() - lastSpaceTap < 280) {
                    toggleFlight();
                    lastSpaceTap = 0;
                } else if (pressed) lastSpaceTap = System.currentTimeMillis();
                break;
            default: break;
        }
    }

    private void tick() {
        long now = System.nanoTime();
        double elapsed = Math.min(0.12, (now - lastNanos) / 1e9);
        lastNanos = now;
        frameDt = elapsed;
        if (elapsed > 0) fps = 0.9 * fps + 0.1 * (1.0 / elapsed);
        state.fps = fps;
        state.update(elapsed);

        if (!paused) {
            accumulator += elapsed;
            int steps = 0;
            while (accumulator >= STEP && steps < 3) {
                world.update(STEP, input);
                accumulator -= STEP;
                steps++;
            }
            if (!world.notifications.isEmpty()) {
                for (String msg : world.notifications) state.toast(msg, 0xFFE066);
                world.notifications.clear();
            }
            if (world.player.level > lastLevel) {
                lastLevel = world.player.level;
                SoundEngine.play("levelup");
                state.toast("Level Up! Now level " + lastLevel + " (+2 max HP)", 0x8AF06B);
            }
            updateHover();
            if (leftDown) updateMining(elapsed);
            updateCamera(elapsed);
            if (world.player.dead && !deathShown) {
                deathShown = true;
                if (world.mode.permadeath) {
                    SaveManager.delete(SaveManager.fileFor(world.name));
                }
                window.showOverlay(new DeathPanel(window, world, world.mode.permadeath));
            }
            autosaveTimer += elapsed;
            if (autosaveTimer > 45) {
                autosaveTimer = 0;
                saveWorld();
            }
        }
        repaint();
    }

    private void updateCamera(double dt) {
        double targetX = world.player.x - getWidth() / (2.0 * Renderer.TILE_PX);
        double targetY = world.player.y - getHeight() / (2.0 * Renderer.TILE_PX);
        double k = Math.min(1, dt * 10);
        state.camX += (targetX - state.camX) * k;
        state.camY += (targetY - state.camY) * k;
    }

    private void updateHover() {
        int hx = (int) Math.floor(state.camX + state.mouseX / (double) Renderer.TILE_PX);
        int hy = (int) Math.floor(state.camY + state.mouseY / (double) Renderer.TILE_PX);
        double dx = hx + 0.5 - world.player.x;
        double dy = hy + 0.5 - world.player.y;
        if (Math.hypot(dx, dy) <= REACH) {
            state.hoverX = hx;
            state.hoverY = hy;
        } else {
            state.hoverX = Integer.MIN_VALUE;
            state.hoverY = 0;
        }
    }

    private void updateMining(double dt) {
        if (state.hoverX == Integer.MIN_VALUE) { mineProgress = 0; return; }
        Tile tile = Tiles.get(world.getTile(state.hoverX, state.hoverY));
        if (!tile.isBreakable() || tile.liquid) { mineProgress = 0; return; }
        if (state.hoverX != mineX || state.hoverY != mineY) {
            mineX = state.hoverX; mineY = state.hoverY; mineProgress = 0;
        }
        ItemStack held = world.player.inventory.held();
        double speed = 1.0;
        if (!held.isEmpty()) {
            Item it = held.item();
            if (tile.toolType != null && tile.toolType.equals(it.toolType)) speed = 1 + it.tier * 0.85;
            else if (it.isTool()) speed = 0.7;
        }
        mineProgress += dt * speed / Math.max(0.2, tile.hardness);
        state.mineProgress = mineProgress;
        state.mineX = mineX; state.mineY = mineY;
        if (mineProgress >= 1) {
            world.breakTile(mineX, mineY, false);
            mineProgress = 0;
            state.mineProgress = 0;
        }
    }

    private boolean tryAttackMob() {
        if (!world.player.canAttack()) return false;
        double mx = state.camX + state.mouseX / (double) Renderer.TILE_PX;
        double my = state.camY + state.mouseY / (double) Renderer.TILE_PX;
        ItemStack held = world.player.inventory.held();
        for (Mob m : world.mobs) {
            if (m.dead) continue;
            if (mx >= m.left() - 0.3 && mx <= m.right() + 0.3
                    && my >= m.top() - 0.3 && my <= m.bottom() + 0.3
                    && Math.hypot(m.x - world.player.x, m.y - world.player.y) <= 4.2) {
                int dmg = 1 + (held.isEmpty() ? 0 : held.item().damage) + world.player.level / 4;
                m.damage(dmg, world, world.player);
                double ddx = m.x - world.player.x, ddy = m.y - world.player.y;
                double len = Math.max(0.1, Math.hypot(ddx, ddy));
                m.vx += ddx / len * 6;
                m.vy += ddy / len * 6;
                world.particles(m.x, m.y, 8, 0xD94B4B);
                world.player.startAttack();
                if (!held.isEmpty() && (held.item().isWeapon() || held.item().isTool()))
                    world.player.inventory.damageHeld(1);
                SoundEngine.play("hit");
                return true;
            }
        }
        return false;
    }

    private void handleRightClick() {
        Inventory inv = world.player.inventory;
        ItemStack held = inv.held();
        if (held.isEmpty()) return;
        Item item = held.item();
        if (item.isArmor()) {
            inv.equipArmor(inv.selected);
            SoundEngine.play("craft");
            state.toast("Equipped " + item.name, 0x9BD7FF);
            return;
        }
        if (item.id == Items.BOW) {
            if (!inv.consume(Items.ARROW, 1) && !world.mode.infiniteItems) {
                state.toast("No arrows!", 0xFFAA88);
                return;
            }
            double mx = state.camX + state.mouseX / (double) Renderer.TILE_PX;
            double my = state.camY + state.mouseY / (double) Renderer.TILE_PX;
            double dx = mx - world.player.x, dy = my - world.player.y;
            double len = Math.max(0.1, Math.hypot(dx, dy));
            world.spawnArrow(world.player.x, world.player.y,
                    dx / len * 19, dy / len * 19, 4 + world.player.level / 3, true);
            SoundEngine.play("bow");
            return;
        }
        if (item.isFood()) {
            if (world.player.eat()) {
                SoundEngine.play("eat");
                world.listener.onEvent("eat", world.player.x, world.player.y, 0);
                return;
            }
        }
        if (item.isPlaceable() && state.hoverX != Integer.MIN_VALUE) {
            if (world.placeTile(state.hoverX, state.hoverY, item.placeTile, world.mode.instantBreak)) {
                if (!world.mode.infiniteItems) inv.consumeHeld(1);
                SoundEngine.play("place");
            }
        }
    }

    private void dropHeld() {
        ItemStack held = world.player.inventory.held();
        if (held.isEmpty()) return;
        world.spawnDropAt(world.player.x + world.player.facing * 0.6,
                world.player.y, held.copy());
        world.player.inventory.slots[world.player.inventory.selected] = ItemStack.empty();
        SoundEngine.play("click");
    }

    private void onWorldEvent(String type, double x, double y, int value) {
        switch (type) {
            case "mine": SoundEngine.play("mine"); break;
            case "place": SoundEngine.play("place"); break;
            case "pickup": SoundEngine.play("pickup"); break;
            case "hurt":
                SoundEngine.play("hurt");
                state.hurtFlash = 1f;
                break;
            case "hit": SoundEngine.play("hit"); break;
            case "kill":
                SoundEngine.play("kill");
                state.toast("+" + value + " XP", 0x9BE86B);
                break;
            case "explode": SoundEngine.play("explode"); break;
            case "thunder": SoundEngine.play("thunder"); break;
            case "loot": SoundEngine.play("loot"); state.toast("+" + value + " XP  Treasure found!", 0xFFD65C); break;
            case "death": SoundEngine.play("death"); break;
            default: break;
        }
    }

    private void executeCommand(String line) {
        if (line.isEmpty()) return;
        if (line.length() > 120) { state.toast("Command too long", 0xFF8888); return; }
        try { runCommand(line); }
        catch (Exception ex) { state.toast("Invalid command arguments", 0xFF8888); }
    }

    private void runCommand(String line) {
        if (!line.startsWith("/")) { state.toast("Commands start with / (try /help)", 0xFFE066); return; }
        String[] parts = line.split("\\s+");
        String cmd = parts[0].toLowerCase();
        switch (cmd) {
            case "/help":
                state.toast("/time set day|noon|night  /weather clear|rain|storm  /wp set|next|clear  /give <item> [n]  /heal  /tp x y  /spawn <mob>  /seed", 0x9BD7FF);
                break;
            case "/time":
                if (parts.length >= 3 && parts[1].equalsIgnoreCase("set")) {
                    switch (parts[2].toLowerCase()) {
                        case "day": world.time = 0.10; break;
                        case "noon": world.time = 0.25; break;
                        case "dusk": world.time = 0.48; break;
                        case "night": world.time = 0.70; break;
                        case "midnight": world.time = 0.75; break;
                        default: world.time = Double.parseDouble(parts[2]); break;
                    }
                    state.toast("Time set to " + world.timeString(), 0x9BD7FF);
                }
                break;
            case "/give":
                if (parts.length >= 2) {
                    Item found = findItem(parts[1]);
                    int count = parts.length >= 3 ? MathUtil.clamp(Integer.parseInt(parts[2]), 1, 64) : 1;
                    if (found != null) {
                        world.player.inventory.addItem(found.id, count);
                        state.toast("Gave " + count + "x " + found.name, 0x9BE86B);
                    } else state.toast("Unknown item: " + parts[1], 0xFF8888);
                }
                break;
            case "/heal":
                world.player.health = world.player.maxHealth();
                world.player.hunger = 20;
                state.toast("Healed & fed", 0x9BE86B);
                break;
            case "/weather":
                if (parts.length >= 2) {
                    switch (parts[1].toLowerCase()) {
                        case "clear": world.setWeather(World.Weather.CLEAR); break;
                        case "rain": world.setWeather(World.Weather.RAIN); break;
                        case "storm": world.setWeather(World.Weather.STORM); break;
                        default: state.toast("Usage: /weather clear|rain|storm", 0xFF8888); return;
                    }
                    state.toast("Weather: " + world.weather, 0x9BD7FF);
                }
                break;
            case "/wp":
                if (parts.length >= 2 && parts[1].equalsIgnoreCase("set")) {
                    String label = parts.length >= 3 ? parts[2] : "Point " + (world.waypoints.size() + 1);
                    world.addWaypoint(label, world.player.x, world.player.y);
                } else if (parts.length >= 2 && parts[1].equalsIgnoreCase("next")) {
                    world.cycleWaypoint();
                } else if (parts.length >= 2 && parts[1].equalsIgnoreCase("clear")) {
                    world.clearWaypoints();
                } else state.toast("Usage: /wp set [name] | next | clear", 0xFF8888);
                break;
            case "/tp":
                if (parts.length >= 3) {
                    double tx = MathUtil.clamp(Double.parseDouble(parts[1]), -500000, 500000);
                    double ty = MathUtil.clamp(Double.parseDouble(parts[2]), -500000, 500000);
                    world.player.x = tx;
                    world.player.y = ty;
                    world.player.vx = world.player.vy = 0;
                }
                break;
            case "/spawn":
                if (parts.length >= 2) {
                    MobType mt = findMob(parts[1]);
                    if (mt != null) {
                        int n = parts.length >= 3 ? MathUtil.clamp(Integer.parseInt(parts[2]), 1, 10) : 1;
                        for (int i = 0; i < n; i++) {
                            world.mobs.add(new Mob(mt, world.player.x + 3 + i * 1.2, world.player.y + 1));
                        }
                        state.toast("Spawned " + n + " " + mt.name, 0x9BD7FF);
                    } else state.toast("Unknown mob: " + parts[1], 0xFF8888);
                }
                break;
            case "/seed":
                state.toast("Seed: " + world.seed, 0x9BD7FF);
                break;
            case "/fly":
                if (world.mode.flight) {
                    world.player.flying = !world.player.flying;
                    state.toast("Flight " + (world.player.flying ? "on" : "off"), 0x9BD7FF);
                } else state.toast("Flight is Creative-only", 0xFF8888);
                break;
            default:
                state.toast("Unknown command: " + cmd, 0xFF8888);
        }
    }

    private Item findItem(String s) {
        for (Item i : Items.all().values()) {
            if (i.name.equalsIgnoreCase(s) || i.name.replace(" ", "").equalsIgnoreCase(s)
                    || String.valueOf(i.id).equals(s)) return i;
        }
        return null;
    }

    private MobType findMob(String s) {
        for (MobType m : MobType.values()) if (m.name().equalsIgnoreCase(s)) return m;
        return null;
    }

    public void respawn() {
        world.respawnPlayer();
        deathShown = false;
        window.resumeGame();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        if (frame == null || frame.getWidth() != w || frame.getHeight() != h) {
            frame = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        }
        Graphics2D bg = frame.createGraphics();
        renderer.render(bg, w, h, world, state);
        hud.render(bg, w, h, world, state, frameDt);
        bg.dispose();
        g.drawImage(frame, 0, 0, null);
    }
}
