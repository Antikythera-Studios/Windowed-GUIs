package me.guivnf.mods.windowedguis.compat;

import net.minecraft.locale.Language;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

public final class McCompat
{
    private McCompat() {}

    public static ResourceLocation itemKey(Item item)
    {
        return Registry.ITEM.getKey(item);
    }

    public static Item itemFromKey(ResourceLocation id)
    {
        return Registry.ITEM.getOptional(id).orElse(null);
    }

    public static Button button(int x, int y, int w, int h, Component msg, Button.OnPress onPress)
    {
        return new Button(x, y, w, h, msg, onPress);
    }

    public static int widgetX(AbstractWidget widget)
    {
        return widget.x;
    }

    public static int widgetY(AbstractWidget widget)
    {
        return widget.y;
    }

    public static void setWidgetY(AbstractWidget widget, int y)
    {
        widget.y = y;
    }

    public static MutableComponent translatable(String key, String fallback)
    {
        return new TextComponent(Language.getInstance().has(key) ? Language.getInstance().getOrDefault(key) : fallback);
    }
}
