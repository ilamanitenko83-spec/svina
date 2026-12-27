package visuals;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public class Extras {
    public static int face; // 0 = обычный тотем, 1..5 = картинки

    private static class Particle {
        Vec3 pos, prev, vel; String type; long born;
    }
    private record Number(Vec3 pos, float amount, long time) { }
    private record Ghost(Vec3 pos, float yaw, float height, String type, long born) { }
    private static final List<Ghost> ghosts = new ArrayList<>();
    private static final List<Particle> particles = new ArrayList<>();
    private static final List<Number> numbers = new ArrayList<>();
    private static final Map<Integer, Float> health = new HashMap<>();
    private static final Random random = new Random();
    private static long lastHit, hurtAt;
    private static int combo, restoreSlot = -1;
    private static float lastOwnHealth;

    private static final Map<String, String[]> SHAPES = Map.of(
            "Hearts", new String[]{".##.##.", "#######", "#######", ".#####.", "..###..", "...#..."},
            "Snow", new String[]{"#..#..#", ".#.#.#.", "..###..", "#######", "..###..", ".#.#.#.", "#..#..#"},
            "Dollars", new String[]{"...#...", ".#####.", "#..#...", ".#####.", "...#..#", ".#####.", "...#..."},
            "Lightning", new String[]{"...###.", "..###..", ".###...", "######.", "..###..", ".##....", ".#....."});

    static int combo() { return System.currentTimeMillis() - lastHit < 3000 ? combo : 0; }

    static void hit(LivingEntity target) {
        long now = System.currentTimeMillis();
        combo = now - lastHit < 3000 ? combo + 1 : 1;
        lastHit = now;
        if (Visuals.on("HitParticles")) {
            Module m = Visuals.m("HitParticles");
            burst(target.position().add(0, target.getBbHeight() * 0.7, 0), m.pick("Type"), (int) m.get("Count"));
        }
    }

    private static void burst(Vec3 at, String type, int count) {
        for (int i = 0; i < count && particles.size() < 200; i++) {
            Particle p = new Particle();
            p.pos = p.prev = at;
            p.vel = new Vec3((random.nextDouble() - 0.5) * 0.25, random.nextDouble() * 0.22 + 0.08, (random.nextDouble() - 0.5) * 0.25);
            p.type = type;
            p.born = System.currentTimeMillis();
            particles.add(p);
        }
    }

    static void kill(LivingEntity dead) {
        Minecraft mc = Minecraft.getInstance();
        if (!Visuals.on("KillEffects") || mc.level == null) return;
        String effect = Visuals.option("KillEffects", 0);
        if (effect.equals("Lightning")) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(mc.level); // только на твоей стороне
            if (bolt == null) return;
            bolt.moveTo(dead.getX(), dead.getY(), dead.getZ());
            bolt.setVisualOnly(true);
            mc.level.addEntity(bolt);
        } else if (effect.equals("Soul") || effect.equals("Sink") || effect.equals("Tornado")) {
            ghosts.add(new Ghost(dead.position(), dead.yBodyRot, dead.getBbHeight(), effect, System.currentTimeMillis()));
        } else if (effect.equals("Explosion")) {
            mc.level.addParticle(net.minecraft.core.particles.ParticleTypes.EXPLOSION_EMITTER, dead.getX(), dead.getY() + 1, dead.getZ(), 0, 0, 0);
        } else burst(dead.position().add(0, 1, 0), effect, 40);
    }

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            var p = mc.player;
            if (p == null || mc.level == null) { particles.clear(); numbers.clear(); ghosts.clear(); health.clear(); lastOwnHealth = 0; return; }
            long now = System.currentTimeMillis();
            if (restoreSlot >= 0) { p.getInventory().selected = restoreSlot; restoreSlot = -1; }

            if (p.getHealth() < lastOwnHealth) hurtAt = now;
            if (lastOwnHealth > 0 && p.getHealth() <= 0) {
                var waypoints = Visuals.m("Waypoints");
                if (waypoints.enabled && waypoints.pick("DeathPoint").equals("On")) {
                    var pos = p.blockPosition();
                    Waypoints.LIST.removeIf(w -> w.name().equals("Death"));
                    Waypoints.add("Death", pos.getX(), pos.getY(), pos.getZ());
                }
            }
            lastOwnHealth = p.getHealth();

            float life = Visuals.m("HitParticles").get("Life") * 1000, gravity = Visuals.m("HitParticles").get("Gravity");
            particles.removeIf(q -> now - q.born > life);
            for (Particle q : particles) {
                q.prev = q.pos;
                Vec3 next = q.pos.add(q.vel);
                BlockPos block = BlockPos.containing(next);
                var shape = mc.level.getBlockState(block).getCollisionShape(mc.level, block);
                if (!shape.isEmpty() && next.y - block.getY() <= shape.max(net.minecraft.core.Direction.Axis.Y)) {
                    // приземлилась и лежит
                    q.pos = new Vec3(next.x, block.getY() + shape.max(net.minecraft.core.Direction.Axis.Y) + 0.02, next.z);
                    q.vel = Vec3.ZERO;
                } else {
                    q.pos = next;
                    q.vel = q.vel.scale(0.96).add(0, -0.025 * gravity, 0);
                }
            }

            numbers.removeIf(n -> now - n.time > Visuals.m("DamageIndicator").get("Time") * 1000);
            if (Visuals.on("DamageIndicator")) {
                for (var e : mc.level.getEntities(p, p.getBoundingBox().inflate(8))) {
                    if (!(e instanceof LivingEntity living) || e.isInvisible() || !p.hasLineOfSight(living)) continue;
                    Float before = health.put(e.getId(), living.getHealth());
                    if (before != null && before > living.getHealth())
                        numbers.add(new Number(e.position().add((random.nextDouble() - 0.5) * 0.6, e.getBbHeight(), (random.nextDouble() - 0.5) * 0.6), before - living.getHealth(), now));
                }
            }
        });
    }

    static void throwPotion(Minecraft mc) {
        var inv = mc.player.getInventory();
        for (int i = 0; i < 9; i++) {
            if (!inv.items.get(i).is(Items.SPLASH_POTION)) continue;
            int previous = inv.selected;
            inv.selected = i;
            mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
            restoreSlot = previous; // вернём слот на следующем тике
            return;
        }
    }

    /** эффекты поверх экрана */
    static void screen(GuiGraphics g, Minecraft mc) {
        int w = g.guiWidth(), h = g.guiHeight(), cx = w / 2, cy = h / 2;
        long now = System.currentTimeMillis();
        if (Visuals.on("ScreenFilter")) {
            Module m = Visuals.m("ScreenFilter");
            g.fill(0, 0, w, h, (int) (m.get("Tint") * 255) << 24 | m.rgb());
            edges(g, w, h, m.get("Vignette"), 0);
        }
        float since = (now - hurtAt) / 1000f;
        if (Visuals.on("DamageTint")) {
            Module m = Visuals.m("DamageTint");
            float a = 1 - since / m.get("Time");
            if (a > 0) edges(g, w, h, m.get("Power") * a * a, m.rgb());
        }
        if (Visuals.on("DamageRipple")) {
            Module m = Visuals.m("DamageRipple");
            for (int ring = 0; ring < 3; ring++) {
                float age = since * m.get("Speed") * 1.4f - ring * 0.15f;
                if (age <= 0 || age >= 1) continue;
                int color = (int) (180 * (1 - age)) << 24 | m.rgb();
                float radius = age * w * 0.6f;
                int size = (int) m.get("Width");
                for (int i = 0; i < 120; i++) {
                    double a = i * Math.PI / 60;
                    int x = cx + (int) (Math.cos(a) * radius), y = cy + (int) (Math.sin(a) * radius);
                    g.fill(x, y, x + size + 1, y + size + 1, color);
                }
            }
        }
        float marker = 1 - (now - lastHit) / 250f;
        if (Visuals.on("HitMarker") && marker > 0) {
            Module m = Visuals.m("HitMarker");
            int color = (int) (255 * marker) << 24 | m.rgb(), size = (int) m.get("Size");
            for (int i = 3; i < 3 + size; i++) {
                g.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, color);
                g.fill(cx - i, cy + i, cx - i + 1, cy + i + 1, color);
                g.fill(cx + i, cy - i, cx + i + 1, cy - i + 1, color);
                g.fill(cx - i, cy - i, cx - i + 1, cy - i + 1, color);
            }
        }
    }

    private static void edges(GuiGraphics g, int w, int h, float power, int rgb) {
        int a = (int) (Math.min(1, power) * 200) << 24 | rgb;
        g.fillGradient(0, 0, w, h / 3, a, rgb);
        g.fillGradient(0, h - h / 3, w, h, rgb, a);
    }

    static void world(Minecraft mc, WorldRenderContext ctx, PoseStack pose, MultiBufferSource.BufferSource buffers, float delta) {
        long now = System.currentTimeMillis();
        // плоские пиксельные значки, повёрнутые к камере
        var rotation = ctx.camera().rotation();
        var rv = rotation.transform(new org.joml.Vector3f(1, 0, 0));
        var uv = rotation.transform(new org.joml.Vector3f(0, 1, 0));
        Vec3 right = new Vec3(rv.x, rv.y, rv.z), up = new Vec3(uv.x, uv.y, uv.z);
        Module settings = Visuals.m("HitParticles");
        for (Particle p : particles) {
            String[] shape = SHAPES.get(p.type);
            float fade = Math.max(0, Math.min(1, (settings.get("Life") * 1000 - (now - p.born)) / 500f));
            int rgb = p.type.equals("Hearts") ? 0xFF3050 : p.type.equals("Snow") ? 0xE0F4FF : p.type.equals("Dollars") ? 0x40E060 : 0xFFE030;
            if (p.type.equals("Hearts") && !settings.pick("Color").equals("Red")) rgb = settings.rgb();
            int argb = (int) (240 * fade) << 24 | rgb;
            double px = 0.025 * settings.get("Size");
            Vec3 center = p.prev.lerp(p.pos, delta).add(0, shape.length * px / 2, 0);
            for (int row = 0; row < shape.length; row++) for (int col = 0; col < 7; col++) {
                if (shape[row].charAt(col) != '#') continue;
                Vec3 a = center.add(right.scale((col - 3.5) * px)).add(up.scale((shape.length / 2.0 - row) * px));
                Vec3 b = a.add(right.scale(px));
                World.quad(a, b, b.subtract(up.scale(px)), a.subtract(up.scale(px)), argb, argb);
            }
        }
        if (Visuals.on("Aura") && !mc.options.getCameraType().isFirstPerson()) {
            Module m = Visuals.m("Aura");
            Vec3 base = mc.player.getPosition(delta);
            int count = (int) m.get("Count");
            for (int k = 0; k < count; k++) for (int i = 0; i < 24; i++) {
                double a = now / 500.0 + k * Math.PI * 2 / count - i * 0.09;
                double y = 0.9 + Math.sin(a * 0.7 + k) * 0.7;
                Vec3 p = World.ring(base.add(0, y, 0), m.get("Radius"), a);
                double s = 0.07 * (1 - i / 26.0);
                int argb = (150 - i * 6) << 24 | m.rgb();
                World.quad(p.add(right.scale(-s)), p.add(up.scale(-s)), p.add(right.scale(s)), p.add(up.scale(s)), argb, argb);
            }
        }
        ghosts.removeIf(gh -> now - gh.born > 2500);
        for (Ghost gh : ghosts) ghost(gh, (now - gh.born) / 2500f);
        items(mc, pose, buffers, delta, rotation, right, up);
        Module damage = Visuals.m("DamageIndicator");
        for (Number n : numbers) {
            float age = (now - n.time) / (damage.get("Time") * 1000);
            int alpha = Math.max(5, (int) (255 * (1 - age * age)));
            String text = String.format("-%.1f", n.amount);
            float scale = 0.025f * damage.get("Size") * (n.amount >= 8 ? 1.5f : 1);
            pose.pushPose();
            pose.translate(n.pos.x, n.pos.y + age * 0.8, n.pos.z);
            pose.mulPose(rotation);
            pose.scale(scale, -scale, scale);
            mc.font.drawInBatch(text, -mc.font.width(text) / 2f, 0, alpha << 24 | damage.rgb(), true, pose.last().pose(), buffers,
                    Font.DisplayMode.NORMAL, 0, 15728880);
            pose.popPose();
        }
    }

    /** силуэт из блоков: душа взлетает, тело проваливается, вихрь */
    private static void ghost(Ghost gh, float age) {
        int rgb = Visuals.m("KillEffects").rgb();
        float scale = gh.height / 1.8f;
        if (gh.type.equals("Tornado")) {
            for (int i = 0; i < 90; i++) {
                double f = i / 90.0, a = age * 18 + i * 0.55;
                Vec3 p = World.ring(gh.pos.add(0, f * 3 * Math.min(1, age * 2), 0), 0.25 + f * 0.9, a);
                int argb = (int) (220 * (1 - age)) << 24 | rgb;
                World.quad(p, p.add(0, 0.09, 0), World.ring(gh.pos.add(0, f * 3 * Math.min(1, age * 2) + 0.09, 0), 0.25 + f * 0.9, a + 0.3),
                        World.ring(gh.pos.add(0, f * 3 * Math.min(1, age * 2), 0), 0.25 + f * 0.9, a + 0.3), argb, argb);
            }
            return;
        }
        boolean soul = gh.type.equals("Soul");
        double lift = soul ? age * age * 4 + age : -age * 2.3 * scale;
        int alpha = (int) ((soul ? 170 * (1 - age) : 230 * Math.min(1, (1 - age) * 3)));
        int argb = alpha << 24 | (soul ? rgb : 0x301014);
        Vec3 base = gh.pos.add(0, lift, 0);
        double yaw = Math.toRadians(gh.yaw);
        Vec3 side = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
        cube(base, side, 0, 1.55, 0.25, 0.25, argb, scale);   // голова
        cube(base, side, 0, 1.0, 0.25, 0.3, argb, scale);     // тело
        cube(base, side, -0.37, 1.0, 0.11, 0.3, argb, scale); // руки
        cube(base, side, 0.37, 1.0, 0.11, 0.3, argb, scale);
        cube(base, side, -0.13, 0.33, 0.11, 0.33, argb, scale); // ноги
        cube(base, side, 0.13, 0.33, 0.11, 0.33, argb, scale);
        if (soul) for (int i = 0; i < 24; i++) { // нимб
            double a = i * Math.PI / 12, b = (i + 1) * Math.PI / 12;
            Vec3 c = base.add(0, 2.05 * scale, 0);
            World.quad(World.ring(c, 0.25, a), World.ring(c, 0.25, b), World.ring(c, 0.32, b), World.ring(c, 0.32, a), alpha << 24 | 0xFFE860, alpha << 24 | 0xFFE860);
        }
    }

    private static void cube(Vec3 base, Vec3 side, double offset, double y, double hw, double hh, int argb, float k) {
        Vec3 c = base.add(side.scale(offset * k)).add(0, y * k, 0);
        Vec3 x = side.scale(hw * k), z = new Vec3(-side.z, 0, side.x).scale(Math.min(hw, 0.14) * k), h = new Vec3(0, hh * k, 0);
        Vec3[] v = {c.subtract(x).subtract(z), c.add(x).subtract(z), c.add(x).add(z), c.subtract(x).add(z)};
        for (int i = 0; i < 4; i++) {
            Vec3 a = v[i], b = v[(i + 1) % 4];
            World.quad(a.subtract(h), b.subtract(h), b.add(h), a.add(h), argb, argb);
        }
        World.quad(v[0].add(h), v[1].add(h), v[2].add(h), v[3].add(h), argb, argb);
    }

    private static void items(Minecraft mc, PoseStack pose, MultiBufferSource.BufferSource buffers, float delta,
                              org.joml.Quaternionf rotation, Vec3 right, Vec3 up) {
        boolean glow = Visuals.on("ItemGlow"), tags = Visuals.on("ItemNameTags");
        if (!glow && !tags) return;
        Module g = Visuals.m("ItemGlow"), t = Visuals.m("ItemNameTags");
        List<net.minecraft.world.entity.item.ItemEntity> found = mc.level.getEntitiesOfClass(
                net.minecraft.world.entity.item.ItemEntity.class, mc.player.getBoundingBox().inflate(32), mc.player::hasLineOfSight);
        if (found.size() > 40) found = found.subList(0, 40);
        if (glow) for (var item : found) { // сначала всё свечение, потом текст
            Vec3 c = item.getPosition(delta).add(0, 0.18, 0);
            double r = g.get("Radius");
            int inner = (int) (150 * g.get("Power")) << 24 | g.rgb(), outer = g.rgb();
            for (int i = 0; i < 20; i++) {
                double a = i * Math.PI / 10, b = (i + 1) * Math.PI / 10;
                World.quad(c, c, c.add(right.scale(Math.cos(b) * r)).add(up.scale(Math.sin(b) * r)),
                        c.add(right.scale(Math.cos(a) * r)).add(up.scale(Math.sin(a) * r)), inner, outer);
            }
        }
        if (tags) for (var item : found) {
            if (mc.player.distanceTo(item) > t.get("Range")) continue;
            var stack = item.getItem();
            net.minecraft.network.chat.MutableComponent text = stack.getHoverName().copy();
            if (stack.getCount() > 1) text.append(" x" + stack.getCount());
            if (t.pick("Font").equals("Bold")) text.withStyle(net.minecraft.ChatFormatting.BOLD);
            Vec3 at = item.getPosition(delta).add(0, 0.65, 0);
            float k = 0.022f * t.get("Size");
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(rotation);
            pose.scale(k, -k, k);
            mc.font.drawInBatch(text, -mc.font.width(text) / 2f, 0, 0xFF000000 | t.rgb(), t.pick("Font").equals("Shadow"), pose.last().pose(), buffers,
                    Font.DisplayMode.NORMAL, (int) (t.get("Background") * 255) << 24, 15728880);
            pose.popPose();
        }
    }
}
