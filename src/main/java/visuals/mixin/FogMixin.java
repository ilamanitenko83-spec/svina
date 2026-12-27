package visuals.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import visuals.FreeLook;
import visuals.Visuals;

@Mixin(net.minecraft.client.renderer.FogRenderer.class)
public class FogMixin {
    @Inject(method = "setupFog", at = @At("TAIL"))
    private static void fog(net.minecraft.client.Camera camera, net.minecraft.client.renderer.FogRenderer.FogMode mode,
                            float far, boolean thick, float delta, CallbackInfo ci) {
        if (!Visuals.on("WorldCustomizer") || Visuals.option("WorldCustomizer", 0).equals("Vanilla")) return;
        int c = Visuals.palette(Visuals.option("WorldCustomizer", 0));
        com.mojang.blaze3d.systems.RenderSystem.setShaderFogColor((c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f);
        if (mode == net.minecraft.client.renderer.FogRenderer.FogMode.FOG_TERRAIN) {
            float end = far * Visuals.setting("WorldCustomizer", 3);
            com.mojang.blaze3d.systems.RenderSystem.setShaderFogStart(end * 0.1f);
            com.mojang.blaze3d.systems.RenderSystem.setShaderFogEnd(end);
        }
    }
}
