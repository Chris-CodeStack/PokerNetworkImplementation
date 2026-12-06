package edu.uic.cs342.client;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import org.testfx.util.WaitForAsyncUtils;
import javafx.scene.control.ListView;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ApplicationExtension.class)
class ClientAppTest {

    private StubNetworkClient stubClient;

    @Start
    private void start(Stage stage) {
        stubClient = new StubNetworkClient();
        ClientGameState state = new ClientGameState();
        SceneNavigator navigator = new SceneNavigator(stage, stubClient, state);
        navigator.showConnectionScreen();
        stage.show();
    }

    private void connectAndStartGame(FxRobot robot) {
        robot.clickOn("#playerNameField").write("Alex");
        robot.clickOn("#connectButton");
        stubClient.simulateServerMessage("WELCOME|101|Alex|0");
        stubClient.simulateServerMessage("STATE|WAITING_FOR_BET|0|0|0|0|Connected! Place your wagers.");
        stubClient.simulateServerMessage("PLAYERS|Alex,Jordan");
        WaitForAsyncUtils.waitForFxEvents();

        robot.clickOn("#startButton");
        WaitForAsyncUtils.waitForFxEvents();
    }

    @Test
    void connectionScreenValidatesEmptyPlayerName(FxRobot robot) {
        robot.clickOn("#connectButton");
        Label error = robot.lookup("#errorLabel").queryAs(Label.class);
        assertTrue(error.isVisible());
        assertTrue(error.getText().contains("player name"));
        assertTrue(stubClient.sentCommands.isEmpty());
    }

    @Test
    void connectionScreenValidatesPortAndTransitionsToLobby(FxRobot robot) {
        TextField portField = robot.lookup("#portField").queryAs(TextField.class);
        robot.interact(() -> portField.setText("abc"));
        robot.clickOn("#playerNameField").write("Alex");
        robot.clickOn("#connectButton");

        Label error = robot.lookup("#errorLabel").queryAs(Label.class);
        assertTrue(error.isVisible());
        assertTrue(error.getText().contains("Port"));

        robot.interact(() -> portField.setText("5555"));
        robot.clickOn("#connectButton");
        assertEquals("localhost", stubClient.lastHost);
        assertEquals(5555, stubClient.lastPort);
        assertEquals("Alex", stubClient.lastPlayerName);

        stubClient.simulateServerMessage("WELCOME|101|Alex|0");
        stubClient.simulateServerMessage("PLAYERS|Alex,Jordan");
        WaitForAsyncUtils.waitForFxEvents();

        assertEquals("Alex", robot.lookup("#playerNameLabel").queryAs(Label.class).getText());
        ListView<?> playersList = robot.lookup("#playersListView").queryAs(ListView.class);
        assertEquals(2, playersList.getItems().size());
        assertTrue(playersList.getItems().contains("Jordan"));
        assertFalse(robot.lookup("#startButton").queryAs(Button.class).isDisabled());
    }

    // --- Area 2: Navigation between client screens (2 tests) ---

    @Test
    void startGameNavigatesFromConnectionToGameScreen(FxRobot robot) {
        connectAndStartGame(robot);
        Label playerInfo = robot.lookup("#playerInfoLabel").queryAs(Label.class);
        assertTrue(playerInfo.getText().contains("Alex"));
        assertTrue(playerInfo.getText().contains("101"));
    }

    @Test
    void resultEnablesViewResultsAndNewRoundReturnsToGame(FxRobot robot) {
        connectAndStartGame(robot);

        stubClient.simulateServerMessage(
                "RESULT|WIN|AS,KS,QS|Straight Flush|QH,7D,2C|High Card|true|20|200|220|220|You beat the dealer!");
        WaitForAsyncUtils.sleep(1000, java.util.concurrent.TimeUnit.MILLISECONDS);
        WaitForAsyncUtils.waitForFxEvents();

        StackPane dealerCard1 = robot.lookup("#dealerCard1").queryAs(StackPane.class);
        assertFalse(dealerCard1.getStyleClass().contains("card-hidden"));
        assertEquals("Q♥", ((Label) dealerCard1.getChildren().get(0)).getText());
        assertFalse(robot.lookup("#proceedButton").queryAs(Button.class).isDisabled());

        robot.clickOn("#viewResultsButton");
        WaitForAsyncUtils.waitForFxEvents();

        Label banner = robot.lookup("#outcomeBanner").queryAs(Label.class);
        assertEquals("WIN", banner.getText());

        robot.clickOn("#newRoundButton");
        assertTrue(stubClient.sentCommands.contains("NEW_ROUND"));

        stubClient.simulateServerMessage("STATE|WAITING_FOR_BET|0|0|0|220|New round ready.");
        WaitForAsyncUtils.waitForFxEvents();

        assertFalse(robot.lookup("#dealButton").queryAs(Button.class).isDisabled());
    }

    @Test
    void bettingStageEnablesWagersAndDisablesPlayAndFold(FxRobot robot) {
        connectAndStartGame(robot);

        assertFalse(robot.lookup("#dealButton").queryAs(Button.class).isDisabled());
        assertTrue(robot.lookup("#playButton").queryAs(Button.class).isDisabled());
        assertTrue(robot.lookup("#foldButton").queryAs(Button.class).isDisabled());

        robot.interact(() -> {
            robot.lookup("#anteField").queryAs(TextField.class).setText("10");
            robot.lookup("#pairPlusField").queryAs(TextField.class).setText("5");
        });
        robot.clickOn("#dealButton");

        assertTrue(stubClient.sentCommands.contains("BET|10|5"));
    }

    @Test
    void decisionStageDisablesBettingShowsCardsAndEnablesPlayAndFold(FxRobot robot) {
        connectAndStartGame(robot);

        stubClient.simulateServerMessage("CARDS|AS,KH,7D");
        stubClient.simulateServerMessage("STATE|DECISION|10|5|0|0|Cards dealt. Choose PLAY or FOLD.");
        WaitForAsyncUtils.waitForFxEvents();

        StackPane playerCard1 = robot.lookup("#playerCard1").queryAs(StackPane.class);
        assertEquals("A♠", ((Label) playerCard1.getChildren().get(0)).getText());

        assertTrue(robot.lookup("#dealButton").queryAs(Button.class).isDisabled());
        assertTrue(robot.lookup("#anteField").queryAs(TextField.class).isDisabled());
        assertFalse(robot.lookup("#playButton").queryAs(Button.class).isDisabled());
        assertFalse(robot.lookup("#foldButton").queryAs(Button.class).isDisabled());

        robot.clickOn("#playButton");
        assertTrue(stubClient.sentCommands.contains("PLAY"));
    }

    @Test
    void serverErrorAndResultsFeedbackDisplayAccurately(FxRobot robot) {
        connectAndStartGame(robot);

        stubClient.simulateServerMessage("ERROR|Ante must be between $5 and $25.");
        WaitForAsyncUtils.waitForFxEvents();
        Label error = robot.lookup("#errorLabel").queryAs(Label.class);
        assertTrue(error.isVisible());
        assertEquals("Ante must be between $5 and $25.", error.getText());

        stubClient.simulateServerMessage(
                "RESULT|LOSE|9C,9D,2S|Pair|KC,KD,5H|Pair|true|-20|5|-15|-15|Dealer wins.");
        WaitForAsyncUtils.waitForFxEvents();

        robot.clickOn("#viewResultsButton");
        WaitForAsyncUtils.waitForFxEvents();

        assertEquals("-$20", robot.lookup("#antePlayPayoutLabel").queryAs(Label.class).getText());
        assertEquals("+$5", robot.lookup("#pairPlusPayoutLabel").queryAs(Label.class).getText());
        assertEquals("-$15", robot.lookup("#totalWinningsLabel").queryAs(Label.class).getText());
    }

    @Test
    void connectionFailureAndUnexpectedDisconnectShowFeedbackAndRedSignal(FxRobot robot) {
        robot.clickOn("#playerNameField").write("Alex");
        robot.clickOn("#connectButton");
        stubClient.simulateConnectionFailure("Connection refused");
        WaitForAsyncUtils.waitForFxEvents();

        Label connError = robot.lookup("#errorLabel").queryAs(Label.class);
        assertTrue(connError.isVisible());
        assertTrue(connError.getText().contains("Connection refused"));
        assertTrue(robot.lookup("#signalBadge").queryAs(StackPane.class).getStyleClass().contains("signal-disconnected"));

        stubClient.simulateServerMessage("WELCOME|101|Alex|0");
        stubClient.simulateServerMessage("STATE|WAITING_FOR_BET|0|0|0|0|Ready");
        WaitForAsyncUtils.waitForFxEvents();
        robot.clickOn("#startButton");
        WaitForAsyncUtils.waitForFxEvents();

        stubClient.simulateUnexpectedDisconnect("Server crashed");
        WaitForAsyncUtils.waitForFxEvents();

        assertTrue(robot.lookup("#signalBadge").queryAs(StackPane.class).getStyleClass().contains("signal-disconnected"));
        assertTrue(robot.lookup("#dealButton").queryAs(Button.class).isDisabled());
        assertTrue(robot.lookup("#errorLabel").queryAs(Label.class).getText().contains("Server crashed"));
    }
}