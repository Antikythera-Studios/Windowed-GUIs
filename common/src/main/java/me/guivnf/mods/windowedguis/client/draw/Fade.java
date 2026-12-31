package me.guivnf.mods.windowedguis.client.draw;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.util.ARGB;

import java.util.IdentityHashMap;
import java.util.Map;

public final class Fade
{
    private static final Map<Object, Float> DRAWN_LATER = new IdentityHashMap<>();
    private static float opacity = 1f;

    private Fade() {}

    public static void during(float amount, Runnable drawing)
    {
        float outer = opacity;
        opacity = outer * amount;
        try
        {
            drawing.run();
        }
        finally
        {
            opacity = outer;
        }
    }

    static void without(Runnable drawing)
    {
        float outer = opacity;
        opacity = 1f;
        try
        {
            drawing.run();
        }
        finally
        {
            opacity = outer;
        }
    }

    public static GuiElementRenderState apply(GuiElementRenderState element)
    {
        return opacity == 1f ? element : new FadedElement(element, opacity);
    }

    public static GuiTextRenderState apply(GuiTextRenderState text)
    {
        if (opacity == 1f) return text;
        return new GuiTextRenderState(text.font, text.text, text.pose, text.x, text.y, faded(text.color, opacity, false),
            faded(text.backgroundColor, opacity, false), text.dropShadow, false, text.scissor);
    }

    public static void remember(Object state)
    {
        if (opacity != 1f) DRAWN_LATER.put(state, opacity);
    }

    public static void forgetAll()
    {
        DRAWN_LATER.clear();
    }

    public static BlitRenderState apply(BlitRenderState blit, Object source)
    {
        Float amount = DRAWN_LATER.get(source);
        if (amount == null) return blit;
        return new BlitRenderState(blit.pipeline(), blit.textureSetup(), blit.pose(), blit.x0(), blit.y0(), blit.x1(), blit.y1(),
            blit.u0(), blit.u1(), blit.v0(), blit.v1(), faded(blit.color(), amount, isPremultiplied(blit.pipeline())),
            blit.scissorArea(), blit.bounds());
    }

    private static boolean isPremultiplied(RenderPipeline pipeline)
    {
        return pipeline == RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA;
    }

    private static int faded(int color, float amount, boolean premultiplied)
    {
        float light = premultiplied ? amount : 1f;
        return ARGB.color(Math.round(ARGB.alpha(color) * amount), Math.round(ARGB.red(color) * light),
            Math.round(ARGB.green(color) * light), Math.round(ARGB.blue(color) * light));
    }

    private record FadedElement(GuiElementRenderState original, float amount) implements GuiElementRenderState
    {
        @Override
        public void buildVertices(VertexConsumer vertices)
        {
            original.buildVertices(new FadedVertices(vertices, amount, isPremultiplied(original.pipeline())));
        }

        @Override
        public RenderPipeline pipeline()
        {
            return original.pipeline();
        }

        @Override
        public TextureSetup textureSetup()
        {
            return original.textureSetup();
        }

        @Override
        public ScreenRectangle scissorArea()
        {
            return original.scissorArea();
        }

        @Override
        public ScreenRectangle bounds()
        {
            return original.bounds();
        }
    }

    private record FadedVertices(VertexConsumer original, float amount, boolean premultiplied) implements VertexConsumer
    {
        @Override
        public VertexConsumer addVertex(float x, float y, float z)
        {
            original.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha)
        {
            return setColor(ARGB.color(alpha, red, green, blue));
        }

        @Override
        public VertexConsumer setColor(int color)
        {
            original.setColor(faded(color, amount, premultiplied));
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v)
        {
            original.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v)
        {
            original.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v)
        {
            original.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z)
        {
            original.setNormal(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setLineWidth(float width)
        {
            original.setLineWidth(width);
            return this;
        }
    }
}
