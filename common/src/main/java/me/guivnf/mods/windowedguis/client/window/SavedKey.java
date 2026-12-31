package me.guivnf.mods.windowedguis.client.window;

import me.guivnf.mods.windowedguis.compat.McCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.storage.LevelResource;

import java.util.UUID;

final class SavedKey
{
    private static final char SEPARATOR = '|';

    private SavedKey() {}

    static String of(Object key)
    {
        if (key instanceof BlockPos pos) return place() + SEPARATOR + dimension() + SEPARATOR + mainHalf(pos).toShortString();
        if (key instanceof UUID uuid) return place() + SEPARATOR + uuid;
        if (key instanceof Item item) return "item:" + McCompat.itemKey(item);
        return "class:" + ((Class<?>) key).getName();
    }

    static boolean isOnePlace(String key)
    {
        return key.indexOf(SEPARATOR) >= 0;
    }

    private static BlockPos mainHalf(BlockPos pos)
    {
        Minecraft mc = Minecraft.getInstance();
        BlockState state = mc.level == null ? null : mc.level.getBlockState(pos);
        if (state == null || !state.hasProperty(ChestBlock.TYPE) || state.getValue(ChestBlock.TYPE) != ChestType.RIGHT) return pos;
        return pos.relative(ChestBlock.getConnectedDirection(state));
    }

    private static String dimension()
    {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? "" : mc.level.dimension().identifier().toString();
    }

    private static String place()
    {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getSingleplayerServer() != null)
        {
            return "world:" + mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT).normalize().getFileName();
        }
        ServerData server = mc.getCurrentServer();
        return "server:" + (server == null ? "" : server.ip);
    }
}
