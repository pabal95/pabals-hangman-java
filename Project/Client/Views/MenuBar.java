package Project.Client.Views;

import Project.Client.CardViewName;
import Project.Client.Client;
import Project.Client.Interfaces.ICardControls;
import java.io.IOException;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;

public class MenuBar extends JMenuBar {
    public MenuBar(ICardControls controls) {
        JMenu roomsMenu = new JMenu("Rooms");
        JMenuItem roomsSearch = new JMenuItem("Show Panel");
        roomsSearch.addActionListener(_ -> {
            controls.showView(CardViewName.ROOMS.name());
        });
        roomsMenu.add(roomsSearch);
        this.add(roomsMenu);

        //adding away 
        JMenu options = new JMenu("Options");
        javax.swing.JCheckBoxMenuItem awayItem = new javax.swing.JCheckBoxMenuItem("Away");
        awayItem.addActionListener(e -> {
            try {
                Client.INSTANCE.sendGameAction(awayItem.isSelected() ? "true" : "false", Project.Common.PayloadType.GAME_AWAY);
            } catch (IOException ex ) {
                ex.printStackTrace();
            }
        });
        options.add(awayItem);
        this.add(options);
    }
}
