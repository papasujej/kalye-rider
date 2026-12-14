// GamePanel runs one ride: the game loop, the rules, the drawing, and the controls.
// The road is seen from above and scrolls downward, so the rider looks like it is driving up.
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.Random;

public class GamePanel extends JPanel implements KeyListener, ActionListener {
    // ---------- Screen and road layout ----------
    public static final int WIDTH = 800;
    public static final int HEIGHT = 720;
    private static final int LANES = 4;
    private static final int LANE_WIDTH = 100;
    private static final int ROAD_LEFT = 200;
    private static final int ROAD_RIGHT = ROAD_LEFT + LANES * LANE_WIDTH;
    private static final int PLAYER_Y = 590;      // the rider stays at this height on screen
    private static final int PIXELS_PER_METER = 20;
    private static final int HUD_HEIGHT = 70;

    // ---------- Balance numbers (change these to tune the game) ----------
    private static final double START_SPEED = 5.0;
    private static final double FUEL_BURN_PER_TICK = 0.026; // about 60 seconds for a 100-unit tank
    private static final double FUEL_PER_PICKUP = 25;
    private static final int AFTERNOON_AT = 1000;            // meters
    public static final int NIGHT_AT = 2500;                 // meters (the menu reads this too)
    private static final int NITRO_TICKS = 250;              // about 4 seconds
    private static final int MAGNET_TICKS = 500;             // about 8 seconds

    // ---------- Rider state ----------
    private Motorcycle bike;
    private int playerLane;
    private double playerX;
    private double roadSpeed;
    private double distancePx;
    private double fuel;
    private int coinsRun;
    private int faresDelivered;
    private int nearMisses;

    // Power-ups: one stored slot (-1 means empty) plus timers for active effects.
    private int heldPowerUp;
    private boolean shieldActive;
    private int nitroTimer;
    private int magnetTimer;
    private int invulnerableTimer;  // short safety window after the shield breaks
    private int slowTimer;          // after hitting a pothole
    private int shakeTimer;

    // Fare (passenger) state
    private boolean carryingPassenger;
    private double fareDropOffPx;
    private int fareValue;

    // Spawn timers count down to the next vehicle / coin line / fuel / power-up / passenger.
    private int trafficTimer;
    private int coinTimer;
    private int fuelTimer;
    private int powerUpTimer;
    private int passengerTimer;

    // Game flow
    private int tick;
    private int phase;              // 0 = morning, 1 = afternoon, 2 = night
    private boolean paused;
    private boolean gameOver;
    private int gameOverTimer;
    private String gameOverReason = "";
    private int finalScore;
    private int coinsEarned;
    private boolean newRecord;
    private String bannerText = "";
    private int bannerTimer;
    private double crashX, crashY;

    // Input flags. "Held" flags stop key auto-repeat from changing several lanes at once.
    private boolean leftHeld, rightHeld, useHeld;
    private int dragStartX, dragStartY;

    private ArrayList<Vehicle> vehicles = new ArrayList<Vehicle>();
    private ArrayList<Pickup> pickups = new ArrayList<Pickup>();
    private ArrayList<FloatingText> texts = new ArrayList<FloatingText>();
    private ArrayList<Building> buildings = new ArrayList<Building>();
    private Random rand = new Random();
    private Timer gameTimer;

    // Roadside scenery is only decoration, so it is a small private class inside the panel.
    private static class Building {
        int side;      // 0 = left, 1 = right
        double y;
        int height;
        int kind;      // 0 = house, 1 = sari-sari store, 2 = trees, 3 = basketball court
        Color color;
        int detailX, detailY;
    }

    public GamePanel() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setFocusable(true);
        addKeyListener(this);

        // Mouse "swipes" work too, to match the swipe controls in the proposal.
        addMouseListener(new MouseAdapter() {
            public void mousePressed(MouseEvent e) {
                dragStartX = e.getX();
                dragStartY = e.getY();
                requestFocusInWindow();
            }

            public void mouseReleased(MouseEvent e) {
                handleSwipe(e.getX() - dragStartX, e.getY() - dragStartY);
            }
        });

        resetRun();
        // A Swing Timer calls actionPerformed about 60 times per second: this is the game loop.
        gameTimer = new Timer(16, this);
        gameTimer.start();
    }

    // One method sets up a fresh ride, used both at the start and on "Ride again".
    private void resetRun() {
        bike = SaveData.currentBike();
        playerLane = 1;
        playerX = laneCenter(playerLane);
        roadSpeed = START_SPEED;
        distancePx = 0;
        fuel = bike.tankSize;
        coinsRun = 0;
        faresDelivered = 0;
        nearMisses = 0;
        heldPowerUp = -1;
        shieldActive = bike.startsWithShield;
        nitroTimer = 0;
        magnetTimer = 0;
        invulnerableTimer = 0;
        slowTimer = 0;
        shakeTimer = 0;
        carryingPassenger = false;
        trafficTimer = 90;   // a short calm moment before traffic arrives
        coinTimer = 40;
        fuelTimer = 300;
        powerUpTimer = 500;
        passengerTimer = 400;
        tick = 0;
        phase = 0;
        paused = false;
        gameOver = false;
        gameOverTimer = 0;
        leftHeld = rightHeld = useHeld = false;
        vehicles.clear();
        pickups.clear();
        texts.clear();
        buildings.clear();
        fillScenery();
        showBanner("GO!  Safe ride, " + bike.name + "!");
    }

    // =====================================================================
    //  GAME LOOP
    // =====================================================================
    public void actionPerformed(ActionEvent e) {
        if (gameOver) {
            gameOverTimer++;
            updateKnockedAndTexts();
        } else if (!paused) {
            tick++;
            updateSpeedAndFuel();
            movePlayer();
            updateTimeOfDay();
            spawnThings();
            moveVehicles();
            movePickups();
            checkCollisions();
            checkFare();
            moveScenery();
            updateKnockedAndTexts();
            countDownTimers();
        }
        repaint();
    }

    private void updateSpeedAndFuel() {
        // The road slowly gets faster, up to the bike's top speed.
        double target = Math.min(bike.topSpeed, START_SPEED + meters() / 250.0);
        if (nitroTimer > 0) target *= 1.7;
        if (slowTimer > 0) target *= 0.55;
        if (fuel <= 0) target = 0;  // out of fuel: coast to a stop

        // Move gradually toward the target speed so changes feel smooth.
        double rate = fuel <= 0 ? 0.03 : 0.06;
        roadSpeed += (target - roadSpeed) * rate;
        distancePx += roadSpeed;

        fuel -= FUEL_BURN_PER_TICK * bike.fuelUse;
        if (fuel < 0) fuel = 0;
        if (fuel <= 0 && roadSpeed < 0.4) {
            endRun("OUT OF FUEL!");
        }
    }

    private void movePlayer() {
        // Slide toward the center of the chosen lane. Better bikes slide faster.
        double target = laneCenter(playerLane);
        if (Math.abs(target - playerX) <= bike.laneSpeed) {
            playerX = target;
        } else if (target > playerX) {
            playerX += bike.laneSpeed;
        } else {
            playerX -= bike.laneSpeed;
        }
    }

    private void updateTimeOfDay() {
        int newPhase = meters() >= NIGHT_AT ? 2 : (meters() >= AFTERNOON_AT ? 1 : 0);
        if (newPhase > phase) {
            phase = newPhase;
            showBanner(phase == 1 ? "AFTERNOON RUSH! Heavier traffic" : "NIGHT RIDE! Watch the tail lights");
        }
    }

    // ---------- Spawning ----------
    private void spawnThings() {
        trafficTimer--;
        if (trafficTimer <= 0) {
            trySpawnVehicle();
            // Traffic gets denser with distance and time of day, but never below a minimum gap.
            int base = phase == 0 ? 52 : (phase == 1 ? 40 : 32);
            trafficTimer = Math.max(20, base - meters() / 200) + rand.nextInt(20);
        }

        coinTimer--;
        if (coinTimer <= 0) {
            spawnCoinLine();
            coinTimer = 110 + rand.nextInt(60);
        }

        fuelTimer--;
        if (fuelTimer <= 0) {
            spawnInFreeLane(Pickup.FUEL);
            // Fuel appears more often when the tank is low, so running dry is about choices, not luck.
            boolean low = fuel < bike.tankSize * 0.35;
            fuelTimer = magnetTimer > 0 ? 110 : (low ? 160 : 480);
        }

        powerUpTimer--;
        if (powerUpTimer <= 0) {
            int[] kinds = { Pickup.SHIELD, Pickup.NITRO, Pickup.MAGNET };
            spawnInFreeLane(kinds[rand.nextInt(kinds.length)]);
            powerUpTimer = 650 + rand.nextInt(300);
        }

        passengerTimer--;
        if (passengerTimer <= 0) {
            if (!carryingPassenger && !passengerOnRoad()) {
                spawnInFreeLane(Pickup.PASSENGER);
            }
            passengerTimer = 700 + rand.nextInt(400);
        }
    }

    private void trySpawnVehicle() {
        // Hazards do not block a lane (they only slow you down), so they skip the lane rule.
        if (rand.nextInt(100) < 14) {
            spawnHazard();
            return;
        }

        // Fairness rule: never fill every lane near the top. At least one lane must stay open.
        ArrayList<Integer> freeLanes = new ArrayList<Integer>();
        int blocked = 0;
        for (int lane = 0; lane < LANES; lane++) {
            if (!laneClearOfTraffic(lane, -460, 300, null)) blocked++;
            if (laneClear(lane, -460, 300, null)) freeLanes.add(lane);
        }
        if (blocked >= LANES - 1 || freeLanes.isEmpty()) return;

        int lane = freeLanes.get(rand.nextInt(freeLanes.size()));
        int type = pickVehicleType();
        Vehicle v = new Vehicle(type, lane, laneCenter(lane), 0, rand.nextInt(4));
        v.y = -v.height - 10;
        if (type == Vehicle.MOTOR) {
            // Other riders use the bike pictures that the player is NOT riding.
            v.colorIndex = (SaveData.selectedBike + 1 + rand.nextInt(Motorcycle.ALL.length - 1))
                    % Motorcycle.ALL.length;
        }

        // Some riders, e-trikes and tricycles will change lanes. The chance grows later in the day.
        double changeChance = phase == 0 ? 0.2 : (phase == 1 ? 0.35 : 0.5);
        if (type == Vehicle.TRICYCLE || type == Vehicle.ETRIKE) changeChance *= 0.5;
        if (type != Vehicle.JEEPNEY && rand.nextDouble() < changeChance) {
            v.willChangeLane = true;
            v.changeAtY = -60 + rand.nextInt(200);
        }
        // Some jeepneys stop suddenly to pick up passengers.
        if (type == Vehicle.JEEPNEY && rand.nextDouble() < 0.35) {
            v.willBrake = true;
            v.brakeAtY = -80 + rand.nextInt(280);
        }
        vehicles.add(v);
    }

    private int pickVehicleType() {
        // Weighted random choice: each number is a chance out of 100.
        int[] weights;
        if (phase == 0) {
            weights = new int[] { 35, 25, 20, 20 };  // rider, jeepney, tricycle, e-trike
        } else if (phase == 1) {
            weights = new int[] { 35, 30, 15, 20 };
        } else {
            weights = new int[] { 40, 25, 10, 25 };
        }
        int roll = rand.nextInt(100);
        int sum = 0;
        for (int i = 0; i < weights.length; i++) {
            sum += weights[i];
            if (roll < sum) return i;
        }
        return Vehicle.MOTOR;
    }

    // Potholes, sleeping strays, and cats or dogs crossing the street.
    private void spawnHazard() {
        int roll = rand.nextInt(100);
        if (roll < 55) {
            int type = roll < 30 ? Vehicle.POTHOLE : (roll < 43 ? Vehicle.SLEEPING_DOG : Vehicle.SLEEPING_CAT);
            int lane = rand.nextInt(LANES);
            if (laneClear(lane, -260, 60, null)) {
                Vehicle hazard = new Vehicle(type, lane, laneCenter(lane), 0, 0);
                hazard.y = -hazard.height - 10;
                vehicles.add(hazard);
            }
        } else {
            // A crossing animal starts on a sidewalk and walks to the other side.
            int type = rand.nextBoolean() ? Vehicle.CROSSING_DOG : Vehicle.CROSSING_CAT;
            boolean fromLeft = rand.nextBoolean();
            double startX = fromLeft ? ROAD_LEFT - 30 : ROAD_RIGHT + 30;
            Vehicle animal = new Vehicle(type, fromLeft ? 0 : LANES - 1, startX, 0, 0);
            animal.y = -animal.height;
            animal.vx = (fromLeft ? 1 : -1) * (1.2 + rand.nextDouble() * 0.6);
            vehicles.add(animal);
        }
    }

    private void spawnCoinLine() {
        int lane = rand.nextInt(LANES);
        for (int attempt = 0; attempt < LANES; attempt++) {
            int tryLane = (lane + attempt) % LANES;
            if (laneClear(tryLane, -460, 80, null) && pickupsClear(tryLane, -300, 40)) {
                for (int i = 0; i < 5; i++) {
                    pickups.add(new Pickup(Pickup.COIN, laneCenter(tryLane), -30 - i * 45));
                }
                return;
            }
        }
    }

    private void spawnInFreeLane(int type) {
        int lane = rand.nextInt(LANES);
        for (int attempt = 0; attempt < LANES; attempt++) {
            int tryLane = (lane + attempt) % LANES;
            if (laneClear(tryLane, -320, 80, null) && pickupsClear(tryLane, -120, 60)) {
                pickups.add(new Pickup(type, laneCenter(tryLane), -40));
                return;
            }
        }
    }

    // ---------- Traffic movement ----------
    private void moveVehicles() {
        // Sort from top of the screen (farthest ahead) to bottom, so leaders update first.
        Collections.sort(vehicles, new Comparator<Vehicle>() {
            public int compare(Vehicle a, Vehicle b) {
                return Double.compare(a.y, b.y);
            }
        });

        for (int i = 0; i < vehicles.size(); i++) {
            Vehicle v = vehicles.get(i);
            if (v.knockedAway || v.isHazard()) continue;

            // Jeepney braking: slows to a stop while its brake lights glow.
            if (v.willBrake && !v.braking && v.y >= v.brakeAtY) {
                v.braking = true;
            }
            if (v.braking) {
                v.ownSpeed = Math.max(0, v.ownSpeed - 0.06);
            }

            // Do not drive through a slower vehicle ahead in the same lane: follow it instead.
            v.speed = v.ownSpeed;
            for (int j = 0; j < i; j++) {
                Vehicle ahead = vehicles.get(j);
                if (ahead == v || ahead.knockedAway || ahead.isHazard()) continue;
                boolean sameLane = ahead.lane == v.lane || ahead.targetLane == v.lane
                        || ahead.lane == v.targetLane;
                double gap = v.y - (ahead.y + ahead.height);
                if (sameLane && gap > -20 && gap < 50) {
                    v.speed = Math.min(v.speed, ahead.speed);
                }
            }

            updateLaneChange(v);
        }

        Iterator<Vehicle> it = vehicles.iterator();
        while (it.hasNext()) {
            Vehicle v = it.next();
            if (!v.knockedAway) {
                v.y += roadSpeed - v.speed;
            }
            if (v.vx != 0) {
                // Crossing animals walk sideways; keep their lane up to date for the spawn checks.
                v.x += v.vx;
                v.lane = Math.max(0, Math.min(LANES - 1, (int) ((v.x - ROAD_LEFT) / LANE_WIDTH)));
                v.targetLane = v.lane;
            }
            // Remove things that left the screen (below, far above when we are slow, or off the sides).
            if (v.y > HEIGHT + 40 || v.y < -900 || v.x < -100 || v.x > WIDTH + 100) {
                it.remove();
            }
        }
    }

    private void updateLaneChange(Vehicle v) {
        if (v.changingLane) {
            double target = laneCenter(v.targetLane);
            if (Math.abs(target - v.x) <= 2.2) {
                v.x = target;
                v.lane = v.targetLane;
                v.changingLane = false;
                v.willChangeLane = false;
            } else {
                v.x += target > v.x ? 2.2 : -2.2;
            }
            return;
        }

        if (v.signalTimer > 0) {
            v.signalTimer--;
            if (v.signalTimer == 0) {
                // Check again: only move if the lane is still safe.
                if (canChangeInto(v, v.targetLane)) {
                    v.changingLane = true;
                } else {
                    v.targetLane = v.lane;
                    v.willChangeLane = false;
                }
            }
            return;
        }

        if (v.willChangeLane && v.y >= v.changeAtY) {
            int dir = rand.nextBoolean() ? -1 : 1;
            int target = v.lane + dir;
            if (target < 0 || target >= LANES) target = v.lane - dir;
            if (canChangeInto(v, target)) {
                v.targetLane = target;
                v.signalTimer = 55;   // about one second of blinking before it moves
            } else {
                v.willChangeLane = false;
            }
        }
    }

    private boolean canChangeInto(Vehicle v, int target) {
        double top = v.y - 160;
        double bottom = v.y + v.height + 160;
        if (!laneClearOfTraffic(target, top, bottom, v)) return false;
        // Keep the fairness rule: after the move, at least one other lane must still be open.
        int open = 0;
        for (int lane = 0; lane < LANES; lane++) {
            if (lane != target && lane != v.lane && laneClearOfTraffic(lane, top, bottom, v)) open++;
        }
        return open >= 1;
    }

    // ---------- Pickups ----------
    private void movePickups() {
        Iterator<Pickup> it = pickups.iterator();
        while (it.hasNext()) {
            Pickup p = it.next();
            p.y += roadSpeed;

            // Fuel Magnet: pull nearby fuel cans toward the rider.
            if (magnetTimer > 0 && p.type == Pickup.FUEL) {
                double dx = playerX - p.x;
                double dy = PLAYER_Y - p.y;
                double dist = Math.sqrt(dx * dx + dy * dy);
                if (dist < 380 && dist > 1) {
                    p.x += dx / dist * 10;
                    p.y += dy / dist * 10;
                }
            }
            if (p.y > HEIGHT + 40 || p.collected) {
                it.remove();
            }
        }
    }

    // ---------- Collisions ----------
    private void checkCollisions() {
        Rectangle player = playerBounds();

        for (int i = 0; i < vehicles.size(); i++) {
            Vehicle v = vehicles.get(i);
            if (v.knockedAway) continue;
            Rectangle box = v.getBounds();

            if (v.isHazard()) {
                if (!v.hitPlayer && box.intersects(player)) {
                    v.hitPlayer = true;
                    if (v.isAnimal()) {
                        // The animal gets startled and runs off the road. Nobody gets hurt.
                        if (v.type == Vehicle.SLEEPING_DOG) v.type = Vehicle.CROSSING_DOG;
                        if (v.type == Vehicle.SLEEPING_CAT) v.type = Vehicle.CROSSING_CAT;
                        v.vx = (v.x < playerX ? -1 : 1) * 6;
                        addText(v.isDog() ? "ARF ARF!" : "MEOW!", v.x, v.y, Color.WHITE);
                    }
                    if (nitroTimer == 0) {
                        slowTimer = 45;
                        shakeTimer = 12;
                        String what = v.type == Vehicle.POTHOLE ? "POTHOLE!" : "WATCH OUT!";
                        addText(what, playerX, PLAYER_Y - 60, new Color(255, 200, 80));
                    }
                }
                continue;
            }

            if (box.intersects(player)) {
                if (invulnerableTimer > 0) continue;
                if (nitroTimer > 0) {
                    knockAway(v);
                    coinsRun += 2;
                    addText("SMASH! +2", v.x, v.y + v.height / 2.0, new Color(255, 150, 40));
                } else if (shieldActive) {
                    shieldActive = false;
                    invulnerableTimer = 60;
                    knockAway(v);
                    addText("SHIELD SAVED YOU!", playerX, PLAYER_Y - 70, new Color(120, 190, 255));
                } else {
                    crashX = playerX;
                    crashY = PLAYER_Y - 40;
                    endRun("CRASHED!");
                    return;
                }
                continue;
            }

            // Near miss: the vehicle passed right beside the rider without touching.
            boolean sideBySide = box.y < player.y + player.height && box.y + box.height > player.y;
            if (sideBySide) {
                int gap = Math.max(box.x - (player.x + player.width), player.x - (box.x + box.width));
                if (gap >= 0 && gap < 30) v.closeCall = true;
            }
            if (v.closeCall && !v.nearMissChecked && box.y > player.y + player.height) {
                v.nearMissChecked = true;
                nearMisses++;
                coinsRun += 1;
                addText("NEAR MISS! +1", playerX, PLAYER_Y - 60, Color.WHITE);
            }
        }

        // Pickups use a slightly bigger box so they are easy to grab.
        Rectangle grab = new Rectangle(player.x - 8, player.y - 8, player.width + 16, player.height + 16);
        for (int i = 0; i < pickups.size(); i++) {
            Pickup p = pickups.get(i);
            if (!p.collected && p.getBounds().intersects(grab)) {
                collect(p);
            }
        }
    }

    private void collect(Pickup p) {
        p.collected = true;
        if (p.type == Pickup.COIN) {
            coinsRun++;
        } else if (p.type == Pickup.FUEL) {
            fuel = Math.min(bike.tankSize, fuel + FUEL_PER_PICKUP);
            addText("+FUEL", p.x, p.y, new Color(120, 255, 140));
        } else if (p.isPowerUp()) {
            if (heldPowerUp == -1) {
                heldPowerUp = p.type;
                addText(Pickup.powerUpName(p.type) + "! (W / SPACE)", p.x, p.y, Art.powerUpColor(p.type));
            } else {
                // The slot is full, so the pickup turns into a few coins instead.
                coinsRun += 5;
                addText("+5", p.x, p.y, new Color(255, 215, 60));
            }
        } else if (p.type == Pickup.PASSENGER) {
            if (!carryingPassenger) {
                carryingPassenger = true;
                int meters = 250 + rand.nextInt(200);
                fareDropOffPx = distancePx + meters * PIXELS_PER_METER;
                fareValue = 15 + rand.nextInt(11);
                showBanner("PASSENGER! Drop-off in " + meters + " m");
            }
        }
    }

    private void checkFare() {
        if (carryingPassenger && distancePx >= fareDropOffPx) {
            carryingPassenger = false;
            faresDelivered++;
            coinsRun += fareValue;
            showBanner("FARE SECURED! +" + fareValue + " coins");
        }
    }

    private void usePowerUp() {
        if (heldPowerUp == -1 || gameOver || paused) return;
        if (heldPowerUp == Pickup.SHIELD) {
            shieldActive = true;
        } else if (heldPowerUp == Pickup.NITRO) {
            nitroTimer = NITRO_TICKS;
        } else if (heldPowerUp == Pickup.MAGNET) {
            magnetTimer = MAGNET_TICKS;
            fuelTimer = Math.min(fuelTimer, 30);
        }
        showBanner(Pickup.powerUpName(heldPowerUp).toUpperCase() + "!");
        heldPowerUp = -1;
    }

    private void knockAway(Vehicle v) {
        v.knockedAway = true;
        v.knockDir = v.x < playerX ? -1 : 1;
        shakeTimer = 10;
    }

    private void endRun(String reason) {
        if (gameOver) return;
        gameOver = true;
        gameOverReason = reason;
        gameOverTimer = 0;
        shakeTimer = reason.equals("CRASHED!") ? 18 : 0;

        // Turn this run into saved progress.
        finalScore = score();
        coinsEarned = (int) Math.round(coinsRun * (1 + bike.coinBonus));
        newRecord = finalScore > SaveData.highScore;
        SaveData.coins += coinsEarned;
        SaveData.highScore = Math.max(SaveData.highScore, finalScore);
        SaveData.bestDistance = Math.max(SaveData.bestDistance, meters());
        SaveData.lastDistance = meters();
        SaveData.save();
    }

    // ---------- Small updates ----------
    private void updateKnockedAndTexts() {
        for (int i = 0; i < vehicles.size(); i++) {
            Vehicle v = vehicles.get(i);
            if (v.knockedAway) {
                v.y -= 12;
                v.x += v.knockDir * 5;
                v.spin += v.knockDir * 0.12;
            }
        }
        Iterator<FloatingText> it = texts.iterator();
        while (it.hasNext()) {
            FloatingText t = it.next();
            t.y -= 1.2;
            t.timer--;
            if (t.timer <= 0) it.remove();
        }
        if (bannerTimer > 0) bannerTimer--;
        if (shakeTimer > 0) shakeTimer--;
    }

    private void countDownTimers() {
        if (nitroTimer > 0) nitroTimer--;
        if (magnetTimer > 0) magnetTimer--;
        if (invulnerableTimer > 0) invulnerableTimer--;
        if (slowTimer > 0) slowTimer--;
    }

    // ---------- Scenery ----------
    private void fillScenery() {
        for (int side = 0; side < 2; side++) {
            double y = HEIGHT;
            while (y > -200) {
                Building b = newBuilding(side);
                y -= b.height + 8;
                b.y = y;
                buildings.add(b);
            }
        }
    }

    private Building newBuilding(int side) {
        Building b = new Building();
        b.side = side;
        b.kind = rand.nextInt(10) < 5 ? 0 : (rand.nextInt(3)) + 1;
        b.height = 90 + rand.nextInt(100);
        Color[] roofs = { new Color(150, 70, 55), new Color(90, 110, 130), new Color(170, 150, 110),
                new Color(120, 90, 140), new Color(80, 130, 110), new Color(185, 105, 70) };
        b.color = roofs[rand.nextInt(roofs.length)];
        b.detailX = 20 + rand.nextInt(90);
        b.detailY = 15 + rand.nextInt(Math.max(1, b.height - 50));
        return b;
    }

    private void moveScenery() {
        double[] topY = { HEIGHT, HEIGHT };
        Iterator<Building> it = buildings.iterator();
        while (it.hasNext()) {
            Building b = it.next();
            b.y += roadSpeed;
            if (b.y > HEIGHT) {
                it.remove();
            } else if (b.y < topY[b.side]) {
                topY[b.side] = b.y;
            }
        }
        // Add new buildings above the top of the screen as old ones scroll away.
        for (int side = 0; side < 2; side++) {
            while (topY[side] > -150) {
                Building b = newBuilding(side);
                b.y = topY[side] - b.height - 8;
                topY[side] = b.y;
                buildings.add(b);
            }
        }
    }

    // ---------- Helper checks ----------
    private boolean laneClear(int lane, double top, double bottom, Vehicle ignore) {
        for (int i = 0; i < vehicles.size(); i++) {
            Vehicle v = vehicles.get(i);
            if (v == ignore || v.knockedAway) continue;
            boolean inLane = v.lane == lane || v.targetLane == lane;
            if (inLane && v.y < bottom && v.y + v.height > top) return false;
        }
        return true;
    }

    // Same check but potholes do not count, because you can ride over them.
    private boolean laneClearOfTraffic(int lane, double top, double bottom, Vehicle ignore) {
        for (int i = 0; i < vehicles.size(); i++) {
            Vehicle v = vehicles.get(i);
            if (v == ignore || v.knockedAway || v.isHazard()) continue;
            boolean inLane = v.lane == lane || v.targetLane == lane;
            if (inLane && v.y < bottom && v.y + v.height > top) return false;
        }
        return true;
    }

    private boolean pickupsClear(int lane, double top, double bottom) {
        double cx = laneCenter(lane);
        for (int i = 0; i < pickups.size(); i++) {
            Pickup p = pickups.get(i);
            if (Math.abs(p.x - cx) < 40 && p.y > top - 40 && p.y < bottom + 40) return false;
        }
        return true;
    }

    private boolean passengerOnRoad() {
        for (int i = 0; i < pickups.size(); i++) {
            if (pickups.get(i).type == Pickup.PASSENGER) return true;
        }
        return false;
    }

    private Rectangle playerBounds() {
        return new Rectangle((int) playerX - 15, PLAYER_Y - 36, 30, 72);
    }

    private static int laneCenter(int lane) {
        return ROAD_LEFT + LANE_WIDTH / 2 + lane * LANE_WIDTH;
    }

    private int meters() {
        return (int) (distancePx / PIXELS_PER_METER);
    }

    private int score() {
        // From the proposal: distance = points, coins = bonus points.
        return meters() + coinsRun * 10;
    }

    private void addText(String text, double x, double y, Color color) {
        texts.add(new FloatingText(text, x, y, color));
    }

    private void showBanner(String text) {
        bannerText = text;
        bannerTimer = 110;
    }

    private static double clamp01(double v) {
        return Math.max(0, Math.min(1, v));
    }

    // =====================================================================
    //  DRAWING
    // =====================================================================
    public void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        AffineTransform original = g.getTransform();
        if (shakeTimer > 0) {
            g.translate(rand.nextInt(9) - 4, rand.nextInt(9) - 4);
        }

        drawScenery(g);
        drawRoad(g);

        // Potholes are flat on the road, so draw them before everything else on it.
        for (int i = 0; i < vehicles.size(); i++) {
            if (vehicles.get(i).isHazard()) Art.drawVehicle(g, vehicles.get(i), tick);
        }
        drawPlayer(g);
        for (int i = 0; i < vehicles.size(); i++) {
            if (!vehicles.get(i).isHazard()) Art.drawVehicle(g, vehicles.get(i), tick);
        }

        drawTimeOfDayLighting(g);

        // Pickups are drawn after the lighting so they stay visible at night.
        for (int i = 0; i < pickups.size(); i++) {
            Art.drawPickup(g, pickups.get(i), tick);
        }
        drawEffects(g);

        g.setTransform(original);
        drawHud(g);
        drawBanner(g);
        if (paused) drawPause(g);
        if (gameOver) drawGameOver(g);
    }

    private void drawScenery(Graphics2D g) {
        // Ground behind the buildings
        g.setColor(new Color(95, 90, 80));
        g.fillRect(0, 0, ROAD_LEFT, HEIGHT);
        g.fillRect(ROAD_RIGHT, 0, WIDTH - ROAD_RIGHT, HEIGHT);

        for (int i = 0; i < buildings.size(); i++) {
            drawBuilding(g, buildings.get(i));
        }

        // Sidewalks with tiles that scroll with the road
        g.setColor(new Color(185, 180, 170));
        g.fillRect(ROAD_LEFT - 40, 0, 40, HEIGHT);
        g.fillRect(ROAD_RIGHT, 0, 40, HEIGHT);
        g.setColor(new Color(160, 155, 145));
        int offset = (int) (distancePx % 40);
        for (int y = -40 + offset; y < HEIGHT; y += 40) {
            g.drawLine(ROAD_LEFT - 40, y, ROAD_LEFT, y);
            g.drawLine(ROAD_RIGHT, y, ROAD_RIGHT + 40, y);
        }

        // Street lamps every 240 pixels
        int lampOffset = (int) (distancePx % 240);
        for (int y = -240 + lampOffset; y < HEIGHT + 40; y += 240) {
            drawLamp(g, ROAD_LEFT - 14, y, 1);
            drawLamp(g, ROAD_RIGHT + 14, y + 120, -1);
        }
    }

    private void drawBuilding(Graphics2D g, Building b) {
        int x = b.side == 0 ? 6 : ROAD_RIGHT + 46;
        int w = ROAD_LEFT - 52;
        int y = (int) b.y;
        int h = b.height;

        if (b.kind == 2) {
            // Small park with trees
            g.setColor(new Color(85, 140, 70));
            g.fillRect(x, y, w, h);
            g.setColor(new Color(50, 110, 50));
            g.fillOval(x + 10, y + 10, 56, 56);
            g.fillOval(x + w - 70, y + h - 70, 60, 60);
            g.setColor(new Color(65, 125, 60));
            g.fillOval(x + b.detailX % (w - 40), y + b.detailY, 40, 40);
            return;
        }
        if (b.kind == 3) {
            // Barangay basketball court
            g.setColor(new Color(150, 150, 155));
            g.fillRect(x, y, w, h);
            g.setColor(new Color(60, 120, 170));
            g.fillRect(x + 8, y + 8, w - 16, h - 16);
            g.setColor(Color.WHITE);
            g.drawRect(x + 8, y + 8, w - 16, h - 16);
            g.drawLine(x + 8, y + h / 2, x + w - 8, y + h / 2);
            g.drawOval(x + w / 2 - 14, y + h / 2 - 14, 28, 28);
            return;
        }

        // House or store roof
        g.setColor(b.color);
        g.fillRect(x, y, w, h);
        g.setColor(b.color.darker());
        g.drawRect(x, y, w, h);
        g.drawLine(x, y + h / 2, x + w, y + h / 2);
        // Blue water tank on the roof
        g.setColor(new Color(40, 90, 170));
        g.fillOval(x + b.detailX % (w - 30), y + Math.min(b.detailY, h - 30), 24, 24);

        if (b.kind == 1) {
            // Sari-sari store: striped awning on the road side and a sign
            int awningX = b.side == 0 ? x + w - 14 : x;
            for (int s = 0; s < h; s += 12) {
                g.setColor((s / 12) % 2 == 0 ? new Color(220, 50, 50) : Color.WHITE);
                g.fillRect(awningX, y + s, 14, Math.min(12, h - s));
            }
            g.setColor(new Color(250, 230, 120));
            g.fillRect(x + 12, y + 8, 96, 18);
            g.setColor(new Color(120, 40, 20));
            g.setFont(new Font("SansSerif", Font.BOLD, 11));
            g.drawString("SARI-SARI", x + 31, y + 21);
        }
    }

    private void drawLamp(Graphics2D g, int x, int y, int dir) {
        g.setColor(new Color(70, 70, 75));
        g.fillOval(x - 5, y - 5, 10, 10);
        g.setStroke(new BasicStroke(3));
        g.drawLine(x, y, x + dir * 22, y);
        g.setStroke(new BasicStroke(1));
        g.setColor(new Color(250, 240, 190));
        g.fillOval(x + dir * 22 - 5, y - 4, 10, 8);
    }

    private void drawRoad(Graphics2D g) {
        g.setColor(new Color(60, 62, 66));
        g.fillRect(ROAD_LEFT, 0, ROAD_RIGHT - ROAD_LEFT, HEIGHT);

        // Yellow edge lines
        g.setColor(new Color(235, 195, 50));
        g.fillRect(ROAD_LEFT + 4, 0, 4, HEIGHT);
        g.fillRect(ROAD_RIGHT - 8, 0, 4, HEIGHT);

        // White dashed lane lines that scroll with the distance traveled
        g.setColor(new Color(230, 230, 230));
        int offset = (int) (distancePx % 80);
        for (int lane = 1; lane < LANES; lane++) {
            int x = ROAD_LEFT + lane * LANE_WIDTH - 2;
            for (int y = -80 + offset; y < HEIGHT; y += 80) {
                g.fillRect(x, y, 4, 40);
            }
        }
    }

    private void drawPlayer(Graphics2D g) {
        // Blink while temporarily invulnerable after the shield breaks.
        if (invulnerableTimer > 0 && (invulnerableTimer / 4) % 2 == 0) return;

        // Nitro flames behind the bike
        if (nitroTimer > 0) {
            int flame = 20 + rand.nextInt(18);
            g.setColor(new Color(255, 120, 0, 200));
            g.fillPolygon(new int[] { (int) playerX - 9, (int) playerX + 9, (int) playerX },
                    new int[] { PLAYER_Y + 38, PLAYER_Y + 38, PLAYER_Y + 38 + flame }, 3);
            g.setColor(new Color(255, 230, 80, 220));
            g.fillPolygon(new int[] { (int) playerX - 5, (int) playerX + 5, (int) playerX },
                    new int[] { PLAYER_Y + 38, PLAYER_Y + 38, PLAYER_Y + 38 + flame / 2 }, 3);
        }

        // Lean the bike into lane changes.
        AffineTransform old = g.getTransform();
        double lean = (laneCenter(playerLane) - playerX) / LANE_WIDTH * 0.35;
        g.rotate(lean, playerX, PLAYER_Y);
        // The wheel animation speeds up with the road speed.
        int frame = (int) (distancePx / 30);
        Art.drawBike(g, bike, playerX, PLAYER_Y, frame, carryingPassenger);
        g.setTransform(old);
    }

    private void drawTimeOfDayLighting(Graphics2D g) {
        double m = distancePx / PIXELS_PER_METER;
        double night = clamp01((m - (NIGHT_AT - 200)) / 400.0);
        double warm = clamp01((m - (AFTERNOON_AT - 200)) / 400.0) * (1 - night);

        if (warm > 0) {
            g.setColor(new Color(255, 120, 30, (int) (50 * warm)));
            g.fillRect(-10, -10, WIDTH + 20, HEIGHT + 20);
        }
        if (night <= 0) return;

        // Darkness everywhere except the headlight cone, the rider, and the street lamps.
        Area dark = new Area(new Rectangle(-10, -10, WIDTH + 20, HEIGHT + 20));
        Polygon cone = new Polygon(
                new int[] { (int) playerX - 10, (int) playerX + 10, (int) playerX + 95, (int) playerX - 95 },
                new int[] { PLAYER_Y - 40, PLAYER_Y - 40, PLAYER_Y - 340, PLAYER_Y - 340 }, 4);
        dark.subtract(new Area(cone));
        dark.subtract(new Area(new Ellipse2D.Double(playerX - 55, PLAYER_Y - 60, 110, 120)));
        Area lamps = new Area();
        int lampOffset = (int) (distancePx % 240);
        for (int y = -240 + lampOffset; y < HEIGHT + 40; y += 240) {
            lamps.add(new Area(new Ellipse2D.Double(ROAD_LEFT - 60, y - 50, 120, 100)));
            lamps.add(new Area(new Ellipse2D.Double(ROAD_RIGHT - 60, y + 70, 120, 100)));
        }
        dark.subtract(lamps);
        g.setColor(new Color(5, 10, 35, (int) (215 * night)));
        g.fill(dark);
        // Street lamps only light their area a little, so they are dimmer than the headlight.
        lamps.subtract(new Area(cone));
        g.setColor(new Color(5, 10, 35, (int) (120 * night)));
        g.fill(lamps);
        g.setColor(new Color(255, 240, 170, (int) (35 * night)));
        g.fill(cone);

        // Tail lights glow in the dark so you can still see where the traffic is.
        for (int i = 0; i < vehicles.size(); i++) {
            Vehicle v = vehicles.get(i);
            if (v.isHazard() || v.knockedAway) continue;
            int left = (int) (v.x - v.width / 2.0);
            int bottom = (int) (v.y + v.height);
            int glow = v.braking ? 30 : 18;
            g.setColor(new Color(255, 40, 40, (int) (150 * night)));
            g.fillOval(left - 4, bottom - glow / 2 - 3, glow, glow);
            g.fillOval(left + v.width - glow + 4, bottom - glow / 2 - 3, glow, glow);
            g.setColor(new Color(255, 90, 90, (int) (255 * night)));
            g.fillRect(left + 3, bottom - 6, 10, 4);
            g.fillRect(left + v.width - 13, bottom - 6, 10, 4);
        }
    }

    private void drawEffects(Graphics2D g) {
        // Shield bubble
        if (shieldActive) {
            int pulse = (int) (Math.sin(tick * 0.12) * 4);
            g.setColor(new Color(80, 160, 255, 60));
            g.fillOval((int) playerX - 44 - pulse, PLAYER_Y - 56 - pulse, 88 + pulse * 2, 112 + pulse * 2);
            g.setColor(new Color(140, 200, 255, 200));
            g.setStroke(new BasicStroke(3));
            g.drawOval((int) playerX - 44 - pulse, PLAYER_Y - 56 - pulse, 88 + pulse * 2, 112 + pulse * 2);
            g.setStroke(new BasicStroke(1));
        }
        // Speed streaks during Nitro
        if (nitroTimer > 0) {
            g.setColor(new Color(255, 255, 255, 120));
            for (int i = 0; i < 8; i++) {
                int x = ROAD_LEFT + rand.nextInt(ROAD_RIGHT - ROAD_LEFT);
                int y = rand.nextInt(HEIGHT);
                g.fillRect(x, y, 2, 40 + rand.nextInt(40));
            }
        }
        // Magnet field
        if (magnetTimer > 0) {
            g.setColor(new Color(60, 220, 110, 70));
            int r = 40 + (tick * 3) % 60;
            g.setStroke(new BasicStroke(2));
            g.drawOval((int) playerX - r, PLAYER_Y - r, r * 2, r * 2);
            g.setStroke(new BasicStroke(1));
        }
        // Crash burst
        if (gameOver && gameOverReason.equals("CRASHED!") && gameOverTimer < 50) {
            int r = 30 + gameOverTimer;
            Polygon star = new Polygon();
            for (int i = 0; i < 16; i++) {
                double angle = Math.PI * 2 * i / 16;
                double len = i % 2 == 0 ? r : r * 0.5;
                star.addPoint((int) (crashX + Math.cos(angle) * len), (int) (crashY + Math.sin(angle) * len));
            }
            g.setColor(new Color(255, 200, 40, 230));
            g.fill(star);
            g.setColor(new Color(230, 60, 20));
            g.setFont(new Font("SansSerif", Font.BOLD, 18));
            Art.drawCentered(g, "BLAG!", (int) crashX, (int) crashY + 6);
        }
        // Floating texts
        g.setFont(new Font("SansSerif", Font.BOLD, 16));
        for (int i = 0; i < texts.size(); i++) {
            FloatingText t = texts.get(i);
            int alpha = Math.min(255, t.timer * 8);
            g.setColor(new Color(0, 0, 0, alpha / 2));
            Art.drawCentered(g, t.text, (int) t.x + 1, (int) t.y + 1);
            g.setColor(new Color(t.color.getRed(), t.color.getGreen(), t.color.getBlue(), alpha));
            Art.drawCentered(g, t.text, (int) t.x, (int) t.y);
        }
    }

    private void drawHud(Graphics2D g) {
        g.setColor(new Color(10, 20, 45, 215));
        g.fillRect(0, 0, WIDTH, HUD_HEIGHT);
        g.setColor(new Color(60, 130, 230));
        g.fillRect(0, HUD_HEIGHT - 3, WIDTH, 3);

        Font label = new Font("SansSerif", Font.BOLD, 11);
        Font value = new Font("SansSerif", Font.BOLD, 22);

        hudItem(g, "SCORE", String.valueOf(score()), 16, label, value);
        hudItem(g, "DISTANCE", meters() + " m", 140, label, value);
        hudItem(g, "COINS", String.valueOf(coinsRun), 265, label, value);
        hudItem(g, "SPEED", (int) (roadSpeed * 10) + " km/h", 600, label, value);
        g.setFont(label);
        g.setColor(new Color(170, 190, 220));
        g.drawString("BEST " + SaveData.highScore, 16, 64);

        // Fuel gauge: green, then yellow, then red. Flashes when low.
        int gx = 370, gy = 30, gw = 200, gh = 18;
        double ratio = fuel / bike.tankSize;
        g.setFont(label);
        g.setColor(new Color(170, 190, 220));
        g.drawString("FUEL", gx, 22);
        g.setColor(new Color(30, 35, 50));
        g.fillRoundRect(gx, gy, gw, gh, 8, 8);
        Color fuelColor = ratio > 0.5 ? new Color(70, 200, 90)
                : (ratio > 0.25 ? new Color(240, 200, 40) : new Color(230, 60, 50));
        boolean flashOff = ratio <= 0.25 && (tick / 10) % 2 == 0;
        if (!flashOff) {
            g.setColor(fuelColor);
            g.fillRoundRect(gx, gy, (int) (gw * ratio), gh, 8, 8);
        }
        g.setColor(Color.WHITE);
        g.drawRoundRect(gx, gy, gw, gh, 8, 8);
        if (ratio <= 0.25) {
            g.setColor(new Color(255, 90, 80));
            g.drawString(fuel <= 0 ? "EMPTY!" : "LOW FUEL!", gx + 150, 22);
        }

        // Power-up slot
        int sx = 730, sy = 7;
        g.setColor(new Color(30, 35, 50));
        g.fillRoundRect(sx, sy, 56, 56, 12, 12);
        g.setColor(Color.WHITE);
        g.drawRoundRect(sx, sy, 56, 56, 12, 12);
        if (heldPowerUp != -1) {
            g.setColor(Art.powerUpColor(heldPowerUp));
            g.fillOval(sx + 8, sy + 6, 40, 40);
            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif", Font.BOLD, 22));
            Art.drawCentered(g, Pickup.powerUpLetter(heldPowerUp), sx + 28, sy + 34);
        }
        g.setFont(new Font("SansSerif", Font.BOLD, 9));
        g.setColor(new Color(170, 190, 220));
        Art.drawCentered(g, "W / SPACE", sx + 28, sy + 54);

        // Status pills under the HUD
        int py = HUD_HEIGHT + 10;
        String[] phaseNames = { "MORNING", "AFTERNOON", "NIGHT" };
        Color[] phaseColors = { new Color(255, 210, 90), new Color(255, 140, 50), new Color(120, 140, 255) };
        pill(g, phaseNames[phase], 12, py, phaseColors[phase]);
        int nextX = WIDTH - 12;
        if (shieldActive) nextX = pillRight(g, "SHIELD ON", nextX, py, Art.powerUpColor(Pickup.SHIELD));
        if (nitroTimer > 0) nextX = pillRight(g, "NITRO " + (nitroTimer / 60 + 1) + "s", nextX, py,
                Art.powerUpColor(Pickup.NITRO));
        if (magnetTimer > 0) pillRight(g, "MAGNET " + (magnetTimer / 60 + 1) + "s", nextX, py,
                Art.powerUpColor(Pickup.MAGNET));
        if (carryingPassenger) {
            int left = Math.max(0, (int) ((fareDropOffPx - distancePx) / PIXELS_PER_METER));
            String text = "PASSENGER ON BOARD: " + left + " m to drop-off (+" + fareValue + ")";
            g.setFont(new Font("SansSerif", Font.BOLD, 13));
            int w = g.getFontMetrics().stringWidth(text) + 24;
            pill(g, text, WIDTH / 2 - w / 2, py + 30, new Color(255, 220, 60));
        }
    }

    private void hudItem(Graphics2D g, String label, String value, int x, Font labelFont, Font valueFont) {
        g.setFont(labelFont);
        g.setColor(new Color(170, 190, 220));
        g.drawString(label, x, 22);
        g.setFont(valueFont);
        g.setColor(Color.WHITE);
        g.drawString(value, x, 47);
    }

    private void pill(Graphics2D g, String text, int x, int y, Color c) {
        g.setFont(new Font("SansSerif", Font.BOLD, 13));
        int w = g.getFontMetrics().stringWidth(text) + 24;
        g.setColor(new Color(10, 20, 45, 200));
        g.fillRoundRect(x, y, w, 24, 24, 24);
        g.setColor(c);
        g.drawRoundRect(x, y, w, 24, 24, 24);
        g.drawString(text, x + 12, y + 17);
    }

    // Draws a pill whose right edge is at x and returns where the next pill should end.
    private int pillRight(Graphics2D g, String text, int rightX, int y, Color c) {
        g.setFont(new Font("SansSerif", Font.BOLD, 13));
        int w = g.getFontMetrics().stringWidth(text) + 24;
        pill(g, text, rightX - w, y, c);
        return rightX - w - 8;
    }

    private void drawBanner(Graphics2D g) {
        if (bannerTimer <= 0 || gameOver) return;
        int alpha = Math.min(255, bannerTimer * 8);
        g.setFont(new Font("SansSerif", Font.BOLD, 26));
        int w = g.getFontMetrics().stringWidth(bannerText) + 50;
        int x = WIDTH / 2 - w / 2;
        int y = 200;
        g.setColor(new Color(10, 20, 45, Math.min(200, alpha)));
        g.fillRoundRect(x, y, w, 50, 20, 20);
        g.setColor(new Color(255, 215, 60, alpha));
        g.drawRoundRect(x, y, w, 50, 20, 20);
        g.setColor(new Color(255, 255, 255, alpha));
        Art.drawCentered(g, bannerText, WIDTH / 2, y + 34);
    }

    private void drawPause(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 160));
        g.fillRect(0, 0, WIDTH, HEIGHT);
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 44));
        Art.drawCentered(g, "PAUSED", WIDTH / 2, 320);
        g.setFont(new Font("SansSerif", Font.PLAIN, 18));
        Art.drawCentered(g, "P / ESC  resume      M  main menu", WIDTH / 2, 365);
    }

    private void drawGameOver(Graphics2D g) {
        int alpha = Math.min(180, gameOverTimer * 6);
        g.setColor(new Color(0, 0, 0, alpha));
        g.fillRect(0, 0, WIDTH, HEIGHT);
        if (gameOverTimer < 25) return; // let the crash play out first

        int bw = 460, bh = 400;
        int bx = WIDTH / 2 - bw / 2, by = 150;
        g.setColor(new Color(12, 24, 55, 240));
        g.fillRoundRect(bx, by, bw, bh, 24, 24);
        g.setColor(new Color(60, 130, 230));
        g.setStroke(new BasicStroke(3));
        g.drawRoundRect(bx, by, bw, bh, 24, 24);
        g.setStroke(new BasicStroke(1));

        g.setFont(new Font("SansSerif", Font.BOLD, 40));
        g.setColor(gameOverReason.equals("CRASHED!") ? new Color(255, 90, 70) : new Color(255, 190, 60));
        Art.drawCentered(g, gameOverReason, WIDTH / 2, by + 60);

        String bonus = bike.coinBonus > 0 ? "  (+" + (int) Math.round(bike.coinBonus * 100) + "% bike bonus)" : "";
        String[] lines = {
            "Distance:  " + meters() + " m",
            "Coins earned:  " + coinsEarned + bonus,
            "Fares delivered:  " + faresDelivered + "     Near misses:  " + nearMisses,
            "Score:  " + finalScore + "     Best:  " + SaveData.highScore,
            "Wallet:  " + SaveData.coins + " coins"
        };
        g.setFont(new Font("SansSerif", Font.PLAIN, 18));
        g.setColor(Color.WHITE);
        for (int i = 0; i < lines.length; i++) {
            Art.drawCentered(g, lines[i], WIDTH / 2, by + 115 + i * 34);
        }
        if (newRecord && (gameOverTimer / 15) % 2 == 0) {
            g.setFont(new Font("SansSerif", Font.BOLD, 22));
            g.setColor(new Color(255, 215, 60));
            Art.drawCentered(g, "NEW HIGH SCORE!", WIDTH / 2, by + 305);
        }
        g.setFont(new Font("SansSerif", Font.BOLD, 16));
        g.setColor(new Color(170, 200, 255));
        Art.drawCentered(g, "R  ride again       G  garage       M  main menu", WIDTH / 2, by + 360);
    }

    // =====================================================================
    //  INPUT
    // =====================================================================
    public void keyPressed(KeyEvent e) {
        int key = e.getKeyCode();

        if (gameOver) {
            if (gameOverTimer < 30) return; // avoid skipping the results by accident
            if (key == KeyEvent.VK_R) resetRun();
            if (key == KeyEvent.VK_G) leaveGame(true);
            if (key == KeyEvent.VK_M) leaveGame(false);
            return;
        }
        if (key == KeyEvent.VK_P || key == KeyEvent.VK_ESCAPE) {
            paused = !paused;
            return;
        }
        if (paused) {
            if (key == KeyEvent.VK_M) leaveGame(false);
            return;
        }

        if ((key == KeyEvent.VK_A || key == KeyEvent.VK_LEFT) && !leftHeld) {
            leftHeld = true;
            changeLane(-1);
        }
        if ((key == KeyEvent.VK_D || key == KeyEvent.VK_RIGHT) && !rightHeld) {
            rightHeld = true;
            changeLane(1);
        }
        if ((key == KeyEvent.VK_W || key == KeyEvent.VK_UP || key == KeyEvent.VK_SPACE) && !useHeld) {
            useHeld = true;
            usePowerUp();
        }
    }

    public void keyReleased(KeyEvent e) {
        int key = e.getKeyCode();
        if (key == KeyEvent.VK_A || key == KeyEvent.VK_LEFT) leftHeld = false;
        if (key == KeyEvent.VK_D || key == KeyEvent.VK_RIGHT) rightHeld = false;
        if (key == KeyEvent.VK_W || key == KeyEvent.VK_UP || key == KeyEvent.VK_SPACE) useHeld = false;
    }

    public void keyTyped(KeyEvent e) {
        // Not needed: the game uses key codes instead of typed characters.
    }

    private void handleSwipe(int dx, int dy) {
        if (gameOver || paused) return;
        if (Math.abs(dx) > 40 && Math.abs(dx) > Math.abs(dy)) {
            changeLane(dx < 0 ? -1 : 1);
        } else if (dy < -40) {
            usePowerUp();
        }
    }

    private void changeLane(int dir) {
        playerLane = Math.max(0, Math.min(LANES - 1, playerLane + dir));
    }

    private void leaveGame(boolean toGarage) {
        gameTimer.stop();
        Window window = SwingUtilities.getWindowAncestor(this);
        if (toGarage) {
            new GarageFrame();
        } else {
            new MainMenuFrame();
        }
        window.dispose();
    }
}
