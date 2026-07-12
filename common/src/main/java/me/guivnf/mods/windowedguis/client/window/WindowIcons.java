package me.guivnf.mods.windowedguis.client.window;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import me.guivnf.mods.windowedguis.WindowedGuisMod;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;

public final class WindowIcons
{
    public static final int SRC = 7;
    public static final int SHEET_W = 28;
    public static final int SHEET_H = 14;

    public static final ResourceLocation SHEET =
        new ResourceLocation(WindowedGuisMod.MOD_ID, "textures/gui/buttons.png");

    public static final ResourceLocation TAB =
        new ResourceLocation(WindowedGuisMod.MOD_ID, "textures/gui/tab.png");
    public static final int TAB_TEX_W = 28;
    public static final int TAB_TEX_H = 16;
    public static final int TAB_CAP = 7;
    public static final int TAB_MID_SRC_W = TAB_TEX_W - 2 * TAB_CAP;

    public static final ResourceLocation CHROME_NUB =
        new ResourceLocation(WindowedGuisMod.MOD_ID, "textures/gui/chrome_nub.png");
    public static final int CHROME_NUB_TEX_W = 64;
    public static final int CHROME_NUB_TEX_H = 32;
    public static final int CHROME_NUB_W     = 37;
    public static final int CHROME_NUB_H     = 15;
    public static final int CHROME_NUB_FLOATING_V = 0;
    public static final int CHROME_NUB_MERGED_V   = 16;

    public enum Glyph
    {
        OPTIONS(0),
        PIN(1),
        CLOSE(2),
        MINIMIZE(3);

        public final int col;
        Glyph(int col) { this.col = col; }
    }

    public static final ResourceLocation COORD_ARROWS =
        new ResourceLocation(WindowedGuisMod.MOD_ID, "textures/gui/coord_arrows.png");
    public static final int COORD_ARROWS_W = 32;
    public static final int COORD_ARROWS_H = 22;
    public static final int COORD_ARROW_W  = 8;
    public static final int COORD_ARROW_H  = 11;

    public enum Arrow
    {
        LEFT(0), RIGHT(1), UP(2), DOWN(3);
        public final int col;
        Arrow(int col) { this.col = col; }
    }

    public static final ResourceLocation GEAR =
        new ResourceLocation(WindowedGuisMod.MOD_ID, "textures/gui/gear.png");
    public static final int GEAR_TEX_W = 16;
    public static final int GEAR_TEX_H = 32;
    public static final int GEAR_TILE  = 16;

    public static void drawGear(PoseStack ps, int x, int y, int size, boolean hover)
    {
        int v = hover ? GEAR_TILE : 0;
        com.mojang.blaze3d.systems.RenderSystem.setShader(
            net.minecraft.client.renderer.GameRenderer::getPositionTexShader);
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(0, GEAR);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        GuiComponent.blit(ps, x, y, size, size,
            0f, (float) v, GEAR_TILE, GEAR_TILE, GEAR_TEX_W, GEAR_TEX_H);
    }

    public static void drawCoordArrow(PoseStack ps, Arrow a, int x, int y, boolean hover)
    {
        int u = a.col * COORD_ARROW_W;
        int v = hover ? COORD_ARROW_H : 0;
        com.mojang.blaze3d.systems.RenderSystem.setShader(
            net.minecraft.client.renderer.GameRenderer::getPositionTexShader);
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(0, COORD_ARROWS);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        GuiComponent.blit(ps, x, y, COORD_ARROW_W, COORD_ARROW_H,
            (float) u, (float) v,
            COORD_ARROW_W, COORD_ARROW_H,
            COORD_ARROWS_W, COORD_ARROWS_H);
    }

    public static final Glyph CLOSE = Glyph.CLOSE;
    public static final Glyph OPTIONS = Glyph.OPTIONS;
    public static final Glyph MINIMIZE = Glyph.MINIMIZE;
    public static final Glyph PIN = Glyph.PIN;

    private WindowIcons() {}

    public static void draw(PoseStack ps, Glyph g,
                            int x, int y, int w, int h, boolean hover)
    {
        int u = g.col * SRC;
        int v = hover ? SRC : 0;
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.setShaderTexture(0, SHEET);
        RenderSystem.enableBlend();
        GuiComponent.blit(ps, x, y, w, h, (float) u, (float) v, SRC, SRC, SHEET_W, SHEET_H);
    }

    public static void drawTab(PoseStack ps, int x, int y, int w, int h,
                               boolean leftCap, boolean rightCap)
    {
        drawTab(ps, x, y, w, h, leftCap, rightCap, 0xFFFFFFFF);
    }

    public static void drawTab(PoseStack ps, int x, int y, int w, int h,
                               boolean leftCap, boolean rightCap, int tintColor)
    {
        if (w <= 0 || h <= 0) return;
        int leftW = leftCap ? Math.min(TAB_CAP, w / 2) : 0;
        int rightW = rightCap ? Math.min(TAB_CAP, Math.max(0, w - leftW)) : 0;
        int midW = Math.max(0, w - leftW - rightW);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        float r = ((tintColor >> 16) & 0xFF) / 255f;
        float g = ((tintColor >> 8)  & 0xFF) / 255f;
        float b = ( tintColor        & 0xFF) / 255f;
        RenderSystem.setShaderColor(r, g, b, 1f);
        RenderSystem.setShaderTexture(0, TAB);
        RenderSystem.enableBlend();
        if (leftW > 0)
        {
            GuiComponent.blit(ps, x, y, leftW, h,
                0f, 0f, leftW, TAB_TEX_H, TAB_TEX_W, TAB_TEX_H);
        }
        if (midW > 0)
        {
            GuiComponent.blit(ps, x + leftW, y, midW, h,
                (float) TAB_CAP, 0f, TAB_MID_SRC_W, TAB_TEX_H, TAB_TEX_W, TAB_TEX_H);
        }
        if (rightW > 0)
        {
            GuiComponent.blit(ps, x + leftW + midW, y, rightW, h,
                (float) (TAB_TEX_W - rightW), 0f, rightW, TAB_TEX_H, TAB_TEX_W, TAB_TEX_H);
        }
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    }

    public static void drawTab(PoseStack ps, int x, int y, int w, int h)
    {
        drawTab(ps, x, y, w, h, true, true);
    }
}
