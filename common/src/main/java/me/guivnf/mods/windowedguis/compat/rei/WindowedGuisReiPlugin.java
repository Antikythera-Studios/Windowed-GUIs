package me.guivnf.mods.windowedguis.compat.rei;

import me.guivnf.mods.windowedguis.client.window.DesktopScreen;
import me.guivnf.mods.windowedguis.compat.ItemLists;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.REIRuntime;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.screen.ExclusionZones;
import me.shedaniel.rei.api.client.registry.screen.OverlayDecider;
import me.shedaniel.rei.api.client.registry.screen.ScreenRegistry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.InteractionResult;

public class WindowedGuisReiPlugin implements REIClientPlugin
{
    private static final int HEADER_HEIGHT = 26;
    private static final double DECIDER_PRIORITY = 100;

    @Override
    public void registerExclusionZones(ExclusionZones zones)
    {
        zones.register(DesktopScreen.class, desktop -> desktop.getReservedAreas().stream()
            .map(area -> new Rectangle(area.getX(), area.getY(), area.getWidth(),
                area.getY() == 0 ? Math.max(area.getHeight(), HEADER_HEIGHT) : area.getHeight()))
            .toList());
    }

    private static boolean isOverList(int x, int y)
    {
        REIRuntime runtime = REIRuntime.getInstance();
        if (!runtime.isOverlayVisible() || ItemLists.isReiCovered()) return false;
        Point point = new Point(x, y);
        return runtime.getOverlay().map(overlay -> overlay.getEntryList().containsMouse(point)
            || overlay.getFavoritesList().map(list -> list.getEntries().findAny().isPresent() && list.containsMouse(point)).orElse(false)).orElse(false);
    }

    @Override
    public void registerScreens(ScreenRegistry registry)
    {
        ItemLists.watch("rei", WindowedGuisReiPlugin::isOverList);
        registry.registerDecider(new OverlayDecider()
        {
            @Override
            public <R extends Screen> boolean isHandingScreen(Class<R> screen)
            {
                return screen == DesktopScreen.class;
            }

            @Override
            public <R extends Screen> InteractionResult shouldScreenBeOverlaid(R screen)
            {
                return ItemLists.isReiCovered() ? InteractionResult.FAIL : InteractionResult.PASS;
            }

            @Override
            public double getPriority()
            {
                return DECIDER_PRIORITY;
            }
        });
    }
}
