package visuals;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

/** эффекты поверх готового кадра: свечение рук и motion blur */
public class Post {
    private static ShaderInstance glow;
    private static TextureTarget depthCopy, history;
    private static boolean hasHistory;

    static void register() {
        CoreShaderRegistrationCallback.EVENT.register(ctx -> ctx.register(
                ResourceLocation.fromNamespaceAndPath("myvisuals", "hand_glow"), DefaultVertexFormat.POSITION_TEX, s -> glow = s));
    }

    private static TextureTarget fit(TextureTarget t, RenderTarget main, boolean depth) {
        if (t == null) return new TextureTarget(main.width, main.height, depth, Minecraft.ON_OSX);
        if (t.width != main.width || t.height != main.height) {
            t.resize(main.width, main.height, Minecraft.ON_OSX);
            hasHistory = false;
        }
        return t;
    }

    private static void blit(RenderTarget from, RenderTarget to, int mask) {
        GlStateManager._glBindFramebuffer(36008, from.frameBufferId);
        GlStateManager._glBindFramebuffer(36009, to.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, from.width, from.height, 0, 0, to.width, to.height, mask, 9728);
    }

    private static void fullscreen() {
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        b.addVertex(-1, -1, 0).setUv(0, 0);
        b.addVertex(1, -1, 0).setUv(1, 0);
        b.addVertex(1, 1, 0).setUv(1, 1);
        b.addVertex(-1, 1, 0).setUv(0, 1);
        BufferUploader.drawWithShader(b.buildOrThrow());
    }

    public static void afterWorld() {
        Minecraft mc = Minecraft.getInstance();
        boolean hands = Visuals.on("HandGlow") && glow != null && mc.options.getCameraType().isFirstPerson() && !mc.options.hideGui;
        boolean blur = Visuals.on("MotionBlur");
        if (!blur) hasHistory = false;
        if (!hands && !blur) return;
        RenderTarget main = mc.getMainRenderTarget();

        Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorting sorting = RenderSystem.getVertexSorting();
        Matrix4fStack view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.identity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setProjectionMatrix(new Matrix4f(), VertexSorting.ORTHOGRAPHIC_Z);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        if (hands) {
            // после мира глубина очищена, поэтому в ней осталась только рука
            depthCopy = fit(depthCopy, main, true);
            blit(main, depthCopy, 256);
            main.bindWrite(false);
            Module m = Visuals.m("HandGlow");
            int c = m.rgb();
            glow.setSampler("DepthSampler", depthCopy.getDepthTextureId());
            glow.safeGetUniform("GlowColor").set((c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f);
            glow.safeGetUniform("Texel").set(1f / main.width, 1f / main.height);
            glow.safeGetUniform("Radius").set(m.get("Width") * main.height / 1080f);
            glow.safeGetUniform("Power").set(m.get("Power") * 1.6f);
            RenderSystem.setShader(() -> glow);
            fullscreen();
        }
        if (blur) {
            history = fit(history, main, false);
            main.bindWrite(false);
            if (hasHistory) {
                // сила не зависит от FPS
                float alpha = (float) Math.pow(Visuals.m("MotionBlur").get("Strength"), Draw.dt * 60);
                RenderSystem.setShader(GameRenderer::getPositionTexShader);
                RenderSystem.setShaderTexture(0, history.getColorTextureId());
                RenderSystem.setShaderColor(1, 1, 1, Math.min(0.92f, alpha));
                fullscreen();
                RenderSystem.setShaderColor(1, 1, 1, 1);
            }
            blit(main, history, 16384);
            hasHistory = true;
        }

        main.bindWrite(false);
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        view.popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setProjectionMatrix(projection, sorting);
    }
}
