package me.guivnf.mods.windowedguis.net;

import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import io.netty.buffer.Unpooled;
import me.guivnf.mods.windowedguis.WindowedGuisMod;
import me.guivnf.mods.windowedguis.client.window.WindowManager;
import me.guivnf.mods.windowedguis.server.MenuSession;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;

public final class WindowedGuisNet
{
    public static final ResourceLocation SET_CARRIED = id("set_carried");
    public static final ResourceLocation SET_FOCUS = id("set_focus");
    public static final ResourceLocation CLOSE_WINDOW = id("close_window");
    public static final ResourceLocation HIDE_WINDOWS = id("hide_windows");

    public static final ResourceLocation INTERACTION = id("interaction");

    public static final ResourceLocation MENU_CONTEXT = id("menu_context");
    public static final ResourceLocation MENU_ORIGIN = id("menu_origin");

    public static final ResourceLocation VERSION = id("version");
    public static final ResourceLocation SERVER_VERSION = id("server_version");
    static final int PROTOCOL = 1;

    private WindowedGuisNet() {}

    private static ResourceLocation id(String path)
    {
        return ResourceLocation.fromNamespaceAndPath(WindowedGuisMod.MOD_ID, path);
    }

    public static void register()
    {
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, SET_CARRIED, (buf, context) ->
        {
            ItemStack stack = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
            onServer(context, player ->
            {
                if (player.getAbilities().instabuild) MenuSession.of(player).setCreativeCursor(stack);
            });
        });
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, VERSION, (buf, context) ->
        {
            int protocol = buf.readVarInt();
            onServer(context, player ->
            {
                MenuSession.of(player).setSameVersion(protocol == PROTOCOL);
                NetworkManager.sendToPlayer(player, SERVER_VERSION, versionMessage(player.registryAccess()));
            });
        });
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, SET_FOCUS, (buf, context) ->
        {
            int containerId = buf.readVarInt();
            onServer(context, player ->
            {
                if (NetworkManager.canPlayerReceive(player, SERVER_VERSION)) MenuSession.of(player).focus(containerId);
                else MenuSession.of(player).warnOldClient();
            });
        });
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, INTERACTION, (buf, context) ->
        {
            int interactionId = buf.readVarInt();
            onServer(context, player -> MenuSession.of(player).beginInteraction(interactionId));
        });
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, CLOSE_WINDOW, (buf, context) ->
        {
            int containerId = buf.readVarInt();
            onServer(context, player ->
            {
                MenuSession session = MenuSession.of(player);
                AbstractContainerMenu menu = session.get(containerId);
                if (menu != null) session.closeFromClient(menu);
                else if (player.containerMenu != player.inventoryMenu) player.containerMenu.sendAllDataToRemote();
            });
        });
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, HIDE_WINDOWS, (buf, context) ->
            onServer(context, player -> MenuSession.of(player).releaseCursor()));
    }

    public static void registerServer()
    {
        NetworkManager.registerS2CPayloadType(MENU_CONTEXT);
        NetworkManager.registerS2CPayloadType(MENU_ORIGIN);
        NetworkManager.registerS2CPayloadType(SERVER_VERSION);
    }

    public static void registerClient()
    {
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, MENU_CONTEXT, (buf, context) -> {});
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, SERVER_VERSION, (buf, context) ->
        {
            int protocol = buf.readVarInt();
            String version = buf.readUtf();
            onClient(context, () -> ServerVersion.receive(protocol, version));
        });
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, MENU_ORIGIN, (buf, context) ->
        {
            int containerId = buf.readVarInt();
            int interactionId = buf.readVarInt();
            onClient(context, () -> WindowManager.setMenuOrigin(containerId, interactionId));
        });
    }

    public static boolean isClientSupported(ServerPlayer player)
    {
        return NetworkManager.canPlayerReceive(player, SERVER_VERSION) && MenuSession.of(player).isSameVersion();
    }

    static String ownVersion()
    {
        return Platform.getMod(WindowedGuisMod.MOD_ID).getVersion();
    }

    private static RegistryFriendlyByteBuf versionMessage(RegistryAccess registries)
    {
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
        buf.writeVarInt(PROTOCOL);
        buf.writeUtf(ownVersion());
        return buf;
    }

    public static void sendMenuContext(ServerPlayer player, int containerId)
    {
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), player.registryAccess());
        buf.writeVarInt(containerId);
        NetworkManager.sendToPlayer(player, MENU_CONTEXT, buf);
    }

    public static void sendMenuOrigin(ServerPlayer player, int containerId, int interactionId)
    {
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), player.registryAccess());
        buf.writeVarInt(containerId);
        buf.writeVarInt(interactionId);
        NetworkManager.sendToPlayer(player, MENU_ORIGIN, buf);
    }

    private static void onServer(NetworkManager.PacketContext context, Consumer<ServerPlayer> action)
    {
        if (!(context.getPlayer() instanceof ServerPlayer player)) return;
        inOrder(player.server.isSameThread(), context, () -> action.accept(player));
    }

    private static void onClient(NetworkManager.PacketContext context, Runnable action)
    {
        inOrder(Minecraft.getInstance().isSameThread(), context, action);
    }

    private static void inOrder(boolean onGameThread, NetworkManager.PacketContext context, Runnable action)
    {
        if (onGameThread) action.run();
        else context.queue(action);
    }

    public static boolean isServerSupported()
    {
        return NetworkManager.canServerReceive(VERSION) && !ServerVersion.isDifferent();
    }

    static boolean isServerOutdated()
    {
        return NetworkManager.canServerReceive(SET_FOCUS) && !NetworkManager.canServerReceive(VERSION);
    }

    static boolean sendVersion()
    {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null || !NetworkManager.canServerReceive(VERSION)) return false;
        NetworkManager.sendToServer(VERSION, versionMessage(connection.registryAccess()));
        return true;
    }

    private static void send(ResourceLocation channel, Consumer<RegistryFriendlyByteBuf> writer)
    {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null || !NetworkManager.canServerReceive(channel)) return;
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), connection.registryAccess());
        writer.accept(buf);
        NetworkManager.sendToServer(channel, buf);
    }

    public static void sendInteraction(int interactionId)
    {
        send(INTERACTION, buf -> buf.writeVarInt(interactionId));
    }

    public static void sendSetFocus(int containerId)
    {
        send(SET_FOCUS, buf -> buf.writeVarInt(containerId));
    }

    public static void sendCloseWindow(int containerId)
    {
        send(CLOSE_WINDOW, buf -> buf.writeVarInt(containerId));
    }

    public static void sendHideWindows()
    {
        send(HIDE_WINDOWS, buf -> {});
    }

    public static void sendSetCarried(ItemStack stack)
    {
        send(SET_CARRIED, buf -> ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, stack));
    }
}
