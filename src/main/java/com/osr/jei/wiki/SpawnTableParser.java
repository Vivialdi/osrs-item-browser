package com.osr.jei.wiki;

import com.osr.jei.model.GroundSpawn;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Item spawns from the item page HTML that was already fetched. Map links use
 * kartographer attributes: {@code data-lon} is the game x, {@code data-lat} is
 * the game y, and {@code data-plane} is the floor.
 */
public final class SpawnTableParser {

    private static final Pattern LON = Pattern.compile("data-lon=\"(\\d+)\"", Pattern.CASE_INSENSITIVE);
    private static final Pattern LAT = Pattern.compile("data-lat=\"(\\d+)\"", Pattern.CASE_INSENSITIVE);
    private static final Pattern PLANE = Pattern.compile("data-plane=\"(\\d+)\"", Pattern.CASE_INSENSITIVE);
    private static final Pattern COUNT = Pattern.compile("\\d+");
    private static final Pattern UK_NOTE = Pattern.compile("(?i)\\[\\s*uk\\s*\\]");
    private static final Pattern US_FLOOR = Pattern.compile("(?i)\\d+(?:st|nd|rd|th)\\s*floor(?:\\s*\\[\\s*us\\s*\\])?");

    private SpawnTableParser() {
    }

    public static List<GroundSpawn> parse(String html) {
        if (html == null || html.isEmpty()) {
            return Collections.emptyList();
        }
        int marker = indexOf(html, "wikitable", 0);
        if (marker < 0) {
            return Collections.emptyList();
        }
        int tableStart = lastIndexOf(html, "<table", marker);
        if (tableStart < 0) {
            return Collections.emptyList();
        }
        int tableEnd = indexOf(html, "</table>", marker);
        if (tableEnd < 0) {
            return Collections.emptyList();
        }
        String table = html.substring(tableStart, tableEnd + 8);
        List<String> rows = Html.elements(table, "tr");
        int locationCol = 0;
        int membersCol = 1;
        int countCol = 2;
        int mapCol = 3;
        boolean header = false;
        List<GroundSpawn> spawns = new ArrayList<>();
        for (String row : rows) {
            if (row == null) {
                continue;
            }
            if (!header && contains(row, "<th")) {
                header = true;
                List<String> heads = Html.elements(row, "th");
                for (int i = 0; i < heads.size(); i++) {
                    String label = Html.headerLabel(heads.get(i));
                    if (label.contains("location")) {
                        locationCol = i;
                    } else if (label.contains("member")) {
                        membersCol = i;
                    } else if (label.contains("spawn") || label.contains("count") || label.contains("number")) {
                        countCol = i;
                    } else if (label.contains("map")) {
                        mapCol = i;
                    }
                }
                continue;
            }
            if (contains(row, "<th")) {
                continue;
            }
            List<String> cells = Html.cellInner(row);
            if (cells.isEmpty() || locationCol >= cells.size()) {
                continue;
            }
            String location = locationOf(cells.get(locationCol));
            if (location.isEmpty()) {
                continue;
            }
            Boolean members = membersCol >= 0 && membersCol < cells.size()
                ? membersOf(cells.get(membersCol))
                : null;
            Integer count = countCol >= 0 && countCol < cells.size()
                ? countOf(cells.get(countCol))
                : null;
            Integer x = null;
            Integer y = null;
            int plane = 0;
            if (mapCol >= 0 && mapCol < cells.size()) {
                String map = cells.get(mapCol);
                Integer lon = attr(LON, map);
                Integer lat = attr(LAT, map);
                if (lon != null && lat != null) {
                    x = lon;
                    y = lat;
                    Integer floor = attr(PLANE, map);
                    plane = floor == null ? 0 : floor.intValue();
                }
            }
            spawns.add(new GroundSpawn(location, x, y, plane, members, count));
        }
        return spawns;
    }

    static String locationOf(String cell) {
        String text = Html.strip(cell);
        text = UK_NOTE.matcher(text).replaceAll("");
        text = US_FLOOR.matcher(text).replaceAll("");
        return LocationNames.clean(text);
    }

    private static Boolean membersOf(String cell) {
        String lower = cell == null ? "" : cell.toLowerCase(Locale.ROOT);
        if (lower.contains("free-to-play")) {
            return Boolean.FALSE;
        }
        if (lower.contains("alt=\"members\"") || lower.contains("title=\"members\"")) {
            return Boolean.TRUE;
        }
        return null;
    }

    private static Integer countOf(String cell) {
        String text = Html.strip(cell);
        if (text.isEmpty()) {
            return null;
        }
        Matcher match = COUNT.matcher(text);
        if (!match.find()) {
            return null;
        }
        try {
            return Integer.valueOf(match.group());
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static Integer attr(Pattern pattern, String cell) {
        if (cell == null) {
            return null;
        }
        Matcher match = pattern.matcher(cell);
        if (!match.find()) {
            return null;
        }
        try {
            return Integer.valueOf(match.group(1));
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static boolean contains(String text, String needle) {
        return text.toLowerCase(Locale.ROOT).contains(needle.toLowerCase(Locale.ROOT));
    }

    private static int indexOf(String text, String needle, int from) {
        return text.toLowerCase(Locale.ROOT).indexOf(needle.toLowerCase(Locale.ROOT), from);
    }

    private static int lastIndexOf(String text, String needle, int from) {
        return text.toLowerCase(Locale.ROOT).lastIndexOf(needle.toLowerCase(Locale.ROOT), from);
    }
}
