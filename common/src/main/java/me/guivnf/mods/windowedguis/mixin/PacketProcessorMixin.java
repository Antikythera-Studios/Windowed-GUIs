package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.client.window.ScreenContext;
import net.minecraft.network.PacketProcessor;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(PacketProcessor.class)
public abstract class PacketProcessorMixin
{
    @Dynamic
    @ModifyVariable(method = "scheduleIfPossible(Ljava/lang/Runnable;)V", at = @At("HEAD"), argsOnly = true, require = 0)
    private Runnable windowedguis$bindMenuContext(Runnable task)
    {
        return ScreenContext.bind(task);
    }
}
