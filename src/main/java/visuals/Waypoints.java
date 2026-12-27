package visuals;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

public class Waypoints {
    record Point(String name, String world, int x, int y, int z) { }
    static final List<Point> LIST = new ArrayList<>();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("myvisuals-waypoints.txt");

    /** метки разделены по серверам и мирам */
    private static String here() {
        Minecraft mc = Minecraft.getInstance();
        String server = mc.getCurrentServer() != null ? mc.getCurrentServer().ip
                : mc.getSingleplayerServer() != null ? mc.getSingleplayerServer().getWorldData().getLevelName() : "world";
        return server.replace(';', '_') + "/" + mc.level.dimension().location();
    }

    static void load() {
        try {
            if (!Files.exists(FILE)) return;
            for (String line : Files.readAllLines(FILE, StandardCharsets.UTF_8)) {
                String[] a = line.split(";");
                if (a.length == 5) LIST.add(new Point(a[0], a[1], Integer.parseInt(a[2]), Integer.parseInt(a[3]), Integer.parseInt(a[4])));
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    static void save() {
        try {
            Files.write(FILE, LIST.stream().map(p -> p.name + ";" + p.world + ";" + p.x + ";" + p.y + ";" + p.z).toList(), StandardCharsets.UTF_8);
        } catch (Exception e) { e.printStackTrace(); }
    }

    static void list(GuiGraphics g, Minecraft mc) {
        int y = 4;
        String here = here();
        for (Point p : LIST) {
            if (!p.world.equals(here)) continue;
            int dist = (int) Math.sqrt(mc.player.distanceToSqr(p.x + 0.5, p.y, p.z + 0.5));
            String text = p.name + "  " + dist + " blocks";
            g.drawString(mc.font, text, g.guiWidth() - mc.font.width(text) - 4, y, 0xFF000000 | Visuals.m("Waypoints").rgb());
            y += 11;
        }
    }

    static void world(Minecraft mc, WorldRenderContext ctx, PoseStack pose, MultiBufferSource.BufferSource buffers) {
        Vec3 cam = ctx.camera().getPosition();
        String id = here();
        List<Point> here = LIST.stream().filter(p -> p.world.equals(id)).toList();
        for (Point p : here) World.beam(new Vec3(p.x + 0.5, p.y, p.z + 0.5), Visuals.m("Waypoints").rgb());
        for (Point p : here) {
            Vec3 to = new Vec3(p.x + 0.5, p.y + 2, p.z + 0.5).subtract(cam);
            double dist = to.length();
            Vec3 at = cam.add(dist > 16 ? to.scale(16 / dist) : to);
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(ctx.camera().rotation());
            pose.scale(0.025f, -0.025f, 0.025f);
            String label = p.name + " [" + (int) new Vec3(p.x + 0.5, p.y, p.z + 0.5).distanceTo(mc.player.position()) + "]";
            mc.font.drawInBatch(label, -mc.font.width(label) / 2f, 0, 0xFFFFFFFF, false, pose.last().pose(), buffers,
                    Font.DisplayMode.SEE_THROUGH, 0x80000000, 15728880);
            pose.popPose();
        }
    }

    static void add(String name, int x, int y, int z) {
        LIST.add(new Point(name, here(), x, y, z));
        save();
    }

    /** список меток: добавить, переименовать, удалить */
    static class ListScreen extends Screen {
        private int editing = -1, scroll;
        private EditBox box;
        ListScreen() { super(Component.literal("Waypoints")); }

        @Override
        protected void init() {
            int left = width / 2 - 140;
            box = new EditBox(font, left, 40, 190, 18, Component.literal("Name"));
            box.setMaxLength(32);
            addRenderableWidget(box);
            setInitialFocus(box);
            button(editing < 0 ? "Add here" : "Rename", left + 195, 40, 85, () -> {
                String name = box.getValue().replace(';', ' ').trim();
                if (name.isEmpty()) name = "Point " + (LIST.size() + 1);
                if (editing < 0) {
                    var p = minecraft.player.blockPosition();
                    Waypoints.add(name, p.getX(), p.getY(), p.getZ());
                } else {
                    Point o = LIST.get(editing);
                    LIST.set(editing, new Point(name, o.world, o.x, o.y, o.z));
                    editing = -1;
                    save();
                }
                rebuildWidgets();
            });
            int y = 66;
            for (int i = scroll; i < LIST.size() && y < height - 30; i++, y += 22) {
                int index = i;
                Point p = LIST.get(i);
                button("Edit", left + 195, y, 40, () -> { editing = index; rebuildWidgets(); box.setValue(LIST.get(index).name); });
                button("Delete", left + 238, y, 42, () -> { LIST.remove(index); editing = -1; save(); rebuildWidgets(); });
            }
        }

        private void button(String text, int x, int y, int w, Runnable r) {
            addRenderableWidget(net.minecraft.client.gui.components.Button.builder(Component.literal(text), b -> r.run()).bounds(x, y, w, 18).build());
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float delta) {
            super.render(g, mx, my, delta);
            int left = width / 2 - 140, y = 71;
            g.drawCenteredString(font, "WAYPOINTS", width / 2, 24, 0xFFFF4050);
            for (int i = scroll; i < LIST.size() && y < height - 25; i++, y += 22) {
                Point p = LIST.get(i);
                String dist = p.world.equals(here()) ? (int) Math.sqrt(minecraft.player.distanceToSqr(p.x + 0.5, p.y, p.z + 0.5)) + " blocks" : "other world";
                g.drawString(font, font.plainSubstrByWidth(p.name, 115), left, y, 0xFFFFFFFF);
                g.drawString(font, dist, left + 120, y, 0xFFFF9098);
            }
        }

        @Override
        public boolean mouseScrolled(double mx, double my, double h, double v) {
            scroll = Math.max(0, Math.min(Math.max(0, LIST.size() - 1), scroll - (int) Math.signum(v)));
            rebuildWidgets();
            return true;
        }

        @Override
        public boolean isPauseScreen() { return false; }
    }
}
