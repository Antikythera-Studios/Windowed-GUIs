package me.guivnf.mods.windowedguis.net;

import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import io.netty.buffer.Unpooled;
import me.guivnf.mods.windowedguis.WindowedGuisMod;
import me.guivnf.mods.windowedguis.client.window.ScreenContext;
import me.guivnf.mods.windowedguis.client.window.WindowManager;
import me.guivnf.mods.windowedguis.server.MenuSession;
import net.minecraft.network.FriendlyByteBuf;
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
    static final int PROTOCOL = 1;

    private WindowedGuisNet() {}

    private static ResourceLocation id(String path)
    {
        return new ResourceLocation(WindowedGuisMod.MOD_ID, path);
    }

    public static void register()
    {
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, SET_CARRIED, (buf, context) ->
        {
            ItemStack stack = buf.readItem();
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
                NetworkManager.sendToPlayer(player, VERSION, versionMessage());
            });
        });
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, SET_FOCUS, (buf, context) ->
        {
            int containerId = buf.readVarInt();
            onServer(context, player ->
            {
                if (NetworkManager.canPlayerReceive(player, VERSION)) MenuSession.of(player).focus(containerId);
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

    public static void registerClient()
    {
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, MENU_CONTEXT, (buf, context) ->
            ScreenContext.announce(buf.readVarInt()));
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, VERSION, (buf, context) ->
        {
            int protocol = buf.readVarInt();
            String version = buf.readUtf();
            context.queue(() -> ServerVersion.receive(protocol, version));
        });
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, MENU_ORIGIN, (buf, context) ->
        {
            int containerId = buf.readVarInt();
            int interactionId = buf.readVarInt();
            context.queue(() -> WindowManager.setMenuOrigin(containerId, interactionId));
        });
    }

    public static boolean isClientSupported(ServerPlayer player)
    {
        return NetworkManager.canPlayerReceive(player, VERSION) && MenuSession.of(player).isSameVersion();
    }

    static String ownVersion()
    {
        return Platform.getMod(WindowedGuisMod.MOD_ID).getVersion();
    }

    private static FriendlyByteBuf versionMessage()
    {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeVarInt(PROTOCOL);
        buf.writeUtf(ownVersion());
        return buf;
    }

    public static void sendMenuContext(ServerPlayer player, int containerId)
    {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeVarInt(containerId);
        NetworkManager.sendToPlayer(player, MENU_CONTEXT, buf);
    }

    public static void sendMenuOrigin(ServerPlayer player, int containerId, int interactionId)
    {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeVarInt(containerId);
        buf.writeVarInt(interactionId);
        NetworkManager.sendToPlayer(player, MENU_ORIGIN, buf);
    }

    private static void onServer(NetworkManager.PacketContext context, Consumer<ServerPlayer> action)
    {
        context.queue(() ->
        {
            if (context.getPlayer() instanceof ServerPlayer player) action.accept(player);
        });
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
        if (!NetworkManager.canServerReceive(VERSION)) return false;
        NetworkManager.sendToServer(VERSION, versionMessage());
        return true;
    }

    private static void send(ResourceLocation channel, Consumer<FriendlyByteBuf> writer)
    {
        if (!NetworkManager.canServerReceive(channel)) return;
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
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
        send(SET_CARRIED, buf -> buf.writeItem(stack));
    }
}
