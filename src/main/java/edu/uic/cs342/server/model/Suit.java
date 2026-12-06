package edu.uic.cs342.server.model;

public enum Suit {
    CLUBS("C"), DIAMONDS("D"), HEARTS("H"), SPADES("S");

    private final String code;

    Suit(String code) {
        this.code = code;
    }

    public String getCode() { return code; }
}