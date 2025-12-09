package Project.Client.Views;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JPanel;
//pa478 @ 4:07PM 12/6/2025 creating a new panel for my hangman stuff
public class HangmanPanel extends JPanel {
    private int strikes = 0;

    public HangmanPanel() { //basic stuff for the window.
        //beautiful constructor 
        setPreferredSize(new Dimension(200,300));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createLineBorder(Color.BLACK));
    }

    public void setStrikes(int strikes) {
        this.strikes = strikes;
        repaint(); // for updating visuals.
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;

        //making lines smoother (help of gemini) via anti-aliasing 
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setStroke(new java.awt.BasicStroke(3));
        g2.setColor(Color.BLACK);

        //the noose
        g2.drawLine(50,250,150,250); //base
        g2.drawLine(100, 250, 100, 50); // pole
        g2.drawLine(100, 50, 160, 50);  // top part
        g2.drawLine(160, 50, 160, 80);  // the rope...

        //draw the body for each strike.
        if (strikes >= 1) g2.drawOval(140, 80, 40, 40); // head
        if (strikes >= 2) g2.drawLine(160, 120, 160, 200); // body
        if (strikes >= 3) g2.drawLine(160, 140, 130, 170); // left Arm
        if (strikes >= 4) g2.drawLine(160, 140, 190, 170); // right Arm
        if (strikes >= 5) g2.drawLine(160, 200, 130, 240); // left Leg
        if (strikes >= 6) g2.drawLine(160, 200, 190, 240); // right Leg

    }
}
