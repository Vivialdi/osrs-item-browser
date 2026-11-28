package com.osr.jei.model;

import com.osr.jei.wiki.MapPins;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Location data for one monster, parsed from the OSRS Wiki
 * {@code {{Infobox Monster}}} wikitext template.
 */
public class MonsterInfo {
    /** Page / display name of the monster. */
    public final String       name;
    /** Combat level, or 0 if unavailable. */
    public final int          combatLevel;
    /** Where this monster is found (e.g. "Lumbridge Swamp", "Varrock Sewers"). */
    public final List<String> locations;
    /** True when the same page already contains world-map coordinates. */
    public final boolean mapped;
    /** Coordinates from that same page. Empty until the page has been loaded. */
    public final List<MapPins.Pin> pins;

    public MonsterInfo(String name, int combatLevel, List<String> locations) {
        this(name, combatLevel, locations, false);
    }

    public MonsterInfo(String name, int combatLevel, List<String> locations, boolean mapped) {
        this(name, combatLevel, locations, mapped, Collections.<MapPins.Pin>emptyList());
    }

    public MonsterInfo(String name, int combatLevel, List<String> locations, boolean mapped, List<MapPins.Pin> pins) {
        this.name        = name;
        this.combatLevel = combatLevel;
        this.locations   = locations;
        this.mapped      = mapped;
        List<MapPins.Pin> copy = new ArrayList<>();
        if (pins != null) {
            copy.addAll(pins);
        }
        this.pins = Collections.unmodifiableList(copy);
    }
}
