package me.guivnf.mods.windowedguis.client.draw;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import me.guivnf.mods.windowedguis.mixin.accessor.GuiGraphicsAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;

import java.util.List;

public record SpriteElement(TextureSetup textureSetup, Matrix3x2f pose, List<Part> parts, int color,
                            ScreenRectangle scissorArea, ScreenRectangle bounds) implements GuiElementRenderState
{
    public record Part(int x, int y, int width, int height, float u0, float v0, float u1, float v1) {}

    public static void add(GuiGraphicsExtractor gg, Identifier texture, int x, int y, int width, int height, List<Part> parts, int color)
    {
        AbstractTexture image = Minecraft.getInstance().getTextureManager().getTexture(texture);
        Matrix3x2f pose = new Matrix3x2f(gg.pose());
        ScreenRectangle scissor = scissorOf(gg);
        ScreenRectangle bounds = new ScreenRectangle(x, y, width, height).transformMaxBounds(pose);
        ((GuiGraphicsAccessor) gg).windowedguis$getRenderState().addGuiElement(new SpriteElement(
            TextureSetup.singleTexture(image.getTextureView(), image.getSampler()), pose, parts, color, scissor,
            scissor == null ? bounds : scissor.intersection(bounds)));
    }

    public static ScreenRectangle scissorOf(GuiGraphicsExtractor gg)
    {
        return gg.textRenderer().defaultParameters().scissor();
    }

    @Override
    public RenderPipeline pipeline()
    {
        return RenderPipelines.GUI_TEXTURED;
    }

    @Override
    public void buildVertices(VertexConsumer vertices)
    {
        for (Part part : parts)
        {
            int right = part.x + part.width;
            int bottom = part.y + part.height;
            vertices.addVertexWith2DPose(pose, part.x, part.y).setUv(part.u0, part.v0).setColor(color);
            vertices.addVertexWith2DPose(pose, part.x, bottom).setUv(part.u0, part.v1).setColor(color);
            vertices.addVertexWith2DPose(pose, right, bottom).setUv(part.u1, part.v1).setColor(color);
            vertices.addVertexWith2DPose(pose, right, part.y).setUv(part.u1, part.v0).setColor(color);
        }
    }
}
