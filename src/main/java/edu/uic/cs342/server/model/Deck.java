package edu.uic.cs342.server.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Deck {
    private final List<Card> cards = new ArrayList<>();

    public Deck() {
        reset();
    }

    public void reset() {
        cards.clear();
        for (Suit suit : Suit.values()) {
            for (Rank rank : Rank.values()) {
                cards.add(new Card(rank, suit));
            }
        }
    }

    public void shuffle() {
        Collections.shuffle(cards);
    }

    public Card deal() {
        if (cards.isEmpty()) {
            reset();
            shuffle();
        }
        return cards.removeLast();
    }

    public ArrayList<Card> dealHand() {
        ArrayList<Card> hand = new ArrayList<>(3);
        for (int i = 0; i < 3; i++) {
            hand.add(deal());
        }
        return hand;
    }
}