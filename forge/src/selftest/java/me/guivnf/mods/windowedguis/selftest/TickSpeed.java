package me.guivnf.mods.windowedguis.selftest;

import net.minecraft.Util;
import net.minecraft.server.MinecraftServer;

import java.lang.reflect.Field;

final class TickSpeed
{
    private static final int TICK_MILLIS = 5;
    private static final Field[] DEADLINES = {
        field("f_129726_", "field_4571", "nextTickTime"),
        field("f_129727_", "field_19248", "delayedTasksMaxNextTickTime")
    };

    private static Field field(String... names)
    {
        for (String name : names)
        {
            try
            {
                Field field = MinecraftServer.class.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            }
            catch (NoSuchFieldException ignored) {}
        }
        throw new IllegalStateException("no field " + names[names.length - 1]);
    }

    static void hurry(MinecraftServer server)
    {
        try
        {
            long soon = Util.getMillis() + TICK_MILLIS;
            for (Field deadline : DEADLINES)
            {
                if (deadline.getLong(server) > soon) deadline.setLong(server, soon);
            }
        }
        catch (IllegalAccessException e) { throw new IllegalStateException(e); }
    }
}
