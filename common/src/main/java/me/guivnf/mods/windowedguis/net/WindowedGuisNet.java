package me.guivnf.mods.windowedguis.net;

import dev.architectury.networking.NetworkManager;
import io.netty.buffer.Unpooled;
import me.guivnf.mods.windowedguis.WindowedGuisMod;
import me.guivnf.mods.windowedguis.server.ServerMenuTracker;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

import java.util.Map;

public final class WindowedGuisNet
{
    public static final ResourceLocation SET_CARRIED =
        ResourceLocation.fromNamespaceAndPath(WindowedGuisMod.MOD_ID, "set_carried");

    public static final ResourceLocation SET_FOCUS =
        ResourceLocation.fromNamespaceAndPath(WindowedGuisMod.MOD_ID, "set_focus");

    public static final ResourceLocation DROP_TRACKED =
        ResourceLocation.fromNamespaceAndPath(WindowedGuisMod.MOD_ID, "drop_tracked");

    private WindowedGuisNet() {}

    public static void register()
    {
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, SET_CARRIED,
            (buf, context) ->
            {
                int containerId = buf.readVarInt();
                ItemStack stack = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
                Player rawPlayer = context.getPlayer();
                context.queue(() ->
                {
                    if (!(rawPlayer instanceof ServerPlayer player)) return;

                    if (!player.getAbilities().instabuild) return;

                    ItemStack copy = stack.copy();
                    player.inventoryMenu.setCarried(copy.copy());
                    Map<Integer, AbstractContainerMenu> map = ServerMenuTracker.get(player);
                    if (map != null)
                    {
                        for (AbstractContainerMenu m : map.values())
                        {
                            try { m.setCarried(copy.copy()); } catch (Throwable ignored) {}
                        }
                    }

                    AbstractContainerMenu target = resolveMenu(player, containerId);
                    if (target != null)
                    {
                        try { target.broadcastChanges(); } catch (Throwable ignored) {}
                    }
                });
            });

        NetworkManager.registerReceiver(NetworkManager.Side.C2S, SET_FOCUS,
            (buf, context) ->
            {
                int containerId = buf.readVarInt();
                Player rawPlayer = context.getPlayer();
                context.queue(() ->
                {
                    if (!(rawPlayer instanceof ServerPlayer player)) return;
                    AbstractContainerMenu target = resolveMenu(player, containerId);
                    if (target == null) return;
                    if (player.containerMenu == target) return;

                    AbstractContainerMenu prev = player.containerMenu;
                    try { player.containerMenu = target; } catch (Throwable ignored) {}
                    WindowedGuisMod.debug(
                        "[WG-server] SET_FOCUS containerMenu {} -> {} (prev kept alive)",
                        prev != null ? prev.containerId : -1, target.containerId);
                });
            });

        NetworkManager.registerReceiver(NetworkManager.Side.C2S, DROP_TRACKED,
            (buf, context) ->
            {
                int containerId = buf.readVarInt();
                Player rawPlayer = context.getPlayer();
                context.queue(() ->
                {
                    if (!(rawPlayer instanceof ServerPlayer player)) return;
                    Map<Integer, AbstractContainerMenu> map = ServerMenuTracker.get(player);
                    if (map == null) return;
                    AbstractContainerMenu removed = map.remove(containerId);
                    if (removed != null)
                    {
                        WindowedGuisMod.debug(
                            "[WG-server] DROP_TRACKED removed menu id={} class={}",
                            containerId, removed.getClass().getSimpleName());
                    }
                });
            });
    }

    private static RegistryFriendlyByteBuf clientBuf()
    {
        net.minecraft.client.multiplayer.ClientPacketListener conn =
            net.minecraft.client.Minecraft.getInstance().getConnection();
        if (conn == null) return null;
        return new RegistryFriendlyByteBuf(Unpooled.buffer(), conn.registryAccess());
    }

    public static void sendSetFocus(int containerId)
    {
        RegistryFriendlyByteBuf buf = clientBuf();
        if (buf == null) return;
        buf.writeVarInt(containerId);
        NetworkManager.sendToServer(SET_FOCUS, buf);
    }

    public static void sendDropTracked(int containerId)
    {
        RegistryFriendlyByteBuf buf = clientBuf();
        if (buf == null) return;
        buf.writeVarInt(containerId);
        NetworkManager.sendToServer(DROP_TRACKED, buf);
    }

    public static void sendSetCarried(int containerId, ItemStack stack)
    {
        RegistryFriendlyByteBuf buf = clientBuf();
        if (buf == null) return;
        buf.writeVarInt(containerId);
        ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, stack == null ? ItemStack.EMPTY : stack);
        NetworkManager.sendToServer(SET_CARRIED, buf);
    }

    private static AbstractContainerMenu resolveMenu(ServerPlayer player, int containerId)
    {
        if (containerId == 0) return player.inventoryMenu;
        Map<Integer, AbstractContainerMenu> map = ServerMenuTracker.get(player);
        if (map == null) return null;
        return map.get(containerId);
    }
}
