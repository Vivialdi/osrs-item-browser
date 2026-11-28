package com.osr.jei.sources;

import com.osr.jei.requirements.ItemRequirements;
import com.osr.jei.requirements.Mark;
import com.osr.jei.requirements.ProgressSnapshot;
import com.osr.jei.requirements.RequirementJudge;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Picks the nearest loaded place. Same plane wins over a nearer tile on
 * another plane. Missing coordinates are skipped. A check this client cannot
 * read stays allowed and is noted. Nothing here reads the client or the wiki.
 */
public final class ClosestPicker {

    public static final String NOTE_MEMBERS = "Members was not listed.";
    public static final String NOTE_COMBAT = "Your combat level was not read.";
    public static final String NOTE_QUEST = "Quest was not matched.";
    public static final String NOTE_SKILL = "Skill was not matched.";
    public static final String NEED_LOGIN = "Log in to choose a place.";
    public static final String NO_COORDS = "No loaded place has coordinates yet.";
    public static final String NO_MATCH = "No loaded place matches what this client can check.";

    private ClosestPicker() {
    }

    public static ClosestPick pick(
        List<SourcePlace> places,
        PlayerFacts player,
        int combatMargin,
        List<ItemRequirements.SkillNeed> skills,
        List<String> quests,
        Map<String, String> questIndex
    ) {
        if (player == null || !player.loggedIn) {
            return new ClosestPick(null, NEED_LOGIN);
        }
        int margin = Math.max(0, combatMargin);
        List<SourcePlace> located = new ArrayList<>();
        if (places != null) {
            for (SourcePlace place : places) {
                if (place != null && place.hasCoordinates()) {
                    located.add(place);
                }
            }
        }
        if (located.isEmpty()) {
            return new ClosestPick(null, NO_COORDS);
        }
        ProgressSnapshot snapshot = new ProgressSnapshot(true, player.skills, player.quests);
        List<SourcePlace> allowed = new ArrayList<>();
        boolean samePlane = false;
        for (SourcePlace place : located) {
            if (blocked(place, player, margin, skills, quests, questIndex, snapshot)) {
                continue;
            }
            allowed.add(place);
            if (place.plane == player.plane) {
                samePlane = true;
            }
        }
        if (allowed.isEmpty()) {
            return new ClosestPick(null, NO_MATCH);
        }
        SourcePlace best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (SourcePlace place : allowed) {
            if (samePlane && place.plane != player.plane) {
                continue;
            }
            int distance = chebyshev(player.x, player.y, place.x.intValue(), place.y.intValue());
            if (best == null || distance < bestDistance) {
                best = place;
                bestDistance = distance;
            }
        }
        return new ClosestPick(best, notes(best, player, skills, quests, questIndex, snapshot));
    }

    /** Same floor, and on the tile or a tile next to it. */
    public static boolean arrived(int playerX, int playerY, int playerPlane, int targetX, int targetY, int targetPlane) {
        if (playerPlane != targetPlane) {
            return false;
        }
        return chebyshev(playerX, playerY, targetX, targetY) <= 1;
    }

    private static int chebyshev(int x1, int y1, int x2, int y2) {
        return Math.max(Math.abs(x1 - x2), Math.abs(y1 - y2));
    }

    private static boolean blocked(
        SourcePlace place,
        PlayerFacts player,
        int margin,
        List<ItemRequirements.SkillNeed> skills,
        List<String> quests,
        Map<String, String> questIndex,
        ProgressSnapshot snapshot
    ) {
        if (Boolean.TRUE.equals(place.membersOnly) && !player.membersWorld) {
            return true;
        }
        if (place.combatLevel != null && place.combatLevel.intValue() > 0 && player.combatLevel > 0
            && place.combatLevel.intValue() > player.combatLevel + margin) {
            return true;
        }
        if (RequirementJudge.skill(place.skill, place.skillLevel, snapshot, true) == Mark.UNMET) {
            return true;
        }
        if (RequirementJudge.quest(place.quest, questIndex, snapshot, true) == Mark.UNMET) {
            return true;
        }
        if (skills != null) {
            for (ItemRequirements.SkillNeed need : skills) {
                if (need != null && RequirementJudge.skill(need.name, need.level, snapshot, true) == Mark.UNMET) {
                    return true;
                }
            }
        }
        if (quests != null) {
            for (String quest : quests) {
                if (RequirementJudge.quest(quest, questIndex, snapshot, true) == Mark.UNMET) {
                    return true;
                }
            }
        }
        return false;
    }

    private static String notes(
        SourcePlace place,
        PlayerFacts player,
        List<ItemRequirements.SkillNeed> skills,
        List<String> quests,
        Map<String, String> questIndex,
        ProgressSnapshot snapshot
    ) {
        if (place == null) {
            return "";
        }
        Set<String> notes = new LinkedHashSet<>();
        if (place.membersOnly == null) {
            notes.add(NOTE_MEMBERS);
        }
        if (place.combatLevel != null && place.combatLevel.intValue() > 0 && player.combatLevel <= 0) {
            notes.add(NOTE_COMBAT);
        }
        if (unknownSkill(place.skill, place.skillLevel, snapshot)) {
            notes.add(NOTE_SKILL);
        }
        if (unknownQuest(place.quest, questIndex, snapshot)) {
            notes.add(NOTE_QUEST);
        }
        if (skills != null) {
            for (ItemRequirements.SkillNeed need : skills) {
                if (need != null && unknownSkill(need.name, need.level, snapshot)) {
                    notes.add(NOTE_SKILL);
                }
            }
        }
        if (quests != null) {
            for (String quest : quests) {
                if (unknownQuest(quest, questIndex, snapshot)) {
                    notes.add(NOTE_QUEST);
                }
            }
        }
        StringBuilder text = new StringBuilder();
        for (String note : notes) {
            if (text.length() > 0) {
                text.append(' ');
            }
            text.append(note);
        }
        return text.toString();
    }

    private static boolean unknownSkill(String name, int level, ProgressSnapshot snapshot) {
        if (name == null || name.isEmpty() || level <= 0) {
            return false;
        }
        return RequirementJudge.skill(name, level, snapshot, true) == Mark.NEUTRAL;
    }

    private static boolean unknownQuest(String name, Map<String, String> questIndex, ProgressSnapshot snapshot) {
        if (name == null || name.isEmpty()) {
            return false;
        }
        return RequirementJudge.quest(name, questIndex, snapshot, true) == Mark.NEUTRAL;
    }
}
