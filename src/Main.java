// SwingUtilities makes sure Swing windows are created on Swing's event-dispatch thread.
import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        // Load coins, owned bikes, and high score before showing any screen.
        SaveData.load();
        Assets.load();
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                new MainMenuFrame();
            }
        });
    }
}
