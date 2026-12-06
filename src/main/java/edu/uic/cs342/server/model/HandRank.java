package edu.uic.cs342.server.model;

public enum HandRank {
    HIGH_CARD("High Card"),
    PAIR("Pair"),
    FLUSH("Flush"),
    STRAIGHT("Straight"),
    THREE_OF_A_KIND("Three of a Kind"),
    STRAIGHT_FLUSH("Straight Flush");

    private final String displayName;

    HandRank(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() { return displayName; }
}