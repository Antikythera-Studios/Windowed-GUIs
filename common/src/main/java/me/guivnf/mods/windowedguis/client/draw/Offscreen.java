package me.guivnf.mods.windowedguis.client.draw;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuFence;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderSystem;
import me.guivnf.mods.windowedguis.mixin.accessor.GameRendererAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.client.renderer.state.WindowRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;

import java.util.List;
import java.util.function.Consumer;

public final class Offscreen
{
    private static final int READABLE = GpuBuffer.USAGE_MAP_READ | GpuBuffer.USAGE_COPY_DST;
    private static final long LONGEST_WAIT_MS = 1000;
    private static final int FAR_AWAY = -10000;

    private static RenderTarget target;

    private Offscreen() {}

    public static RenderTarget target()
    {
        return target;
    }

    public static int[] draw(int width, int height, Consumer<GuiGraphicsExtractor> drawing)
    {
        Minecraft mc = Minecraft.getInstance();
        GuiRenderState state = new GuiRenderState();
        GuiGraphicsExtractor gg = new GuiGraphicsExtractor(mc, state, FAR_AWAY, FAR_AWAY);
        Frame.during(null, () -> Fade.without(() -> drawing.accept(gg)));

        GameRenderer game = mc.gameRenderer;
        WindowRenderState window = game.getGameRenderState().windowRenderState;
        int windowWidth = window.width;
        int windowHeight = window.height;
        int windowScale = window.guiScale;
        RenderTarget drawn = new TextureTarget("WindowedGUIs", width, height, true);
        RenderSystem.backupProjectionMatrix();
        try (GuiRenderer renderer = new GuiRenderer(state, mc.renderBuffers().bufferSource(), game.getSubmitNodeStorage(),
            game.getFeatureRenderDispatcher(), List.of()))
        {
            window.width = width;
            window.height = height;
            window.guiScale = 1;
            target = drawn;
            RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(drawn.getColorTexture(), 0, drawn.getDepthTexture(), 1.0);
            renderer.render(((GameRendererAccessor) game).windowedguis$getFogRenderer().getBuffer(FogRenderer.FogMode.NONE));
            return read(drawn);
        }
        finally
        {
            target = null;
            window.width = windowWidth;
            window.height = windowHeight;
            window.guiScale = windowScale;
            RenderSystem.restoreProjectionMatrix();
            drawn.destroyBuffers();
        }
    }

    private static int[] read(RenderTarget drawn)
    {
        int width = drawn.width;
        int height = drawn.height;
        int pixelSize = drawn.getColorTexture().getFormat().pixelSize();
        int[] pixels = new int[width * height];
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        try (GpuBuffer buffer = RenderSystem.getDevice().createBuffer(() -> "WindowedGUIs pixels", READABLE, (long) width * height * pixelSize))
        {
            encoder.copyTextureToBuffer(drawn.getColorTexture(), buffer, 0, () -> {}, 0);
            try (GpuFence fence = encoder.createFence())
            {
                fence.awaitCompletion(LONGEST_WAIT_MS);
            }
            try (GpuBuffer.MappedView view = encoder.mapBuffer(buffer, true, false))
            {
                for (int y = 0; y < height; y++)
                {
                    for (int x = 0; x < width; x++) pixels[y * width + x] = view.data().getInt((x + (height - 1 - y) * width) * pixelSize);
                }
            }
        }
        return pixels;
    }
}
