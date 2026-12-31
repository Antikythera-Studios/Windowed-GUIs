package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.client.window.ScreenContext;
import net.minecraft.client.Minecraft;
import net.minecraft.util.thread.BlockableEventLoop;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(BlockableEventLoop.class)
public abstract class BlockableEventLoopMixin
{
    @ModifyVariable(method = "schedule(Ljava/lang/Runnable;)V", at = @At("HEAD"), argsOnly = true)
    private Runnable windowedguis$bindMenuContext(Runnable task)
    {
        return (Object) this instanceof Minecraft ? ScreenContext.bind(task) : task;
    }
}
