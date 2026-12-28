package me.guivnf.mods.windowedguis.client.window;

import me.guivnf.mods.windowedguis.compat.McCompat;
import me.guivnf.mods.windowedguis.mixin.accessor.ScreenAccessor;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

final class OverlayWidgets
{
    private static final Map<AbstractWidget, Rect2i> CREATED_BOUNDS = new WeakHashMap<>();

    private OverlayWidgets() {}

    static void rememberBounds(Screen screen)
    {
        for (AbstractWidget widget : widgets(screen)) CREATED_BOUNDS.computeIfAbsent(widget, OverlayWidgets::bounds);
    }

    static void separate(DesktopScreen desktop, Screen child)
    {
        rememberBounds(child);
        for (AbstractWidget onDesktop : widgets(desktop))
        {
            for (AbstractWidget onChild : widgets(child))
            {
                Rect2i desktopBounds = CREATED_BOUNDS.get(onDesktop);
                Rect2i childBounds = CREATED_BOUNDS.get(onChild);
                if (!isSameButton(onDesktop, desktopBounds, onChild, childBounds)) continue;
                boolean screenAnchored = sameAnchor(desktopBounds.getX(), desktop.width, childBounds.getX(), child.width)
                    && sameAnchor(desktopBounds.getY(), desktop.height, childBounds.getY(), child.height);
                if (screenAnchored) remove(child, onChild);
                else remove(desktop, onDesktop);
            }
        }
    }

    private static boolean isSameButton(AbstractWidget a, Rect2i boundsA, AbstractWidget b, Rect2i boundsB)
    {
        return a.getClass() == b.getClass() && a.getMessage().equals(b.getMessage())
            && boundsA.getWidth() == boundsB.getWidth() && boundsA.getHeight() == boundsB.getHeight();
    }

    private static Rect2i bounds(AbstractWidget widget)
    {
        return new Rect2i(McCompat.widgetX(widget), McCompat.widgetY(widget), widget.getWidth(), widget.getHeight());
    }

    private static boolean sameAnchor(int a, int sizeA, int b, int sizeB)
    {
        return a == b || sizeA - a == sizeB - b;
    }

    private static void remove(Screen screen, AbstractWidget widget)
    {
        ScreenAccessor lists = (ScreenAccessor) screen;
        lists.windowedguis$getRenderables().remove(widget);
        lists.windowedguis$getChildren().remove(widget);
        lists.windowedguis$getNarratables().remove(widget);
    }

    private static List<AbstractWidget> widgets(Screen screen)
    {
        List<AbstractWidget> found = new ArrayList<>();
        for (GuiEventListener listener : screen.children())
        {
            if (listener instanceof AbstractWidget widget) found.add(widget);
        }
        return found;
    }

    static List<AbstractWidget> attached(DesktopScreen desktop)
    {
        return widgets(desktop).stream().filter(widget -> desktop.isAttached(bounds(widget))).toList();
    }

    private static List<AbstractWidget> floating(DesktopScreen desktop)
    {
        return widgets(desktop).stream().filter(widget -> !desktop.isAttached(bounds(widget))).toList();
    }

    private static int offset(DesktopScreen desktop, AbstractWidget widget)
    {
        return McCompat.widgetY(widget) < desktop.height / 2 ? Taskbar.visibleHeight() : 0;
    }

    static void hideDuring(DesktopScreen desktop, Runnable action)
    {
        List<Object> renderables = ((ScreenAccessor) desktop).windowedguis$getRenderables();
        List<Object> all = new ArrayList<>(renderables);
        renderables.removeIf(AbstractWidget.class::isInstance);
        try
        {
            action.run();
        }
        finally
        {
            renderables.clear();
            renderables.addAll(all);
        }
    }

    static void render(DesktopScreen desktop, GuiGraphics gg, int mouseX, int mouseY, float partial)
    {
        for (AbstractWidget widget : floating(desktop))
        {
            int offset = offset(desktop, widget);
            gg.pose().pushPose();
            gg.pose().translate(0, offset, 0);
            widget.render(gg, mouseX, mouseY - offset, partial);
            gg.pose().popPose();
        }
    }

    static boolean mouseClicked(DesktopScreen desktop, double mx, double my, int button)
    {
        for (AbstractWidget widget : floating(desktop))
        {
            if (widget.mouseClicked(mx, my - offset(desktop, widget), button)) return true;
        }
        return false;
    }

    static List<Rect2i> bounds(DesktopScreen desktop)
    {
        List<Rect2i> areas = new ArrayList<>();
        for (AbstractWidget widget : floating(desktop))
        {
            areas.add(new Rect2i(McCompat.widgetX(widget), McCompat.widgetY(widget) + offset(desktop, widget),
                widget.getWidth(), widget.getHeight()));
        }
        return areas;
    }
}
