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

@Mixin(net.minecraft.client.sounds.SoundEngine.class)
public class SoundMixin {
    @Inject(method = "play", at = @At("HEAD"), cancellable = true)
    private void muteVanillaHit(net.minecraft.client.resources.sounds.SoundInstance sound, CallbackInfo ci) {
        if (Visuals.on("HitSound") && sound.getLocation().getPath().startsWith("entity.player.attack.")) ci.cancel();
    }
}
