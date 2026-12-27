package visuals;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

public class FreeLook {
    public static boolean active;
    public static float yaw, pitch;
    private static CameraType previous;

    static void tick(Minecraft mc) {
        boolean want = Visuals.on("FreeLook") && mc.screen == null && Visuals.keyDown(Visuals.m("FreeLook").key);
        if (want && !active) {
            previous = mc.options.getCameraType();
            yaw = mc.player.getYRot();
            pitch = mc.player.getXRot();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            active = true;
        } else if (!want && active) {
            mc.options.setCameraType(previous);
            active = false;
        }
    }

    public static void turn(double dx, double dy) {
        yaw += (float) dx * 0.15f;
        pitch = Mth.clamp(pitch + (float) dy * 0.15f, -90, 90);
    }
}
