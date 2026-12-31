package me.guivnf.mods.windowedguis;

import dev.architectury.utils.Env;
import dev.architectury.platform.Platform;
import dev.architectury.event.events.client.ClientTickEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import me.guivnf.mods.windowedguis.client.window.WindowManager;
import me.guivnf.mods.windowedguis.client.window.WindowNames;
import me.guivnf.mods.windowedguis.client.window.WindowStatePersistence;
import me.guivnf.mods.windowedguis.config.ScreenBlacklist;
import me.guivnf.mods.windowedguis.config.WindowedGuisConfig;
import me.guivnf.mods.windowedguis.net.WindowedGuisNet;
import me.guivnf.mods.windowedguis.server.MenuSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WindowedGuisMod
{
    public static final String MOD_ID = "windowedguis";
    public static final String MOD_NAME = "WindowedGuis";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_NAME);

    public static volatile boolean DEBUG_LOGGING = Boolean.getBoolean("windowedguis.debug");

    public static void debug(String format, Object... args)
    {
        if (DEBUG_LOGGING) LOGGER.info(format, args);
    }

    public static void init()
    {
        WindowedGuisNet.register();
        if (Platform.getEnvironment() == Env.SERVER) WindowedGuisNet.registerServer();
        LifecycleEvent.SERVER_STOPPING.register(MenuSession::returnAllItems);
    }

    public static void clientInit()
    {
        WindowedGuisNet.registerClient();
        WindowedGuisConfig.load();
        ScreenBlacklist.load();
        WindowStatePersistence.load();
        WindowNames.load();
        ClientTickEvent.CLIENT_POST.register(WindowManager::tick);
    }
}
