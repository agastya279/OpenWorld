package openworld.core;

import java.io.Serializable;

/** A single RPG quest with a tracked metric and reward. */
public final class Quest implements Serializable {
    private static final long serialVersionUID = 1L;

    public final String id;
    public final String title;
    public final String description;
    public final String metric;
    public final int target;
    public final int rewardXP;
    public final int rewardItem;
    public final int rewardCount;
    public int progress;
    public boolean claimed;

    public Quest(String id, String title, String description, String metric, int target,
                 int rewardXP, int rewardItem, int rewardCount) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.metric = metric;
        this.target = target;
        this.rewardXP = rewardXP;
        this.rewardItem = rewardItem;
        this.rewardCount = rewardCount;
    }

    public boolean isComplete() { return progress >= target; }
    public float fraction() { return Math.min(1f, progress / (float) target); }
    public String rewardText() {
        return rewardXP + " XP, " + rewardCount + "x " + Items.get(rewardItem).name;
    }
}
