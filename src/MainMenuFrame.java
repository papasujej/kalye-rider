// The first screen: title, wallet, best score, and the buttons to start.
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class MainMenuFrame extends JFrame {
    private double scroll = 0;     // how far the street background has slid
    private Timer animation;
    // If your last ride lasted into the night, the menu shows the mall at night.
    private boolean night = SaveData.lastDistance >= GamePanel.NIGHT_AT;

    public MainMenuFrame() {
        setTitle("Kalye Rider");
        setSize(960, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);
        setLocationRelativeTo(null);

        // A custom panel paints the street background (it stays still) with your rider on it.
        JPanel main = new JPanel(new BorderLayout()) {
            protected void paintComponent(Graphics g0) {
                super.paintComponent(g0);
                Graphics2D g = (Graphics2D) g0;
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(UI.BG_DARK);
                g.fillRect(0, 0, getWidth(), getHeight());
                String background = night ? "bg_mall_night" : "bg_street";
                Art.drawCover(g, Assets.get(background), getWidth(), getHeight(), 0);

                // Dark band at the top so the title is easy to read.
                g.setColor(new Color(5, 10, 30, 190));
                g.fillRect(0, 0, getWidth(), 215);
                g.setPaint(new GradientPaint(0, 215, new Color(5, 10, 30, 190), 0, 260, new Color(5, 10, 30, 0)));
                g.fillRect(0, 215, getWidth(), 45);

                // The rider bounces a little, as if riding over the road.
                int bounce = (int) (Math.abs(Math.sin(scroll * 0.08)) * 3);
                Art.drawRider(g, SaveData.currentBike(), 190, getHeight() - 70 - bounce, 140);
            }
        };
        main.setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));

        JPanel titleBox = new JPanel(new GridLayout(3, 1, 0, 4));
        titleBox.setOpaque(false);
        titleBox.add(UI.label("KALYE RIDER", 54, Color.WHITE, true));
        titleBox.add(UI.label(night ? "You rode into the night! Can you go farther?"
                : "Survive the streets, secure the fare!", 20, UI.GOLD, true));
        titleBox.add(UI.label("Coins: " + SaveData.coins + "     Best score: " + SaveData.highScore
                + "     Best distance: " + SaveData.bestDistance + " m", 15, UI.TEXT_DIM, false));
        main.add(titleBox, BorderLayout.NORTH);

        JPanel buttons = new JPanel(new GridLayout(3, 1, 0, 14));
        buttons.setOpaque(false);
        JButton play = UI.button("PLAY  (go to Garage)", UI.ACCENT);
        JButton help = UI.button("HOW TO PLAY", new Color(40, 60, 110));
        JButton quit = UI.button("QUIT", new Color(120, 40, 50));
        buttons.add(play);
        buttons.add(help);
        buttons.add(quit);

        // Center the button column in the window.
        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);
        buttons.setPreferredSize(new Dimension(300, 190));
        center.add(buttons);
        main.add(center, BorderLayout.CENTER);

        play.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                new GarageFrame();
                dispose();
            }
        });
        help.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                showHelp();
            }
        });
        quit.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                System.exit(0);
            }
        });

        // The timer only makes the rider bounce now; the background stays still.
        animation = new Timer(30, new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                scroll += 2;
                repaint();
            }
        });
        animation.start();

        add(main);
        setVisible(true);
    }

    public void dispose() {
        // Stop the animation timer when the menu closes.
        animation.stop();
        super.dispose();
    }

    private void showHelp() {
        String text = "<html><body style='width:380px;font-family:sans-serif'>"
                + "<h2>How to play</h2>"
                + "<b>A / D</b> or <b>Left / Right</b>: change lanes (or drag the mouse left/right)<br>"
                + "<b>W / Up / Space</b>: use your stored power-up (or drag the mouse up)<br>"
                + "<b>P / Esc</b>: pause<br><br>"
                + "<b>Goal:</b> ride as far as you can. Every meter is a point and every coin is 10 points.<br><br>"
                + "<b>Fuel</b> runs out over time. Grab red fuel cans!<br>"
                + "<b>Passengers</b> shout <i>PARA!</i> Pick them up and survive to the drop-off to earn a fare.<br>"
                + "<b>Power-ups:</b> S = Shield (blocks one crash), N = Nitro (speed + smash through traffic), "
                + "F = Fuel Magnet (pulls fuel to you).<br><br>"
                + "<b>Watch out:</b> cars blink before changing lanes, jeepneys brake suddenly "
                + "(look for brake lights), and potholes slow you down.<br>"
                + "Morning is calm, afternoon is busy, night is dark and fast.<br><br>"
                + "Spend coins in the <b>Garage</b> on better motorcycles."
                + "</body></html>";
        JOptionPane.showMessageDialog(this, text, "How to Play", JOptionPane.PLAIN_MESSAGE);
    }
}
