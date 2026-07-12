package me.guivnf.mods.windowedguis.mixin.accessor;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(MouseHandler.class)
public interface MouseHandlerAccessor
{
    @Accessor("xpos")
    double windowedguis$getXpos();

    @Accessor("xpos")
    void windowedguis$setXpos(double v);

    @Accessor("ypos")
    double windowedguis$getYpos();

    @Accessor("ypos")
    void windowedguis$setYpos(double v);
}
