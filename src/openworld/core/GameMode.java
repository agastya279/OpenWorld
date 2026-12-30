package openworld.core;

/** The four world modes and the rules that distinguish them. */
public enum GameMode {
    SURVIVAL("Survival", "Gather, craft, fight monsters and survive the night.",
            true, true, false, false, false, false, false, false, 0x66CC66),
    CREATIVE("Creative", "Unlimited blocks, instant mining, flight and no damage.",
            false, false, false, true, true, true, true, true, 0x66CCFF),
    PEACEFUL("Peaceful", "No hostile mobs, no starvation and steady health regeneration.",
            false, false, false, false, false, false, false, true, 0xFFE066),
    HARDCORE("Hardcore", "Survival with permadeath. One life only — dying ends the world.",
            true, true, true, false, false, false, false, false, 0xFF5555);

    public final String label;
    public final String description;
    public final boolean hostileMobs;
    public final boolean hungerDrain;
    public final boolean permadeath;
    public final boolean invulnerable;
    public final boolean flight;
    public final boolean instantBreak;
    public final boolean infiniteItems;
    public final boolean regenerative;
    public final int color;

    GameMode(String label, String description, boolean hostileMobs, boolean hungerDrain,
             boolean permadeath, boolean invulnerable, boolean flight, boolean instantBreak,
             boolean infiniteItems, boolean regenerative, int color) {
        this.label = label;
        this.description = description;
        this.hostileMobs = hostileMobs;
        this.hungerDrain = hungerDrain;
        this.permadeath = permadeath;
        this.invulnerable = invulnerable;
        this.flight = flight;
        this.instantBreak = instantBreak;
        this.infiniteItems = infiniteItems;
        this.regenerative = regenerative;
        this.color = color;
    }

    public boolean isSurvivalLike() {
        return this != CREATIVE;
    }
}
