package visuals.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import visuals.Extras;
import visuals.Visuals;

@Mixin(net.minecraft.client.renderer.GameRenderer.class)
public class ZoomMixin {
    private double swinoZoom = 1;
    private long swinoLast = System.nanoTime();

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void zoom(net.minecraft.client.Camera camera, float delta, boolean changing, CallbackInfoReturnable<Double> cir) {
        if (!changing) return; // не трогаем отрисовку рук
        long now = System.nanoTime();
        double dt = Math.min(0.1, (now - swinoLast) / 1e9);
        swinoLast = now;
        double target = Visuals.zooming() ? Visuals.setting("Zoom", 0) : 1;
        swinoZoom += (target - swinoZoom) * (1 - Math.exp(-Visuals.setting("Zoom", 1) * dt));
        cir.setReturnValue(cir.getReturnValue() / swinoZoom);
    }
}
