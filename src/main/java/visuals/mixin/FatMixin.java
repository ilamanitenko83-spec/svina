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

@Mixin(net.minecraft.client.renderer.entity.player.PlayerRenderer.class)
public class FatMixin {
    @Inject(method = "scale(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;F)V", at = @At("TAIL"))
    private void fat(net.minecraft.client.player.AbstractClientPlayer player, PoseStack pose, float delta, CallbackInfo ci) {
        if (player == net.minecraft.client.Minecraft.getInstance().player && Visuals.on("Fat")) {
            float belly = Visuals.setting("Fat", 0);
            pose.scale(belly, 1, belly);
        }
    }
}
