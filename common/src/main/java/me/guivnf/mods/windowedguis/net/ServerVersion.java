package me.guivnf.mods.windowedguis.net;

import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

import java.lang.ref.WeakReference;

public final class ServerVersion
{
    private static final int PATIENCE_TICKS = 60;

    private static int ticks;
    private static boolean greeted;
    private static boolean different;
    private static WeakReference<ClientPacketListener> warned = new WeakReference<>(null);

    private ServerVersion() {}

    public static void forget()
    {
        ticks = 0;
        greeted = false;
        different = false;
    }

    static boolean isDifferent()
    {
        return different;
    }

    public static void tick()
    {
        if (greeted || ticks > PATIENCE_TICKS) return;
        greeted = WindowedGuisNet.sendVersion();
        if (greeted || ++ticks <= PATIENCE_TICKS || !WindowedGuisNet.isServerOutdated()) return;
        refuse(new TranslatableComponent("windowedguis.version.server_old"));
    }

    static void receive(int protocol, String version)
    {
        if (protocol == WindowedGuisNet.PROTOCOL) return;
        refuse(new TranslatableComponent(protocol > WindowedGuisNet.PROTOCOL ? "windowedguis.version.you_old.known"
            : "windowedguis.version.server_old.known", version, WindowedGuisNet.ownVersion()));
    }

    private static void refuse(Component reason)
    {
        different = true;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || warned.get() == player.connection) return;
        warned = new WeakReference<>(player.connection);
        player.displayClientMessage(reason.copy().withStyle(ChatFormatting.YELLOW), false);
    }
}
