package openworld.render;

import java.util.ArrayList;
import java.util.List;

/** Transient visual state passed from the game loop to the renderer and HUD. */
public final class RenderState {
    public double camX, camY;
    public int mouseX, mouseY;
    public int hoverX = Integer.MIN_VALUE, hoverY;
    public double mineProgress;
    public int mineX, mineY;
    public double fps;
    public float hurtFlash;
    public boolean commandOpen;
    public String commandText = "";
    public final List<Toast> toasts = new ArrayList<>();

    public static final class Toast {
        public final String text;
        public double life;
        public final int color;
        public Toast(String text, double life, int color) {
            this.text = text; this.life = life; this.color = color;
        }
    }

    public void toast(String text, int color) {
        toasts.add(new Toast(text, 3.2, color));
        if (toasts.size() > 6) toasts.remove(0);
    }

    public void update(double dt) {
        for (int i = toasts.size() - 1; i >= 0; i--) {
            toasts.get(i).life -= dt;
            if (toasts.get(i).life <= 0) toasts.remove(i);
        }
        hurtFlash = (float) Math.max(0, hurtFlash - dt * 2.2);
    }
}
