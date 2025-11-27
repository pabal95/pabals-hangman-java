package Project.Server;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import Project.Common.Constants;
import Project.Common.LoggerUtil;
import Project.Common.Phase;
import Project.Common.TimedEvent;
import Project.Exceptions.MissingCurrentPlayerException;
import Project.Exceptions.NotPlayersTurnException;
import Project.Exceptions.NotReadyException;
import Project.Exceptions.PhaseMismatchException;
import Project.Exceptions.PlayerNotFoundException;


//new imports for wordlist.txt.
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.Random;

public class GameRoom extends BaseGameRoom {

    // used for general rounds (usually phase-based turns)
    private TimedEvent roundTimer = null;

    // used for granular turn handling (usually turn-order turns)
    private TimedEvent turnTimer = null;
    private List<ServerThread> turnOrder = new ArrayList<>();
    private long currentTurnClientId = Constants.DEFAULT_CLIENT_ID;
    private int round = 0;

    //pa478 @11/18/2025 9:22PM adding functionality to guess and letter functions + loading wordlist.txt
    private List<String> wordList = new ArrayList<>();
    private String currentWord = "";
    private StringBuilder currentBlanks = null;
    private int strikes = 0;
    private final int MAX_STRIKES = 6; // Head, body, 4 limbs
    private Random random = new Random();


    
    public GameRoom(String name) {
        super(name);
        loadWordList();
    }
    //pa478 11/18/2025 @ 9:33PM adding wordlist loading.
    private void loadWordList() {
        File file = new File("Project/wordlist.txt");
        //for auto closing
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;

            while((line = br.readLine()) != null) {
                if (!line.trim().isEmpty()) { //trimming just in case for spaces in the text file.
                    wordList.add(line.trim());
                }
            }
            LoggerUtil.INSTANCE.info("Loaded " + wordList.size() + "words from wordList");
        } catch(IOException e) {
            LoggerUtil.INSTANCE.severe("Error loading wordlist.txt");
        }

    }
    //pa478 forgot to timestamp this
    public synchronized void handleSkip(ServerThread sender) {
        try {
            //same validity checks as other methods. but 
            checkPlayerInRoom(sender);
            checkCurrentPhase(sender, Phase.IN_PROGRESS);
            checkCurrentPlayer(sender.getClientId());
            checkIsReady(sender);

            relay(null, sender.getDisplayName() + " skipped their turn.");

            onTurnEnd();
        } catch (NotPlayersTurnException e) {
            sender.sendMessage(Constants.DEFAULT_CLIENT_ID, "It's not your turn to skip.");
        } catch (Exception e) {
            LoggerUtil.INSTANCE.severe("Handle skip issue,",e);
        }
        
    }

    /** {@inheritDoc} */
    @Override
    protected void onClientAdded(ServerThread sp) {
        // sync GameRoom state to new client
        syncCurrentPhase(sp);
        syncReadyStatus(sp);
        syncTurnStatus(sp);
    }

    /** {@inheritDoc} */
    @Override
    protected void onClientRemoved(ServerThread sp) {
        // added after Summer 2024 Demo
        // Stops the timers so room can clean up
        LoggerUtil.INSTANCE.info("Player Removed, remaining: " + clientsInRoom.size());
        long removedClient = sp.getClientId();
        turnOrder.removeIf(player -> player.getClientId() == sp.getClientId());
        if (clientsInRoom.isEmpty()) {
            resetReadyTimer();
            resetTurnTimer();
            resetRoundTimer();
            onSessionEnd();
        } else if (removedClient == currentTurnClientId) {
            onTurnStart();
        }
    }

    // timer handlers
    private void startRoundTimer() {
        roundTimer = new TimedEvent(30, () -> onRoundEnd());
        roundTimer.setTickCallback((time) -> System.out.println("Round Time: " + time));
    }

    private void resetRoundTimer() {
        if (roundTimer != null) {
            roundTimer.cancel();
            roundTimer = null;
        }
    }

    private void startTurnTimer() {
        turnTimer = new TimedEvent(30, () -> onTurnEnd());
        turnTimer.setTickCallback((time) -> System.out.println("Turn Time: " + time));
    }

    private void resetTurnTimer() {
        if (turnTimer != null) {
            turnTimer.cancel();
            turnTimer = null;
        }
    }
    // end timer handlers

    // lifecycle methods

    /** {@inheritDoc} */
    @Override
    protected void onSessionStart() {
        LoggerUtil.INSTANCE.info("onSessionStart() start");
        changePhase(Phase.IN_PROGRESS);
        currentTurnClientId = Constants.DEFAULT_CLIENT_ID;
        setTurnOrder();
        round = 0;
        LoggerUtil.INSTANCE.info("onSessionStart() end");
        onRoundStart();
    }

    /** {@inheritDoc} */
    @Override
    protected void onRoundStart() {
        LoggerUtil.INSTANCE.info("onRoundStart() start");
        resetRoundTimer();
        resetTurnStatus();
        round++;

        //pa478 6:53PM 11/25 starting the blanks. 
        strikes = 0; //reset

        //gotta know what the word is via server terminal to test.
        LoggerUtil.INSTANCE.info("The word is actually: " + currentWord);
        

        //initializing and grabbing the word. 
        if(!wordList.isEmpty()) {
            currentWord = wordList.get(random.nextInt(wordList.size())).toLowerCase();

            //creating the new string to fill out. _ _ _ _ _ as an example WITH the spaces, asked gemini for help on this one.
            currentBlanks = new StringBuilder();
            for (int i=0; i < currentWord.length(); i++) {
                currentBlanks.append("_"); //adding underscores for each letter 

                //now why the hell would I add this? it's because I want to print it out to the client as..
                //_ _ _ _ _, so the rest of my code will fill in blanks via i * 2 OR something like that.
                if (i < currentWord.length() -1) {
                    currentBlanks.append(" "); 
                }
            }

            relay(null, "New round, the word is: " + currentBlanks.toString());
        
        } else {
            relay(null, "No words loaded. Server should check that :)");
        }
       

        relay(null, String.format("Round %d has started", round));
        // startRoundTimer(); Round timers aren't needed for turns
        // if you do decide to use it, ensure it's reasonable and based on the number of
        // players
        LoggerUtil.INSTANCE.info("onRoundStart() end");
        onTurnStart();
    }

    /** {@inheritDoc} */
    @Override
    protected void onTurnStart() {
        LoggerUtil.INSTANCE.info("onTurnStart() start");
        resetTurnTimer();
        try {
            ServerThread currentPlayer = getNextPlayer();
            relay(null, String.format("It's %s's turn", currentPlayer.getDisplayName()));
        } catch (MissingCurrentPlayerException | PlayerNotFoundException e) {

            e.printStackTrace();
        }
        startTurnTimer();
        LoggerUtil.INSTANCE.info("onTurnStart() end");
    }

    // Note: logic between Turn Start and Turn End is typically handled via timers
    // and user interaction
    /** {@inheritDoc} */
    @Override
    protected void onTurnEnd() {
        LoggerUtil.INSTANCE.info("onTurnEnd() start");
        resetTurnTimer(); // reset timer if turn ended without the time expiring
        // try {
        //     // optionally can use checkAllTookTurn();
        //     if (isLastPlayer()) {
        //         // if the current player is the last player in the turn order, end the round
        //         onRoundEnd();
        //     } else {
        //         onTurnStart();
        //     }
        // } catch (MissingCurrentPlayerException | PlayerNotFoundException e) {

        //     e.printStackTrace();
        // }
        onTurnStart();
        LoggerUtil.INSTANCE.info("onTurnEnd() end");
    }

    // Note: logic between Round Start and Round End is typically handled via timers
    // and user interaction
    /** {@inheritDoc} */
    @Override
    protected void onRoundEnd() {
        LoggerUtil.INSTANCE.info("onRoundEnd() start");
        resetRoundTimer(); // reset timer if round ended without the time expiring

        showScoreBoard(); //pa478 @1:49PM 11/27 adding this to see scoreboard.

        LoggerUtil.INSTANCE.info("onRoundEnd() end");
        if (round >= 3) {
            onSessionEnd();
        } else {
            onRoundStart();
        }
    }

    /** {@inheritDoc} */
    @Override
    protected void onSessionEnd() {
        LoggerUtil.INSTANCE.info("onSessionEnd() start");
        turnOrder.clear();
        currentTurnClientId = Constants.DEFAULT_CLIENT_ID;
        resetReadyStatus();
        resetTurnStatus();
        resetReadyTimer();

        //pa478 @ 7:39 adding resets again, can never be too sure.
        for (ServerThread client : clientsInRoom.values()) {
            if (client.getUser() != null) {
                client.getUser().setPoints(0);
            }
        }

        changePhase(Phase.READY);
        LoggerUtil.INSTANCE.info("onSessionEnd() end");

        
    }
    // end lifecycle methods

    // send/sync data to ServerThread(s)
    private void sendResetTurnStatus() {
        clientsInRoom.values().forEach(spInRoom -> {
            boolean failedToSend = !spInRoom.sendResetTurnStatus();
            if (failedToSend) {
                removeClient(spInRoom);
            }
        });
    }

    private void sendTurnStatus(ServerThread client, boolean tookTurn) {
        clientsInRoom.values().removeIf(spInRoom -> {
            boolean failedToSend = !spInRoom.sendTurnStatus(client.getClientId(), client.didTakeTurn());
            if (failedToSend) {
                removeClient(spInRoom);
            }
            return failedToSend;
        });
    }

    private void syncTurnStatus(ServerThread incomingClient) {
        clientsInRoom.values().forEach(serverUser -> {
            if (serverUser.getClientId() != incomingClient.getClientId()) {
                boolean failedToSync = !incomingClient.sendTurnStatus(serverUser.getClientId(),
                        serverUser.didTakeTurn(), true);
                if (failedToSync) {
                    LoggerUtil.INSTANCE.warning(
                            String.format("Removing disconnected %s from list", serverUser.getDisplayName()));
                    disconnect(serverUser);
                }
            }
        });
    }

    // end send data to ServerThread(s)

    // misc methods
    private void resetTurnStatus() {
        clientsInRoom.values().forEach(sp -> {
            sp.setTookTurn(false);
        });
        sendResetTurnStatus();
    }

    /**
     * Sets `turnOrder` to a shuffled list of players who are ready.
     */
    private void setTurnOrder() {
        turnOrder.clear();
        turnOrder = clientsInRoom.values().stream().filter(ServerThread::isReady).collect(Collectors.toList());
        Collections.shuffle(turnOrder);
    }

    /**
     * Gets the current player based on the `currentTurnClientId`.
     * 
     * @return
     * @throws MissingCurrentPlayerException
     * @throws PlayerNotFoundException
     */
    private ServerThread getCurrentPlayer() throws MissingCurrentPlayerException, PlayerNotFoundException {
        // quick early exit
        if (currentTurnClientId == Constants.DEFAULT_CLIENT_ID) {
            throw new MissingCurrentPlayerException("Current Player not set");
        }
        return turnOrder.stream()
                .filter(sp -> sp.getClientId() == currentTurnClientId)
                .findFirst()
                // this shouldn't occur but is included as a "just in case"
                .orElseThrow(() -> new PlayerNotFoundException("Current player not found in turn order"));
    }

    /**
     * Gets the next player in the turn order.
     * If the current player is the last in the turn order, it wraps around
     * (round-robin).
     * 
     * @return
     * @throws MissingCurrentPlayerException
     * @throws PlayerNotFoundException
     */
    private ServerThread getNextPlayer() throws MissingCurrentPlayerException, PlayerNotFoundException {
        int index = 0;
        if (currentTurnClientId != Constants.DEFAULT_CLIENT_ID) {
            index = turnOrder.indexOf(getCurrentPlayer()) + 1;
            if (index >= turnOrder.size()) {
                index = 0;
            }
        }
        ServerThread nextPlayer = turnOrder.get(index);
        currentTurnClientId = nextPlayer.getClientId();
        return nextPlayer;
    }

    /**
     * Checks if the current player is the last player in the turn order.
     * 
     * @return
     * @throws MissingCurrentPlayerException
     * @throws PlayerNotFoundException
     */
    private boolean isLastPlayer() throws MissingCurrentPlayerException, PlayerNotFoundException {
        // check if the current player is the last player in the turn order
        return turnOrder.indexOf(getCurrentPlayer()) == (turnOrder.size() - 1);
    }

    private void checkAllTookTurn() {
        int numReady = clientsInRoom.values().stream()
                .filter(sp -> sp.isReady())
                .toList().size();
        int numTookTurn = clientsInRoom.values().stream()
                // ensure to verify the isReady part since it's against the original list
                .filter(sp -> sp.isReady() && sp.didTakeTurn())
                .toList().size();
        if (numReady == numTookTurn) {
            relay(null,
                    String.format("All players have taken their turn (%d/%d) ending the round", numTookTurn, numReady));
            onRoundEnd();
        }
    }

    // start check methods
    private void checkCurrentPlayer(long clientId) throws NotPlayersTurnException {
        if (currentTurnClientId != clientId) {
            throw new NotPlayersTurnException("You are not the current player");
        }
    }

    // end check methods

    // receive data from ServerThread (GameRoom specific)

    /**
     * Handles the turn action from the client.
     * 
     * @param currentUser
     * @param exampleText (arbitrary text from the client, can be used for
     *                    additional actions or information)
     */
    protected void handleTurnAction(ServerThread currentUser, String exampleText) {
        // check if the client is in the room
        try {
            checkPlayerInRoom(currentUser);
            checkCurrentPhase(currentUser, Phase.IN_PROGRESS);
            checkCurrentPlayer(currentUser.getClientId());
            checkIsReady(currentUser);
            if (currentUser.didTakeTurn()) {
                currentUser.sendMessage(Constants.DEFAULT_CLIENT_ID, "You have already taken your turn this round");
                return;
            }
            currentUser.setTookTurn(true);
            // TODO handle example text possibly or other turn related intention from client
            sendTurnStatus(currentUser, currentUser.didTakeTurn());
            // finished processing the turn
            onTurnEnd();
        } catch (NotPlayersTurnException e) {
            currentUser.sendMessage(Constants.DEFAULT_CLIENT_ID, "It's not your turn");
            LoggerUtil.INSTANCE.severe("handleTurnAction exception", e);
        } catch (NotReadyException e) {
            // The check method already informs the currentUser
            LoggerUtil.INSTANCE.severe("handleTurnAction exception", e);
        } catch (PlayerNotFoundException e) {
            currentUser.sendMessage(Constants.DEFAULT_CLIENT_ID, "You must be in a GameRoom to do the ready check");
            LoggerUtil.INSTANCE.severe("handleTurnAction exception", e);
        } catch (PhaseMismatchException e) {
            currentUser.sendMessage(Constants.DEFAULT_CLIENT_ID,
                    "You can only take a turn during the IN_PROGRESS phase");
            LoggerUtil.INSTANCE.severe("handleTurnAction exception", e);
        } catch (Exception e) {
            LoggerUtil.INSTANCE.severe("handleTurnAction exception", e);
        }
    }

    //pa478 @ 10PM 11/17 REEEEAL MEAT AND POTATOES OF THE PROGRAM

    public synchronized void handleGuessLetter(ServerThread sender, String letter) {
        if (letter == null || letter.length() != 1) { //hard coding for any issues
            sender.sendMessage(Constants.DEFAULT_CLIENT_ID, "Invalid guess, please submit a letter.");
        }
        
        letter = letter.toLowerCase(); //removuing case sensitivity

        try {
            //checking if the person is.. there via validation checks
            checkPlayerInRoom(sender);
            checkCurrentPhase(sender, Phase.IN_PROGRESS);
            checkIsReady(sender);
            checkCurrentPlayer(sender.getClientId());
            if (sender.didTakeTurn()) {
                // checking if someone is in their turn.
                sender.sendMessage(Constants.DEFAULT_CLIENT_ID, "You have to wait your turn.");
                return;
            }
            //pa478 @ 6:31PM 11/25/2025 adding my actual game logic now pt. 1
            boolean letterFound = false;
            int pointsEarned = 0; 

            //REAL GAME GUESS LETTER LOGIC.
            if (currentWord.contains(letter)) {
                letterFound = true;
                char letterChar = letter.charAt(0);
                for (int i=0; i < currentWord.length(); i++) {
                    if (currentWord.charAt(i) == letterChar) { //yes i am using letter.charAt(0)
                        //cool good job on the guess
                        if (currentBlanks.charAt(i*2) == '_') {
                            currentBlanks.setCharAt(i*2, letterChar);
                            pointsEarned += 10; //10 pts per letter found in the word. 
                        }
                    }  
                }
                //testing logic,
                relay(null, sender.getDisplayName() + "sent the letter: " + letter);

                //updating the players results
                sender.getUser().setPoints(sender.getUser().getPoints() + pointsEarned);

                //pa478 @ 10:28 fixing up the gameroom.java
                //syncing to all clients.
                final int finalPoints = sender.getUser().getPoints();
                long clientID = sender.getClientId();

                for (ServerThread client : clientsInRoom.values()) {
                    client.sendPoints(sender.getClientId(), finalPoints);
                }


                relay(null, String.format("%s guessed '%s' correctly and earned %d points.",
                    sender.getDisplayName(), letter, pointsEarned));

                relay(null,"Word: " + currentBlanks.toString());

                if (!currentBlanks.toString().contains("_")) {
                    relay(null, "The word was: " + currentWord + ". You win!");
                    onRoundEnd();
                    return;
                }
            } else {
                //mistaken word.
                strikes++;
                relay(null, sender.getDisplayName() + "guessed '" + letter + "' and was incorrect. Strikes: " + strikes + "/" + MAX_STRIKES);
                
                if (strikes >= MAX_STRIKES) {
                    relay(null, "You have lost the game. The word was: " + currentWord);
                    onRoundEnd();
                    return;
                }
            }
            
            onTurnEnd();
            //pa478 @ 2:19 PM adding exceptions for both methods.
        } catch (NotPlayersTurnException e) {
            LoggerUtil.INSTANCE.severe("ERR: Not players turn",e);
            sender.sendMessage(Constants.DEFAULT_CLIENT_ID, "It's not your turn.");
        } catch (NotReadyException e) {
            LoggerUtil.INSTANCE.severe("ERR: Player is not ready",e);
            sender.sendMessage(Constants.DEFAULT_CLIENT_ID, "You're not ready.");
        } catch (Exception e) {
            LoggerUtil.INSTANCE.severe("ERR: default handlesGuessWord exception",e);
            sender.sendMessage(Constants.DEFAULT_CLIENT_ID, "Error processing guess.");
        }
    }
    //pa478 @ 9:23 forgot to timestamp but here is my code for the /guess command. 
    public synchronized void handleGuessWord(ServerThread sender, String word) {
        if (word == null || word.isEmpty() || word.length() <= 1) { //hard coding for any issues
            sender.sendMessage(Constants.DEFAULT_CLIENT_ID, "Invalid guess, please submit a letter.");
        }
        
        word = word.toLowerCase(); //removuing case sensitivity

        try {
            //checking if the person is.. there yadda yadda yadda
            checkPlayerInRoom(sender);
            checkCurrentPhase(sender, Phase.IN_PROGRESS);
            checkCurrentPlayer(sender.getClientId());
            checkIsReady(sender);
            if (sender.didTakeTurn()) {
                // checking if someone is in their turn.
                sender.sendMessage(Constants.DEFAULT_CLIENT_ID, "You have to wait your turn.");
                return;
            }

            if (word.equalsIgnoreCase(currentWord)) { // havent added this portion but I am keeping track
                //because currentword does not exist since i did not load in wordlist.txt
                int bonusPoints = 100;
                //adding bonus points according to the underscores. 
                for (int i = 0; i < currentBlanks.length(); i++) {
                    if(currentBlanks.charAt(i) == '_') {
                        bonusPoints += 10;
                    }
                }

                sender.getUser().setPoints(sender.getUser().getPoints() + bonusPoints);

                //pa478 syncing stuffs. 10:48PM 11/26
                final int finalPoints = sender.getUser().getPoints();
                for (ServerThread client : clientsInRoom.values()) {
                    client.sendPoints(sender.getClientId(), finalPoints);
                }

                relay(null, String.format("%s guessed the word '%s' correctly and earned %d points!", 
                        sender.getDisplayName(), currentWord, bonusPoints));

                onRoundEnd();
                return;

            } else {
                //mistaken word.
                strikes++;
                relay(null, sender.getDisplayName() + "guessed '" + word + "' and was incorrect. Strikes: " + strikes + "/" + MAX_STRIKES);
                
                if (strikes >= MAX_STRIKES) {
                    relay(null, "You have lost the game. The word was: " + currentWord);
                    onRoundEnd();
                    return;
                }
            }
            
            //testing logic,
            // relay(null, sender.getDisplayName() + "sent the letter: " + letter);

            onTurnEnd();
            //pa478 @ 2:19 PM adding exceptions for both methods.
        } catch (NotPlayersTurnException e) {
            LoggerUtil.INSTANCE.severe("ERR: Not players turn",e);
            sender.sendMessage(Constants.DEFAULT_CLIENT_ID, "It's not your turn.");
        } catch (NotReadyException e) {
            LoggerUtil.INSTANCE.severe("ERR: Player is not ready",e);
            sender.sendMessage(Constants.DEFAULT_CLIENT_ID, "You're not ready.");
        } catch (Exception e) {
            LoggerUtil.INSTANCE.severe("ERR: default handlesGuessWord exception",e);
            sender.sendMessage(Constants.DEFAULT_CLIENT_ID, "Error processing guess.");
        }
        
    }
    //pa478 @11:35 getting tired of timestamping. 11/26
    private void showScoreBoard() {
        List<ServerThread> players = new ArrayList<>(clientsInRoom.values());
        

        for(int i = 0; i < players.size(); i++) {
            for (int j = 0; j < players.size() - 1; j++) {
                ServerThread p1 = players.get(j);
                ServerThread p2 = players.get(j+1);

                if (p2.getUser().getPoints() > p1.getUser().getPoints()) {
                    players.set(j,p2);
                    players.set(j+1,p1);
                }
            }
        }

        StringBuilder sb = new StringBuilder();
        sb.append("Scoreboard:\n");
        for (ServerThread player : players) {
            sb.append(player.getDisplayName());
            sb.append(": ");
            sb.append(player.getUser().getPoints());
            sb.append(" pts\n");
        }
        
        relay(null,sb.toString());
    }

    // end receive data from ServerThread (GameRoom specific)
}