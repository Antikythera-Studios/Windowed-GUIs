package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.server.MenuSession;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Connection.class)
public abstract class ConnectionMixin
{
    @Shadow private volatile PacketListener packetListener;

    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketSendListener;Z)V",
            at = @At("HEAD"))
    private void windowedguis$announceMenu(Packet<?> packet, PacketSendListener listener, boolean flush, CallbackInfo ci)
    {
        if (packet instanceof ClientboundCustomPayloadPacket
            && packetListener instanceof ServerGamePacketListenerImpl game
            && game.player.server.isSameThread())
        {
            MenuSession.of(game.player).announceMenu();
        }
    }
}
