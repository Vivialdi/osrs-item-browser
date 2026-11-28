package com.osr.jei.wiki;

import com.osr.jei.model.GroundSpawn;
import com.osr.jei.service.ItemDetails;
import org.junit.Test;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class SpawnTableParserTest {

    @Test
    public void itemPageSectionParsesLocationMembersCountAndMap() throws Exception {
        String html = fixture("/wiki/item-spawns.html");
        String section = HtmlSections.sliceById(html, "Item_spawns");
        List<GroundSpawn> spawns = SpawnTableParser.parse(section);

        assertEquals(4, spawns.size());

        GroundSpawn alkharid = spawns.get(0);
        assertEquals("Al Kharid Palace - western room", alkharid.location);
        assertEquals(Integer.valueOf(3285), alkharid.x);
        assertEquals(Integer.valueOf(3177), alkharid.y);
        assertEquals(0, alkharid.plane);
        assertEquals(Boolean.FALSE, alkharid.members);
        assertEquals(Integer.valueOf(1), alkharid.count);

        GroundSpawn kebos = spawns.get(1);
        assertEquals("Kebos Lowlands - Battlefront", kebos.location);
        assertEquals(Integer.valueOf(1376), kebos.x);
        assertEquals(Integer.valueOf(3752), kebos.y);
        assertEquals(Boolean.TRUE, kebos.members);

        GroundSpawn salvager = spawns.get(2);
        assertEquals("Salvager Overlook - east tower (ground floor)", salvager.location);
        assertEquals(Integer.valueOf(1645), salvager.x);
        assertEquals(Integer.valueOf(3287), salvager.y);
        assertEquals(2, salvager.plane);
        assertEquals(Boolean.TRUE, salvager.members);
        assertNull(salvager.count);

        GroundSpawn draynor = spawns.get(3);
        assertEquals("Draynor Village", draynor.location);
        assertFalse(draynor.hasCoordinates());
        assertNull(draynor.x);
        assertNull(draynor.y);
        assertEquals(Integer.valueOf(3), draynor.count);
        assertEquals(Boolean.FALSE, draynor.members);
    }

    @Test
    public void itemDetailsUsesTheSectionAlreadyOnThePage() throws Exception {
        String html = fixture("/wiki/item-spawns.html");
        ItemDetails details = ItemDetails.from(new PageContent("", html, false), "Cabbage");

        assertEquals(4, details.spawns.size());
        assertEquals("Al Kharid Palace - western room", details.spawns.get(0).location);
        for (GroundSpawn spawn : details.spawns) {
            assertFalse(spawn.location.contains("Should not appear"));
            assertFalse(spawn.location.contains("After the section"));
        }
    }

    @Test
    public void emptyHtmlHasNoSpawns() {
        assertTrue(SpawnTableParser.parse("").isEmpty());
        assertTrue(SpawnTableParser.parse(null).isEmpty());
    }

    private static String fixture(String path) throws Exception {
        InputStream in = SpawnTableParserTest.class.getResourceAsStream(path);
        if (in == null) {
            throw new IllegalStateException("Missing fixture " + path);
        }
        BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        StringBuilder text = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            text.append(line).append('\n');
        }
        reader.close();
        return text.toString();
    }
}
