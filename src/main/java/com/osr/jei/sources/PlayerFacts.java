package com.osr.jei.sources;

import com.osr.jei.requirements.QuestProgress;

import java.util.Collections;
import java.util.Map;

/** Player state read on the client thread for one Closest click. */
public final class PlayerFacts {

    public final boolean loggedIn;
    public final int x;
    public final int y;
    public final int plane;
    public final int combatLevel;
    public final boolean membersWorld;
    public final Map<String, Integer> skills;
    public final Map<String, QuestProgress> quests;

    public PlayerFacts(
        boolean loggedIn,
        int x,
        int y,
        int plane,
        int combatLevel,
        boolean membersWorld,
        Map<String, Integer> skills,
        Map<String, QuestProgress> quests
    ) {
        this.loggedIn = loggedIn;
        this.x = x;
        this.y = y;
        this.plane = plane;
        this.combatLevel = combatLevel;
        this.membersWorld = membersWorld;
        this.skills = skills == null ? Collections.<String, Integer>emptyMap() : skills;
        this.quests = quests == null ? Collections.<String, QuestProgress>emptyMap() : quests;
    }

    public static PlayerFacts loggedOut() {
        return new PlayerFacts(false, 0, 0, 0, 0, false, null, null);
    }
}
