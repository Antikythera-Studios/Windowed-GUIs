package me.guivnf.mods.windowedguis.client.window;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import me.guivnf.mods.windowedguis.client.draw.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import com.mojang.math.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

import java.util.List;

final class PeekView
{
    private static final float FADE_MS = 120f;
    private static final float WORLD_STRENGTH = 0.88f;

    private final SavedPixels world = new SavedPixels();
    private boolean held;
    private float amount;
    private long lastFrameMs;

    void setHeld(boolean value)
    {
        held = value;
    }

    boolean isVisible()
    {
        return amount > 0f;
    }

    boolean isActive()
    {
        return held;
    }

    void captureWorld(GuiGraphics gg)
    {
        long now = Util.getMillis();
        float step = Math.min(1f, (now - lastFrameMs) / FADE_MS);
        lastFrameMs = now;
        amount = Mth.clamp(amount + (held ? step : -step), 0f, 1f);
        if (amount == 0f)
        {
            world.release();
            return;
        }
        gg.flush();
        world.save(List.of(PixelArea.of(new Area(0, 0, gg.guiWidth(), gg.guiHeight()))));
    }

    void renderWorld(GuiGraphics gg, int width, int height)
    {
        if (amount == 0f) return;
        gg.flush();
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.CONSTANT_ALPHA, GlStateManager.DestFactor.ONE_MINUS_CONSTANT_ALPHA);
        GL14.glBlendColor(0f, 0f, 0f, amount * WORLD_STRENGTH);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, world.texture());
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        Matrix4f pose = gg.pose().last().pose();
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        buffer.vertex(pose, 0f, height, 0f).uv(0f, 0f).endVertex();
        buffer.vertex(pose, width, height, 0f).uv(1f, 0f).endVertex();
        buffer.vertex(pose, width, 0f, 0f).uv(1f, 1f).endVertex();
        buffer.vertex(pose, 0f, 0f, 0f).uv(0f, 1f).endVertex();
        buffer.end();
        BufferUploader.end(buffer);
        GL14.glBlendColor(0f, 0f, 0f, 0f);
        RenderSystem.defaultBlendFunc();
    }

    void release()
    {
        amount = 0f;
        world.release();
    }
}
