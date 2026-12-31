package me.guivnf.mods.windowedguis.client.window;

import me.guivnf.mods.windowedguis.compat.McCompat;
import me.guivnf.mods.windowedguis.mixin.accessor.ScreenAccessor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.Rect2i;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

final class OverlayWidgets
{
    private static final int CORNER_ROW = 28;
    private static final int CORNER_BUTTON = 20;
    private static final int CORNER_GAP = 2;
    private static final int WIDEST_DOCKED = 100;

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

    static void removeStacked(Screen screen)
    {
        List<AbstractWidget> kept = new ArrayList<>();
        for (AbstractWidget widget : widgets(screen))
        {
            Rect2i bounds = bounds(widget);
            boolean repeated = !widget.getMessage().getString().isEmpty() && kept.stream().anyMatch(other ->
                isSameButton(widget, bounds, other, bounds(other))
                    && (bounds.getX() == McCompat.widgetX(other) || bounds.getY() == McCompat.widgetY(other)));
            if (repeated) remove(screen, widget);
            else kept.add(widget);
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

    static List<AbstractWidget> docked(DesktopScreen desktop)
    {
        return widgets(desktop).stream().filter(widget -> belongsInTray(desktop, bounds(widget))).toList();
    }

    private static List<AbstractWidget> floating(DesktopScreen desktop)
    {
        return widgets(desktop).stream().filter(widget -> !belongsInTray(desktop, bounds(widget))).toList();
    }

    private static boolean belongsInTray(DesktopScreen desktop, Rect2i widget)
    {
        return desktop.isAttached(widget) || isInCornerRow(desktop, widget) && !Taskbar.isVertical() && Taskbar.isShown();
    }

    private static boolean isInCornerRow(DesktopScreen desktop, Rect2i widget)
    {
        return widget.getY() > desktop.height - CORNER_ROW && widget.getHeight() <= CORNER_BUTTON && widget.getWidth() <= WIDEST_DOCKED;
    }

    private static int offsetX(DesktopScreen desktop, AbstractWidget widget)
    {
        Area space = Taskbar.workArea();
        return McCompat.widgetX(widget) < desktop.width / 2 ? space.x() : 0;
    }

    private static int offsetY(DesktopScreen desktop, AbstractWidget widget)
    {
        Area space = Taskbar.workArea();
        if (McCompat.widgetY(widget) < desktop.height / 2) return space.y();
        return isInCornerRow(desktop, bounds(widget)) ? -CORNER_BUTTON - CORNER_GAP : 0;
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

    static void render(DesktopScreen desktop, GuiGraphicsExtractor gg, int mouseX, int mouseY, float partial)
    {
        for (AbstractWidget widget : floating(desktop))
        {
            int offsetX = offsetX(desktop, widget);
            int offsetY = offsetY(desktop, widget);
            gg.pose().pushMatrix();
            gg.pose().translate(offsetX, offsetY);
            widget.extractRenderState(gg, mouseX - offsetX, mouseY - offsetY, partial);
            gg.pose().popMatrix();
        }
    }

    static boolean mouseClicked(DesktopScreen desktop, MouseButtonEvent event, boolean doubleClick)
    {
        for (AbstractWidget widget : floating(desktop))
        {
            MouseButtonEvent shifted = new MouseButtonEvent(event.x() - offsetX(desktop, widget), event.y() - offsetY(desktop, widget), event.buttonInfo());
            if (widget.mouseClicked(shifted, doubleClick)) return true;
        }
        return false;
    }

    static List<Rect2i> bounds(DesktopScreen desktop)
    {
        List<Rect2i> areas = new ArrayList<>();
        for (AbstractWidget widget : floating(desktop))
        {
            areas.add(new Rect2i(McCompat.widgetX(widget) + offsetX(desktop, widget), McCompat.widgetY(widget) + offsetY(desktop, widget),
                widget.getWidth(), widget.getHeight()));
        }
        return areas;
    }
}
