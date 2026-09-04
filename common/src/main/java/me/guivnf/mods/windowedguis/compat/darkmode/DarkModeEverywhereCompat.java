package me.guivnf.mods.windowedguis.compat.darkmode;

import net.minecraft.client.gui.GuiGraphics;
import me.guivnf.mods.windowedguis.compat.McCompat;

import me.guivnf.mods.windowedguis.mixin.accessor.ScreenAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class DarkModeEverywhereCompat
{
    private static final String BUTTON_TRANSLATION_KEY = "gui.darkmodeeverywhere.dark_mode";

    private static Button global;

    private static int storedDistFromBottom;
    private static int storedX;

    private static Screen capturedChild;

    private DarkModeEverywhereCompat() {}

    private static boolean isDmeButton(Object o)
    {
        if (!(o instanceof Button b)) return false;
        Component msg = b.getMessage();
        if (!(msg.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t)) return false;
        return BUTTON_TRANSLATION_KEY.equals(t.getKey());
    }

    public static void stripFromChild(Screen child)
    {
        ScreenAccessor acc = (ScreenAccessor) child;
        int childHeight = child.height;
        boolean found = false;

        for (int i = acc.windowedguis$getRenderables().size() - 1; i >= 0; i--)
        {
            Object w = acc.windowedguis$getRenderables().get(i);
            if (isDmeButton(w))
            {
                acc.windowedguis$getRenderables().remove(i);
                Button btn = (Button) w;
                global = btn;
                storedX = McCompat.widgetX(btn);
                storedDistFromBottom = childHeight - McCompat.widgetY(btn);
                found = true;
            }
        }
        for (int i = acc.windowedguis$getChildren().size() - 1; i >= 0; i--)
        {
            GuiEventListener l = acc.windowedguis$getChildren().get(i);
            if (isDmeButton(l))
            {
                acc.windowedguis$getChildren().remove(i);
                Button btn = (Button) l;
                global = btn;
                storedX = McCompat.widgetX(btn);
                storedDistFromBottom = childHeight - McCompat.widgetY(btn);
                found = true;
            }
        }
        for (int i = acc.windowedguis$getNarratables().size() - 1; i >= 0; i--)
        {
            NarratableEntry n = acc.windowedguis$getNarratables().get(i);
            if (isDmeButton(n)) acc.windowedguis$getNarratables().remove(i);
        }
        if (found) capturedChild = child;
    }

    public static void renderGlobal(GuiGraphics gg, int mouseX, int mouseY, float partial)
    {
        if (global == null) return;
        int realScreenW = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        int realScreenH = Minecraft.getInstance().getWindow().getGuiScaledHeight();

        int savedW = 0, savedH = 0;
        boolean swapped = false;
        if (capturedChild != null)
        {
            savedW = capturedChild.width;
            savedH = capturedChild.height;
            capturedChild.width = realScreenW;
            capturedChild.height = realScreenH;
            swapped = true;
        }
        try
        {
            McCompat.setWidgetX(global, storedX);
            McCompat.setWidgetY(global, realScreenH - storedDistFromBottom);
            global.visible = true;
            global.render(gg, mouseX, mouseY, partial);
        }
        catch (Throwable t)
        {
            global = null;
        }
        finally
        {
            if (swapped)
            {
                capturedChild.width = savedW;
                capturedChild.height = savedH;
            }
        }
    }

    public static boolean clickGlobal(double mx, double my, int button)
    {
        if (global == null) return false;
        try
        {
            if (mx < McCompat.widgetX(global) || mx >= McCompat.widgetX(global) + global.getWidth()) return false;
            if (my < McCompat.widgetY(global) || my >= McCompat.widgetY(global) + global.getHeight()) return false;
            return global.mouseClicked(mx, my, button);
        }
        catch (Throwable t)
        {
            global = null;
            return false;
        }
    }

    public static net.minecraft.client.renderer.Rect2i lastBounds()
    {
        if (global == null) return null;
        return new net.minecraft.client.renderer.Rect2i(
            McCompat.widgetX(global), McCompat.widgetY(global), global.getWidth(), global.getHeight());
    }

    public static AbstractWidget globalForHoverCheck() { return global; }

    public static void clear()
    {
        global = null;
        storedDistFromBottom = 0;
        storedX = 0;
        capturedChild = null;
    }
}
