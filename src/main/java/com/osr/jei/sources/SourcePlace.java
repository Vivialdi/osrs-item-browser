package com.osr.jei.sources;

/**
 * One shop, drop, or ground spawn the closest picker can consider.
 * A null coordinate means this client has not loaded a map point for it.
 * A null members flag, combat level, quest, or skill means that check is unknown.
 */
public final class SourcePlace {

    public final String label;
    public final Integer x;
    public final Integer y;
    public final int plane;
    public final Boolean membersOnly;
    public final Integer combatLevel;
    public final String skill;
    public final int skillLevel;
    public final String quest;

    public SourcePlace(
        String label,
        Integer x,
        Integer y,
        int plane,
        Boolean membersOnly,
        Integer combatLevel,
        String skill,
        int skillLevel,
        String quest
    ) {
        this.label = label == null ? "" : label;
        this.x = x;
        this.y = y;
        this.plane = plane;
        this.membersOnly = membersOnly;
        this.combatLevel = combatLevel;
        this.skill = skill == null ? "" : skill;
        this.skillLevel = skillLevel;
        this.quest = quest == null ? "" : quest;
    }

    public boolean hasCoordinates() {
        return x != null && y != null;
    }
}
