package me.guivnf.mods.windowedguis.client.window;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;

public final class ScreenContext
{
    private static volatile Thread networkThread;
    private static int announcedId;

    private static Tab swappedTab;
    private static Screen realScreen;
    private static AbstractContainerMenu swappedMenu;
    private static AbstractContainerMenu realMenu;

    private ScreenContext() {}

    public static void announce(int containerId)
    {
        announcedId = containerId;
        networkThread = Thread.currentThread();
    }

    public static Runnable bind(Runnable task)
    {
        if (Thread.currentThread() != networkThread) return task;
        int containerId = announcedId;
        return () ->
        {
            leave();
            enter(containerId);
            try
            {
                task.run();
            }
            finally
            {
                leave();
            }
        };
    }

    static Tab currentTab()
    {
        return swappedTab;
    }

    private static void enter(int containerId)
    {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        if (containerId == 0)
        {
            swapMenu(player, player.inventoryMenu);
            return;
        }
        Tab tab = WindowManager.findTabByContainerId(containerId);
        if (tab != null) enter(tab);
    }

    static void run(Tab tab, Runnable action)
    {
        leave();
        enter(tab);
        try
        {
            action.run();
        }
        finally
        {
            leave();
        }
    }

    static void runMenuOnly(Tab tab, Runnable action)
    {
        leave();
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) swapMenu(player, tab.child.getMenu());
        try
        {
            action.run();
        }
        finally
        {
            leave();
        }
    }

    private static void enter(Tab tab)
    {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;

        swapMenu(player, tab.child.getMenu());
        if (mc.screen instanceof DesktopScreen)
        {
            realScreen = mc.screen;
            swappedTab = tab;
            mc.screen = tab.child;
        }
    }

    private static void swapMenu(LocalPlayer player, AbstractContainerMenu menu)
    {
        if (player.containerMenu == menu) return;
        realMenu = player.containerMenu;
        swappedMenu = menu;
        player.containerMenu = menu;
    }

    public static void leave()
    {
        Minecraft mc = Minecraft.getInstance();
        if (swappedTab != null)
        {
            if (mc.screen == swappedTab.child) mc.screen = realScreen;
            swappedTab = null;
            realScreen = null;
        }
        if (swappedMenu != null)
        {
            if (mc.player != null && mc.player.containerMenu == swappedMenu) mc.player.containerMenu = realMenu;
            swappedMenu = null;
            realMenu = null;
        }
    }
}
