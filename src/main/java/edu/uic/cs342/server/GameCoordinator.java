package edu.uic.cs342.server;

import edu.uic.cs342.server.model.Card;
import edu.uic.cs342.server.model.Deck;
import edu.uic.cs342.server.model.PlayerSession;
import edu.uic.cs342.server.model.ThreeCardLogic;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class GameCoordinator {

    public static final int MIN_BET = 5;
    public static final int MAX_BET = 25;

    private final ClientRegistry registry;
    private final ServerEventListener listener;
    private final Object tableLock = new Object();

    private final Deck sharedDeck = new Deck();
    private ArrayList<Card> dealerHand = new ArrayList<>();
    private boolean roundActive = false;

    public GameCoordinator(ClientRegistry registry, ServerEventListener listener) {
        this.registry = registry;
        this.listener = listener;
        this.sharedDeck.shuffle();
    }

    public void handleJoin(ClientHandler handler, String rawName) {
        String cleanName = sanitize(rawName).replace(",", "");
        if (cleanName.isEmpty()) {
            handler.sendLine("ERROR|Player name cannot be empty.");
            return;
        }

        PlayerSession session = registry.getSession(handler.getClientId());
        if (session == null) {
            session = registry.register(handler.getClientId(), cleanName, handler);
            listener.onLog("Client connected: [" + session.getClientId() + "] " + cleanName);
        } else {
            synchronized (tableLock) {
                session.setPlayerName(cleanName);
            }
        }

        synchronized (tableLock) {
            handler.sendLine("WELCOME|" + session.getClientId() + "|" + session.getPlayerName()
                    + "|" + session.getBalance());
            sendState(handler, session, "Connected! Click Start in the lobby to join the table.");
        }
        notifyClientList();
        broadcastPlayers();
    }

    public void handleStartGame(ClientHandler handler) {
        PlayerSession session = requireSession(handler);
        if (session == null) return;

        synchronized (tableLock) {
            List<PlayerSession> seated = getSeatedPlayers();
            if (!session.isInGame() && seated.size() >= 2) {
                handler.sendLine("ERROR|Table is full (2 players already seated).");
                return;
            }
            session.setInGame(true);
            if (!roundActive) {
                session.resetForNewRound();
                sendState(handler, session, "Place an Ante ($5-$25) and optional Pair Plus bet, then click Deal.");
            } else {
                session.setStage(PlayerSession.Stage.WAITING_FOR_OTHERS);
                sendState(handler, session, "A round is currently in progress. You will join the next round.");
            }
            listener.onLog("[" + session.getClientId() + "] " + session.getPlayerName() + " joined the table.");
            broadcastTable();
        }
        notifyClientList();
    }

    public void handleReturnLobby(ClientHandler handler) {
        PlayerSession session = requireSession(handler);
        if (session == null) return;

        synchronized (tableLock) {
            session.setInGame(false);
            session.resetForNewRound();
            handler.sendLine("LOBBY|Returned to lobby.");
            listener.onLog("[" + session.getClientId() + "] " + session.getPlayerName() + " returned to lobby.");
            evaluateTableProgress();
            broadcastTable();
        }
        notifyClientList();
        broadcastPlayers();
    }

    public void handleBet(ClientHandler handler, String anteStr, String pairPlusStr) {
        PlayerSession session = requireSession(handler);
        if (session == null) return;

        int ante;
        int pairPlus;
        try {
            ante = Integer.parseInt(anteStr.trim());
            pairPlus = Integer.parseInt(pairPlusStr.trim());
        } catch (NumberFormatException e) {
            handler.sendLine("ERROR|Ante and Pair Plus must be whole dollar amounts.");
            return;
        }

        if (ante < MIN_BET || ante > MAX_BET) {
            handler.sendLine("ERROR|Ante must be between $" + MIN_BET + " and $" + MAX_BET + ".");
            return;
        }
        if (pairPlus != 0 && (pairPlus < MIN_BET || pairPlus > MAX_BET)) {
            handler.sendLine("ERROR|Pair Plus must be $0 or between $" + MIN_BET + " and $" + MAX_BET + ".");
            return;
        }

        synchronized (tableLock) {
            if (!session.isInGame()) {
                session.setInGame(true);
            }
            if (session.getStage() != PlayerSession.Stage.WAITING_FOR_BET) {
                handler.sendLine("ERROR|Cannot place a bet right now.");
                return;
            }
            if (2 * ante + pairPlus > session.getBalance()) {
                handler.sendLine("ERROR|Insufficient balance ($" + session.getBalance()
                        + ") to cover Ante, matching Play wager, and Pair Plus.");
                return;
            }

            session.setAnteBet(ante);
            session.setPairPlusBet(pairPlus);
            session.setPlayBet(0);
            session.setBetPlaced(true);
            session.setStage(PlayerSession.Stage.WAITING_FOR_OTHERS);

            listener.onLog("[" + session.getClientId() + "] " + session.getPlayerName()
                    + " bet Ante=$" + ante + ", PairPlus=$" + pairPlus);

            sendState(handler, session, "Wager locked in. Waiting for other player to place their bet...");
            tryDealRound();
            broadcastTable();
        }
        notifyClientList();
    }

    public void handlePlay(ClientHandler handler) {
        handleDecision(handler, false);
    }

    public void handleFold(ClientHandler handler) {
        handleDecision(handler, true);
    }

    private void handleDecision(ClientHandler handler, boolean fold) {
        PlayerSession session = requireSession(handler);
        if (session == null) return;

        synchronized (tableLock) {
            if (session.getStage() != PlayerSession.Stage.DECISION) {
                handler.sendLine("ERROR|PLAY/FOLD is only valid after cards are dealt.");
                return;
            }

            session.setDecided(true);
            session.setFolded(fold);
            if (!fold) {
                session.setPlayBet(session.getAnteBet());
            }
            session.setStage(PlayerSession.Stage.WAITING_FOR_OTHERS);

            listener.onLog("[" + session.getClientId() + "] " + session.getPlayerName()
                    + (fold ? " chose FOLD." : " chose PLAY."));

            sendState(handler, session, (fold ? "You folded." : "You chose PLAY.")
                    + " Waiting for other player to decide...");
            trySettleRound();
            broadcastTable();
        }
        notifyClientList();
    }

    public void handleNewRound(ClientHandler handler) {
        PlayerSession session = requireSession(handler);
        if (session == null) return;

        synchronized (tableLock) {
            if (session.getStage() != PlayerSession.Stage.ROUND_OVER) {
                handler.sendLine("ERROR|Finish the current round before proceeding.");
                return;
            }
            if (!session.canAffordMinRound()) {
                handler.sendLine("ERROR|You do not have enough money ($" + session.getBalance()
                        + ") to proceed. Please return to the lobby.");
                return;
            }

            session.setProceedReady(true);
            session.setStage(PlayerSession.Stage.WAITING_FOR_OTHERS);
            sendState(handler, session, "Ready for next round. Waiting for other player to press Proceed...");

            tryStartNextRound();
            broadcastTable();
        }
        notifyClientList();
    }

    public void handleDisconnect(String clientId, String reason) {
        PlayerSession removed = registry.remove(clientId);
        if (removed != null) {
            listener.onLog("Client disconnected: [" + clientId + "] " + removed.getPlayerName() + " (" + reason + ")");
            synchronized (tableLock) {
                evaluateTableProgress();
                broadcastTable();
            }
            notifyClientList();
            broadcastPlayers();
        }
    }

    // --- Table Synchronization Helpers (must be called under tableLock) ---

    private void tryDealRound() {
        List<PlayerSession> eligible = getSeatedPlayers().stream()
                .filter(PlayerSession::canAffordMinRound)
                .toList();
        if (eligible.isEmpty()) return;

        boolean allBet = eligible.stream().allMatch(PlayerSession::isBetPlaced);
        if (!allBet) return;

        sharedDeck.reset();
        sharedDeck.shuffle();
        dealerHand = sharedDeck.dealHand();
        roundActive = true;

        for (PlayerSession p : eligible) {
            p.setInCurrentRound(true);
            p.setPlayerHand(sharedDeck.dealHand());
            p.setStage(PlayerSession.Stage.DECISION);
            ClientHandler h = registry.getHandler(p.getClientId());
            if (h != null) {
                h.sendLine("CARDS|" + encodeCards(p.getPlayerHand()));
                sendState(h, p, "Cards dealt! Choose PLAY (matches $" + p.getAnteBet() + " Ante) or FOLD.");
            }
        }
        listener.onLog("Dealt new round to " + eligible.size() + " player(s).");
    }

    private void trySettleRound() {
        List<PlayerSession> inRound = getSeatedPlayers().stream()
                .filter(PlayerSession::isInCurrentRound)
                .toList();
        if (inRound.isEmpty()) {
            roundActive = false;
            return;
        }
        if (!inRound.stream().allMatch(PlayerSession::isDecided)) {
            return;
        }

        boolean qualified = ThreeCardLogic.dealerQualifies(dealerHand);
        String dealerRank = ThreeCardLogic.handRankName(dealerHand);
        String dealerCodes = encodeCards(dealerHand);

        for (PlayerSession p : inRound) {
            String playerRank = ThreeCardLogic.handRankName(p.getPlayerHand());
            String outcome;
            int antePlayNet;
            int pairPlusNet;
            String summary;

            if (p.isFolded()) {
                outcome = "FOLDED";
                antePlayNet = -p.getAnteBet();
                pairPlusNet = -p.getPairPlusBet();
                summary = "You folded and forfeited your Ante and Pair Plus wagers.";
            } else {
                pairPlusNet = 0;
                if (p.getPairPlusBet() > 0) {
                    int ppWin = ThreeCardLogic.evalPPWinnings(p.getPlayerHand(), p.getPairPlusBet());
                    pairPlusNet = ppWin > 0 ? ppWin : -p.getPairPlusBet();
                }

                if (!qualified) {
                    outcome = "DEALER_NOT_QUALIFIED";
                    antePlayNet = 0;
                    summary = "Dealer does not qualify (needs Queen-high). Play wager returned.";
                } else {
                    int cmp = ThreeCardLogic.compareHands(dealerHand, p.getPlayerHand());
                    int wagered = p.getAnteBet() + p.getPlayBet();
                    if (cmp == ThreeCardLogic.CMP_PLAYER_WINS) {
                        outcome = "WIN";
                        antePlayNet = wagered;
                        summary = "You beat the dealer (" + playerRank + " vs " + dealerRank + ")!";
                    } else if (cmp == ThreeCardLogic.CMP_DEALER_WINS) {
                        outcome = "LOSE";
                        antePlayNet = -wagered;
                        summary = "Dealer wins (" + dealerRank + " vs " + playerRank + ").";
                    } else {
                        outcome = "PUSH";
                        antePlayNet = 0;
                        summary = "Push! Both hands tie with " + playerRank + ".";
                    }
                }
            }

            int roundNet = antePlayNet + pairPlusNet;
            p.addWinnings(roundNet);
            p.setStage(PlayerSession.Stage.ROUND_OVER);

            listener.onLog("[" + p.getClientId() + "] " + p.getPlayerName()
                    + " -> " + outcome + " (net " + roundNet + ", balance $" + p.getBalance() + ")");
        }

        // Check if any seated player is now out of money
        List<PlayerSession> seated = getSeatedPlayers();
        boolean anyBroke = seated.stream().anyMatch(s -> !s.canAffordMinRound());

        for (PlayerSession p : inRound) {
            ClientHandler h = registry.getHandler(p.getClientId());
            if (h == null) continue;

            String stateMsg;
            if (!p.canAffordMinRound()) {
                stateMsg = "You are out of money ($" + p.getBalance() + ") and cannot proceed. Return to Lobby.";
            } else if (anyBroke) {
                stateMsg = "The other player ran out of money. Press Proceed to continue alone, or Return to Lobby.";
            } else {
                stateMsg = "Round complete! Press Proceed when ready for the next hand.";
            }

            // Recompute individual summary values for RESULT message
            sendResultForSession(h, p, qualified, dealerCodes, dealerRank);
            sendState(h, p, stateMsg);
        }

        roundActive = false;
    }

    private void sendResultForSession(ClientHandler h, PlayerSession p, boolean qualified,
                                      String dealerCodes, String dealerRank) {
        String playerRank = ThreeCardLogic.handRankName(p.getPlayerHand());
        String outcome;
        int antePlayNet;
        int pairPlusNet;
        String summary;

        if (p.isFolded()) {
            outcome = "FOLDED";
            antePlayNet = -p.getAnteBet();
            pairPlusNet = -p.getPairPlusBet();
            summary = "You folded and forfeited your Ante and Pair Plus wagers.";
        } else {
            pairPlusNet = 0;
            if (p.getPairPlusBet() > 0) {
                int ppWin = ThreeCardLogic.evalPPWinnings(p.getPlayerHand(), p.getPairPlusBet());
                pairPlusNet = ppWin > 0 ? ppWin : -p.getPairPlusBet();
            }
            if (!qualified) {
                outcome = "DEALER_NOT_QUALIFIED";
                antePlayNet = 0;
                summary = "Dealer does not qualify (needs Queen-high). Play wager returned.";
            } else {
                int cmp = ThreeCardLogic.compareHands(dealerHand, p.getPlayerHand());
                int wagered = p.getAnteBet() + p.getPlayBet();
                if (cmp == ThreeCardLogic.CMP_PLAYER_WINS) {
                    outcome = "WIN";
                    antePlayNet = wagered;
                    summary = "You beat the dealer (" + playerRank + " vs " + dealerRank + ")!";
                } else if (cmp == ThreeCardLogic.CMP_DEALER_WINS) {
                    outcome = "LOSE";
                    antePlayNet = -wagered;
                    summary = "Dealer wins (" + dealerRank + " vs " + playerRank + ").";
                } else {
                    outcome = "PUSH";
                    antePlayNet = 0;
                    summary = "Push! Both hands tie with " + playerRank + ".";
                }
            }
        }

        int roundNet = antePlayNet + pairPlusNet;
        h.sendLine(String.join("|",
                "RESULT",
                outcome,
                encodeCards(p.getPlayerHand()),
                playerRank,
                dealerCodes,
                dealerRank,
                String.valueOf(qualified),
                String.valueOf(antePlayNet),
                String.valueOf(pairPlusNet),
                String.valueOf(roundNet),
                String.valueOf(p.getBalance()),
                sanitize(summary)));
    }

    private void tryStartNextRound() {
        List<PlayerSession> seated = getSeatedPlayers();
        List<PlayerSession> able = seated.stream()
                .filter(PlayerSession::canAffordMinRound)
                .toList();
        if (able.isEmpty()) return;

        boolean allAbleReady = able.stream()
                .allMatch(p -> p.isProceedReady() || !p.isInCurrentRound());
        if (!allAbleReady) return;

        dealerHand = new ArrayList<>();
        roundActive = false;

        for (PlayerSession p : seated) {
            ClientHandler h = registry.getHandler(p.getClientId());
            if (!p.canAffordMinRound()) {
                p.setInCurrentRound(false);
                if (h != null) {
                    sendState(h, p, "You are out of money ($" + p.getBalance() + "). Return to Lobby.");
                }
            } else {
                p.resetForNewRound();
                if (h != null) {
                    sendState(h, p, "New round! Place an Ante ($5-$25) and optional Pair Plus bet, then click Deal.");
                }
            }
        }
        listener.onLog("Started next round for " + able.size() + " player(s).");
    }

    private void evaluateTableProgress() {
        if (roundActive) {
            trySettleRound();
        } else {
            tryDealRound();
            tryStartNextRound();
        }
    }

    private List<PlayerSession> getSeatedPlayers() {
        return registry.getAllSessions().stream()
                .filter(PlayerSession::isInGame)
                .sorted(Comparator.comparing(PlayerSession::getClientId))
                .toList();
    }

    private void broadcastTable() {
        List<PlayerSession> seated = getSeatedPlayers();
        PlayerSession p1 = seated.size() >= 1 ? seated.get(0) : null;
        PlayerSession p2 = seated.size() >= 2 ? seated.get(1) : null;

        for (PlayerSession viewer : seated) {
            ClientHandler h = registry.getHandler(viewer.getClientId());
            if (h == null) continue;

            int mySeat = (p1 != null && viewer.getClientId().equals(p1.getClientId())) ? 1 : 2;
            PlayerSession other = (mySeat == 1) ? p2 : p1;
            boolean otherBroke = other != null && !other.canAffordMinRound();

            String p1Name = p1 != null ? p1.getPlayerName() : "Waiting for Player 1";
            String p1Bal = p1 != null ? String.valueOf(p1.getBalance()) : "0";
            String p1Status = p1 != null ? seatStatus(p1) : "Empty";
            String p1Cards = p1 != null ? visibleCardsForViewer(p1, viewer) : "";

            String p2Name = p2 != null ? p2.getPlayerName() : "Waiting for Player 2";
            String p2Bal = p2 != null ? String.valueOf(p2.getBalance()) : "0";
            String p2Status = p2 != null ? seatStatus(p2) : "Empty";
            String p2Cards = p2 != null ? visibleCardsForViewer(p2, viewer) : "";

            h.sendLine(String.join("|",
                    "TABLE",
                    p1Name, p1Bal, p1Status, p1Cards,
                    p2Name, p2Bal, p2Status, p2Cards,
                    String.valueOf(mySeat),
                    String.valueOf(otherBroke)));
        }
    }

    private String visibleCardsForViewer(PlayerSession target, PlayerSession viewer) {
        if (target.getPlayerHand().isEmpty()) {
            return "";
        }
        // Reveal both hands at showdown (ROUND_OVER); otherwise keep opponent's cards face-down
        boolean isOwner = target.getClientId().equals(viewer.getClientId());
        boolean isShowdown = target.getStage() == PlayerSession.Stage.ROUND_OVER
                || (viewer.getStage() == PlayerSession.Stage.ROUND_OVER && !roundActive);
        if (isOwner || isShowdown) {
            return encodeCards(target.getPlayerHand());
        }
        return "?,?,?";
    }

    private String seatStatus(PlayerSession p) {
        if (!p.canAffordMinRound()) return "Out of Money";
        if (p.isProceedReady()) return "Ready";
        return switch (p.getStage()) {
            case WAITING_FOR_BET -> "Placing Bet";
            case WAITING_FOR_OTHERS -> p.isDecided() ? (p.isFolded() ? "Folded" : "Playing") : "Bet Locked";
            case DECISION -> "Deciding...";
            case ROUND_OVER -> p.isFolded() ? "Folded" : "Done";
        };
    }

    private void broadcastPlayers() {
        String csv = String.join(",", registry.snapshotPlayerNames());
        registry.broadcastLine("PLAYERS|" + csv);
    }

    private PlayerSession requireSession(ClientHandler handler) {
        PlayerSession session = registry.getSession(handler.getClientId());
        if (session == null) {
            handler.sendLine("ERROR|You must send JOIN|<name> before playing.");
        }
        return session;
    }

    private void sendState(ClientHandler handler, PlayerSession session, String message) {
        handler.sendLine(String.join("|",
                "STATE",
                session.getStage().name(),
                String.valueOf(session.getAnteBet()),
                String.valueOf(session.getPairPlusBet()),
                String.valueOf(session.getPlayBet()),
                String.valueOf(session.getBalance()),
                sanitize(message),
                String.valueOf(session.canAffordMinRound())));
    }

    private void notifyClientList() {
        listener.onClientListChanged(registry.snapshotClientSummaries());
    }

    private static String encodeCards(List<Card> cards) {
        return cards.stream().map(Card::toCode).collect(Collectors.joining(","));
    }

    private static String sanitize(String input) {
        if (input == null) return "";
        return input.replace("|", " ").replace("\r", "").replace("\n", " ").trim();
    }
}