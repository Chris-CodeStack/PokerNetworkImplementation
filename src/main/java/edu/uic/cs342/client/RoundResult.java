package edu.uic.cs342.client;

import java.util.List;

public record RoundResult(
        String outcome,
        List<String> playerCards,
        String playerRank,
        List<String> dealerCards,
        String dealerRank,
        boolean dealerQualified,
        int antePlayNet,
        int pairPlusNet,
        int roundNet,
        int totalWinnings,
        String summary
) { }