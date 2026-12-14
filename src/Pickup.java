// Pickup is anything the rider can collect: coins, fuel, power-ups, or a waiting passenger.
import java.awt.Rectangle;

public class Pickup {
    public static final int COIN = 0;
    public static final int FUEL = 1;
    public static final int SHIELD = 2;
    public static final int NITRO = 3;
    public static final int MAGNET = 4;     // the Fuel Magnet power-up
    public static final int PASSENGER = 5;  // a commuter waving for a ride ("Para!")

    public int type;
    public double x;   // center x
    public double y;   // center y
    public int size;
    public boolean collected = false;

    public Pickup(int type, double x, double y) {
        this.type = type;
        this.x = x;
        this.y = y;
        if (type == COIN) {
            size = 24;
        } else if (type == PASSENGER) {
            size = 44;
        } else {
            size = 36;
        }
    }

    public boolean isPowerUp() {
        return type == SHIELD || type == NITRO || type == MAGNET;
    }

    public Rectangle getBounds() {
        return new Rectangle((int) (x - size / 2.0), (int) (y - size / 2.0), size, size);
    }

    // The letters match the proposal: S = Shield, N = Nitro Boost, F = Fuel Magnet.
    public static String powerUpLetter(int type) {
        if (type == SHIELD) return "S";
        if (type == NITRO) return "N";
        if (type == MAGNET) return "F";
        return "";
    }

    public static String powerUpName(int type) {
        if (type == SHIELD) return "Shield";
        if (type == NITRO) return "Nitro Boost";
        if (type == MAGNET) return "Fuel Magnet";
        return "";
    }
}
