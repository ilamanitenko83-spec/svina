package visuals;

import java.util.ArrayDeque;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class World {
    private record Stamp(Vec3 pos, long time) { }
    private static final ArrayDeque<Stamp> jumps = new ArrayDeque<>(), trail = new ArrayDeque<>();
    private static boolean wasGround = true;
    private static VertexConsumer vc;
    private static Matrix4f mat;

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            var p = mc.player;
            if (p == null) { jumps.clear(); trail.clear(); return; }
            long now = System.currentTimeMillis();
            if (wasGround && !p.onGround() && p.getY() > p.yOld) jumps.add(new Stamp(new Vec3(p.xOld, p.yOld, p.zOld), now));
            wasGround = p.onGround();
            trail.add(new Stamp(p.position(), now));
            long life = (long) (Visuals.m("Trails").get("Length") * 1000);
            while (!trail.isEmpty() && now - trail.peek().time > life) trail.poll();
            while (!jumps.isEmpty() && now - jumps.peek().time > 1000) jumps.poll();
        });
        WorldRenderEvents.BLOCK_OUTLINE.register((ctx, outline) -> !Visuals.on("BlockOverlay"));
        WorldRenderEvents.AFTER_TRANSLUCENT.register(World::render);
    }

    static void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int argb1, int argb2) {
        vc.addVertex(mat, (float) a.x, (float) a.y, (float) a.z).setColor(argb1);
        vc.addVertex(mat, (float) b.x, (float) b.y, (float) b.z).setColor(argb1);
        vc.addVertex(mat, (float) c.x, (float) c.y, (float) c.z).setColor(argb2);
        vc.addVertex(mat, (float) d.x, (float) d.y, (float) d.z).setColor(argb2);
    }

    static Vec3 ring(Vec3 c, double r, double angle) { return c.add(Math.cos(angle) * r, 0, Math.sin(angle) * r); }

    private static void circle(Vec3 c, double r, double width, int argb) {
        for (int i = 0; i < 48; i++) {
            double a = i * Math.PI / 24, b = (i + 1) * Math.PI / 24;
            quad(ring(c, r, a), ring(c, r, b), ring(c, r + width, b), ring(c, r + width, a), argb, argb & 0x00FFFFFF);
        }
    }

    /** ребро коробки: тонкий прямоугольный брусок */
    private static void edge(double x1, double y1, double z1, double x2, double y2, double z2, double t, int argb) {
        AABB b = new AABB(x1, y1, z1, x2, y2, z2).inflate(t);
        Vec3 a = new Vec3(b.minX, b.minY, b.minZ), c = new Vec3(b.maxX, b.minY, b.minZ), d = new Vec3(b.maxX, b.minY, b.maxZ), e = new Vec3(b.minX, b.minY, b.maxZ);
        Vec3 up = new Vec3(0, b.maxY - b.minY, 0);
        quad(a, c, d, e, argb, argb);
        quad(a.add(up), c.add(up), d.add(up), e.add(up), argb, argb);
        quad(a, c, c.add(up), a.add(up), argb, argb);
        quad(c, d, d.add(up), c.add(up), argb, argb);
        quad(d, e, e.add(up), d.add(up), argb, argb);
        quad(e, a, a.add(up), e.add(up), argb, argb);
    }

    private static void box(AABB b, double t, int argb) {
        double[] xs = {b.minX, b.maxX}, ys = {b.minY, b.maxY}, zs = {b.minZ, b.maxZ};
        for (double y : ys) for (double z : zs) edge(b.minX, y, z, b.maxX, y, z, t, argb);
        for (double x : xs) for (double z : zs) edge(x, b.minY, z, x, b.maxY, z, t, argb);
        for (double x : xs) for (double y : ys) edge(x, y, b.minZ, x, y, b.maxZ, t, argb);
    }

    private static AABB smooth;

    private static AABB lerp(AABB a, AABB b, double t) {
        return new AABB(a.minX + (b.minX - a.minX) * t, a.minY + (b.minY - a.minY) * t, a.minZ + (b.minZ - a.minZ) * t,
                a.maxX + (b.maxX - a.maxX) * t, a.maxY + (b.maxY - a.maxY) * t, a.maxZ + (b.maxZ - a.maxZ) * t);
    }

    private static void fill(AABB b, int argb) {
        if (argb >>> 24 == 0) return;
        Vec3 a = new Vec3(b.minX, b.minY, b.minZ), c = new Vec3(b.maxX, b.minY, b.minZ), d = new Vec3(b.maxX, b.minY, b.maxZ), e = new Vec3(b.minX, b.minY, b.maxZ);
        Vec3 up = new Vec3(0, b.maxY - b.minY, 0);
        quad(a, c, d, e, argb, argb);
        quad(a.add(up), c.add(up), d.add(up), e.add(up), argb, argb);
        quad(a, c, c.add(up), a.add(up), argb, argb);
        quad(c, d, d.add(up), c.add(up), argb, argb);
        quad(d, e, e.add(up), d.add(up), argb, argb);
        quad(e, a, a.add(up), e.add(up), argb, argb);
    }

    private static void render(WorldRenderContext ctx) {
        Minecraft mc = Minecraft.getInstance();
        PoseStack pose = ctx.matrixStack();
        if (mc.player == null || pose == null || !(ctx.consumers() instanceof MultiBufferSource.BufferSource buffers)) return;
        float delta = ctx.tickCounter().getGameTimeDeltaPartialTick(false);
        Vec3 cam = ctx.camera().getPosition();
        long now = System.currentTimeMillis();
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        mat = pose.last().pose();
        vc = buffers.getBuffer(RenderType.debugQuads());

        if (Visuals.on("JumpCircles")) {
            Module m = Visuals.m("JumpCircles");
            for (Stamp s : jumps) {
                float age = Math.min(1, (now - s.time) / 1000f);
                int argb = ((int) (220 * (1 - age)) << 24) | m.rgb();
                circle(s.pos.add(0, 0.03, 0), (1 - (1 - age) * (1 - age) * (1 - age)) * m.get("Radius"), m.get("Width"), argb);
            }
        }
        if (Visuals.on("Trails") && !mc.options.getCameraType().isFirstPerson()) {
            Module m = Visuals.m("Trails");
            Stamp prev = null;
            double life = m.get(1) * 1000;
            for (Stamp s : trail) {
                if (prev != null && prev.pos.distanceTo(s.pos) < 3 && s.pos.distanceTo(mc.player.getPosition(delta)) > 0.6) {
                    int a = (int) (150 * Math.max(0, 1 - (now - s.time) / life));
                    int argb = (a << 24) | m.rgb();
                    quad(prev.pos.add(0, 0.1, 0), s.pos.add(0, 0.1, 0), s.pos.add(0, m.get("Height"), 0), prev.pos.add(0, m.get("Height"), 0), argb, argb);
                }
                prev = s;
            }
        }
        if (Visuals.on("ChinaHat") && !mc.options.getCameraType().isFirstPerson()) {
            Module m = Visuals.m("ChinaHat");
            Vec3 base = mc.player.getPosition(delta).add(0, mc.player.getBbHeight() + 0.05, 0), tip = base.add(0, m.get("Tall"), 0);
            double r = m.get(1);
            for (int i = 0; i < 40; i++) {
                double a = i * Math.PI / 20, b = (i + 1) * Math.PI / 20;
                int argb = 0x90000000 | m.rgb();
                quad(tip, tip, ring(base, r, b), ring(base, r, a), argb, argb);
            }
            circle(base, r, 0.03, 0xFF000000 | m.rgb());
        }
        LivingEntity t = Combat.target;
        if (Visuals.on("TargetESP") && t != null && t.isAlive() && t.getBoundingBox().distanceToSqr(mc.player.getEyePosition()) <= Math.pow(Visuals.m("TargetESP").get("Range"), 2)) esp(t, delta, now);
        if (Visuals.on("BlockOverlay") && mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            var pos = hit.getBlockPos();
            var shape = mc.level.getBlockState(pos).getShape(mc.level, pos);
            Module m = Visuals.m("BlockOverlay");
            if (!shape.isEmpty()) {
                AABB target = shape.bounds().move(pos).inflate(0.004);
                // плавный переезд обводки между блоками
                smooth = smooth == null || smooth.getCenter().distanceTo(target.getCenter()) > 6 ? target : lerp(smooth, target, Math.min(1, Draw.dt * 18));
                box(smooth, 0.006 * m.get("Width"), 0xFF000000 | m.rgb());
                fill(smooth, ((int) (m.get("Fill") * 255) << 24) | m.rgb());
            }
        }
        if (Visuals.on("Hitboxes")) {
            Module m = Visuals.m("Hitboxes");
            for (var e : mc.level.getEntities(mc.player, mc.player.getBoundingBox().inflate(16))) {
                if (!(e instanceof LivingEntity living) || e.isInvisible() || !mc.player.hasLineOfSight(living)) continue;
                AABB b = e.getBoundingBox().move(e.getPosition(delta).subtract(e.position()));
                box(b, 0.006 * m.get("Width"), 0xFF000000 | m.rgb());
                fill(b, ((int) (m.get("Fill") * 255) << 24) | m.rgb());
            }
        }
        Extras.world(mc, ctx, pose, buffers, delta);
        vc = buffers.getBuffer(RenderType.debugQuads());
        if (Visuals.on("Waypoints")) Waypoints.world(mc, ctx, pose, buffers);
        buffers.endBatch(RenderType.debugQuads());
        pose.popPose();
    }

    static void beam(Vec3 base, int rgb) {
        int argb = 0x90000000 | rgb;
        quad(base.add(-0.1, 0, 0), base.add(0.1, 0, 0), base.add(0.1, 64, 0), base.add(-0.1, 64, 0), argb, rgb);
        quad(base.add(0, 0, -0.1), base.add(0, 0, 0.1), base.add(0, 64, 0.1), base.add(0, 64, -0.1), argb, rgb);
    }

    private static void esp(LivingEntity t, float delta, long now) {
        Module m = Visuals.m("TargetESP");
        Vec3 pos = t.getPosition(delta);
        double time = now / 1000.0 * m.get("Speed"), r = t.getBbWidth() * 0.9 * m.get("Size"), h = t.getBbHeight();
        int argb = 0xD0000000 | m.rgb();
        switch (m.pick(0)) {
            case "Square" -> {
                // вращающийся квадрат на уровне середины цели
                Vec3 c = pos.add(0, h * (0.5 + 0.3 * Math.sin(time * 2)), 0);
                for (int i = 0; i < 4; i++) {
                    Vec3 a = ring(c, r + 0.15, time * 2 + i * Math.PI / 2), b = ring(c, r + 0.15, time * 2 + (i + 1) * Math.PI / 2);
                    quad(a, b, b.add(0, 0.07, 0), a.add(0, 0.07, 0), argb, argb);
                }
            }
            case "Circle" -> {
                double y = h * (0.5 + 0.5 * Math.sin(time * 3));
                double tail = -Math.cos(time * 3) * 0.35;
                Vec3 c = pos.add(0, y, 0);
                for (int i = 0; i < 48; i++) {
                    Vec3 a = ring(c, r, i * Math.PI / 24), b = ring(c, r, (i + 1) * Math.PI / 24);
                    quad(a, b, b.add(0, tail, 0), a.add(0, tail, 0), argb, m.rgb());
                }
            }
            case "Diamonds", "Stars", "Crown" -> {
                String style = m.pick(0);
                int count = style.equals("Crown") ? 8 : style.equals("Stars") ? 6 : 4;
                for (int i = 0; i < count; i++) {
                    double a = time * 2 + i * Math.PI * 2 / count;
                    double y = style.equals("Crown") ? h + 0.3 : h * (0.5 + 0.35 * Math.sin(time * 2 + i));
                    Vec3 c = ring(pos.add(0, y, 0), style.equals("Crown") ? r * 0.6 : r + 0.15, a);
                    Vec3 side = new Vec3(-Math.sin(a), 0, Math.cos(a)).scale(0.09), up = new Vec3(0, 0.14, 0);
                    if (style.equals("Stars")) {
                        quad(c.add(up), c.add(side.scale(0.25)), c.subtract(up), c.subtract(side.scale(0.25)), argb, argb);
                        quad(c.add(side.scale(1.6)), c.add(up.scale(0.2)), c.subtract(side.scale(1.6)), c.subtract(up.scale(0.2)), argb, argb);
                    } else if (style.equals("Crown")) {
                        quad(c.subtract(side), c.add(side), c.add(up), c.add(up), argb, argb);
                    } else {
                        quad(c.add(up), c.add(side), c.subtract(up), c.subtract(side), argb, argb);
                    }
                }
            }
            case "Helix" -> {
                for (int k = 0; k < 2; k++) for (int i = 0; i < 40; i++) {
                    double f = i / 40.0, a = time * 3 + k * Math.PI + f * Math.PI * 3, b = a + Math.PI * 3 / 40;
                    Vec3 p1 = ring(pos.add(0, h * f, 0), r, a), p2 = ring(pos.add(0, h * (f + 0.025), 0), r, b);
                    quad(p1, p2, p2.add(0, 0.06, 0), p1.add(0, 0.06, 0), argb, argb);
                }
            }
            default -> {
                for (int g = 0; g < 3; g++) for (int i = 0; i < 14; i++) {
                    double a = time * 4 + g * Math.PI * 2 / 3 - i * 0.14;
                    Vec3 c = ring(pos.add(0, h / 2 + Math.sin(a + g) * h * 0.35, 0), r + 0.1, a);
                    double s = 0.08 * (1 - i / 15.0);
                    int col = ((200 - i * 13) << 24) | m.rgb();
                    quad(c.add(-s, 0, 0), c.add(0, -s, 0), c.add(s, 0, 0), c.add(0, s, 0), col, col);
                    quad(c.add(0, 0, -s), c.add(0, -s, 0), c.add(0, 0, s), c.add(0, s, 0), col, col);
                }
            }
        }
    }
}
