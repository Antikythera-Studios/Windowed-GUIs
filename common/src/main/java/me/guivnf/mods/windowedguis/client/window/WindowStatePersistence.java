package me.guivnf.mods.windowedguis.client.window;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.architectury.platform.Platform;
import me.guivnf.mods.windowedguis.WindowedGuisMod;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

public final class WindowStatePersistence
{
    private static final String FILE_NAME = "windows.json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static volatile boolean dirty;

    private WindowStatePersistence() {}

    private static Path file()
    {
        return Platform.getConfigFolder().resolve("windowed-guis").resolve(FILE_NAME);
    }

    public static void scheduleSave()
    {
        dirty = true;
    }

    public static void flushIfDirty()
    {
        if (!dirty) return;
        dirty = false;
        try { saveNow(); }
        catch (Throwable t)
        {
            WindowedGuisMod.LOGGER.warn("[WG] failed to save window states", t);
        }
    }

    private static String encodeKey(Object key)
    {
        if (key instanceof Class<?> c) return "class:" + c.getName();
        if (key instanceof Item item)
        {
            ResourceLocation id = Registry.ITEM.getKey(item);
            return id == null ? null : "item:" + id;
        }
        return null;
    }

    private static Object decodeKey(String s)
    {
        if (s == null) return null;
        if (s.startsWith("class:"))
        {
            String fqcn = s.substring("class:".length());
            try { return Class.forName(fqcn, false, WindowStatePersistence.class.getClassLoader()); }
            catch (Throwable ignored) { return null; }
        }
        if (s.startsWith("item:"))
        {
            String id = s.substring("item:".length());
            ResourceLocation rl = ResourceLocation.tryParse(id);
            if (rl == null) return null;
            if (!Registry.ITEM.containsKey(rl)) return null;
            return Registry.ITEM.get(rl);
        }
        return null;
    }

    public static void load()
    {
        Path f = file();
        if (!Files.exists(f)) return;
        try
        {
            JsonObject root = JsonParser.parseString(Files.readString(f)).getAsJsonObject();
            JsonObject states = root.has("states") ? root.getAsJsonObject("states") : null;
            if (states != null)
            {
                Map<Object, WindowManager.WindowState> dst = WindowManager.rawStates();
                for (Map.Entry<String, com.google.gson.JsonElement> e : states.entrySet())
                {
                    Object k = decodeKey(e.getKey());
                    if (k == null) continue;
                    JsonObject o = e.getValue().getAsJsonObject();
                    int x = o.get("x").getAsInt();
                    int y = o.get("y").getAsInt();
                    float scale = o.get("scale").getAsFloat();
                    boolean pinned = o.has("pinned") && o.get("pinned").getAsBoolean();
                    int nubOffX = o.has("nubOffX") ? o.get("nubOffX").getAsInt() : 0;
                    int nubOffY = o.has("nubOffY") ? o.get("nubOffY").getAsInt() : 0;
                    dst.put(k, new WindowManager.WindowState(x, y, scale, pinned, nubOffX, nubOffY));
                }
            }
            JsonObject colors = root.has("tabColors") ? root.getAsJsonObject("tabColors") : null;
            if (colors != null)
            {
                Map<Object, Integer> dst = WindowManager.rawTabColors();
                for (Map.Entry<String, com.google.gson.JsonElement> e : colors.entrySet())
                {
                    Object k = decodeKey(e.getKey());
                    if (k == null) continue;
                    dst.put(k, e.getValue().getAsInt());
                }
            }
            WindowedGuisMod.debug("[WG] loaded window states from {}", f);
        }
        catch (Throwable t)
        {
            WindowedGuisMod.LOGGER.warn("[WG] failed to load window states from {}", f, t);
        }
    }

    private static void saveNow() throws IOException
    {
        JsonObject root = new JsonObject();

        JsonObject states = new JsonObject();
        for (Map.Entry<Object, WindowManager.WindowState> e : WindowManager.rawStates().entrySet())
        {
            String k = encodeKey(e.getKey());
            if (k == null) continue;
            WindowManager.WindowState s = e.getValue();
            JsonObject o = new JsonObject();
            o.addProperty("x", s.x);
            o.addProperty("y", s.y);
            o.addProperty("scale", s.scale);
            o.addProperty("pinned", s.pinned);
            o.addProperty("nubOffX", s.nubOffX);
            o.addProperty("nubOffY", s.nubOffY);
            states.add(k, o);
        }
        root.add("states", states);

        JsonObject colors = new JsonObject();
        for (Map.Entry<Object, Integer> e : WindowManager.rawTabColors().entrySet())
        {
            String k = encodeKey(e.getKey());
            if (k == null) continue;
            colors.addProperty(k, e.getValue());
        }
        root.add("tabColors", colors);

        Path f = file();
        Files.createDirectories(f.getParent());
        Files.writeString(f, GSON.toJson(root));
    }
}
