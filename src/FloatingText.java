// FloatingText is a short message (like "+1" or "NEAR MISS!") that rises and fades away.
import java.awt.Color;

public class FloatingText {
    public String text;
    public double x;
    public double y;
    public int timer = 45;   // how many ticks the text stays on screen
    public Color color;

    public FloatingText(String text, double x, double y, Color color) {
        this.text = text;
        this.x = x;
        this.y = y;
        this.color = color;
    }
}
