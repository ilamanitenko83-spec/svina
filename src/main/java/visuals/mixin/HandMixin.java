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

@Mixin(net.minecraft.client.renderer.ItemInHandRenderer.class)
public class HandMixin {
    private float swinoSwing;

    // ordinal 2 = swingProgress; для своих стилей ванильный взмах отключаем, чтобы анимации не складывались
    @org.spongepowered.asm.mixin.injection.ModifyVariable(method = "renderArmWithItem", at = @At("HEAD"), ordinal = 2, argsOnly = true)
    private float takeSwing(float swing) {
        swinoSwing = swing;
        return Visuals.on("HandCustomizer") && !Visuals.option("HandCustomizer", 8).equals("Vanilla") ? 0 : swing;
    }

    @Inject(method = "renderArmWithItem", at = @At("HEAD"))
    private void move(net.minecraft.client.player.AbstractClientPlayer player, float delta, float pitch, net.minecraft.world.InteractionHand hand,
                      float swing, net.minecraft.world.item.ItemStack stack, float equip, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        pose.pushPose();
        if (!Visuals.on("HandCustomizer")) return;
        boolean right = (hand == net.minecraft.world.InteractionHand.MAIN_HAND)
                == (player.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT);
        int base = right ? 4 : 0;
        float dir = right ? 1 : -1;
        float size = Visuals.setting("HandCustomizer", base + 3);
        pose.translate(Visuals.setting("HandCustomizer", base), Visuals.setting("HandCustomizer", base + 1), Visuals.setting("HandCustomizer", base + 2));
        pose.translate(dir * 0.56f, -0.52f, -0.72f); // точка вращения: сама рука
        pose.scale(size, size, size);
        float t = swinoSwing, power = Visuals.setting("HandCustomizer", 9);
        float wave = (float) Math.sin(Math.sqrt(t) * Math.PI) * power;
        float soft = t * t * (3 - 2 * t);
        switch (Visuals.option("HandCustomizer", 8)) {
            case "Slant" -> {
                pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(dir * 40 * wave));
                pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(dir * -25 * wave));
                pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-55 * wave));
                pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(dir * -40 * wave));
            }
            case "Spin" -> pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-360 * soft));
            case "Push" -> {
                pose.translate(dir * -0.12f * wave, 0.04f * wave, -0.3f * wave);
                pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-18 * wave));
            }
            default -> { }
        }
        pose.translate(dir * -0.56f, 0.52f, 0.72f);
    }

    @Inject(method = "renderArmWithItem", at = @At("RETURN"))
    private void restore(net.minecraft.client.player.AbstractClientPlayer player, float delta, float pitch, net.minecraft.world.InteractionHand hand,
                         float swing, net.minecraft.world.item.ItemStack stack, float equip, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        pose.popPose();
    }

    @Inject(method = "renderItem", at = @At("HEAD"), cancellable = true)
    private void totemFace(net.minecraft.world.entity.LivingEntity entity, net.minecraft.world.item.ItemStack stack,
                           net.minecraft.world.item.ItemDisplayContext context, boolean leftHand, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (!Visuals.on("TotemTroll") || Extras.face == 0 || !stack.is(net.minecraft.world.item.Items.TOTEM_OF_UNDYING)
                || entity != net.minecraft.client.Minecraft.getInstance().player) return;
        var texture = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("myvisuals", "textures/troll/face" + Extras.face + ".png");
        var vc = buffers.getBuffer(net.minecraft.client.renderer.RenderType.entityCutoutNoCull(texture));
        float r = 0.25f * Visuals.setting("TotemTroll", 0);
        float[][] corners = {{-r, -r, 0, 1}, {r, -r, 1, 1}, {r, r, 1, 0}, {-r, r, 0, 0}};
        var last = pose.last();
        for (float[] c : corners)
            vc.addVertex(last.pose(), c[0], c[1] + 0.1f, 0).setColor(255, 255, 255, 255).setUv(c[2], c[3])
                    .setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).setLight(light).setNormal(last, 0, 0, 1);
        ci.cancel();
    }
}
