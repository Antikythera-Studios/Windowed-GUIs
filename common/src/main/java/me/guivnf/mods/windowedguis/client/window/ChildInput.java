package me.guivnf.mods.windowedguis.client.window;

import me.guivnf.mods.windowedguis.client.compat.ScreenEventBridge;
import me.guivnf.mods.windowedguis.mixin.accessor.AbstractContainerScreenAccessor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;

import java.util.function.BooleanSupplier;

final class ChildInput
{
    private static final int OFFSCREEN = -10000;

    private ChildInput() {}

    private static MouseButtonEvent at(MouseButtonEvent event, double shift)
    {
        return new MouseButtonEvent(event.x() + shift, event.y() + shift, event.buttonInfo());
    }

    static boolean mouseClicked(AbstractContainerScreen<?> child, MouseButtonEvent event, boolean doubleClick)
    {
        return offscreen(child, true, () -> ScreenEventBridge.mouseClicked(child, at(event, OFFSCREEN), doubleClick,
            () -> offscreen(child, false, () -> child.mouseClicked(event, doubleClick))));
    }

    static boolean mouseReleased(AbstractContainerScreen<?> child, MouseButtonEvent event)
    {
        return offscreen(child, true, () -> ScreenEventBridge.mouseReleased(child, at(event, OFFSCREEN),
            () -> offscreen(child, false, () -> child.mouseReleased(event))));
    }

    static boolean mouseDragged(AbstractContainerScreen<?> child, MouseButtonEvent event, double dx, double dy)
    {
        return offscreen(child, true, () -> ScreenEventBridge.mouseDragged(child, at(event, OFFSCREEN), dx, dy,
            () -> offscreen(child, false, () -> child.mouseDragged(event, dx, dy))));
    }

    static boolean mouseScrolled(AbstractContainerScreen<?> child, double mx, double my, double dx, double delta)
    {
        return offscreen(child, true, () -> ScreenEventBridge.mouseScrolled(child, mx + OFFSCREEN, my + OFFSCREEN, dx, delta,
            () -> offscreen(child, false, () -> child.mouseScrolled(mx, my, dx, delta))));
    }

    private static boolean offscreen(AbstractContainerScreen<?> child, boolean away, BooleanSupplier action)
    {
        int shift = away ? OFFSCREEN : -OFFSCREEN;
        move(child, shift);
        try
        {
            return action.getAsBoolean();
        }
        finally
        {
            move(child, -shift);
        }
    }

    private static void move(AbstractContainerScreen<?> child, int shift)
    {
        AbstractContainerScreenAccessor access = (AbstractContainerScreenAccessor) child;
        access.windowedguis$setLeftPos(access.windowedguis$getLeftPos() + shift);
        access.windowedguis$setTopPos(access.windowedguis$getTopPos() + shift);
    }
}
