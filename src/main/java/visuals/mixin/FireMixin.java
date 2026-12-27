package visuals.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import visuals.Visuals;

@Mixin(net.minecraft.client.renderer.ScreenEffectRenderer.class)
public class FireMixin {
    @Inject(method = "renderFire", at = @At("HEAD"), cancellable = true)
    private static void lower(net.minecraft.client.Minecraft mc, PoseStack pose, CallbackInfo ci) {
        float height = Visuals.on("NoFire") ? Visuals.setting("NoFire", 0) : 1;
        if (height <= 0.01f) { ci.cancel(); return; }
        pose.pushPose();
        pose.translate(0, (height - 1) * 0.5f, 0);
    }

    @Inject(method = "renderFire", at = @At("RETURN"))
    private static void restore(net.minecraft.client.Minecraft mc, PoseStack pose, CallbackInfo ci) {
        pose.popPose();
    }
}
