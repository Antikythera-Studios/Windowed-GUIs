package me.guivnf.mods.windowedguis;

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
        me.guivnf.mods.windowedguis.net.WindowedGuisNet.register();
        me.guivnf.mods.windowedguis.config.WindowedGuisServerConfig.load();
        dev.architectury.event.events.common.PlayerEvent.PLAYER_QUIT.register(
            player -> me.guivnf.mods.windowedguis.server.ServerMenuTracker.clear(player.getUUID()));
    }

    public static void clientInit()
    {
        me.guivnf.mods.windowedguis.config.WindowedGuisConfig.load();
        me.guivnf.mods.windowedguis.config.ScreenBlacklist.load();
        me.guivnf.mods.windowedguis.client.window.WindowStatePersistence.load();
    }
}
