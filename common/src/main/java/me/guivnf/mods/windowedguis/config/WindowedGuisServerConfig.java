package me.guivnf.mods.windowedguis.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.architectury.platform.Platform;
import me.guivnf.mods.windowedguis.WindowedGuisMod;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class WindowedGuisServerConfig
{
    private static final String FILE_NAME = "server.json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static final double DEF_AUTO_CLOSE_DISTANCE = 8.0;
    public static final double MAX_AUTO_CLOSE_DISTANCE = 64.0;

    public static double autoCloseDistance = DEF_AUTO_CLOSE_DISTANCE;

    private WindowedGuisServerConfig() {}

    public static Path file()
    {
        return Platform.getConfigFolder().resolve("windowed-guis").resolve(FILE_NAME);
    }

    public static void load()
    {
        Path f = file();
        try
        {
            if (!Files.exists(f))
            {
                save();
                return;
            }
            JsonObject o = JsonParser.parseString(Files.readString(f)).getAsJsonObject();
            autoCloseDistance = clampDouble(
                getDouble(o, "autoCloseDistance", DEF_AUTO_CLOSE_DISTANCE),
                0.0, MAX_AUTO_CLOSE_DISTANCE);
            WindowedGuisMod.debug("[WG] server config loaded from {}", f);
        }
        catch (Throwable t)
        {
            WindowedGuisMod.LOGGER.warn(
                "[WG] failed to load server config from {} - using defaults", f, t);
        }
    }

    public static void save()
    {
        Path f = file();
        JsonObject o = new JsonObject();
        o.addProperty("autoCloseDistance", autoCloseDistance);
        try
        {
            Files.createDirectories(f.getParent());
            Files.writeString(f, GSON.toJson(o));
        }
        catch (IOException e)
        {
            WindowedGuisMod.LOGGER.warn("[WG] failed to save server config to {}", f, e);
        }
    }

    private static double clampDouble(double v, double lo, double hi)
    {
        return Math.max(lo, Math.min(hi, v));
    }

    private static double getDouble(JsonObject o, String k, double d)
    {
        return o.has(k) ? o.get(k).getAsDouble() : d;
    }
}
