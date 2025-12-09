package Project.Server;

import Project.Common.Constants;
import Project.Common.LoggerUtil;
import Project.Common.Phase;
import Project.Common.TimedEvent;
import Project.Common.TimerType;
import Project.Exceptions.NotPlayersTurnException;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

public class GameRoom extends BaseGameRoom {

    private TimedEvent roundTimer = null;
    private TimedEvent turnTimer = null;
    private List<ServerThread> turnOrder = new ArrayList<>();
    private long currentTurnClientId = Constants.DEFAULT_CLIENT_ID;
    private int round = 0;

    private List<String> wordList = new ArrayList<>();
    private String currentWord = "";
    private StringBuilder currentBlanks = null;
    private int strikes = 0;
    private final int MAX_STRIKES = 6;
    private Random random = new Random();

    //adding hardmode again because I am following project proposal @ 4:59PM 12/8
    private boolean isHardMode = false;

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
            LoggerUtil.INSTANCE.info("Loaded " + wordList.size() + " words.");
        } catch (IOException e) {
            LoggerUtil.INSTANCE.severe("Error loading wordlist.txt", e);
        }
    }

    @Override
    protected void onClientAdded(ServerThread sp) {
        syncCurrentPhase(sp);
        syncReadyStatus(sp);
        if (currentPhase != Phase.READY) {
            // Fix: Sync who is currently taking a turn so late joiners see the green bar
            clientsInRoom.values().forEach(client -> {
               if(client.getClientId() == currentTurnClientId) {
                   sp.sendTurnStatus(client.getClientId(), true);
               }
            });
            syncPlayerPoints(sp);
            if (currentBlanks != null) {
                sp.sendMessage(Constants.DEFAULT_CLIENT_ID, "Word: " + currentBlanks.toString());
                sp.sendMessage(Constants.DEFAULT_CLIENT_ID, "Strikes: " + strikes + "/" + MAX_STRIKES);
            }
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
        resetReadyTimer();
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
                if (i < currentWord.length() - 1) currentBlanks.append(" ");
            }
            relay(null, "Word: " + currentBlanks.toString());
            relay(null, "Strikes: 0/" + MAX_STRIKES);
        }

        sendGameEvent("Round " + round + " started");
        onTurnStart();
    }

    @Override
    protected void onTurnStart() {
        resetTurnTimer();
        try {
            ServerThread currentPlayer = getNextPlayer();
            if (currentPlayer != null) {
                sendGameEvent(String.format("It's %s's turn", currentPlayer.getDisplayName()));
                
                // --- GREEN BAR FIX START ---
                // Tell ALL clients that 'currentPlayer' has the turn (Green Bar ON)
                // And ensure everyone else is OFF.
                clientsInRoom.values().forEach(client -> {
                    client.sendTurnStatus(currentPlayer.getClientId(), true);
                    // We don't need to manually reset others because UI resets on 'true' update usually,
                    // but let's be safe and rely on the fact that only one is true at a time.
                });
                // --- GREEN BAR FIX END ---
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        startTurnTimer();
    }

    @Override
    protected void onTurnEnd() {
        // Reset the green bar for the person who just finished
        if (currentTurnClientId != Constants.DEFAULT_CLIENT_ID) {
             clientsInRoom.values().forEach(client -> {
                client.sendTurnStatus(currentTurnClientId, false);
            });
        }
        resetTurnTimer();
        onTurnStart();
    }

    @Override
    protected void onRoundEnd() {
        resetRoundTimer();
        showScoreBoard();
        if (round >= 3) {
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
        resetTurnTimer();
        clientsInRoom.values().forEach(c -> c.setPoints(0));
        changePhase(Phase.READY);
    }

    public synchronized void handleGuessLetter(ServerThread sender, String letter) {
        if (letter == null || letter.length() != 1) return;
        letter = letter.toLowerCase();
        try {
            validateTurn(sender);
            int pts = 0;
            if (currentWord.contains(letter)) {
                char c = letter.charAt(0);
                boolean reveal = false;
                for (int i = 0; i < currentWord.length(); i++) {
                    if (currentWord.charAt(i) == c) {
                        if (currentBlanks.charAt(i * 2) == '_') {
                            currentBlanks.setCharAt(i * 2, c);
                            pts += 10;
                            reveal = true;
                        }
                    }
                }
                if (reveal) {
                    sender.changePoints(pts);
                    syncPoints();
                    relay(null, String.format("%s guessed '%s' (+%d pts)", sender.getDisplayName(), letter, pts));
                    relay(null, "Word: " + currentBlanks.toString());
                    if (!currentBlanks.toString().contains("_")) {
                        relay(null, "Word solved: " + currentWord);
                        onRoundEnd();
                        return;
                    }
                } else {
                     relay(null, String.format("%s guessed '%s' again", sender.getDisplayName(), letter));
                }
            } else {
                strikes++;
                relay(null, sender.getDisplayName() + " guessed '" + letter + "' (Wrong)");
                relay(null, "Strikes: " + strikes + "/" + MAX_STRIKES);
                if (strikes >= MAX_STRIKES) {
                    relay(null, "Game Over. Word: " + currentWord);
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
        try {
            validateTurn(sender);
            if (word.equalsIgnoreCase(currentWord)) {
                int bonus = 100;
                for (int i = 0; i < currentBlanks.length(); i++) {
                    if (currentBlanks.charAt(i) == '_') bonus += 10;
                }
                sender.changePoints(bonus);
                syncPoints();
                relay(null, String.format("%s solved the word '%s' (+%d pts)!", sender.getDisplayName(), currentWord, bonus));
                onRoundEnd();
            } else {
                strikes++;
                relay(null, sender.getDisplayName() + " guessed '" + word + "' (Wrong)");
                relay(null, "Strikes: " + strikes + "/" + MAX_STRIKES);
                if (strikes >= MAX_STRIKES) {
                    relay(null, "Game Over. Word: " + currentWord);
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
            validateTurn(sender);
            relay(null, sender.getDisplayName() + " skipped turn.");
            onTurnEnd();
        } catch (Exception e) {
            sender.sendMessage(Constants.DEFAULT_CLIENT_ID, e.getMessage());
        }
    }

    //handling away
    public synchronized void handleUserAway(ServerThread sender, boolean isAway) {
        try {
            relay(null, sender.getDisplayName() + " is now " + (isAway ? "Away" : "Back"));

            if (isAway & sender.getClientId() == currentTurnClientId) {
                onTurnEnd();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public synchronized void handleHardMode(ServerThread sender, boolean enabled) {
        this.isHardMode = enabled;

        clientsInRoom.values().forEach(client -> {
            client.sendHardMode(enabled);
        });

        relay(null, "Hard Mode: " + (enabled ? "ON" : "OFF"));
    }

    private void validateTurn(ServerThread sender) throws Exception {
        checkPlayerInRoom(sender);
        checkCurrentPhase(sender, Phase.IN_PROGRESS);
        checkCurrentPlayer(sender.getClientId());
        checkIsReady(sender);
        if (sender.didTakeTurn()) throw new Exception("Turn already taken");
    }

    private void syncPoints() {
        for (ServerThread client : clientsInRoom.values()) {
            for (ServerThread player : clientsInRoom.values()) {
                client.sendPlayerPoints(player.getClientId(), player.getPoints());
            }
        }
    }

    private void showScoreBoard() {
        List<ServerThread> players = new ArrayList<>(clientsInRoom.values());
        players.sort((p1, p2) -> Integer.compare(p2.getPoints(), p1.getPoints()));
        StringBuilder sb = new StringBuilder("Scoreboard:\n");
        for (ServerThread p : players) sb.append(p.getDisplayName()).append(": ").append(p.getPoints()).append("\n");
        relay(null, sb.toString());
    }

    private void setTurnOrder() {
        turnOrder = clientsInRoom.values().stream().filter(ServerThread::isReady).collect(Collectors.toList());
        Collections.shuffle(turnOrder);
    }

    private ServerThread getNextPlayer() {
        if (turnOrder.isEmpty()) return null;
        int attempts = 0;
        // Loop until we find a player who is NOT away
        do {
            int idx = 0;
            if (currentTurnClientId != Constants.DEFAULT_CLIENT_ID) {
                // Find index of current player
                for (int i = 0; i < turnOrder.size(); i++) {
                    if (turnOrder.get(i).getClientId() == currentTurnClientId) {
                        idx = i + 1;
                        break;
                    }
                }
            }
            if (idx >= turnOrder.size()) idx = 0;
            
            ServerThread next = turnOrder.get(idx);
            currentTurnClientId = next.getClientId();
            
            // If they are active (not away), they are the next player
            if (!next.isAway()) {
                return next; 
            }
            
            // If they ARE away, the loop continues to the next person automatically
            attempts++;
        } while (attempts < turnOrder.size()); // Stop if everyone is away to prevent infinite loop

        return null;
    }

    private void checkCurrentPlayer(long id) throws NotPlayersTurnException {
        if (currentTurnClientId != id) throw new NotPlayersTurnException("Not your turn");
    }

    private void resetTurnStatus() {
        clientsInRoom.values().forEach(sp -> sp.setTookTurn(false));
        clientsInRoom.values().forEach(ServerThread::sendResetTurnStatus);
    }

    private void syncPlayerPoints(ServerThread sp) {
        clientsInRoom.values().forEach(p -> sp.sendPlayerPoints(p.getClientId(), p.getPoints()));
    }

    private void syncTurnStatus(ServerThread sp) {
        clientsInRoom.values().forEach(p -> sp.sendTurnStatus(p.getClientId(), p.didTakeTurn(), true));
    }
    //pa478 changing the ready timers and stuff.
    private void startRoundTimer() { 
        roundTimer = new TimedEvent(10, () -> onRoundEnd()); 
        roundTimer.setTickCallback(t -> sendCurrentTime(TimerType.ROUND, t));
    }
    private void resetRoundTimer() { 
        if(roundTimer!=null) { roundTimer.cancel(); roundTimer=null; sendCurrentTime(TimerType.ROUND, -1); } 
    }
    private void startTurnTimer() { 
        turnTimer = new TimedEvent(20, () -> onTurnEnd()); 
        turnTimer.setTickCallback(t -> sendCurrentTime(TimerType.TURN, t));
    }
    private void resetTurnTimer() { 
        if(turnTimer!=null) { turnTimer.cancel(); turnTimer=null; sendCurrentTime(TimerType.TURN, -1); } 
    }
    protected void handleTurnAction(ServerThread currentUser, String text) {}
}