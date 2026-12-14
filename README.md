# Kalye Rider

*Survive the streets, secure the fare!*

An endless motor taxi rider game in Java Swing, inspired by the daily hustle of Philippine city streets.
The sprites and backgrounds are in the `assets` folder. If an image is missing, the game draws a simple shape instead.

## Run it

From this folder (`KalyeRider`):

```bash
javac -d out src/*.java
java -cp out Main
```

It needs Java 8 or newer. **Run it from the `KalyeRider` folder**, because images are loaded from `assets/` relative to where you start the game (the same way as the professor's game). Progress is saved in `kalye_rider_save.properties` in that folder.

## Controls

| Key | Action |
|---|---|
| A / D or Left / Right | Change lanes (or drag the mouse left/right, like a swipe) |
| W / Up / Space | Use the stored power-up (or drag the mouse up) |
| P / Esc | Pause |
| R / G / M (after a crash) | Ride again / Garage / Main menu |

## How it plays

- **Score:** 1 point per meter plus 10 points per coin.
- **Fuel** burns steadily. Red fuel cans refill it, and they appear more often when the tank is low. When fuel runs out, the bike coasts to a stop and the run ends.
- **Passengers** wave and shout "PARA!". Ride through one to pick them up. If you survive to the drop-off point, you earn a fare bonus.
- **Power-ups** go into one slot: **S** Shield (blocks one crash), **N** Nitro (speed boost that smashes through traffic), **F** Fuel Magnet (pulls fuel cans to you). If the slot is already full, a new power-up becomes +5 coins.
- **Traffic** (hitting it ends the run):
  - Other riders and e-trikes **blink before changing lanes**.
  - Jeepneys may **brake suddenly** (watch for their brake lights).
  - Tricycles are slow.
  - The game always leaves at least one lane open.
- **Hazards** (these only slow you down): potholes, sleeping dogs and cats, and strays crossing the street. If you bump an animal, it wakes up and runs off the road unhurt.
- **Time of day:** morning until 1000 m, afternoon (busier) until 2500 m, then night (dark, with only your headlight, street lamps and tail lights).
- **Near miss:** squeezing past a vehicle very closely during a lane change gives +1 coin.
- **Garage:** spend coins on 3 riders: KANDONG (free), GUDPANDA (500) and BARG (1500). Better bikes have a higher top speed, a bigger fuel tank, better fuel economy, faster lane changes, and coin bonuses.

## Files

| File | What it does |
|---|---|
| `Main.java` | Loads the save file and opens the main menu |
| `MainMenuFrame.java` | Title screen with Play / How to Play / Quit |
| `GarageFrame.java` | Buy and select motorcycles |
| `GameFrame.java` | Window that holds the game |
| `GamePanel.java` | Game loop, rules, spawning, drawing, and controls |
| `Motorcycle.java` | Bike stats and the list of all bikes |
| `Vehicle.java` | Traffic and potholes |
| `Pickup.java` | Coins, fuel, power-ups, passengers |
| `FloatingText.java` | Pop-up messages like "+FUEL" |
| `SaveData.java` | Saves coins, bikes, and high score to a file |
| `Assets.java` | Loads every image once at startup |
| `Art.java` | Draws every object from the images (with shape fallbacks) |
| `UI.java` | Shared colors and button style for the menus |

## Assets

| File | Used for |
|---|---|
| `bike_<classic/pink/green>_1..4.png` | Your bike and other riders seen from above (4 wheel animation frames) |
| `rider_<classic/pink/green>.png` | Side view of each rider in the garage and on the main menu |
| `jeepney.png`, `tricycle.png`, `etrike.png` | Traffic seen from above |
| `dog_walk.png`, `cat_walk.png` | Strays crossing the street (flipped when walking right) |
| `dog_sleep.png`, `cat_sleep.png` | Strays sleeping on the road |
| `bg_street.png` | Main menu background (does not move) |
| `bg_mall_night.png` | Main menu background instead, when your last ride reached night (2500 m+) |
| `bg_mall_day.png` | Garage background |

These were cut from the team's sprite sheets: the frames facing up, trimmed and resized to fit the 100-pixel lanes.

## Tuning

Balance numbers are near the top of `GamePanel.java`: start speed, fuel burn, fuel per can, when afternoon and night begin, and how long Nitro and the Magnet last. Bike prices and stats are in `Motorcycle.java`.
