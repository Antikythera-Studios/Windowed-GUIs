package me.guivnf.mods.windowedguis.compat;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

public final class McCompat
{
    private McCompat() {}

    public static ResourceLocation itemKey(Item item)
    {
        if (item == null) return null;
        try { return item.builtInRegistryHolder().key().location(); }
        catch (Throwable ignored) { return null; }
    }

    public static ResourceLocation blockKey(Block block)
    {
        if (block == null) return null;
        try { return block.builtInRegistryHolder().key().location(); }
        catch (Throwable ignored) { return null; }
    }

    public static Item itemFromKey(ResourceLocation id)
    {
        if (id == null) return null;
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id.toString());
        tag.putByte("Count", (byte) 1);
        ItemStack stack = ItemStack.of(tag);
        return stack.isEmpty() ? null : stack.getItem();
    }

    public static String itemPath(ItemStack stack)
    {
        if (stack == null || stack.isEmpty()) return "EMPTY";
        ResourceLocation id = itemKey(stack.getItem());
        return id == null ? "unknown" : id.getPath();
    }

    public static String describe(ItemStack stack)
    {
        if (stack == null || stack.isEmpty()) return "EMPTY";
        return stack.getCount() + "x " + itemPath(stack);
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

    public static void setWidgetX(AbstractWidget widget, int x)
    {
        widget.setX(x);
    }
}
