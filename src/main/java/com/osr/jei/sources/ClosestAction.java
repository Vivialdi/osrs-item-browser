package com.osr.jei.sources;

/** What Closest does after it picks a place. */
public enum ClosestAction {
    HIGHLIGHT("Highlight"),
    PATH("Path"),
    BOTH("Highlight and path");

    private final String label;

    ClosestAction(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
