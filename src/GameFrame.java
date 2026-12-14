// GameFrame is the window that holds the GamePanel during a ride.
import javax.swing.*;
import java.awt.event.*;

public class GameFrame extends JFrame {
    public GameFrame() {
        setTitle("Kalye Rider - A/D or Arrows to change lanes, W/Space for power-up, P to pause");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);

        final GamePanel gamePanel = new GamePanel();
        add(gamePanel);
        // pack() sizes the window around the panel's preferred size (800 x 720),
        // so the title bar does not cut off part of the game.
        pack();
        setLocationRelativeTo(null);

        // Request focus after the window opens so keyboard events go to the game panel.
        addWindowListener(new WindowAdapter() {
            public void windowOpened(WindowEvent e) {
                gamePanel.requestFocusInWindow();
            }
        });

        setVisible(true);
        gamePanel.requestFocusInWindow();
    }
}
