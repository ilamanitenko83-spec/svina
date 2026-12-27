package visuals;

import java.util.ArrayList;
import java.util.List;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public class MenuScreen extends Screen {
    private static final String[] TABS = {"Visuals", "HUD", "Utility", "World", "Troll"};
    private static final String[] DOCK = {"Waypoints", "Edit HUD", "Close"};
    private static final int W = 420, H = 240, ROW = 30, CARD = 198;
    private static String tab = "Visuals";
    private Module selected, shown;
    private Module.Setting dragging, dropdown;
    private boolean binding;
    private float open, page = 1, settingsAnim, drop, markerX = -1, markerW, scroll, scrollTo, setScroll, setScrollTo;

    MenuScreen() { super(Component.literal("Swino-Visuals")); }

    private int left() { return (width - W) / 2; }
    private int top() { return (height - H - 30) / 2 + (int) ((1 - open) * 40); }
    private static boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    private int tabX(int i) {
        int x = left() + 44;
        for (int k = 0; k < i; k++) x += font.width(TABS[k]) + 24;
        return x;
    }
    private int accent() { return 0xFFFF3348; }

    private List<Module> modules() {
        List<Module> list = new ArrayList<>();
        for (Module m : Visuals.MODULES.values()) if (m.category.equals(tab)) list.add(m);
        return list;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float delta) {
        g.fill(0, 0, width, height, (int) (0x58 * open) << 24);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        open = Draw.ease(open, 1, 11);
        page = Draw.ease(page, 1, 9);
        settingsAnim = Draw.ease(settingsAnim, selected == null ? 0 : 1, 12);
        drop = Draw.ease(drop, 1, 16);
        scroll = Draw.ease(scroll, scrollTo, 14);
        setScroll = Draw.ease(setScroll, setScrollTo, 14);
        super.render(g, mx, my, delta);
        int x = left(), y = top();

        // мягкое красное свечение и тёмная карточка
        for (int i = 8; i >= 1; i--) Draw.round(g, x - i, y - i, W + i * 2, H + i * 2, 10 + i, 0x07FF2030);
        Draw.round(g, x, y, W, H, 10, 0xEA120E14);
        g.drawString(font, "§lS", x + 18, y + 15, accent());
        int index = java.util.Arrays.asList(TABS).indexOf(tab);
        markerX = markerX < 0 ? tabX(index) : Draw.ease(markerX, tabX(index), 14);
        markerW = Draw.ease(markerW, font.width(tab), 14);
        Draw.round(g, (int) markerX, y + 27, (int) markerW, 3, 1, accent());
        for (int i = 0; i < TABS.length; i++) {
            boolean active = TABS[i].equals(tab), hover = in(mx, my, tabX(i) - 4, y + 8, font.width(TABS[i]) + 8, 22);
            g.drawString(font, TABS[i], tabX(i), y + 15, active ? 0xFFFFFFFF : hover ? 0xFFD0C8D0 : 0xFF6C6670);
        }
        g.drawString(font, "Swino-Visuals", x + W - font.width("Swino-Visuals") - 16, y + 15, 0xFF8A8490);

        g.enableScissor(x + 6, y + 36, x + W - 6, y + H - 6);
        if (settingsAnim < 0.98f) cards(g, x - (int) (settingsAnim * W), y, mx, my);
        if (shown != null && settingsAnim > 0.02f) settings(g, x + (int) ((1 - settingsAnim) * W), y, mx, my);
        g.disableScissor();

        // нижняя панель
        int dx = x + W / 2 - 105, dy = y + H + 6;
        Draw.round(g, dx, dy, 210, 24, 8, 0xEA120E14);
        for (int i = 0; i < DOCK.length; i++) {
            int bx = dx + 4 + i * 68;
            Draw.round(g, bx, dy + 3, 66, 18, 6, in(mx, my, bx, dy + 3, 66, 18) ? 0xFFC01C30 : 0xFF221A24);
            g.drawCenteredString(font, DOCK[i], bx + 33, dy + 8, 0xFFFFFFFF);
        }
    }

    private void cards(GuiGraphics g, int x, int y, int mx, int my) {
        List<Module> list = modules();
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            // карточки выезжают по очереди
            float appear = Math.max(0, Math.min(1, page * 2.2f - i * 0.09f));
            int bx = x + 10 + i % 2 * (CARD + 4), by = y + 40 + i / 2 * ROW - (int) scroll + (int) ((1 - appear) * 24);
            if (by > y + H || by < y) continue;
            boolean hover = selected == null && in(mx, my, bx, by, CARD, ROW - 4) && in(mx, my, x, y + 36, W, H - 42);
            m.hoverAnim = Draw.ease(m.hoverAnim, hover ? 1 : 0, 12);
            m.toggleAnim = Draw.ease(m.toggleAnim, m.enabled ? 1 : 0, 13);
            Draw.round(g, bx - 1, by - 1, CARD + 2, ROW - 2, 7, Draw.mix(0x20FFFFFF, 0x90FF3348, m.hoverAnim));
            Draw.round(g, bx, by, CARD, ROW - 4, 6, Draw.mix(0xFF17121A, 0xFF231A27, Math.max(m.toggleAnim, m.hoverAnim * 0.6f)));
            g.drawString(font, m.name, bx + 10 + (int) (m.hoverAnim * 3), by + 9, Draw.mix(0xFF78707C, 0xFFFFFFFF, m.toggleAnim));
            g.drawString(font, "...", bx + CARD - 52, by + 6, in(mx, my, bx + CARD - 58, by, 20, ROW - 4) ? 0xFFFFFFFF : 0xFF68606C);
            toggle(g, bx + CARD - 32, by + 7, m.toggleAnim);
        }
    }

    private void toggle(GuiGraphics g, int x, int y, float a) {
        if (a > 0.05f) Draw.round(g, x - 2, y - 2, 28, 16, 8, (int) (0x40 * a) << 24 | 0xFF3348);
        Draw.round(g, x, y, 24, 12, 6, Draw.mix(0xFF2C2430, accent(), a));
        Draw.round(g, x + 1 + (int) (a * 12), y + 1, 10, 10, 5, Draw.mix(0xFF8A8290, 0xFFFFFFFF, a));
    }

    private void settings(GuiGraphics g, int x, int y, int mx, int my) {
        int sx = x + 90, sw = 240;
        g.drawString(font, "< Back", x + 16, y + 42, in(mx, my, x + 12, y + 38, 46, 16) ? 0xFFFFFFFF : 0xFF807884);
        int row = y + 42 - (int) setScroll;
        g.drawString(font, "§l" + shown.name, sx, row, 0xFFFFFFFF);
        g.drawString(font, shown.description, sx, row + 12, 0xFF807884);
        row += 28;
        for (Module.Setting s : shown.settings) {
            if (s.options == null) {
                g.drawString(font, s.name, sx, row, 0xFFE0D8E4);
                g.drawString(font, s.text(), sx + sw - font.width(s.text()), row, 0xFFFF7080);
                int filled = (int) ((s.value - s.min) / (s.max - s.min) * sw);
                Draw.round(g, sx, row + 13, sw, 4, 2, 0xFF2C2430);
                g.fill(sx, row + 13, sx + filled, row + 17, accent());
                Draw.round(g, sx + filled - 5, row + 10, 10, 10, 5, 0xFFFFFFFF);
                row += 26;
            } else {
                Draw.round(g, sx, row, sw, 18, 5, in(mx, my, sx, row, sw, 18) ? 0xFF2E2434 : 0xFF1C1620);
                g.drawString(font, s.name, sx + 7, row + 5, 0xFFE0D8E4);
                g.drawString(font, s.text(), sx + sw - font.width(s.text()) - 16, row + 5, 0xFFFF7080);
                g.drawString(font, s == dropdown ? "-" : "+", sx + sw - 10, row + 5, 0xFF807884);
                row += 21;
                if (s == dropdown) {
                    int count = Math.max(1, (int) Math.ceil(drop * s.options.length));
                    for (int i = 0; i < count; i++, row += 15) {
                        Draw.round(g, sx + 10, row, sw - 10, 14, 4, i == (int) s.value ? 0xFFB01C30 : in(mx, my, sx + 10, row, sw - 10, 14) ? 0xFF3A2430 : 0xFF17121A);
                        boolean swatch = s.name.equals("Color") || s.name.equals("Fog") || s.name.equals("Sky");
                        if (swatch) Draw.round(g, sx + 15, row + 3, 8, 8, 4, 0xFF000000 | Visuals.palette(s.options[i]));
                        g.drawString(font, s.options[i], sx + (swatch ? 28 : 16), row + 3, 0xFFFFFFFF);
                    }
                }
            }
        }
        Draw.round(g, sx, row, sw, 18, 5, in(mx, my, sx, row, sw, 18) ? 0xFF2E2434 : 0xFF1C1620);
        g.drawString(font, binding ? "Нажми клавишу..." : "Bind: " + (shown.key < 0 ? "none" : keyName(shown.key)), sx + 7, row + 5, 0xFFFFFFFF);
    }

    private static String keyName(int key) {
        return InputConstants.Type.KEYSYM.getOrCreate(key).getDisplayName().getString();
    }

    private void toggle(Module m) {
        m.enabled = !m.enabled;
        if (m.name.equals("ToggleSprint") && !m.enabled) minecraft.options.keySprint.setDown(false);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int x = left(), y = top();
        int dx = x + W / 2 - 105, dy = y + H + 6;
        if (in(mx, my, dx + 4, dy + 3, 66, 18)) { minecraft.setScreen(new Waypoints.ListScreen()); return true; }
        if (in(mx, my, dx + 72, dy + 3, 66, 18)) { minecraft.setScreen(new ChatScreen("")); return true; }
        if (in(mx, my, dx + 140, dy + 3, 66, 18)) { onClose(); return true; }
        for (int i = 0; i < TABS.length; i++)
            if (in(mx, my, tabX(i) - 4, y + 8, font.width(TABS[i]) + 8, 22)) {
                tab = TABS[i]; page = 0; scroll = scrollTo = 0; selected = null; dropdown = null; binding = false;
                return true;
            }
        if (!in(mx, my, x, y + 36, W, H - 42)) return false;
        if (selected == null) {
            List<Module> list = modules();
            for (int i = 0; i < list.size(); i++) {
                Module m = list.get(i);
                int bx = x + 10 + i % 2 * (CARD + 4), by = y + 40 + i / 2 * ROW - (int) scroll;
                if (!in(mx, my, bx, by, CARD, ROW - 4)) continue;
                if (button == 1 || in(mx, my, bx + CARD - 58, by, 20, ROW - 4)) {
                    selected = shown = m; dropdown = null; binding = false; setScroll = setScrollTo = 0;
                } else toggle(m);
                return true;
            }
            return false;
        }
        if (button == 1 || in(mx, my, x + 12, y + 38, 46, 16)) { selected = null; dropdown = null; binding = false; return true; }
        int sx = x + 90, sw = 240, row = y + 70 - (int) setScroll;
        for (Module.Setting s : selected.settings) {
            if (s.options == null) {
                if (in(mx, my, sx - 5, row + 8, sw + 10, 15)) { dragging = s; s.drag((float) (mx - sx) / sw); return true; }
                row += 26;
            } else {
                if (in(mx, my, sx, row, sw, 18)) { dropdown = dropdown == s ? null : s; drop = 0; return true; }
                row += 21;
                if (s == dropdown)
                    for (int i = 0; i < s.options.length; i++, row += 15)
                        if (in(mx, my, sx + 10, row, sw - 10, 15)) { s.value = i; dropdown = null; return true; }
            }
        }
        if (in(mx, my, sx, row, sw, 18)) { binding = true; return true; }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging == null) return false;
        dragging.drag((float) (mx - left() - 90) / 240);
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = null;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        if (selected != null) setScrollTo = Math.max(0, Math.min(350, setScrollTo - (float) v * 30));
        else scrollTo = Math.max(0, Math.min(Math.max(0, (modules().size() + 1) / 2 * ROW - (H - 46)), scrollTo - (float) v * ROW));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (binding && selected != null) {
            selected.key = key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_DELETE ? -1 : key;
            selected.keyWasDown = true;
            binding = false;
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE && selected != null) { selected = null; return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void removed() { Visuals.save(); }

    @Override
    public boolean isPauseScreen() { return false; }
}
