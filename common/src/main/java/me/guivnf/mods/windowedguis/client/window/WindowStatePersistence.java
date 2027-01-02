package me.guivnf.mods.windowedguis.client.window;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.architectury.platform.Platform;
import me.guivnf.mods.windowedguis.WindowedGuisMod;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public final class WindowStatePersistence
{
    private static final String FILE_NAME = "windows.json";
    private static final int MAX_PLACES = 1000;
    private static final int WHITE = 0xFFFFFFFF;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Map<String, WindowState> STATES = new LinkedHashMap<>();
    private static final Map<String, Integer> TAB_COLORS = new LinkedHashMap<>();
    private static boolean dirty;

    private WindowStatePersistence() {}

    private static Path file()
    {
        return Platform.getConfigFolder().resolve("windowed-guis").resolve(FILE_NAME);
    }

    static WindowState state(String key)
    {
        return STATES.get(key);
    }

    static void setState(String key, WindowState state)
    {
        putLast(STATES, key, state);
    }

    static void forgetState(String key)
    {
        if (STATES.remove(key) != null) scheduleSave();
    }

    static int tabColor(String key)
    {
        return TAB_COLORS.getOrDefault(key, WHITE);
    }

    static void setTabColor(String key, int color)
    {
        putLast(TAB_COLORS, key, color == WHITE ? null : color);
    }

    private static <T> void putLast(Map<String, T> values, String key, T value)
    {
        values.remove(key);
        if (value != null) values.put(key, value);
        long places = values.keySet().stream().filter(SavedKey::isOnePlace).count();
        if (places > MAX_PLACES) values.remove(values.keySet().stream().filter(SavedKey::isOnePlace).findFirst().orElseThrow());
        scheduleSave();
    }

    static void scheduleSave()
    {
        dirty = true;
    }

    static void flushIfDirty()
    {
        if (!dirty) return;
        dirty = false;
        try
        {
            save();
        }
        catch (IOException e)
        {
            WindowedGuisMod.LOGGER.warn("Writing {} failed", file(), e);
        }
    }

    public static void load()
    {
        if (!Files.exists(file())) return;
        try
        {
            JsonObject root = JsonParser.parseString(Files.readString(file())).getAsJsonObject();
            for (Map.Entry<String, JsonElement> saved : section(root, "states").entrySet())
            {
                STATES.put(saved.getKey(), WindowState.read(saved.getValue().getAsJsonObject()));
            }
            for (Map.Entry<String, JsonElement> saved : section(root, "tabColors").entrySet())
            {
                TAB_COLORS.put(saved.getKey(), saved.getValue().getAsInt());
            }
            TrashDock.read(section(root, "trashSlot"));
        }
        catch (IOException | RuntimeException e)
        {
            WindowedGuisMod.LOGGER.warn("Reading {} failed", file(), e);
        }
    }

    private static JsonObject section(JsonObject root, String name)
    {
        return root.has(name) ? root.getAsJsonObject(name) : new JsonObject();
    }

    private static void save() throws IOException
    {
        JsonObject states = new JsonObject();
        STATES.forEach((key, state) -> states.add(key, state.write()));
        JsonObject colors = new JsonObject();
        TAB_COLORS.forEach(colors::addProperty);

        JsonObject root = new JsonObject();
        root.add("states", states);
        root.add("tabColors", colors);
        root.add("trashSlot", TrashDock.write());
        Files.createDirectories(file().getParent());
        Files.writeString(file(), GSON.toJson(root));
    }
}
