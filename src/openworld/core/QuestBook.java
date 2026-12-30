package openworld.core;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** Tracks quest objectives and reward claims across a world. */
public final class QuestBook implements Serializable {
    private static final long serialVersionUID = 1L;
    public final List<Quest> quests = new ArrayList<>();

    public QuestBook() {
        add(new Quest("wood", "Lumberjack", "Mine 10 Oak Logs", "mine_wood", 10, 30, Items.TORCH, 8));
        add(new Quest("stone", "Stone Age", "Mine 20 Stone or Cobblestone", "mine_stone", 20,
                40, Items.STONE_PICKAXE, 1));
        add(new Quest("pickaxe", "Toolmaker", "Craft any Pickaxe", "craft_pickaxe", 1, 25, Items.BREAD, 4));
        add(new Quest("build", "Architect", "Place 25 blocks", "place", 25, 50, Items.PLANKS, 16));
        add(new Quest("deep", "Deep Delver", "Descend to depth 85", "depth", 45, 80, Items.IRON_INGOT, 4));
        add(new Quest("hunt", "Night Hunter", "Defeat 4 hostile mobs", "kills", 4, 100, Items.IRON_SWORD, 1));
        add(new Quest("diamond", "Shiny!", "Mine a Diamond Ore", "mine_diamond", 1, 150, Items.DIAMOND, 1));
        add(new Quest("level", "Seasoned Adventurer", "Reach level 5", "level", 5, 200, Items.GOLDEN_APPLE, 1));
    }

    private void add(Quest q) { quests.add(q); }

    public void event(String metric, int amount) {
        for (Quest q : quests) {
            if (q.metric.equals(metric) && !q.isComplete()) {
                q.progress = Math.min(q.target, q.progress + amount);
            }
        }
    }

    public void update(World world) {
        for (Quest q : quests) {
            if (q.isComplete()) continue;
            if (q.metric.equals("depth")) {
                q.progress = Math.max(q.progress, Math.min(q.target, (int) Math.max(0, world.player.y - 40)));
            } else if (q.metric.equals("level")) {
                q.progress = Math.max(q.progress, Math.min(q.target, world.player.level));
            }
        }
    }

    public boolean claim(Quest q, World world) {
        if (!q.isComplete() || q.claimed) return false;
        q.claimed = true;
        world.player.addXP(q.rewardXP);
        world.player.inventory.addItem(q.rewardItem, q.rewardCount);
        world.notify("Quest complete: " + q.title + " (+" + q.rewardXP + " XP)");
        return true;
    }

    public int completedCount() {
        int n = 0;
        for (Quest q : quests) if (q.isComplete()) n++;
        return n;
    }

    public Quest next() {
        for (Quest q : quests) if (!q.claimed) return q;
        return null;
    }
}
