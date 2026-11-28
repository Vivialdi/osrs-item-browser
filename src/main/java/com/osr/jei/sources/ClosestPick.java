package com.osr.jei.sources;

/** The place Closest chose, or a short reason when it chose none. */
public final class ClosestPick {

    public final SourcePlace place;
    public final String message;

    public ClosestPick(SourcePlace place, String message) {
        this.place = place;
        this.message = message == null ? "" : message;
    }

    public boolean found() {
        return place != null;
    }
}
