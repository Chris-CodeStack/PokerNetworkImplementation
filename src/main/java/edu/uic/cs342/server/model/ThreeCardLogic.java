package edu.uic.cs342.server.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class ThreeCardLogic {

    public static final int EVAL_HIGH_CARD = 0;
    public static final int EVAL_STRAIGHT_FLUSH = 1;
    public static final int EVAL_THREE_OF_A_KIND = 2;
    public static final int EVAL_STRAIGHT = 3;
    public static final int EVAL_FLUSH = 4;
    public static final int EVAL_PAIR = 5;

    public static final int CMP_TIE = 0;
    public static final int CMP_DEALER_WINS = 1;
    public static final int CMP_PLAYER_WINS = 2;

    private ThreeCardLogic() { }

    public static int evalHand(ArrayList<Card> hand) {
        return switch (rankOf(hand)) {
            case STRAIGHT_FLUSH -> EVAL_STRAIGHT_FLUSH;
            case THREE_OF_A_KIND -> EVAL_THREE_OF_A_KIND;
            case STRAIGHT -> EVAL_STRAIGHT;
            case FLUSH -> EVAL_FLUSH;
            case PAIR -> EVAL_PAIR;
            case HIGH_CARD -> EVAL_HIGH_CARD;
        };
    }

    public static String handRankName(List<Card> hand) {
        return rankOf(hand).getDisplayName();
    }

    public static int evalPPWinnings(ArrayList<Card> hand, int bet) {
        if (bet <= 0) return 0;
        int multiplier = switch (rankOf(hand)) {
            case STRAIGHT_FLUSH -> 40;
            case THREE_OF_A_KIND -> 30;
            case STRAIGHT -> 6;
            case FLUSH -> 3;
            case PAIR -> 1;
            case HIGH_CARD -> 0;
        };
        return bet * multiplier;
    }

    public static int compareHands(ArrayList<Card> dealer, ArrayList<Card> player) {
        int cmp = compareStrength(player, dealer);
        if (cmp > 0) return CMP_PLAYER_WINS;
        if (cmp < 0) return CMP_DEALER_WINS;
        return CMP_TIE;
    }

    public static boolean dealerQualifies(List<Card> dealerHand) {
        if (rankOf(dealerHand) != HandRank.HIGH_CARD) {
            return true;
        }
        int highest = 0;
        for (Card c : dealerHand) {
            highest = Math.max(highest, c.getRank().getValue());
        }
        return highest >= Rank.QUEEN.getValue();
    }

    private static HandRank rankOf(List<Card> hand) {
        if (hand == null || hand.size() != 3) {
            throw new IllegalArgumentException("A hand must contain exactly 3 cards.");
        }
        boolean flush = isFlush(hand);
        boolean straight = isStraight(hand);
        int distinct = countDistinctRanks(hand);

        if (straight && flush) return HandRank.STRAIGHT_FLUSH;
        if (distinct == 1) return HandRank.THREE_OF_A_KIND;
        if (straight) return HandRank.STRAIGHT;
        if (flush) return HandRank.FLUSH;
        if (distinct == 2) return HandRank.PAIR;
        return HandRank.HIGH_CARD;
    }

    private static int compareStrength(List<Card> a, List<Card> b) {
        HandRank rankA = rankOf(a);
        HandRank rankB = rankOf(b);
        if (rankA != rankB) {
            return rankA.compareTo(rankB);
        }
        List<Integer> tieA = tiebreakValues(a, rankA);
        List<Integer> tieB = tiebreakValues(b, rankB);
        for (int i = 0; i < tieA.size(); i++) {
            int cmp = Integer.compare(tieA.get(i), tieB.get(i));
            if (cmp != 0) return cmp;
        }
        return 0;
    }

    private static List<Integer> tiebreakValues(List<Card> hand, HandRank rank) {
        List<Integer> values = new ArrayList<>();
        for (Card c : hand) values.add(c.getRank().getValue());
        values.sort(Collections.reverseOrder());

        List<Integer> out = new ArrayList<>();
        switch (rank) {
            case THREE_OF_A_KIND -> out.add(values.get(0));
            case PAIR -> {
                if (values.get(0).equals(values.get(1))) {
                    out.add(values.get(0));
                    out.add(values.get(2));
                } else {
                    out.add(values.get(1));
                    out.add(values.get(0));
                }
            }
            case STRAIGHT, STRAIGHT_FLUSH -> {
                boolean aceLow = values.get(0) == 14 && values.get(1) == 3 && values.get(2) == 2;
                out.add(aceLow ? 3 : values.get(0));
            }
            default -> out.addAll(values);
        }
        return out;
    }

    private static boolean isFlush(List<Card> hand) {
        Suit s = hand.get(0).getSuit();
        return hand.get(1).getSuit() == s && hand.get(2).getSuit() == s;
    }

    private static boolean isStraight(List<Card> hand) {
        List<Integer> v = new ArrayList<>();
        for (Card c : hand) v.add(c.getRank().getValue());
        Collections.sort(v);
        boolean normal = (v.get(1) == v.get(0) + 1) && (v.get(2) == v.get(1) + 1);
        boolean aceLow = (v.get(0) == 2 && v.get(1) == 3 && v.get(2) == 14);
        return normal || aceLow;
    }

    private static int countDistinctRanks(List<Card> hand) {
        Set<Rank> set = new HashSet<>();
        for (Card c : hand) set.add(c.getRank());
        return set.size();
    }
}