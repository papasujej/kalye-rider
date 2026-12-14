// SaveData keeps coins, owned bikes, the selected bike, and the high score between sessions.
// java.util.Properties reads and writes a simple "key=value" text file.
import java.io.*;
import java.util.Properties;

public class SaveData {
    private static final String FILE_NAME = "kalye_rider_save.properties";

    // Static fields mean there is only one copy of the save data for the whole program.
    public static int coins = 0;
    public static int highScore = 0;
    public static int bestDistance = 0;
    public static int lastDistance = 0;   // how far the most recent run went (the menu uses it)
    public static int selectedBike = 0;
    public static boolean[] owned = new boolean[Motorcycle.ALL.length];

    public static void load() {
        owned[0] = true; // the starter bike is always owned
        Properties props = new Properties();
        try (FileInputStream in = new FileInputStream(new File(Assets.gameFolder(), FILE_NAME))) {
            props.load(in);
        } catch (IOException e) {
            // No save file yet (first time playing). Keep the default values.
            return;
        }
        coins = readInt(props, "coins", 0);
        highScore = readInt(props, "highScore", 0);
        bestDistance = readInt(props, "bestDistance", 0);
        lastDistance = readInt(props, "lastDistance", 0);
        selectedBike = readInt(props, "selectedBike", 0);
        for (int i = 1; i < owned.length; i++) {
            owned[i] = "true".equals(props.getProperty("owned" + i));
        }
        // Guard against an edited or broken save file.
        if (selectedBike < 0 || selectedBike >= owned.length || !owned[selectedBike]) {
            selectedBike = 0;
        }
    }

    public static void save() {
        Properties props = new Properties();
        props.setProperty("coins", String.valueOf(coins));
        props.setProperty("highScore", String.valueOf(highScore));
        props.setProperty("bestDistance", String.valueOf(bestDistance));
        props.setProperty("lastDistance", String.valueOf(lastDistance));
        props.setProperty("selectedBike", String.valueOf(selectedBike));
        for (int i = 1; i < owned.length; i++) {
            props.setProperty("owned" + i, String.valueOf(owned[i]));
        }
        try (FileOutputStream out = new FileOutputStream(new File(Assets.gameFolder(), FILE_NAME))) {
            props.store(out, "Kalye Rider save data");
        } catch (IOException e) {
            System.out.println("Could not save progress: " + e.getMessage());
        }
    }

    private static int readInt(Properties props, String key, int defaultValue) {
        try {
            return Integer.parseInt(props.getProperty(key, String.valueOf(defaultValue)));
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public static Motorcycle currentBike() {
        return Motorcycle.ALL[selectedBike];
    }
}
