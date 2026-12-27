package visuals;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.Item;

public class Module {
    public static class Setting {
        final String name;
        final String[] options; // null = ползунок
        final float min, max, step;
        float value;
        Setting(String name, float value, float min, float max, float step, String[] options) {
            this.name = name; this.value = value; this.min = min; this.max = max; this.step = step; this.options = options;
        }
        String text() {
            if (options != null) return options[Math.max(0, Math.min(options.length - 1, (int) value))];
            return step >= 1 ? String.valueOf(Math.round(value)) : String.format("%.2f", value);
        }
        void drag(float part) {
            float v = min + Math.max(0, Math.min(1, part)) * (max - min);
            value = Math.round(v / step) * step;
        }
    }

    final String name, category, description;
    final Item icon;
    boolean enabled;
    int key = -1;
    boolean keyWasDown, hud;
    float x, y, scale = 1;
    int width = 60, height = 16;
    float toggleAnim, hoverAnim, showAnim; // для плавности
    final List<Setting> settings = new ArrayList<>();

    Module(String name, String category, Item icon, String description) {
        this.name = name; this.category = category; this.icon = icon; this.description = description;
    }

    Module at(float x, float y) { this.hud = true; this.x = x; this.y = y; return this; }
    Module num(String n, float v, float min, float max, float step) { settings.add(new Setting(n, v, min, max, step, null)); return this; }
    Module mode(String n, String... o) { settings.add(new Setting(n, 0, 0, o.length - 1, 1, o)); return this; }
    Module color() { return mode("Color", "Red", "Blue", "Purple", "Green", "White", "Rainbow", "Pink", "Orange", "Cyan", "Yellow"); }
    Module on() { enabled = true; return this; }
    Module bind(int k) { key = k; return this; }
    float get(int i) { return settings.get(i).value; }
    String pick(int i) { return settings.get(i).text(); }
    float get(String n) { for (Setting s : settings) if (s.name.equals(n)) return s.value; return 0; }
    String pick(String n) { for (Setting s : settings) if (s.name.equals(n)) return s.text(); return ""; }
    int rgb() {
        for (Setting s : settings) if (s.name.equals("Color")) return Visuals.palette(s.text());
        return 0xFF2838;
    }
}
