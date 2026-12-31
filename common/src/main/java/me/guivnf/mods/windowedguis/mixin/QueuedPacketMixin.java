package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.client.window.ScreenContext;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.network.PacketProcessor$ListenerAndPacket")
public abstract class QueuedPacketMixin
{
    @Unique private Runnable windowedguis$handling;

    @Inject(method = "<init>", at = @At("RETURN"))
    @SuppressWarnings("unchecked")
    private void windowedguis$bindMenuContext(PacketListener listener, Packet<?> packet, CallbackInfo ci)
    {
        Runnable handling = () -> ((Packet<PacketListener>) packet).handle(listener);
        windowedguis$handling = listener.flow() == PacketFlow.CLIENTBOUND ? ScreenContext.bind(handling) : handling;
    }

    @Redirect(method = "handle", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/network/protocol/Packet;handle(Lnet/minecraft/network/PacketListener;)V"))
    private void windowedguis$handleInContext(Packet<?> packet, PacketListener listener)
    {
        windowedguis$handling.run();
    }
}
