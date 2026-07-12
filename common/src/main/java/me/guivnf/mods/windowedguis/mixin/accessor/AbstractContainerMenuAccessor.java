package me.guivnf.mods.windowedguis.mixin.accessor;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerSynchronizer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractContainerMenu.class)
public interface AbstractContainerMenuAccessor
{
    @Accessor("synchronizer")
    ContainerSynchronizer windowedguis$getSynchronizer();

    @Accessor("synchronizer")
    void windowedguis$setSynchronizerField(ContainerSynchronizer s);
}
