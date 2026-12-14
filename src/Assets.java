// Assets loads every image ONCE when the game starts, then hands out the same copy every time.
// (Loading an image from disk on every frame would slow the game down.)
// If a file is missing, get() returns null and Art falls back to drawing simple shapes.
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import javax.imageio.ImageIO;

public class Assets {
    private static File gameFolder = null; // the KalyeRider folder (the one that holds "assets")
    private static HashMap<String, BufferedImage> images = new HashMap<String, BufferedImage>();

    private static final String[] FILES = {
        "bike_classic_1", "bike_classic_2", "bike_classic_3", "bike_classic_4",
        "bike_pink_1", "bike_pink_2", "bike_pink_3", "bike_pink_4",
        "bike_green_1", "bike_green_2", "bike_green_3", "bike_green_4",
        "rider_classic", "rider_pink", "rider_green",
        "jeepney", "tricycle", "etrike",
        "dog_walk", "cat_walk", "dog_sleep", "cat_sleep",
        "bg_street", "bg_mall_day", "bg_mall_night"
    };

    public static void load() {
        int missing = 0;
        for (int i = 0; i < FILES.length; i++) {
            try {
                images.put(FILES[i], ImageIO.read(new File(gameFolder(), "assets/" + FILES[i] + ".png")));
            } catch (IOException e) {
                missing++;
            }
        }
        if (missing > 0) {
            System.out.println(missing + " image(s) not found in "
                    + new File(gameFolder(), "assets").getAbsolutePath() + ". Using drawn shapes instead.");
        }
    }

    // Finds the KalyeRider folder, so the images load no matter where the game is started from
    // (the Terminal inside KalyeRider, or an IDE like IntelliJ that starts it from the parent folder).
    public static File gameFolder() {
        if (gameFolder != null) {
            return gameFolder;
        }
        // 1. The folder the game was started from, or a KalyeRider folder inside it.
        File start = new File(".").getAbsoluteFile();
        File[] guesses = { start, new File(start, "KalyeRider") };
        for (int i = 0; i < guesses.length; i++) {
            if (hasAssets(guesses[i])) {
                gameFolder = guesses[i];
                return gameFolder;
            }
        }
        // 2. Walk up from where the compiled .class files are (for example KalyeRider/out).
        try {
            File dir = new File(Assets.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            for (int i = 0; i < 6 && dir != null; i++) {
                if (hasAssets(dir)) {
                    gameFolder = dir;
                    return gameFolder;
                }
                if (hasAssets(new File(dir, "KalyeRider"))) {
                    gameFolder = new File(dir, "KalyeRider");
                    return gameFolder;
                }
                dir = dir.getParentFile();
            }
        } catch (Exception e) {
            // Could not tell where the classes are. Fall back to the start folder below.
        }
        gameFolder = start;
        return gameFolder;
    }

    private static boolean hasAssets(File folder) {
        return new File(folder, "assets/bike_classic_1.png").isFile();
    }

    public static BufferedImage get(String name) {
        return images.get(name);
    }

    // The 4 animation frames of a motorcycle seen from above, e.g. bikeFrame("pink", 2).
    public static Image bikeFrame(String sprite, int frame) {
        return images.get("bike_" + sprite + "_" + (frame % 4 + 1));
    }
}
