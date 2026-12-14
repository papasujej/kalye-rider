// The garage: buy motorcycles with coins and choose which one to ride.
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class GarageFrame extends JFrame {
    private JLabel coinsLabel;
    private JPanel cardRow;

    public GarageFrame() {
        setTitle("Kalye Rider - Garage");
        setSize(1000, 660);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);
        setLocationRelativeTo(null);

        // The mall picture sits behind the garage, darkened so the cards are easy to read.
        JPanel main = new JPanel(new BorderLayout(10, 14)) {
            protected void paintComponent(Graphics g0) {
                super.paintComponent(g0);
                Graphics2D g = (Graphics2D) g0;
                g.setColor(UI.BG_DARK);
                g.fillRect(0, 0, getWidth(), getHeight());
                Art.drawCover(g, Assets.get("bg_mall_day"), getWidth(), getHeight(), 0);
                g.setColor(new Color(5, 10, 30, 150));
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        main.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JPanel top = new JPanel(new GridLayout(2, 1));
        top.setOpaque(false);
        top.add(UI.label("GARAGE", 32, Color.WHITE, true));
        coinsLabel = UI.label("", 18, UI.GOLD, true);
        top.add(coinsLabel);
        main.add(top, BorderLayout.NORTH);

        cardRow = new JPanel(new GridLayout(1, Motorcycle.ALL.length, 14, 14));
        cardRow.setOpaque(false);
        main.add(cardRow, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 0));
        bottom.setOpaque(false);
        JButton back = UI.button("BACK", new Color(40, 60, 110));
        JButton ride = UI.button("RIDE!", new Color(40, 160, 80));
        ride.setPreferredSize(new Dimension(200, 48));
        back.setPreferredSize(new Dimension(140, 48));
        bottom.add(back);
        bottom.add(ride);
        main.add(bottom, BorderLayout.SOUTH);

        back.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                new MainMenuFrame();
                dispose();
            }
        });
        ride.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                new GameFrame();
                dispose();
            }
        });

        add(main);
        refresh();
        setVisible(true);
    }

    // Rebuild the cards whenever a bike is bought or selected.
    private void refresh() {
        coinsLabel.setText("Coins: " + SaveData.coins);
        cardRow.removeAll();
        for (int i = 0; i < Motorcycle.ALL.length; i++) {
            cardRow.add(makeCard(i));
        }
        cardRow.revalidate();
        cardRow.repaint();
    }

    private JPanel makeCard(final int index) {
        final Motorcycle bike = Motorcycle.ALL[index];
        boolean owned = SaveData.owned[index];
        boolean selected = SaveData.selectedBike == index;

        // The card paints its own see-through background so the mall shows a little behind it.
        final boolean highlight = selected;
        JPanel card = new JPanel(new BorderLayout(4, 6)) {
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0;
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(new Color(18, 36, 78, 225));
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
                g.setColor(highlight ? UI.GOLD : new Color(60, 90, 150));
                g.setStroke(new BasicStroke(3));
                g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 18, 18);
            }
        };
        card.setOpaque(false);
        card.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel header = new JPanel(new GridLayout(2, 1));
        header.setOpaque(false);
        header.add(UI.label(bike.name, 18, Color.WHITE, true));
        header.add(UI.label(bike.price == 0 ? "FREE" : bike.price + " coins", 14, UI.GOLD, true));
        card.add(header, BorderLayout.NORTH);

        // Middle: a drawing of the bike and its stat bars.
        JPanel preview = new JPanel() {
            protected void paintComponent(Graphics g0) {
                super.paintComponent(g0);
                Graphics2D g = (Graphics2D) g0;
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Art.drawRider(g, bike, getWidth() / 2, 132, 125);

                // Compare each stat with the best bike so the bars are easy to read.
                int y = 152;
                y = statBar(g, "Top speed", bike.topSpeed / 11.0, y);
                y = statBar(g, "Fuel tank", bike.tankSize / 150.0, y);
                y = statBar(g, "Fuel saving", (1.25 - bike.fuelUse) / 0.5, y);
                statBar(g, "Handling", bike.laneSpeed / 13.0, y);
            }

            private int statBar(Graphics2D g, String name, double value, int y) {
                int w = getWidth() - 20;
                g.setFont(new Font("SansSerif", Font.PLAIN, 12));
                g.setColor(UI.TEXT_DIM);
                g.drawString(name, 10, y);
                g.setColor(new Color(30, 35, 50));
                g.fillRoundRect(10, y + 4, w, 9, 9, 9);
                g.setColor(UI.ACCENT);
                g.fillRoundRect(10, y + 4, (int) (w * Math.max(0.05, Math.min(1, value))), 9, 9, 9);
                return y + 27;
            }
        };
        preview.setOpaque(false);
        card.add(preview, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(4, 8));
        footer.setOpaque(false);
        JLabel desc = UI.label("<html><div style='text-align:center'>" + bike.description + "</div></html>",
                12, UI.TEXT_DIM, false);
        footer.add(desc, BorderLayout.NORTH);

        JButton action;
        if (selected) {
            action = UI.button("SELECTED", new Color(60, 70, 90));
            action.setEnabled(false);
        } else if (owned) {
            action = UI.button("SELECT", UI.ACCENT);
            action.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    SaveData.selectedBike = index;
                    SaveData.save();
                    refresh();
                }
            });
        } else {
            boolean canAfford = SaveData.coins >= bike.price;
            action = UI.button("BUY", canAfford ? new Color(200, 140, 20) : new Color(70, 70, 80));
            action.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    buy(index);
                }
            });
        }
        footer.add(action, BorderLayout.SOUTH);
        card.add(footer, BorderLayout.SOUTH);
        return card;
    }

    private void buy(int index) {
        Motorcycle bike = Motorcycle.ALL[index];
        if (SaveData.coins < bike.price) {
            int missing = bike.price - SaveData.coins;
            JOptionPane.showMessageDialog(this, "You need " + missing + " more coins. Keep riding!",
                    "Not enough coins", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "Buy the " + bike.name + " for " + bike.price + " coins?", "Buy motorcycle",
                JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            SaveData.coins -= bike.price;
            SaveData.owned[index] = true;
            SaveData.selectedBike = index;
            SaveData.save();
            refresh();
        }
    }
}
