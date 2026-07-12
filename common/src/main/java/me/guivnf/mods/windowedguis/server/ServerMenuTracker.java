package me.guivnf.mods.windowedguis.server;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ServerMenuTracker
{
    private static final Map<UUID, Map<Integer, AbstractContainerMenu>> PLAYER_MENUS
        = new ConcurrentHashMap<>();

    private ServerMenuTracker() {}

    public static Map<Integer, AbstractContainerMenu> getOrCreate(ServerPlayer player)
    {
        return PLAYER_MENUS.computeIfAbsent(player.getUUID(), k -> new HashMap<>());
    }

    public static Map<Integer, AbstractContainerMenu> get(ServerPlayer player)
    {
        return PLAYER_MENUS.get(player.getUUID());
    }

    public static void clear(UUID playerUuid)
    {
        PLAYER_MENUS.remove(playerUuid);
    }
}
