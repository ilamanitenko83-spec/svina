package visuals;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;

public class Draw {
    static float dt = 0.016f; // секунды с прошлого кадра
    private static long last = System.nanoTime();
    private static final Map<String, Float> keys = new HashMap<>();

    static void frame() {
        long now = System.nanoTime();
        dt = Math.min(0.1f, (now - last) / 1e9f);
        last = now;
    }

    /** плавное приближение значения к цели, не зависит от FPS */
    static float ease(float current, float target, float speed) {
        return current + (target - current) * (1 - (float) Math.exp(-speed * dt));
    }

    static float pressed(String key, boolean down) {
        float v = ease(keys.getOrDefault(key, 0f), down ? 1 : 0, 20);
        keys.put(key, v);
        return v;
    }

    static int mix(int a, int b, float t) {
        int out = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int x = a >>> shift & 255, y = b >>> shift & 255;
            out |= (int) (x + (y - x) * t) << shift;
        }
        return out;
    }

    static void round(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        for (int i = 0; i < r; i++) {
            int in = r - (int) Math.round(Math.sqrt(r * r - (r - i - 0.5) * (r - i - 0.5)));
            g.fill(x + in, y + i, x + w - in, y + i + 1, color);
            g.fill(x + in, y + h - i - 1, x + w - in, y + h - i, color);
        }
        g.fill(x, y + r, x + w, y + h - r, color);
    }

    static void panel(GuiGraphics g, int x, int y, int w, int h, int rgb) {
        for (int i = 3; i >= 1; i--) round(g, x - i, y - i, w + i * 2, h + i * 2, 6 + i, (0x16 << 24) | rgb);
        round(g, x, y, w, h, 6, 0x90000000 | rgb);
        round(g, x + 1, y + 1, w - 2, h - 2, 5, 0xD0140607);
    }
}
