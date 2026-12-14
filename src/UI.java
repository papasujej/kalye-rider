// UI holds the shared colors and a button style, so every screen looks the same.
import javax.swing.*;
import java.awt.*;

public class UI {
    public static final Color BG_DARK = new Color(8, 16, 38);
    public static final Color BG_CARD = new Color(18, 36, 78);
    public static final Color ACCENT = new Color(60, 130, 230);
    public static final Color GOLD = new Color(255, 205, 60);
    public static final Color TEXT_DIM = new Color(170, 190, 220);

    public static JButton button(String text, Color color) {
        JButton b = new JButton(text);
        b.setFont(new Font("SansSerif", Font.BOLD, 16));
        b.setForeground(Color.WHITE);
        b.setBackground(color);
        b.setFocusPainted(false);
        b.setOpaque(true);
        b.setBorderPainted(false);  // needed so the color shows on macOS
        b.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return b;
    }

    public static JLabel label(String text, int size, Color color, boolean bold) {
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setFont(new Font("SansSerif", bold ? Font.BOLD : Font.PLAIN, size));
        l.setForeground(color);
        return l;
    }
}
