// Art draws every game object. It uses the pictures in the assets folder (loaded by Assets),
// and falls back to simple Graphics2D shapes if a picture is missing.
// Each method is static: call Art.drawSomething(g, ...) from anywhere.
import java.awt.*;
import java.awt.geom.*;

public class Art {
    private static final Color[] SHAPE_COLORS = {
        new Color(30, 90, 190), new Color(200, 40, 40), new Color(240, 200, 30), new Color(20, 140, 110)
    };
    private static final Color TIRE = new Color(25, 25, 28);
    private static final Color GLASS = new Color(45, 60, 80);
    private static final Color TAIL_LIGHT = new Color(230, 30, 30);
    private static final Color HEAD_LIGHT = new Color(255, 250, 200);
    private static final Color SIGNAL = new Color(255, 160, 0);

    // Draws an image centered on (cx, top..). flip = mirror left/right.
    private static void drawSprite(Graphics2D g, Image img, int left, int top, boolean flip) {
        int w = img.getWidth(null);
        int h = img.getHeight(null);
        if (flip) {
            g.drawImage(img, left + w, top, -w, h, null);
        } else {
            g.drawImage(img, left, top, null);
        }
    }

    // ---------- Player motorcycle (seen from above, facing up) ----------
    public static void drawBike(Graphics2D g, Motorcycle bike, double cx, double cy, int frame, boolean passenger) {
        Image img = Assets.bikeFrame(bike.sprite, frame);
        if (img == null) {
            drawMotorcycle(g, cx, cy, bike.bodyColor, passenger);
            return;
        }
        int w = img.getWidth(null);
        int h = img.getHeight(null);
        drawSprite(g, img, (int) (cx - w / 2.0), (int) (cy - h / 2.0), false);
        if (passenger) {
            // The passenger sits on the back, so draw their yellow helmet over the rear of the bike.
            int px = (int) cx;
            int py = (int) cy + 16;
            g.setColor(new Color(110, 170, 230));
            g.fillOval(px - 13, py - 6, 26, 18);
            g.setColor(new Color(250, 210, 40));
            g.fillOval(px - 8, py - 6, 16, 16);
            g.setColor(new Color(40, 40, 40));
            g.drawOval(px - 8, py - 6, 16, 16);
        }
    }

    // Side view of a rider, used in the garage and on the main menu.
    public static void drawRider(Graphics2D g, Motorcycle bike, int cx, int bottomY, int height) {
        Image img = Assets.get("rider_" + bike.sprite);
        if (img == null) {
            drawMotorcycle(g, cx, bottomY - 50, bike.bodyColor, false);
            return;
        }
        int w = img.getWidth(null) * height / img.getHeight(null);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(img, cx - w / 2, bottomY - height, w, height, null);
    }

    // Shape version of the motorcycle (only used when the bike pictures are missing).
    public static void drawMotorcycle(Graphics2D g, double cx, double cy, Color body, boolean passenger) {
        int x = (int) cx;
        int y = (int) cy;
        g.setColor(TIRE);
        g.fillRoundRect(x - 6, y - 40, 12, 24, 6, 6);
        g.fillRoundRect(x - 7, y + 16, 14, 26, 6, 6);
        g.setColor(body);
        g.fillRoundRect(x - 11, y - 24, 22, 50, 12, 12);
        g.setColor(HEAD_LIGHT);
        g.fillOval(x - 4, y - 28, 8, 6);
        Stroke oldStroke = g.getStroke();
        g.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(120, 120, 125));
        g.drawLine(x - 18, y - 18, x + 18, y - 18);
        g.setStroke(oldStroke);
        if (passenger) {
            g.setColor(new Color(250, 210, 40));
            g.fillOval(x - 8, y + 4, 16, 16);
        }
        g.setColor(new Color(255, 130, 20));
        g.fillOval(x - 16, y - 12, 32, 22);
        g.setColor(Color.WHITE);
        g.fillOval(x - 10, y - 12, 20, 20);
    }

    // ---------- Traffic and hazards ----------
    public static void drawVehicle(Graphics2D g, Vehicle v, int tick) {
        AffineTransform old = g.getTransform();
        if (v.spin != 0) {
            g.rotate(v.spin, v.x, v.y + v.height / 2.0);
        }
        int left = (int) (v.x - v.width / 2.0);
        int top = (int) v.y;
        int w = v.width;
        int h = v.height;

        if (v.type == Vehicle.MOTOR) {
            Motorcycle look = Motorcycle.ALL[v.colorIndex % Motorcycle.ALL.length];
            drawBike(g, look, v.x, v.y + h / 2.0, tick / 6 + v.colorIndex, false);
        } else if (v.type == Vehicle.JEEPNEY) {
            Image img = Assets.get("jeepney");
            if (img != null) drawSprite(g, img, left, top, false);
            else drawJeepneyShape(g, left, top, w, h);
            if (v.braking) {
                // Brake lights glow brighter while the jeepney is stopping.
                g.setColor(new Color(255, 40, 40, 130));
                g.fillOval(left - 4, top + h - 16, 26, 22);
                g.fillOval(left + w - 22, top + h - 16, 26, 22);
                g.setColor(new Color(255, 80, 80));
                g.fillRect(left + 5, top + h - 7, 10, 5);
                g.fillRect(left + w - 15, top + h - 7, 10, 5);
            }
        } else if (v.type == Vehicle.TRICYCLE) {
            Image img = Assets.get("tricycle");
            if (img != null) drawSprite(g, img, left, top, false);
            else drawBoxShape(g, left, top, w, h, SHAPE_COLORS[v.colorIndex % SHAPE_COLORS.length]);
        } else if (v.type == Vehicle.ETRIKE) {
            Image img = Assets.get("etrike");
            if (img != null) drawSprite(g, img, left, top, false);
            else drawBoxShape(g, left, top, w, h, new Color(60, 140, 230));
        } else if (v.type == Vehicle.POTHOLE) {
            drawPothole(g, left, top, w, h);
        } else {
            drawAnimal(g, v, left, top, tick);
        }

        // Blinking turn signal warns the player before a lane change.
        if ((v.signalTimer > 0 || v.changingLane) && (v.signalTimer / 7) % 2 == 0) {
            int dir = v.targetLane < v.lane ? -1 : 1;
            int sx = dir < 0 ? left - 6 : left + w - 4;
            g.setColor(SIGNAL);
            g.fillOval(sx, top + 2, 10, 10);
            g.fillOval(sx, top + h - 12, 10, 10);
        }
        g.setTransform(old);
    }

    private static void drawAnimal(Graphics2D g, Vehicle v, int left, int top, int tick) {
        boolean sleeping = v.type == Vehicle.SLEEPING_DOG || v.type == Vehicle.SLEEPING_CAT;
        String name = (v.isDog() ? "dog" : "cat") + (sleeping ? "_sleep" : "_walk");
        Image img = Assets.get(name);
        if (sleeping) {
            if (img != null) drawSprite(g, img, left, top, false);
            else {
                g.setColor(v.isDog() ? new Color(160, 100, 50) : new Color(235, 150, 60));
                g.fillOval(left, top + 4, v.width, v.height - 8);
            }
            // Floating "z z z" so players can tell it is asleep.
            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif", Font.BOLD, 12));
            int bob = (tick / 10) % 3;
            g.drawString("z", left + v.width - 6, top - 2 - bob * 3);
            g.drawString("z", left + v.width + 2, top - 10 - bob * 3);
        } else {
            // The walking pictures face left; mirror them when the animal walks right.
            int bob = (int) (Math.abs(Math.sin(tick * 0.4)) * 3);
            if (img != null) drawSprite(g, img, left, top - bob, v.vx > 0);
            else {
                g.setColor(v.isDog() ? new Color(160, 100, 50) : new Color(235, 150, 60));
                g.fillRoundRect(left, top + 8 - bob, v.width, v.height - 12, 16, 16);
            }
        }
    }

    // Simple shape versions (only used when a picture is missing).
    private static void drawJeepneyShape(Graphics2D g, int left, int top, int w, int h) {
        g.setColor(new Color(200, 205, 210));
        g.fillRoundRect(left + 6, top, w - 12, 36, 12, 12);
        g.setColor(new Color(205, 40, 40));
        g.fillRoundRect(left, top + 34, w, h - 34, 8, 8);
        g.setColor(TAIL_LIGHT);
        g.fillRect(left + 3, top + h - 6, 9, 5);
        g.fillRect(left + w - 12, top + h - 6, 9, 5);
    }

    private static void drawBoxShape(Graphics2D g, int left, int top, int w, int h, Color c) {
        g.setColor(c);
        g.fillRoundRect(left, top, w, h, 14, 14);
        g.setColor(GLASS);
        g.fillRoundRect(left + 8, top + 8, w - 16, 14, 6, 6);
        g.setColor(TAIL_LIGHT);
        g.fillRect(left + 4, top + h - 6, 10, 4);
        g.fillRect(left + w - 14, top + h - 6, 10, 4);
    }

    private static void drawPothole(Graphics2D g, int left, int top, int w, int h) {
        g.setColor(new Color(85, 85, 90));
        g.fillOval(left - 2, top - 2, w + 4, h + 4);
        g.setColor(new Color(30, 30, 33));
        g.fillOval(left + 4, top + 4, w - 8, h - 8);
        g.fillOval(left + w / 2 - 6, top, w / 2, h / 2);
        g.setColor(new Color(60, 70, 90, 150)); // a little rainwater
        g.fillOval(left + 12, top + 12, w - 26, h - 22);
    }

    // ---------- Pickups ----------
    public static void drawPickup(Graphics2D g, Pickup p, int tick) {
        int x = (int) p.x;
        int y = (int) p.y;
        if (p.type == Pickup.COIN) {
            // Squash the width to make the coin look like it is spinning.
            int half = (int) (12 * Math.abs(Math.cos(tick * 0.08 + p.y * 0.01))) + 2;
            g.setColor(new Color(200, 140, 10));
            g.fillOval(x - half, y - 12, half * 2, 24);
            g.setColor(new Color(255, 210, 40));
            g.fillOval(x - half + 2, y - 10, half * 2 - 4, 20);
            if (half > 7) {
                g.setColor(new Color(190, 120, 0));
                g.setFont(new Font("SansSerif", Font.BOLD, 14));
                drawCentered(g, pesoSign(g.getFont()), x, y + 5);
            }
        } else if (p.type == Pickup.FUEL) {
            glowRing(g, x, y, 24, new Color(80, 255, 120), tick);
            g.setColor(new Color(200, 30, 30));
            g.fillRoundRect(x - 13, y - 14, 26, 32, 6, 6);
            g.setColor(new Color(130, 15, 15));
            g.drawRoundRect(x - 13, y - 14, 26, 32, 6, 6);
            g.fillRect(x - 9, y - 20, 10, 6);  // handle
            g.fillRect(x + 4, y - 20, 6, 7);   // spout
            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif", Font.BOLD, 10));
            drawCentered(g, "FUEL", x, y + 6);
        } else if (p.isPowerUp()) {
            Color c = powerUpColor(p.type);
            glowRing(g, x, y, 22, c, tick);
            g.setColor(c);
            g.fillOval(x - 18, y - 18, 36, 36);
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(3));
            g.drawOval(x - 18, y - 18, 36, 36);
            g.setStroke(new BasicStroke(1));
            g.setFont(new Font("SansSerif", Font.BOLD, 20));
            drawCentered(g, Pickup.powerUpLetter(p.type), x, y + 7);
        } else if (p.type == Pickup.PASSENGER) {
            glowRing(g, x, y, 26, new Color(255, 220, 60), tick);
            // Commuter seen from above, one arm raised to flag down a ride
            g.setColor(new Color(90, 160, 90));
            g.fillOval(x - 14, y - 8, 28, 18);
            g.setStroke(new BasicStroke(5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int wave = (int) (Math.sin(tick * 0.3) * 4);
            g.drawLine(x + 10, y - 2, x + 20 + wave, y - 18);
            g.setStroke(new BasicStroke(1));
            g.setColor(new Color(60, 40, 30));
            g.fillOval(x - 8, y - 8, 16, 16);
            // "PARA!" speech bubble (what Filipino commuters say to stop a ride)
            g.setColor(Color.WHITE);
            g.fillRoundRect(x - 26, y - 46, 52, 22, 10, 10);
            g.fillPolygon(new int[] { x - 4, x + 6, x + 2 }, new int[] { y - 25, y - 25, y - 16 }, 3);
            g.setColor(Color.BLACK);
            g.setFont(new Font("SansSerif", Font.BOLD, 13));
            drawCentered(g, "PARA!", x, y - 30);
        }
    }

    public static Color powerUpColor(int type) {
        if (type == Pickup.SHIELD) return new Color(50, 140, 255);
        if (type == Pickup.NITRO) return new Color(255, 110, 20);
        return new Color(40, 190, 90);
    }

    // ---------- Backgrounds ----------
    // Draws a background picture so it covers the whole area (cropping the sides if needed).
    // offsetX slides the picture sideways, which makes it scroll on the menu.
    public static void drawCover(Graphics2D g, Image img, int width, int height, double offsetX) {
        if (img == null) return;
        double scale = Math.max((double) width / img.getWidth(null), (double) height / img.getHeight(null));
        int w = (int) Math.ceil(img.getWidth(null) * scale);
        int h = (int) Math.ceil(img.getHeight(null) * scale);
        int y = (height - h) / 2;
        int x = (int) (-(offsetX % w));
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(img, x, y, w, h, null);
        if (x + w < width) {
            g.drawImage(img, x + w, y, w, h, null); // second copy so the loop has no gap
        }
    }

    // ---------- Helpers ----------
    private static void glowRing(Graphics2D g, int x, int y, int r, Color c, int tick) {
        int pulse = (int) (Math.sin(tick * 0.15) * 4);
        g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 90));
        g.fillOval(x - r - pulse, y - r - pulse, (r + pulse) * 2, (r + pulse) * 2);
    }

    public static void drawCentered(Graphics2D g, String text, int cx, int baselineY) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, cx - fm.stringWidth(text) / 2, baselineY);
    }

    // Use the real peso sign when the font has it, otherwise a plain "P".
    public static String pesoSign(Font f) {
        return f.canDisplay('₱') ? "₱" : "P";
    }
}
