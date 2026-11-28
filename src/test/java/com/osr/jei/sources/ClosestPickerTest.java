package com.osr.jei.sources;

import com.osr.jei.requirements.ItemRequirements;
import com.osr.jei.requirements.QuestNames;
import com.osr.jei.requirements.QuestProgress;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class ClosestPickerTest {

    @Test
    public void samePlaneBeatsANearerTileOnAnotherPlane() {
        PlayerFacts player = player(3200, 3200, 0, 50, true);
        SourcePlace otherPlane = place("cellar", 3201, 3200, 1, Boolean.FALSE, null);
        SourcePlace samePlane = place("palace", 3300, 3200, 0, Boolean.FALSE, null);
        ClosestPick pick = ClosestPicker.pick(Arrays.asList(otherPlane, samePlane), player, 10, null, null, null);
        assertEquals("palace", pick.place.label);
    }

    @Test
    public void unknownCoordinatesAreSkipped() {
        PlayerFacts player = player(3200, 3200, 0, 50, true);
        SourcePlace missing = new SourcePlace("unloaded", null, null, 0, Boolean.FALSE, null, "", 0, "");
        SourcePlace known = place("loaded", 3210, 3200, 0, Boolean.FALSE, null);
        ClosestPick pick = ClosestPicker.pick(Arrays.asList(missing, known), player, 10, null, null, null);
        assertEquals("loaded", pick.place.label);
        assertEquals("", pick.message);
    }

    @Test
    public void noLoadedCoordinatesSaysSo() {
        PlayerFacts player = player(3200, 3200, 0, 50, true);
        SourcePlace missing = new SourcePlace("shop", null, null, 0, Boolean.TRUE, null, "", 0, "");
        ClosestPick pick = ClosestPicker.pick(Collections.singletonList(missing), player, 10, null, null, null);
        assertNull(pick.place);
        assertEquals(ClosestPicker.NO_COORDS, pick.message);
    }

    @Test
    public void loggedOutDoesNotPick() {
        SourcePlace known = place("spawn", 3200, 3200, 0, Boolean.FALSE, null);
        ClosestPick pick = ClosestPicker.pick(Collections.singletonList(known), PlayerFacts.loggedOut(), 10, null, null, null);
        assertNull(pick.place);
        assertEquals(ClosestPicker.NEED_LOGIN, pick.message);
    }

    @Test
    public void freeWorldSkipsMembersOnlyAndAllowsUnknownWithANote() {
        PlayerFacts free = player(3200, 3200, 0, 40, false);
        SourcePlace members = place("members shop", 3205, 3200, 0, Boolean.TRUE, null);
        SourcePlace unknown = place("unknown shop", 3220, 3200, 0, null, null);
        SourcePlace freeShop = place("free shop", 3210, 3200, 0, Boolean.FALSE, null);

        ClosestPick skipped = ClosestPicker.pick(Arrays.asList(members, freeShop), free, 10, null, null, null);
        assertEquals("free shop", skipped.place.label);

        ClosestPick noted = ClosestPicker.pick(Collections.singletonList(unknown), free, 10, null, null, null);
        assertEquals("unknown shop", noted.place.label);
        assertTrue(noted.message.contains(ClosestPicker.NOTE_MEMBERS));

        ClosestPick none = ClosestPicker.pick(Collections.singletonList(members), free, 10, null, null, null);
        assertNull(none.place);
        assertEquals(ClosestPicker.NO_MATCH, none.message);
    }

    @Test
    public void combatMarginSkipsMonstersFarAboveThePlayer() {
        PlayerFacts player = player(3200, 3200, 0, 50, true);
        SourcePlace close = place("tough", 3202, 3200, 0, null, Integer.valueOf(61));
        SourcePlace ok = place("fair", 3210, 3200, 0, null, Integer.valueOf(60));
        ClosestPick pick = ClosestPicker.pick(Arrays.asList(close, ok), player, 10, null, null, null);
        assertEquals("fair", pick.place.label);
        assertTrue(pick.message.contains(ClosestPicker.NOTE_MEMBERS));
    }

    @Test
    public void unknownPlayerCombatAllowsTheMonsterAndNotesIt() {
        PlayerFacts player = player(3200, 3200, 0, 0, true);
        SourcePlace monster = place("demon", 3204, 3200, 0, Boolean.FALSE, Integer.valueOf(100));
        ClosestPick pick = ClosestPicker.pick(Collections.singletonList(monster), player, 10, null, null, null);
        assertEquals("demon", pick.place.label);
        assertTrue(pick.message.contains(ClosestPicker.NOTE_COMBAT));
    }

    @Test
    public void unmetQuestIsSkippedAndAnUnknownQuestIsAllowed() {
        Map<String, String> index = new HashMap<>();
        index.put(QuestNames.normalize("Cook's Assistant"), "Cook's Assistant");
        Map<String, QuestProgress> quests = new HashMap<>();
        quests.put(QuestNames.normalize("Cook's Assistant"), QuestProgress.NOT_STARTED);
        PlayerFacts player = new PlayerFacts(true, 3200, 3200, 0, 50, true, Collections.<String, Integer>emptyMap(), quests);

        SourcePlace blocked = place("quest spawn", 3201, 3200, 0, Boolean.FALSE, null);
        List<String> required = Collections.singletonList("Cook's Assistant");
        ClosestPick unmet = ClosestPicker.pick(Collections.singletonList(blocked), player, 10, null, required, index);
        assertFalse(unmet.found());

        quests = new HashMap<>();
        quests.put(QuestNames.normalize("Cook's Assistant"), QuestProgress.FINISHED);
        player = new PlayerFacts(true, 3200, 3200, 0, 50, true, Collections.<String, Integer>emptyMap(), quests);
        ClosestPick met = ClosestPicker.pick(Collections.singletonList(blocked), player, 10, null, required, index);
        assertTrue(met.found());
        assertEquals("", met.message);

        ClosestPick unknown = ClosestPicker.pick(
            Collections.singletonList(blocked),
            player,
            10,
            null,
            Collections.singletonList("A quest the client cannot match"),
            index
        );
        assertTrue(unknown.found());
        assertTrue(unknown.message.contains(ClosestPicker.NOTE_QUEST));
    }

    @Test
    public void unmetSkillIsSkippedAndAnUnknownSkillIsAllowed() {
        Map<String, Integer> skills = new HashMap<>();
        skills.put("Attack", Integer.valueOf(10));
        PlayerFacts player = new PlayerFacts(true, 3200, 3200, 0, 20, true, skills, Collections.<String, QuestProgress>emptyMap());
        SourcePlace place = place("guild", 3208, 3200, 0, Boolean.FALSE, null);
        ItemRequirements.SkillNeed attack = new ItemRequirements.SkillNeed("Attack", 40);
        ClosestPick unmet = ClosestPicker.pick(
            Collections.singletonList(place),
            player,
            10,
            Collections.singletonList(attack),
            null,
            null
        );
        assertFalse(unmet.found());

        SourcePlace sailing = new SourcePlace("salvage", 3208, 3200, 0, Boolean.FALSE, null, "Sailing", 15, "");
        ClosestPick unknown = ClosestPicker.pick(Collections.singletonList(sailing), player, 10, null, null, null);
        assertTrue(unknown.found());
        assertTrue(unknown.message.contains(ClosestPicker.NOTE_SKILL));

        skills.put("Sailing", Integer.valueOf(20));
        player = new PlayerFacts(true, 3200, 3200, 0, 20, true, skills, Collections.<String, QuestProgress>emptyMap());
        ClosestPick met = ClosestPicker.pick(Collections.singletonList(sailing), player, 10, null, null, null);
        assertTrue(met.found());
        assertEquals("", met.message);
    }

    @Test
    public void arrivalIsTheSameFloorAndANeighbouringTile() {
        assertTrue(ClosestPicker.arrived(3200, 3200, 0, 3200, 3200, 0));
        assertTrue(ClosestPicker.arrived(3200, 3200, 0, 3201, 3201, 0));
        assertFalse(ClosestPicker.arrived(3200, 3200, 0, 3202, 3200, 0));
        assertFalse(ClosestPicker.arrived(3200, 3200, 0, 3200, 3200, 1));
    }

    private static PlayerFacts player(int x, int y, int plane, int combat, boolean members) {
        return new PlayerFacts(
            true,
            x,
            y,
            plane,
            combat,
            members,
            Collections.<String, Integer>emptyMap(),
            Collections.<String, QuestProgress>emptyMap()
        );
    }

    private static SourcePlace place(String label, int x, int y, int plane, Boolean members, Integer combat) {
        return new SourcePlace(label, Integer.valueOf(x), Integer.valueOf(y), plane, members, combat, "", 0, "");
    }
}
