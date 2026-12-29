package me.guivnf.mods.windowedguis.client.window;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.util.List;

final class SavedPixels
{
    private RenderTarget copy;

    void save(List<PixelArea> areas)
    {
        if (areas.isEmpty()) return;
        int drawn = GlStateManager.getBoundFramebuffer();
        matchWindowSize();
        transfer(areas, drawn, copy.frameBufferId, drawn);
    }

    void restore(PixelArea area)
    {
        int drawn = GlStateManager.getBoundFramebuffer();
        transfer(List.of(area), copy.frameBufferId, drawn, drawn);
    }

    private void matchWindowSize()
    {
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        if (copy == null) copy = new TextureTarget(main.width, main.height, false, Minecraft.ON_OSX);
        else if (copy.width != main.width || copy.height != main.height) copy.resize(main.width, main.height, Minecraft.ON_OSX);
    }

    int texture()
    {
        return copy.getColorTextureId();
    }

    void release()
    {
        if (copy != null) copy.destroyBuffers();
        copy = null;
    }

    private void transfer(List<PixelArea> areas, int from, int to, int drawn)
    {
        GlStateManager._disableScissorTest();
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, from);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, to);
        for (PixelArea area : areas)
        {
            int left = Math.max(0, area.left());
            int right = Math.min(copy.width, area.right());
            int bottom = Math.max(0, copy.height - area.bottom());
            int top = Math.min(copy.height, copy.height - area.top());
            if (left >= right || bottom >= top) continue;
            GlStateManager._glBlitFrameBuffer(left, bottom, right, top, left, bottom, right, top,
                GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
        }
        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, drawn);
    }
}
