package me.guivnf.mods.windowedguis.mixin;

import dev.architectury.impl.NetworkAggregator;
import io.netty.buffer.Unpooled;
import me.guivnf.mods.windowedguis.client.window.ScreenContext;
import me.guivnf.mods.windowedguis.net.WindowedGuisNet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ClientCommonPacketListenerImpl.class, priority = 500)
public abstract class ClientCommonPacketListenerImplMixin
{
    @Inject(method = "handleCustomPayload(Lnet/minecraft/network/protocol/common/ClientboundCustomPayloadPacket;)V",
            at = @At("HEAD"))
    private void windowedguis$readMenuContext(ClientboundCustomPayloadPacket packet, CallbackInfo ci)
    {
        if (packet.payload() instanceof NetworkAggregator.BufCustomPacketPayload context
            && context.type().id().equals(WindowedGuisNet.MENU_CONTEXT) && !Minecraft.getInstance().isSameThread())
        {
            byte[] content = new FriendlyByteBuf(Unpooled.wrappedBuffer(context.payload())).readByteArray();
            ScreenContext.announce(new FriendlyByteBuf(Unpooled.wrappedBuffer(content)).readVarInt());
        }
    }
}
