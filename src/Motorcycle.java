// Motorcycle is a small model class that stores the stats of one bike in the garage.
import java.awt.Color;

public class Motorcycle {
    public String name;
    public int price;             // cost in coins (0 = free starter bike)
    public double topSpeed;       // highest road speed in pixels per tick
    public double tankSize;       // how much fuel the tank can hold
    public double fuelUse;        // fuel burn multiplier (lower is better)
    public double laneSpeed;      // how many pixels per tick the bike slides when changing lanes
    public double coinBonus;      // extra coins at the end of a run (0.10 = +10%)
    public boolean startsWithShield;
    public String sprite;         // image name part: assets/bike_<sprite>_1.png and assets/rider_<sprite>.png
    public Color bodyColor;       // only used if the images are missing
    public String description;

    public Motorcycle(String name, int price, double topSpeed, double tankSize, double fuelUse,
                      double laneSpeed, double coinBonus, boolean startsWithShield,
                      String sprite, Color bodyColor, String description) {
        this.name = name;
        this.price = price;
        this.topSpeed = topSpeed;
        this.tankSize = tankSize;
        this.fuelUse = fuelUse;
        this.laneSpeed = laneSpeed;
        this.coinBonus = coinBonus;
        this.startsWithShield = startsWithShield;
        this.sprite = sprite;
        this.bodyColor = bodyColor;
        this.description = description;
    }

    // One shared list of every bike, so the garage and the game read the same data.
    // The array index is used as the bike's ID in the save file.
    public static final Motorcycle[] ALL = {
        new Motorcycle("KANDONG", 0, 8.0, 100, 1.00, 7, 0.00, false,
                "classic", new Color(230, 180, 40), "Built for early runs. The aso rides along!"),
        new Motorcycle("GUDPANDA", 500, 9.5, 125, 0.85, 10, 0.10, false,
                "pink", new Color(230, 50, 110), "Saves fuel, smoother lane changes. +10% coins."),
        new Motorcycle("BARG", 1500, 11.0, 150, 0.75, 13, 0.15, true,
                "green", new Color(40, 170, 90), "Fast and nimble. Starts every run with a Shield. +15% coins.")
    };
}
