package me.guivnf.mods.windowedguis.client.window;

import me.guivnf.mods.windowedguis.client.compat.ScreenEventBridge;
import me.guivnf.mods.windowedguis.mixin.accessor.AbstractContainerScreenAccessor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

import java.util.function.BooleanSupplier;

final class ChildInput
{
    private static final int OFFSCREEN = -10000;

    private ChildInput() {}

    static boolean mouseClicked(AbstractContainerScreen<?> child, double mx, double my, int button)
    {
        return offscreen(child, true, () -> ScreenEventBridge.mouseClicked(child, mx + OFFSCREEN, my + OFFSCREEN, button,
            () -> offscreen(child, false, () -> child.mouseClicked(mx, my, button))));
    }

    static boolean mouseReleased(AbstractContainerScreen<?> child, double mx, double my, int button)
    {
        return offscreen(child, true, () -> ScreenEventBridge.mouseReleased(child, mx + OFFSCREEN, my + OFFSCREEN, button,
            () -> offscreen(child, false, () -> child.mouseReleased(mx, my, button))));
    }

    static boolean mouseDragged(AbstractContainerScreen<?> child, double mx, double my, int button, double dx, double dy)
    {
        return offscreen(child, true, () -> ScreenEventBridge.mouseDragged(child, mx + OFFSCREEN, my + OFFSCREEN, button,
            dx, dy, () -> offscreen(child, false, () -> child.mouseDragged(mx, my, button, dx, dy))));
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
