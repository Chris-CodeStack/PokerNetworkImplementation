# Communication Protocol Specification

The server and client talk to each other over standard Java TCP sockets using plain UTF-8 text. Every message is a single line ending in a newline (`\n`), with individual fields separated by vertical bars (`|`) and list items (like cards or player names) separated by commas (`,`). Before sending or processing user text such as player names, the app strips out `|`, `,`, and newline characters so user input cannot break the message format. Cards use short two-character codes (`AS` for Ace of Spades, `QH` for Queen of Hearts, `TD` for Ten of Diamonds), and face-down opponent cards are sent as `?,?,?` so private cards are never exposed before showdown.

## Client-to-Server Commands

- `JOIN|<playerName>`: Registers the player's name right after connecting.
- `START_GAME`: Moves the player from the lobby into an open seat at the game table.
- `RETURN_LOBBY`: Leaves the active table and returns the player to the lobby.
- `BET|<ante>|<pairPlus>`: Places an Ante wager ($5–$25) and an optional Pair Plus wager ($0 or $5–$25).
- `PLAY`: Matches the Ante with a Play wager to compete against the dealer.
- `FOLD`: Gives up the hand and forfeits the Ante and Pair Plus wagers.
- `NEW_ROUND`: Signals that the player clicked Proceed and is ready for the next hand.
- `QUIT`: Requests a clean disconnect from the server.

## Server-to-Client Messages

- `WELCOME|<clientId>|<playerName>|<balance>`: Confirms the connection, assigns a unique server ID, and sends the starting balance.
- `PLAYERS|<name1>,<name2>,...`: Sends the live list of connected player names for the Lobby screen.
- `TABLE|<p1Name>|<p1Bal>|<p1Status>|<p1Cards>|<p2Name>|<p2Bal>|<p2Status>|<p2Cards>|<mySeat>|<otherBroke>`: Keeps both seats, balances, statuses, and visible cards synchronized on the game screen.
- `CARDS|<c1>,<c2>,<c3>`: Delivers the player's own 3 dealt cards.
- `STATE|<stage>|<ante>|<pairPlus>|<playBet>|<balance>|<message>|<canProceed>`: Updates the round stage (`WAITING_FOR_BET`, `WAITING_FOR_OTHERS`, `DECISION`, `ROUND_OVER`), current wagers, balance, and status text.
- `RESULT|<outcome>|<pCards>|<pRank>|<dCards>|<dRank>|<qualified>|<antePlayNet>|<ppNet>|<roundNet>|<balance>|<summary>`: Sends the server's final hand rankings, dealer qualification result, payouts, and updated balance.
- `LOBBY|<message>`: Confirms that the player has returned to the lobby.
- `ERROR|<message>`: Reports invalid bets, out-of-turn actions, or malformed commands without crashing the server or dropping the client.
- `GOODBYE|<reason>`: Confirms disconnection or server shutdown.
