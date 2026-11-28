package com.osr.jei.model;

/**
 * One row from the item page Item spawns table. Coordinates are absent when
 * that row has no map link. {@code members} is null when the cell does not say.
 */
public final class GroundSpawn {

    public final String location;
    public final Integer x;
    public final Integer y;
    public final int plane;
    public final Boolean members;
    public final Integer count;

    public GroundSpawn(String location, Integer x, Integer y, int plane, Boolean members, Integer count) {
        this.location = location == null ? "" : location;
        this.x = x;
        this.y = y;
        this.plane = plane;
        this.members = members;
        this.count = count;
    }

    public boolean hasCoordinates() {
        return x != null && y != null;
    }
}
