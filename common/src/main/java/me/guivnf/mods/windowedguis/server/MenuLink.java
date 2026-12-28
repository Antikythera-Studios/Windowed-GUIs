package me.guivnf.mods.windowedguis.server;

import net.minecraft.world.inventory.AbstractContainerMenu;

public interface MenuLink
{
    void windowedguis$linkTo(AbstractContainerMenu owner);

    void windowedguis$setStateId(int value);

    static void link(AbstractContainerMenu menu, AbstractContainerMenu owner)
    {
        if (menu != owner) ((MenuLink) menu).windowedguis$linkTo(owner);
    }
}
