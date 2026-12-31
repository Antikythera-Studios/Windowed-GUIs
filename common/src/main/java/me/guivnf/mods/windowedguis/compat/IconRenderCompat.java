package me.guivnf.mods.windowedguis.compat;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public final class IconRenderCompat
{
    private IconRenderCompat() {}

    public static void renderItem(GuiGraphics gg, ItemStack stack, int x, int y)
    {
        gg.renderItem(stack, x, y);
    }

    public static boolean renderEntity(GuiGraphics gg, int x, int y, int size, int scale, LivingEntity entity)
    {
        try
        {
            InventoryScreen.renderEntityInInventoryFollowsMouse(
                gg, x, y, x + size, y + size, scale, 0.0625f, 0.0f, 0.0f, entity);
            return true;
        }
        catch (RuntimeException e)
        {
            return false;
        }
    }
}
