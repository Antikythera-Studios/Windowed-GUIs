package me.guivnf.mods.windowedguis.compat.ftblib;

import net.minecraft.client.gui.GuiGraphics;
import me.guivnf.mods.windowedguis.compat.McCompat;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import me.guivnf.mods.windowedguis.client.window.Taskbar;
import me.guivnf.mods.windowedguis.mixin.accessor.ScreenAccessor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;

public final class FtbLibSidebarCompat
{
    private static final String CLASS_NAME =
        "dev.ftb.mods.ftblibrary.sidebar.SidebarGroupGuiButton";

    private static Class<?> ftbClass;
    private static boolean scanned;

    private static AbstractWidget global;

    private static int lastX, lastY, lastW, lastH;

    private FtbLibSidebarCompat() {}

    public static boolean isFtbPresent()
    {
        if (!scanned)
        {
            scanned = true;
            try { ftbClass = Class.forName(CLASS_NAME); }
            catch (ClassNotFoundException ignored) {}
        }
        return ftbClass != null;
    }

    private static boolean isFtbWidget(Object o)
    {
        return isFtbPresent() && ftbClass.isInstance(o);
    }

    public static void stripFromChild(Screen child)
    {
        if (!isFtbPresent()) return;
        ScreenAccessor acc = (ScreenAccessor) child;

        for (int i = acc.windowedguis$getRenderables().size() - 1; i >= 0; i--)
        {
            Object w = acc.windowedguis$getRenderables().get(i);
            if (isFtbWidget(w))
            {
                acc.windowedguis$getRenderables().remove(i);
                if (w instanceof AbstractWidget aw) global = aw;
            }
        }
        for (int i = acc.windowedguis$getChildren().size() - 1; i >= 0; i--)
        {
            GuiEventListener l = acc.windowedguis$getChildren().get(i);
            if (isFtbWidget(l))
            {
                acc.windowedguis$getChildren().remove(i);
                if (l instanceof AbstractWidget aw) global = aw;
            }
        }
        for (int i = acc.windowedguis$getNarratables().size() - 1; i >= 0; i--)
        {
            NarratableEntry n = acc.windowedguis$getNarratables().get(i);
            if (isFtbWidget(n)) acc.windowedguis$getNarratables().remove(i);
        }
    }

    public static void renderGlobal(GuiGraphics gg, int mouseX, int mouseY, float partial)
    {
        if (global == null) return;
        int offset = currentTopOffset();
        org.joml.Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        modelView.translate(0.0f, offset, 0.0f);
        RenderSystem.applyModelViewMatrix();
        try
        {
            global.visible = true;
            global.render(gg, mouseX, mouseY - offset, partial);
            lastX = McCompat.widgetX(global);
            lastY = McCompat.widgetY(global) + offset;
            lastW = global.getWidth();
            lastH = global.getHeight();
        }
        catch (Throwable t)
        {
            global = null;
            lastW = lastH = 0;
        }
        finally
        {
            modelView.popMatrix();
            RenderSystem.applyModelViewMatrix();
        }
    }

    private static boolean pressHandled;

    public static boolean clickGlobal(double mx, double my, int button)
    {
        if (global == null || lastW <= 0 || lastH <= 0) return false;
        if (mx < lastX || mx >= lastX + lastW) return false;
        if (my < lastY || my >= lastY + lastH) return false;
        try
        {
            int offset = currentTopOffset();
            boolean handled = global.mouseClicked(mx, my - offset, button);
            if (handled) pressHandled = true;
            return handled;
        }
        catch (Throwable t)
        {
            global = null;
            return false;
        }
    }

    public static boolean releaseGlobal(double mx, double my, int button)
    {
        if (!pressHandled) return false;
        pressHandled = false;
        if (global == null) return false;
        try
        {
            int offset = currentTopOffset();
            return global.mouseReleased(mx, my - offset, button);
        }
        catch (Throwable t)
        {
            global = null;
            return false;
        }
    }

    public static int topObstructionBottom()
    {
        int taskbar = currentTopOffset();
        if (global == null || lastH <= 0) return taskbar;
        return taskbar + lastH;
    }

    public static Rect2i lastBounds()
    {
        if (global == null || lastW <= 0 || lastH <= 0) return null;
        return new Rect2i(lastX, lastY, lastW, lastH);
    }

    public static void clear()
    {
        pressHandled = false;
        global = null;
        lastW = lastH = 0;
    }

    private static int currentTopOffset()
    {
        if (me.guivnf.mods.windowedguis.config.WindowedGuisConfig.hideTaskbar) return 0;
        if (Taskbar.isHidden()) return 0;
        return Taskbar.HEIGHT;
    }
}
