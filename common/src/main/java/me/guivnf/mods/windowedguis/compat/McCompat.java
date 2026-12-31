package me.guivnf.mods.windowedguis.compat;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

public final class McCompat
{
    private McCompat() {}

    public static ResourceLocation itemKey(Item item)
    {
        return BuiltInRegistries.ITEM.getKey(item);
    }

    public static Item itemFromKey(ResourceLocation id)
    {
        return BuiltInRegistries.ITEM.getOptional(id).orElse(null);
    }

    public static Button button(int x, int y, int w, int h, Component msg, Button.OnPress onPress)
    {
        return Button.builder(msg, onPress).bounds(x, y, w, h).build();
    }

    public static int widgetX(AbstractWidget widget)
    {
        return widget.getX();
    }

    public static int widgetY(AbstractWidget widget)
    {
        return widget.getY();
    }

    public static void setWidgetY(AbstractWidget widget, int y)
    {
        widget.setY(y);
    }
}
