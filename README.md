# CS 342 — Project 3: Networked Three Card Poker (Starter)


## Requirements
- JDK 25
- Maven 3.9+
- JavaFX 25.0.4 (resolved by Maven)

## Run the server JavaFX application
From this directory:
```bash
mvn clean compile exec:java -Dexec.mainClass=edu.uic.cs342.server.ServerApp
```

## Run the client JavaFX application
In a second terminal:
```bash
mvn compile exec:java -Dexec.mainClass=edu.uic.cs342.client.ClientApp
```

## Run client TestFX tests
```bash
mvn test
```

# README Design & Concurrency Questions

## 18. Why are worker threads necessary in both applications?

JavaFX uses a single main thread—called the JavaFX Application Thread—to draw the screen, run animations, and respond to mouse clicks and typing. Network tasks like waiting for a player to join, connecting to a server, or waiting for the next message to arrive are blocking operations, which means whatever thread runs them has to pause and wait until the network responds.

If either the server or the client ran those waiting tasks on the main UI thread, the entire window would freeze and stop responding to the user. By moving all network listening, connecting, and sending onto background worker threads, both applications stay smooth, clickable, and responsive even while waiting on network traffic.

## 19. How does the client prevent networking operations from blocking JavaFX?

The client keeps all socket code out of its screen controllers and places it inside TcpClient. When the player clicks Connect, TcpClient starts a background listener thread (poker-client-listener) to handle the connection and continuously wait for incoming server messages. Outgoing actions like placing a bet, playing, or folding are handed off to a separate background writer thread (poker-client-writer) so sending data never stalls a button click.

Whenever a message arrives or a connection problem occurs on a background thread, ServerMessageHandler sends the update back to the main screen thread using Platform.runLater(...). That way, background threads handle all the waiting, and only the JavaFX Application Thread updates ClientGameState and modifies the visible screen.

## 20. How does the server manage multiple simultaneous clients?

PokerServer separates waiting for new connections from talking to active players. One dedicated background thread (acceptThread) runs in a loop waiting for new players to connect to the ServerSocket. As soon as a player connects, the server assigns them a unique ID, wraps their socket in a ClientHandler, and hands it to a thread pool (ExecutorService).

Because every connected client runs on its own worker thread, multiple players can connect, place bets, and make decisions at the same time without one slow or idle player holding up anyone else. Each player's cards, wagers, and balance are stored in their own PlayerSession inside ClientRegistry, while GameCoordinator keeps the table synchronized.

## 21. Which server objects contain shared mutable state?

The main shared objects that change during runtime are ClientRegistry, GameCoordinator, PlayerSession, and ClientHandler. ClientRegistry holds the live maps of all connected handlers and player sessions, along with the client ID counter, which updates whenever anyone joins or leaves.

GameCoordinator holds the shared card deck, the dealer's hand, and whether a round is currently in progress. Each PlayerSession holds changing player details like balance, active wagers, dealt cards, and round stage, while ClientHandler holds the socket output stream and closed flag used when sending direct replies or broadcasts.

## 22. What thread-safety strategy was used for the client registry?

ClientRegistry combines ConcurrentHashMap, an AtomicInteger for generating unique client IDs, and a ReentrantReadWriteLock. Whenever a client joins, leaves, or the server shuts down, the registry acquires a write lock so that both the handler map and the session map are updated together as one unbroken step.

When the server only needs to look up a player, count active clients, refresh the server dashboard list, or broadcast a message, it acquires a read lock and copies the entries into a fresh snapshot list. This lets multiple threads read safely at the same time while preventing any thread from seeing half-finished changes during an add or remove.

## 23. Why would an unprotected HashMap be unsafe?

A standard HashMap is not built for multiple threads to use at the same time. If two worker threads add or remove players at the same moment, one thread's update can overwrite or hide the other's, or the map's internal structure can become corrupted if both trigger a resize.

In addition, if one thread tries to loop through the HashMap to refresh the Server Dashboard or broadcast player names while another player connects or disconnects, Java will throw a ConcurrentModificationException. Because registering a client also requires updating two separate collections (handlers and sessions), an unprotected map could easily leave them out of sync.

## 24. How are unexpected client disconnections handled?

On the server, if a client crashes, closes its window abruptly, or loses internet, its ClientHandler thread either hits the end of the stream or catches an IOException. A finally block always closes the socket and calls GameCoordinator.handleDisconnect(...), which removes the player from ClientRegistry, logs the disconnect on the Server Dashboard, updates the table so a remaining player is never stuck waiting, and broadcasts the updated player and table lists.

On the client, if the server stops or drops the connection unexpectedly, TcpClient catches the drop, closes the socket, and notifies ServerMessageHandler. Using Platform.runLater(...), the client marks the session as disconnected, turns the top-left signal icon red, disables gameplay controls, and displays a clear error message so the player can return to the connection screen and reconnect.

## 25. How were the TestFX tests designed to avoid dependence on unpredictable network behavior?

The client's networking layer was built behind a NetworkClient interface instead of tying the UI controllers directly to real sockets. In the real application, SceneNavigator uses TcpClient to communicate over TCP, whereas ClientAppTest injects StubNetworkClient instead.

StubNetworkClient acts as a lightweight, in-memory stand-in that records every command triggered by button clicks (JOIN, BET, PLAY, FOLD, NEW_ROUND) and lets each test feed scripted server messages straight into ServerMessageHandler. Because no real sockets, ports, or live server threads are involved, all 8 TestFX tests run reliably every time without flaky network timing.

