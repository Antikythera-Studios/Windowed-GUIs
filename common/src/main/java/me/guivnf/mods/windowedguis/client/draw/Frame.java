package me.guivnf.mods.windowedguis.client.draw;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.pip.GuiBannerResultRenderState;
import net.minecraft.client.renderer.state.gui.pip.GuiBookModelRenderState;
import net.minecraft.client.renderer.state.gui.pip.GuiEntityRenderState;
import net.minecraft.client.renderer.state.gui.pip.GuiSignRenderState;
import net.minecraft.client.renderer.state.gui.pip.GuiSkinRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;

import java.util.IdentityHashMap;
import java.util.Map;

public final class Frame
{
    private static final Map<Object, Matrix3x2f> DRAWN_LATER = new IdentityHashMap<>();
    private static Matrix3x2f current;

    private Frame() {}

    public static void during(Matrix3x2fc frame, Runnable drawing)
    {
        Matrix3x2f outer = current;
        current = frame == null ? null : new Matrix3x2f(frame);
        try
        {
            drawing.run();
        }
        finally
        {
            current = outer;
        }
    }

    public static PictureInPictureRenderState place(PictureInPictureRenderState picture)
    {
        if (current == null) return picture;
        int x0 = Math.round(picture.x0() * current.m00 + current.m20);
        int y0 = Math.round(picture.y0() * current.m11 + current.m21);
        int x1 = Math.round(picture.x1() * current.m00 + current.m20);
        int y1 = Math.round(picture.y1() * current.m11 + current.m21);
        float scale = picture.scale() * current.m11;
        ScreenRectangle scissor = picture.scissorArea();
        return switch (picture)
        {
            case GuiEntityRenderState entity -> new GuiEntityRenderState(entity.renderState(), entity.translation(), entity.rotation(),
                entity.overrideCameraAngle(), x0, y0, x1, y1, scale, scissor);
            case GuiSkinRenderState skin -> new GuiSkinRenderState(skin.playerModel(), skin.texture(), skin.rotationX(), skin.rotationY(),
                skin.pivotY(), x0, y0, x1, y1, scale, scissor);
            case GuiBookModelRenderState book -> new GuiBookModelRenderState(book.bookModel(), book.texture(), book.open(), book.flip(),
                x0, y0, x1, y1, scale, scissor);
            case GuiSignRenderState sign -> new GuiSignRenderState(sign.signModel(), sign.woodType(), x0, y0, x1, y1, scale, scissor);
            case GuiBannerResultRenderState banner -> remember(new GuiBannerResultRenderState(banner.flag(), banner.baseColor(),
                banner.resultBannerPatterns(), banner.x0(), banner.y0(), banner.x1(), banner.y1(), scissor,
                PictureInPictureRenderState.getBounds(x0, y0, x1, y1, scissor)));
            default -> picture;
        };
    }

    private static PictureInPictureRenderState remember(PictureInPictureRenderState picture)
    {
        DRAWN_LATER.put(picture, current);
        return picture;
    }

    public static BlitRenderState place(BlitRenderState blit, Object source)
    {
        Matrix3x2f frame = DRAWN_LATER.get(source);
        if (frame == null) return blit;
        return new BlitRenderState(blit.pipeline(), blit.textureSetup(), frame, blit.x0(), blit.y0(), blit.x1(), blit.y1(),
            blit.u0(), blit.u1(), blit.v0(), blit.v1(), blit.color(), blit.scissorArea());
    }

    public static void forgetAll()
    {
        DRAWN_LATER.clear();
    }
}
