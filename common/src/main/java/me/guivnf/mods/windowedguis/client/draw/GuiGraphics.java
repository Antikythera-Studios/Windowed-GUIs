package me.guivnf.mods.windowedguis.client.draw;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import me.guivnf.mods.windowedguis.compat.IconRenderCompat;
import me.guivnf.mods.windowedguis.mixin.accessor.ScreenAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import me.guivnf.mods.windowedguis.client.draw.TooltipPositioner;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import com.mojang.math.Matrix4f;

import java.util.List;
import java.util.stream.Collectors;

public final class GuiGraphics
{
    private final PoseStack pose;

    public GuiGraphics(PoseStack pose)
    {
        this.pose = pose;
    }

    public PoseStack pose()
    {
        return pose;
    }

    public int guiWidth()
    {
        return Minecraft.getInstance().getWindow().getGuiScaledWidth();
    }

    public int guiHeight()
    {
        return Minecraft.getInstance().getWindow().getGuiScaledHeight();
    }

    public void setColor(float red, float green, float blue, float alpha)
    {
        RenderSystem.setShaderColor(red, green, blue, alpha);
    }

    public void drawString(Font font, String text, int x, int y, int color, boolean shadow)
    {
        if (shadow) font.drawShadow(pose, text, x, y, color);
        else font.draw(pose, text, x, y, color);
    }

    public void drawString(Font font, Component text, int x, int y, int color, boolean shadow)
    {
        if (shadow) font.drawShadow(pose, text, x, y, color);
        else font.draw(pose, text, x, y, color);
    }

    public void drawCenteredString(Font font, Component text, int x, int y, int color)
    {
        drawString(font, text, x - font.width(text) / 2, y, color, true);
    }

    public void drawCenteredString(Font font, String text, int x, int y, int color)
    {
        drawString(font, text, x - font.width(text) / 2, y, color, true);
    }

    public void blit(ResourceLocation texture, int x, int y, int u, int v, int width, int height, int textureWidth, int textureHeight)
    {
        blit(texture, x, y, width, height, u, v, width, height, textureWidth, textureHeight);
    }

    public void blit(ResourceLocation texture, int x, int y, int width, int height, float u, float v,
                     int partWidth, int partHeight, int textureWidth, int textureHeight)
    {
        float left = u / textureWidth;
        float right = (u + partWidth) / textureWidth;
        float top = v / textureHeight;
        float bottom = (v + partHeight) / textureHeight;
        RenderSystem.enableTexture();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, texture);
        Matrix4f position = pose.last().pose();
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        buffer.vertex(position, x, y + height, 0f).uv(left, bottom).endVertex();
        buffer.vertex(position, x + width, y + height, 0f).uv(right, bottom).endVertex();
        buffer.vertex(position, x + width, y, 0f).uv(right, top).endVertex();
        buffer.vertex(position, x, y, 0f).uv(left, top).endVertex();
        buffer.end();
        BufferUploader.end(buffer);
    }

    public void renderItem(ItemStack stack, int x, int y)
    {
        IconRenderCompat.renderItem(pose, stack, x, y);
    }

    public void renderItemDecorations(Font font, ItemStack stack, int x, int y)
    {
        IconRenderCompat.renderItemDecorations(pose, font, stack, x, y);
    }

    public void renderTooltip(Font font, Component text, int x, int y)
    {
        TooltipPlacement.with(TooltipPositioner.ON_SCREEN, () -> screen().renderTooltip(pose, text, x, y));
    }

    public void renderTooltip(Font font, ItemStack stack, int x, int y)
    {
        Screen screen = screen();
        TooltipPlacement.with(TooltipPositioner.ON_SCREEN, () ->
            screen.renderTooltip(pose, screen.getTooltipFromItem(stack), stack.getTooltipImage(), x, y));
    }

    public void renderComponentTooltip(Font font, List<Component> lines, int x, int y)
    {
        TooltipPlacement.with(TooltipPositioner.ON_SCREEN, () -> screen().renderComponentTooltip(pose, lines, x, y));
    }

    public void renderTooltip(Font font, List<FormattedCharSequence> lines, TooltipPositioner positioner, int x, int y)
    {
        List<ClientTooltipComponent> components = lines.stream().map(ClientTooltipComponent::create).collect(Collectors.toList());
        TooltipPlacement.with(positioner, () -> ((ScreenAccessor) screen()).windowedguis$renderTooltip(pose, components, x, y));
    }

    private static Screen screen()
    {
        return Minecraft.getInstance().screen;
    }

    public void enableScissor(int left, int top, int right, int bottom)
    {
        double scale = Minecraft.getInstance().getWindow().getGuiScale();
        int height = Minecraft.getInstance().getWindow().getHeight();
        RenderSystem.enableScissor((int) (left * scale), (int) (height - bottom * scale),
            Math.max(0, (int) ((right - left) * scale)), Math.max(0, (int) ((bottom - top) * scale)));
    }

    public void disableScissor()
    {
        RenderSystem.disableScissor();
    }

    public void flush()
    {
        Minecraft.getInstance().renderBuffers().bufferSource().endBatch();
    }
}
