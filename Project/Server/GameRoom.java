package Project.Server;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

import Project.Common.Constants;
import Project.Common.LoggerUtil;
import Project.Common.Phase;
import Project.Common.TimedEvent;
import Project.Common.TimerType;
import Project.Exceptions.MissingCurrentPlayerException;
import Project.Exceptions.NotPlayersTurnException;
import Project.Exceptions.NotReadyException;
import Project.Exceptions.PhaseMismatchException;
import Project.Exceptions.PlayerNotFoundException;

        // ASKED GEMINI FOR HELP ON MERGING THE GAMEROOM CODE FROM M3-001-UI-BASELINE TO MY LOCAL GAMEROOM.java
public class GameRoom extends BaseGameRoom {

    // Timers
    private TimedEvent roundTimer = null;
    private TimedEvent turnTimer = null;
    private List<ServerThread> turnOrder = new ArrayList<>();
    private long currentTurnClientId = Constants.DEFAULT_CLIENT_ID;
    private int round = 0;

    // Hangman Specifics
    private List<String> wordList = new ArrayList<>();
    private String currentWord = "";
    private StringBuilder currentBlanks = null;
    private int strikes = 0;
    private final int MAX_STRIKES = 6;
    private Random random = new Random();

    public GameRoom(String name) {
        super(name);
        loadWordList();
    }

    private void loadWordList() {
        File file = new File("Project/wordlist.txt");
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (!line.trim().isEmpty()) {
                    wordList.add(line.trim());
                }
            }
            LoggerUtil.INSTANCE.info("Loaded " + wordList.size() + " words from wordList");
        } catch (IOException e) {
            LoggerUtil.INSTANCE.severe("Error loading wordlist.txt", e);
        }
    }

    @Override
    protected void onClientAdded(ServerThread sp) {
        syncCurrentPhase(sp);
        syncReadyStatus(sp);
        syncTurnStatus(sp);
        // Sync current game state if in progress
        if (currentPhase == Phase.IN_PROGRESS && currentBlanks != null) {
            sp.sendMessage(Constants.DEFAULT_CLIENT_ID, "Word: " + currentBlanks.toString());
            sp.sendMessage(Constants.DEFAULT_CLIENT_ID, "Strikes: " + strikes + "/" + MAX_STRIKES);
        }
    }

    @Override
    protected void onClientRemoved(ServerThread sp) {
        turnOrder.removeIf(player -> player.getClientId() == sp.getClientId());
        if (clientsInRoom.isEmpty()) {
            resetReadyTimer();
            resetTurnTimer();
            resetRoundTimer();
            onSessionEnd();
        } else if (sp.getClientId() == currentTurnClientId) {
            onTurnStart();
        }
    }

    @Override
    protected void onSessionStart() {
        changePhase(Phase.IN_PROGRESS);
        currentTurnClientId = Constants.DEFAULT_CLIENT_ID;
        setTurnOrder();
        round = 0;
        onRoundStart();
    }

    @Override
    protected void onRoundStart() {
        resetRoundTimer();
        resetTurnStatus();
        round++;
        strikes = 0;

        if (!wordList.isEmpty()) {
            currentWord = wordList.get(random.nextInt(wordList.size())).toLowerCase();
            currentBlanks = new StringBuilder();
            for (int i = 0; i < currentWord.length(); i++) {
                currentBlanks.append("_");
                if (i < currentWord.length() - 1) {
                    currentBlanks.append(" ");
                }
            }
            LoggerUtil.INSTANCE.info("The word is: " + currentWord); // Admin logging
            
            // IMPORTANT: Sending with "Word:" prefix so PlayView UI can parse it
            relay(null, "Word: " + currentBlanks.toString());
            relay(null, "Strikes: 0/" + MAX_STRIKES);
        } else {
            relay(null, "No words loaded!");
        }

        relay(null, "Round " + round + " started");
        onTurnStart();
    }

    @Override
    protected void onTurnStart() {
        resetTurnTimer();
        try {
            ServerThread currentPlayer = getNextPlayer();
            relay(null, String.format("It's %s's turn", currentPlayer.getDisplayName()));
        } catch (Exception e) {
            e.printStackTrace();
        }
        startTurnTimer();
    }

    @Override
    protected void onTurnEnd() {
        resetTurnTimer();
        onTurnStart();
    }

    @Override
    protected void onRoundEnd() {
        resetRoundTimer();
        showScoreBoard();
        if (round >= 3) { // Game over after 3 rounds
            onSessionEnd();
        } else {
            onRoundStart();
        }
    }

    @Override
    protected void onSessionEnd() {
        turnOrder.clear();
        currentTurnClientId = Constants.DEFAULT_CLIENT_ID;
        resetReadyStatus();
        resetTurnStatus();
        resetReadyTimer();
        // Reset points
        clientsInRoom.values().forEach(c -> c.setPoints(0));
        changePhase(Phase.READY);
    }

    // --- Handling Guesses ---

    public synchronized void handleGuessLetter(ServerThread sender, String letter) {
        if (letter == null || letter.length() != 1) return;
        letter = letter.toLowerCase();

        try {
            validatePlayerTurn(sender);

            boolean letterFound = false;
            int pointsEarned = 0;

            if (currentWord.contains(letter)) {
                letterFound = true;
                char letterChar = letter.charAt(0);
                for (int i = 0; i < currentWord.length(); i++) {
                    if (currentWord.charAt(i) == letterChar) {
                        if (currentBlanks.charAt(i * 2) == '_') {
                            currentBlanks.setCharAt(i * 2, letterChar);
                            pointsEarned += 10;
                        }
                    }
                }

                sender.changePoints(pointsEarned);
                
                // Sync points to ALL clients using the new Baseline method
                for (ServerThread client : clientsInRoom.values()) {
                    client.sendPlayerPoints(sender.getClientId(), sender.getPoints());
                }

                relay(null, String.format("%s guessed '%s' (+%d pts)", sender.getDisplayName(), letter, pointsEarned));
                relay(null, "Word: " + currentBlanks.toString()); // Update UI

                if (!currentBlanks.toString().contains("_")) {
                    relay(null, "The word was: " + currentWord + ". You win!");
                    onRoundEnd();
                    return;
                }
            } else {
                strikes++;
                relay(null, sender.getDisplayName() + " guessed '" + letter + "' (Wrong)");
                relay(null, "Strikes: " + strikes + "/" + MAX_STRIKES); // Update UI

                if (strikes >= MAX_STRIKES) {
                    relay(null, "Game Over. Word was: " + currentWord);
                    onRoundEnd();
                    return;
                }
            }
            onTurnEnd();

        } catch (Exception e) {
            sender.sendMessage(Constants.DEFAULT_CLIENT_ID, e.getMessage());
        }
    }

    public synchronized void handleGuessWord(ServerThread sender, String word) {
        if (word == null || word.isEmpty()) return;
        word = word.toLowerCase();

        try {
            validatePlayerTurn(sender);

            if (word.equalsIgnoreCase(currentWord)) {
                int bonusPoints = 100;
                for (int i = 0; i < currentBlanks.length(); i++) {
                    if (currentBlanks.charAt(i) == '_') bonusPoints += 10;
                }
                sender.changePoints(bonusPoints);
                
                for (ServerThread client : clientsInRoom.values()) {
                    client.sendPlayerPoints(sender.getClientId(), sender.getPoints());
                }

                relay(null, String.format("%s guessed the word '%s' (+%d pts)!", sender.getDisplayName(), currentWord, bonusPoints));
                onRoundEnd();
            } else {
                strikes++;
                relay(null, sender.getDisplayName() + " guessed '" + word + "' (Wrong)");
                relay(null, "Strikes: " + strikes + "/" + MAX_STRIKES);

                if (strikes >= MAX_STRIKES) {
                    relay(null, "Game Over. Word was: " + currentWord);
                    onRoundEnd();
                } else {
                    onTurnEnd();
                }
            }
        } catch (Exception e) {
            sender.sendMessage(Constants.DEFAULT_CLIENT_ID, e.getMessage());
        }
    }

    public synchronized void handleSkip(ServerThread sender) {
        try {
            validatePlayerTurn(sender);
            relay(null, sender.getDisplayName() + " skipped their turn.");
            onTurnEnd();
        } catch (Exception e) {
            sender.sendMessage(Constants.DEFAULT_CLIENT_ID, e.getMessage());
        }
    }

    // Helper to consolidate checks
    private void validatePlayerTurn(ServerThread sender) throws Exception {
        checkPlayerInRoom(sender);
        checkCurrentPhase(sender, Phase.IN_PROGRESS);
        checkCurrentPlayer(sender.getClientId());
        checkIsReady(sender);
        if (sender.didTakeTurn()) {
            throw new Exception("You have already taken your turn.");
        }
    }

    private void showScoreBoard() {
        List<ServerThread> players = new ArrayList<>(clientsInRoom.values());
        players.sort((p1, p2) -> Integer.compare(p2.getPoints(), p1.getPoints()));

        StringBuilder sb = new StringBuilder("Scoreboard:\n");
        for (ServerThread player : players) {
            sb.append(player.getDisplayName()).append(": ").append(player.getPoints()).append(" pts\n");
        }
        relay(null, sb.toString());
    }
    
    // Required boilerplate
    private void resetTurnStatus() {
        clientsInRoom.values().forEach(sp -> sp.setTookTurn(false));
        clientsInRoom.values().forEach(ServerThread::sendResetTurnStatus);
    }
    
    private void setTurnOrder() {
        turnOrder = clientsInRoom.values().stream().filter(ServerThread::isReady).collect(Collectors.toList());
        Collections.shuffle(turnOrder);
    }

    private ServerThread getNextPlayer() {
        if (turnOrder.isEmpty()) return null;
        int index = 0;
        if (currentTurnClientId != Constants.DEFAULT_CLIENT_ID) {
            try {
                ServerThread current = clientsInRoom.get(currentTurnClientId);
                index = turnOrder.indexOf(current) + 1;
            } catch (Exception e) {}
        }
        if (index >= turnOrder.size()) index = 0;
        ServerThread next = turnOrder.get(index);
        currentTurnClientId = next.getClientId();
        return next;
    }

    // Handle incoming Turn action (generic)
    protected void handleTurnAction(ServerThread currentUser, String exampleText) {
       // We mostly use specific methods (Guess/Letter) but this is required by BaseGameRoom
       // You could use this for "Skip" or just ignore it
    }

    // Required by BaseGameRoom
    private void syncTurnStatus(ServerThread sp) {
        // Logic to sync turn status if needed
    }

    // --- MISSING HELPER METHODS ---

    private void startRoundTimer() {
        roundTimer = new TimedEvent(30, () -> onRoundEnd());
        roundTimer.setTickCallback((time) -> {
            sendCurrentTime(TimerType.ROUND, time);
        });
    }

    private void resetRoundTimer() {
        if (roundTimer != null) {
            roundTimer.cancel();
            roundTimer = null;
            sendCurrentTime(TimerType.ROUND, -1);
        }
    }

    private void startTurnTimer() {
        turnTimer = new TimedEvent(30, () -> onTurnEnd());
        turnTimer.setTickCallback((time) -> {
            sendCurrentTime(TimerType.TURN, time);
        });
    }

    private void resetTurnTimer() {
        if (turnTimer != null) {
            turnTimer.cancel();
            turnTimer = null;
            sendCurrentTime(TimerType.TURN, -1);
        }
    }

    private void checkCurrentPlayer(long clientId) throws NotPlayersTurnException {
        if (currentTurnClientId != clientId) {
            throw new NotPlayersTurnException("You are not the current player");
        }
    }
}