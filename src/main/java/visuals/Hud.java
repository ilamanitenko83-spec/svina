package visuals;

import java.util.ArrayDeque;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

public class Hud {
    private static float healthAnim = 1;
    private static Module dragging;
    private static double grabX, grabY;
    private static final ArrayDeque<Long> left = new ArrayDeque<>(), right = new ArrayDeque<>();
    private static boolean wasLeft, wasRight;

    static void register() {
        HudRenderCallback.EVENT.register((g, delta) -> render(g));
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof ChatScreen)) return;
            dragging = null;
            ScreenMouseEvents.allowMouseClick(screen).register((s, mx, my, button) -> {
                if (button != 0) return true;
                for (Module m : Visuals.MODULES.values()) {
                    if (!m.hud || !m.enabled) continue;
                    int x = (int) (m.x * s.width), y = (int) (m.y * s.height);
                    if (mx >= x && mx < x + m.width * m.scale && my >= y && my < y + m.height * m.scale) {
                        dragging = m; grabX = mx - x; grabY = my - y;
                        return false;
                    }
                }
                return true;
            });
            ScreenMouseEvents.allowMouseScroll(screen).register((s, mx, my, horizontal, vertical) -> {
                for (Module m : Visuals.MODULES.values()) {
                    if (!m.hud || !m.enabled) continue;
                    int x = (int) (m.x * s.width), y = (int) (m.y * s.height);
                    if (mx >= x && mx < x + m.width * m.scale && my >= y && my < y + m.height * m.scale) {
                        m.scale = Math.max(0.5f, Math.min(2.5f, m.scale + (float) Math.signum(vertical) * 0.1f));
                        Visuals.save();
                        return false;
                    }
                }
                return true;
            });
            ScreenEvents.afterRender(screen).register((s, g, mx, my, d) -> {
                if (dragging == null) return;
                long window = client.getWindow().getWindow();
                if (GLFW.glfwGetMouseButton(window, 0) != GLFW.GLFW_PRESS) { dragging = null; Visuals.save(); return; }
                dragging.x = (float) Math.max(0, Math.min(0.97, (mx - grabX) / s.width));
                dragging.y = (float) Math.max(0, Math.min(0.97, (my - grabY) / s.height));
            });
        });
    }

    private static int cps(ArrayDeque<Long> q) {
        long now = System.currentTimeMillis();
        while (!q.isEmpty() && now - q.peek() > 1000) q.poll();
        return q.size();
    }

    private static final long started = System.currentTimeMillis();

    private static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        Draw.frame();
        if (mc.player == null || mc.level == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()) return;
        Extras.screen(g, mc);

        boolean l = mc.screen == null && mc.options.keyAttack.isDown(), r = mc.screen == null && mc.options.keyUse.isDown();
        if (l && !wasLeft) left.add(System.currentTimeMillis());
        if (r && !wasRight) right.add(System.currentTimeMillis());
        wasLeft = l; wasRight = r;

        if (Visuals.on("Crosshair") && mc.options.getCameraType().isFirstPerson()) crosshair(g);

        for (Module m : Visuals.MODULES.values()) {
            if (!m.hud) continue;
            m.showAnim = Draw.ease(m.showAnim, m.enabled ? 1 : 0, 10);
            if (m.showAnim < 0.02f) continue;
            g.pose().pushPose();
            // плавный выезд и уезд за край
            float slide = (1 - m.showAnim) * (m.x < 0.5f ? -1 : 1) * (m.x < 0.5f ? m.x * g.guiWidth() + m.width * m.scale : (1 - m.x) * g.guiWidth());
            g.pose().translate(m.x * g.guiWidth() + slide, m.y * g.guiHeight(), 0);
            g.pose().scale(m.scale, m.scale, 1);
            element(g, mc, m);
            g.pose().popPose();
        }
        if (Visuals.on("Waypoints")) Waypoints.list(g, mc);
    }

    private static void line(GuiGraphics g, Module m, String text, int rgb) {
        m.width = Minecraft.getInstance().font.width(text) + 12;
        m.height = 16;
        Draw.panel(g, 0, 0, m.width, m.height, rgb);
        g.drawString(Minecraft.getInstance().font, text, 6, 4, 0xFFFFFFFF);
    }

    private static void key(GuiGraphics g, String text, int x, int y, int w, boolean down, int rgb) {
        float a = Draw.pressed(text.split(" ")[0], down);
        Draw.round(g, x, y, w, 18, 4, Draw.mix(0xA0140607, 0xE0000000 | rgb, a));
        g.drawCenteredString(Minecraft.getInstance().font, text, x + w / 2, y + 5, 0xFFFFFFFF);
    }

    private static void element(GuiGraphics g, Minecraft mc, Module m) {
        var p = mc.player;
        switch (m.name) {
            case "Watermark" -> line(g, m, "Swino-Visuals | " + p.getGameProfile().getName(), m.rgb());
            case "FPS" -> line(g, m, "FPS: " + mc.getFps(), 0xFF2838);
            case "Coords" -> line(g, m, "XYZ: " + p.blockPosition().toShortString(), 0xFF2838);
            case "Keystrokes" -> {
                var o = mc.options;
                int c = m.rgb();
                m.width = 62; m.height = 78;
                key(g, "W", 21, 0, 20, o.keyUp.isDown(), c);
                key(g, "A", 0, 20, 20, o.keyLeft.isDown(), c);
                key(g, "S", 21, 20, 20, o.keyDown.isDown(), c);
                key(g, "D", 42, 20, 20, o.keyRight.isDown(), c);
                key(g, "LMB " + cps(left), 0, 40, 30, o.keyAttack.isDown(), c);
                key(g, "RMB " + cps(right), 32, 40, 30, o.keyUse.isDown(), c);
                key(g, "SPACE", 0, 60, 62, o.keyJump.isDown(), c);
            }
            case "PotionHUD" -> {
                int y = 0;
                for (var e : p.getActiveEffects()) {
                    int sec = e.getDuration() / 20;
                    String time = e.isInfiniteDuration() ? "∞" : String.format("%d:%02d", sec / 60, sec % 60);
                    String name = e.getEffect().value().getDisplayName().getString() + " " + (e.getAmplifier() + 1);
                    Draw.panel(g, 0, y, 130, 24, 0xFF2838);
                    g.blit(3, y + 3, 0, 18, 18, mc.getMobEffectTextures().get(e.getEffect()));
                    g.drawString(mc.font, mc.font.plainSubstrByWidth(name, 102), 25, y + 3, 0xFFFFFFFF);
                    g.drawString(mc.font, time, 25, y + 13, 0xFFFF8088);
                    y += 28;
                }
                m.width = 130; m.height = Math.max(24, y);
            }
            case "ArmorHUD" -> {
                int x = 0;
                m.width = 80; m.height = 18;
                for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                    ItemStack s = p.getItemBySlot(slot);
                    if (!s.isEmpty()) { g.renderItem(s, x, 0); g.renderItemDecorations(mc.font, s, x, 0); }
                    x += 20;
                }
            }
            case "TargetHUD" -> {
                LivingEntity t = Combat.target;
                if (t == null && mc.screen instanceof ChatScreen) t = p; // пример для перетаскивания
                if (t == null || t != p && t.getBoundingBox().distanceToSqr(p.getEyePosition()) > Math.pow(m.get("Range"), 2)) return;
                m.width = 140; m.height = 42;
                Draw.panel(g, 0, 0, 140, 42, m.rgb());
                g.drawString(mc.font, mc.font.plainSubstrByWidth(t.getName().getString(), 110), 7, 6, 0xFFFFFFFF);
                g.drawString(mc.font, String.format("HP: %.1f / %.0f", t.getHealth(), t.getMaxHealth()), 7, 18, 0xFFFFB0B0);
                ItemStack s = t.getMainHandItem();
                if (!s.isEmpty()) g.renderItem(s, 118, 8);
                healthAnim = Draw.ease(healthAnim, Math.max(0, Math.min(1, t.getHealth() / t.getMaxHealth())), 8);
                float part = healthAnim;
                Draw.round(g, 7, 31, 126, 5, 2, 0xFF3A1217);
                g.fill(7, 31, 7 + (int) (126 * part), 36, 0xFF000000 | m.rgb());
            }
            case "Ping" -> {
                var info = mc.getConnection().getPlayerInfo(p.getUUID());
                line(g, m, "Ping: " + (info == null ? 0 : info.getLatency()) + " ms", 0xFF2838);
            }
            case "Speed" -> line(g, m, String.format("Speed: %.1f b/s", Math.hypot(p.getX() - p.xOld, p.getZ() - p.zOld) * 20), 0xFF2838);
            case "Clock" -> line(g, m, java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss")), 0xFF2838);
            case "Session" -> {
                long s = (System.currentTimeMillis() - started) / 1000;
                line(g, m, String.format("Session %d:%02d:%02d", s / 3600, s / 60 % 60, s % 60), 0xFF2838);
            }
            case "TotemCounter" -> line(g, m, "Totems: " + p.getInventory().countItem(net.minecraft.world.item.Items.TOTEM_OF_UNDYING), 0xFFD030);
            case "ArrowCounter" -> line(g, m, "Arrows: " + p.getInventory().countItem(net.minecraft.world.item.Items.ARROW), 0xFF2838);
            case "Combo" -> {
                boolean chat = mc.screen instanceof ChatScreen;
                if (Extras.combo() > 1 || chat) line(g, m, "Combo x" + Math.max(2, Extras.combo()), 0xFF8020);
            }
            case "ArmorWarning" -> {
                boolean low = mc.screen instanceof ChatScreen;
                for (ItemStack s : p.getArmorSlots()) low |= s.isDamageableItem() && s.getMaxDamage() - s.getDamageValue() < s.getMaxDamage() / 10;
                if (low) line(g, m, "Armor is breaking!", 0xFFD030);
            }
            case "LowHP" -> { if (p.getHealth() <= 6 || mc.screen instanceof ChatScreen) line(g, m, "LOW HP!", 0xFF2838); }
            default -> { }
        }
    }

    private static void crosshair(GuiGraphics g) {
        Module m = Visuals.m("Crosshair");
        int c = 0xFF000000 | m.rgb(), size = (int) m.get(1), gap = (int) m.get(2), t = (int) m.get(3);
        int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2, a = t / 2, b = t - a;
        g.fill(cx - gap - size, cy - a, cx - gap, cy + b, c);
        g.fill(cx + gap, cy - a, cx + gap + size, cy + b, c);
        g.fill(cx - a, cy - gap - size, cx + b, cy - gap, c);
        g.fill(cx - a, cy + gap, cx + b, cy + gap + size, c);
        if (m.pick(4).equals("On")) g.fill(cx - 1, cy - 1, cx + 1, cy + 1, c);
    }
}
