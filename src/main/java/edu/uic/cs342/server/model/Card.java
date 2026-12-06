package edu.uic.cs342.server.model;

public class Card {
    private final Rank rank;
    private final Suit suit;

    public Card(Rank rank, Suit suit) {
        this.rank = rank;
        this.suit = suit;
    }

    public Rank getRank() { return rank; }
    public Suit getSuit() { return suit; }

    public String toCode() {
        return rank.getCode() + suit.getCode();
    }

    @Override
    public String toString() {
        return rank + " of " + suit;
    }
}