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

@Mixin(net.minecraft.client.renderer.entity.ItemEntityRenderer.class)
public class ItemPhysicsMixin {
    @Inject(method = "render(Lnet/minecraft/world/entity/item/ItemEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"), cancellable = true)
    private void lieDown(net.minecraft.world.entity.item.ItemEntity item, float yaw, float delta, PoseStack pose,
                         MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (!Visuals.on("ItemPhysics")) return;
        float size = Visuals.setting("ItemPhysics", 0);
        pose.pushPose();
        pose.translate(0, 0.03, 0);
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees((item.getId() * 47) % 360));
        // в воздухе кувыркается, на земле лежит плашмя
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(item.onGround() ? 90 : (item.getAge() + delta) * 18));
        pose.scale(size, size, size);
        net.minecraft.client.Minecraft.getInstance().getItemRenderer().renderStatic(item.getItem(),
                net.minecraft.world.item.ItemDisplayContext.GROUND, light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,
                pose, buffers, item.level(), item.getId());
        pose.popPose();
        ci.cancel();
    }
}
