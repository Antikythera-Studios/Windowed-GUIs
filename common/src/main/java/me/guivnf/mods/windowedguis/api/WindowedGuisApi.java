package me.guivnf.mods.windowedguis.api;

import me.guivnf.mods.windowedguis.client.window.DesktopScreen;
import me.guivnf.mods.windowedguis.client.window.WindowManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.BrewingStandMenu;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class WindowedGuisApi
{
    public static final float NOT_WORKING = -1f;

    private static final float FURNACE_STEPS = 24f;
    private static final float BREWING_TICKS = 400f;
    private static final Map<Class<?>, ScreenMode> MODES = new ConcurrentHashMap<>();
    private static final Set<Class<?>> INVENTORY_KEPT = ConcurrentHashMap.newKeySet();
    private static final Map<Class<?>, ProgressProvider<AbstractContainerMenu>> PROGRESS = new ConcurrentHashMap<>();

    static
    {
        registerProgress(AbstractFurnaceMenu.class, menu -> menu.getBurnProgress() / FURNACE_STEPS);
        registerProgress(BrewingStandMenu.class, menu -> menu.getBrewingTicks() == 0 ? NOT_WORKING : 1f - menu.getBrewingTicks() / BREWING_TICKS);
    }

    private WindowedGuisApi() {}

    public static void setDefaultMode(Class<? extends AbstractContainerScreen<?>> screen, ScreenMode mode)
    {
        MODES.put(screen, mode);
    }

    public static void keepInventoryVisible(Class<? extends AbstractContainerScreen<?>> screen)
    {
        INVENTORY_KEPT.add(screen);
    }

    public static <M extends AbstractContainerMenu> void registerProgress(Class<M> menuType, ProgressProvider<M> provider)
    {
        PROGRESS.put(menuType, menu -> provider.progress(menuType.cast(menu)));
    }

    public static boolean isWindowed(AbstractContainerScreen<?> screen)
    {
        return WindowManager.findScreen(screen.getMenu().containerId) == screen;
    }

    public static boolean isDesktopOpen()
    {
        return Minecraft.getInstance().screen instanceof DesktopScreen;
    }

    public static ScreenMode defaultMode(Class<?> screen)
    {
        return MODES.getOrDefault(screen, ScreenMode.WINDOW);
    }

    public static boolean keepsInventoryVisible(Class<?> screen)
    {
        return INVENTORY_KEPT.contains(screen);
    }

    public static float progressOf(AbstractContainerMenu menu)
    {
        for (Class<?> type = menu.getClass(); type != null; type = type.getSuperclass())
        {
            ProgressProvider<AbstractContainerMenu> provider = PROGRESS.get(type);
            if (provider == null) continue;
            float progress = provider.progress(menu);
            return progress > 0f && progress <= 1f ? progress : NOT_WORKING;
        }
        return NOT_WORKING;
    }
}
