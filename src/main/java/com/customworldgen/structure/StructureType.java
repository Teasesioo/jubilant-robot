package com.customworldgen.structure;

/**
 * Rare world structures and abandoned buildings with individual loot table identities.
 */
public enum StructureType {
    STONE_TOWER("stone-tower", false, 6),
    ABANDONED_WATCHTOWER("abandoned-watchtower", true, 6),
    FOREST_CABIN("forest-cabin", false, 7),
    SMALL_HUT("small-hut", false, 5),
    OLD_WINDMILL("old-windmill", false, 7),
    COASTAL_RUIN("coastal-ruin", true, 9),
    SMALL_RUINS("small-ruins", true, 6),
    ABANDONED_CAMP("abandoned-camp", true, 6),
    FOREST_STONE_SHRINE("forest-stone-shrine", false, 5),
    ABANDONED_SETTLEMENT("abandoned-settlement", true, 16);

    private final String configKey;
    private final boolean abandoned;
    private final int radius;

    StructureType(String configKey, boolean abandoned, int radius) {
        this.configKey = configKey;
        this.abandoned = abandoned;
        this.radius = radius;
    }

    public String getConfigKey() {
        return configKey;
    }

    public boolean isAbandoned() {
        return abandoned;
    }

    public int getRadius() {
        return radius;
    }
}
