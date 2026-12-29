package me.guivnf.mods.windowedguis.api;

import net.minecraft.world.inventory.AbstractContainerMenu;

@FunctionalInterface
public interface ProgressProvider<M extends AbstractContainerMenu>
{
    float progress(M menu);
}
