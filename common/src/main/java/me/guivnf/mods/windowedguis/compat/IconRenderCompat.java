package me.guivnf.mods.windowedguis.compat;

import me.guivnf.mods.windowedguis.client.draw.Frame;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public final class IconRenderCompat
{
    private IconRenderCompat() {}

    public static void renderItem(GuiGraphicsExtractor gg, ItemStack stack, int x, int y)
    {
        gg.item(stack, x, y);
    }

    public static boolean renderEntity(GuiGraphicsExtractor gg, int x, int y, int size, int scale, LivingEntity entity)
    {
        try
        {
            Frame.during(gg.pose(), () -> InventoryScreen.extractEntityInInventoryFollowsMouse(
                gg, x, y, x + size, y + size, scale, 0.0625f, 0.0f, 0.0f, entity));
            return true;
        }
        catch (RuntimeException e)
        {
            return false;
        }
    }
}
