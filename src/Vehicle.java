// Vehicle is one thing on the road: traffic, a pothole, or a stray animal.
// The road scrolls downward, so a vehicle moves down the screen by (roadSpeed - its own speed).
import java.awt.Rectangle;

public class Vehicle {
    // Traffic: hitting these ends the run.
    public static final int MOTOR = 0;        // another rider; may signal and change lanes
    public static final int JEEPNEY = 1;      // long, may brake suddenly to pick up passengers
    public static final int TRICYCLE = 2;     // slow, with a sidecar
    public static final int ETRIKE = 3;       // electric tricycle; sometimes changes lanes
    // Hazards: these only slow the rider down.
    public static final int POTHOLE = 4;
    public static final int SLEEPING_DOG = 5; // an aso napping on the road
    public static final int SLEEPING_CAT = 6;
    public static final int CROSSING_DOG = 7; // walks sideways across the road
    public static final int CROSSING_CAT = 8;

    public int type;
    public int lane;
    public double x;          // center x on screen
    public double y;          // top y on screen
    public int width;
    public int height;
    public double ownSpeed;   // how fast the driver wants to go (pixels per tick)
    public double speed;      // actual speed this tick (it slows down behind a slower vehicle)
    public double vx = 0;     // sideways speed (crossing animals only)
    public int colorIndex;    // picks a look, e.g. which rider sprite a MOTOR uses

    // Lane-change state. The blinking signal warns the player first.
    public boolean willChangeLane = false;
    public double changeAtY;  // the screen y where the vehicle starts signaling
    public int signalTimer = 0;
    public int targetLane;
    public boolean changingLane = false;

    // Sudden braking state (jeepneys only). Brake lights glow while braking.
    public boolean willBrake = false;
    public double brakeAtY;
    public boolean braking = false;

    public boolean closeCall = false;       // passed very close beside the rider
    public boolean nearMissChecked = false; // so a near-miss is only rewarded once
    public boolean hitPlayer = false;       // hazards only slow the rider once
    public boolean knockedAway = false;     // true after Nitro or a Shield sends it flying
    public int knockDir = 1;                // which way it spins when knocked away
    public double spin = 0;                 // rotation used for the knocked-away animation

    public Vehicle(int type, int lane, double x, double y, int colorIndex) {
        this.type = type;
        this.lane = lane;
        this.targetLane = lane;
        this.x = x;
        this.y = y;
        this.colorIndex = colorIndex;

        // Size matches the sprite size in the assets folder. Speed depends on the type.
        if (type == MOTOR) {
            width = 53; height = 80; ownSpeed = 3.6;
        } else if (type == JEEPNEY) {
            width = 85; height = 145; ownSpeed = 2.5;
        } else if (type == TRICYCLE) {
            width = 75; height = 92; ownSpeed = 1.5;
        } else if (type == ETRIKE) {
            width = 71; height = 100; ownSpeed = 2.2;
        } else if (type == POTHOLE) {
            width = 58; height = 40; ownSpeed = 0;
        } else if (type == SLEEPING_DOG) {
            width = 72; height = 32; ownSpeed = 0;
        } else if (type == SLEEPING_CAT) {
            width = 62; height = 32; ownSpeed = 0;
        } else if (type == CROSSING_DOG) {
            width = 64; height = 46; ownSpeed = 0;
        } else {
            width = 68; height = 38; ownSpeed = 0;
        }
        speed = ownSpeed;
    }

    // Hazards slow you down instead of ending the run, and they never block a lane.
    public boolean isHazard() {
        return type >= POTHOLE;
    }

    public boolean isAnimal() {
        return type >= SLEEPING_DOG;
    }

    public boolean isDog() {
        return type == SLEEPING_DOG || type == CROSSING_DOG;
    }

    // A slightly smaller hit box than the picture makes collisions feel fair
    // (the same trick used in the professor's game).
    public Rectangle getBounds() {
        int shrinkX = isHazard() ? 8 : 10;
        int shrinkY = isHazard() ? 4 : 8;
        return new Rectangle((int) (x - width / 2.0) + shrinkX, (int) y + shrinkY,
                width - shrinkX * 2, height - shrinkY * 2);
    }
}
