package me.guivnf.mods.windowedguis.config;

import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.network.chat.Component;

import java.util.Locale;

public enum TaskbarSide
{
    TOP, BOTTOM, LEFT, RIGHT;

    public boolean isVertical()
    {
        return this == LEFT || this == RIGHT;
    }

    public TaskbarSide next()
    {
        return values()[(ordinal() + 1) % values().length];
    }

    public Component label()
    {
        return new TranslatableComponent("windowedguis.side." + name().toLowerCase(Locale.ROOT));
    }

    static TaskbarSide byName(String name, TaskbarSide fallback)
    {
        for (TaskbarSide side : values())
        {
            if (side.name().equalsIgnoreCase(name)) return side;
        }
        return fallback;
    }
}
