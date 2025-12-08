package Project.Client.Views;

import Project.Client.Client;
import Project.Client.Interfaces.IMessageEvents;
import Project.Client.Interfaces.ITurnEvent;
import Project.Common.PayloadType;
import Project.Common.Phase;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

public class PlayView extends JPanel implements IMessageEvents, ITurnEvent {
    private final HangmanPanel hangmanPanel;
    private final JLabel wordBlanks;
    private final Map<String, JButton> letterButtons = new HashMap<>();
    private final JTextField guessField;
    private boolean isMyTurn = false;

    //pa478 @3:18 12/8/2025 adding the hardmode now 
    private final javax.swing.JCheckBox hardModeToggle;

    public PlayView(String name){
        this.setName(name);
        setLayout(new BorderLayout());

        //center portion adding stuff from HangmanPanel.java
        JPanel center = new JPanel(new BorderLayout());
        hangmanPanel = new HangmanPanel();
        center.add(hangmanPanel,BorderLayout.CENTER);
        
        wordBlanks = new JLabel("Waiting");
        //gemini told me to use this font specifically for proper alignment, personally i'd use Helvetica
        wordBlanks.setFont(new Font("Monospaced", Font.BOLD,32));
        wordBlanks.setBorder(new EmptyBorder(20, 0, 20, 0));
        center.add(wordBlanks, BorderLayout.SOUTH);
        add(center, BorderLayout.CENTER);

        //bottom portion

        JPanel bottom = new JPanel(new BorderLayout());

       JPanel keys = new JPanel(new GridLayout(3, 9, 5, 5));
        for (char c = 'A'; c <= 'Z'; c++) {
            String l = String.valueOf(c);
            JButton b = new JButton(l);
            b.addActionListener(_ -> clickLetter(l, b));
            keys.add(b);
            letterButtons.put(l, b);
        }
        bottom.add(keys, BorderLayout.CENTER);


        //creating letters on the game panel
        //Word Guess Input
        JPanel guess = new JPanel(new BorderLayout());

        //hardmode toggle 
        hardModeToggle = new JCheckBox("Hard Mode");
       hardModeToggle.addActionListener(e -> {
            try {
                // Send the command to the server so EVERYONE gets updated
                Client.INSTANCE.sendGameAction(
                    hardModeToggle.isSelected() ? "true" : "false", 
                    PayloadType.GAME_HARDMODE
                );
            } catch (IOException ex) { ex.printStackTrace(); }
        });
        
        guessField = new JTextField();
        JButton btn = new JButton("Guess Word");
        btn.addActionListener(_ -> clickGuess());
        guess.add(guessField, BorderLayout.CENTER);
        guess.add(btn, BorderLayout.EAST);
        bottom.add(guess, BorderLayout.SOUTH);
        
        add(bottom, BorderLayout.SOUTH);
        Client.INSTANCE.registerCallback(this);
        
    }
    private void clickLetter(String l, JButton b) {
        if (!isMyTurn) return; // STOP if not your turn

        try {
            if(!Client.INSTANCE.isHardMode()) {
                b.setEnabled(false);
            }
            Client.INSTANCE.sendGameAction(l, PayloadType.GAME_LETTER);
        } catch (IOException e) { e.printStackTrace(); }
    }
    //pa478 @6:53 PM i forgot to timestamp, i will not timestamp for the rest.
    private void clickGuess() {
        if (!isMyTurn) return; // STOP if not your turn

        try {
            String t = guessField.getText().trim();
            if(!t.isEmpty()) {
                Client.INSTANCE.sendGameAction(t, PayloadType.GAME_GUESS);
                guessField.setText("");
            }
        } catch (IOException e) { e.printStackTrace(); }
    }
    public void changePhase(Phase phase){
        if (phase == Phase.READY) {
            setVisible(false);
            reset();
        } else if (phase == Phase.IN_PROGRESS) {
            setVisible(true);
        }
    }

    private void reset() {
        if (hangmanPanel != null) hangmanPanel.setStrikes(0);
        wordBlanks.setText("Waiting...");
        letterButtons.values().forEach(b -> b.setEnabled(true));
    }
    
    @Override
    public void onMessageReceive(long id, String msg) {
        // We parse the server text messages to update the UI
        if (msg.contains("Strikes:")) {
            try {
                // Extracts "3" from "Strikes: 3/6"
                String val = msg.substring(msg.indexOf("Strikes:") + 8).split("/")[0].trim();
                hangmanPanel.setStrikes(Integer.parseInt(val));
            } catch (Exception e) {}
        }
        if (msg.contains("Word:")) {
            wordBlanks.setText(msg.substring(msg.indexOf("Word:") + 5).trim());
        }

        //purely for syncing 
        if (msg.contains("guessed '")) {
            try {
                // Parse "Alice guessed 'A'..." to find the letter 'A'
                int start = msg.indexOf("guessed '") + 9;
                String letter = msg.substring(start, start + 1).toUpperCase();
                
                // Disable that button for everyone
                if (letterButtons.containsKey(letter) && !Client.INSTANCE.isHardMode()) {
                    letterButtons.get(letter).setEnabled(false);
                }
            } catch (Exception e) { }
        }

        if (msg.contains("New round")) reset();

    }

    @Override
    public void onTookTurn(long clientId, boolean tookTurn) {
        if (Client.INSTANCE.isMyClientId(clientId)) {
            isMyTurn = tookTurn;
        }
    }
}
