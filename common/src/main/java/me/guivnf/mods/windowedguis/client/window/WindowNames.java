package me.guivnf.mods.windowedguis.client.window;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.architectury.platform.Platform;
import me.guivnf.mods.windowedguis.WindowedGuisMod;
import me.guivnf.mods.windowedguis.compat.McCompat;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public final class WindowNames
{
    record Entry(String name, Item icon)
    {
        private static final Entry NONE = new Entry("", null);

        boolean hasName() { return !name.isEmpty(); }
        private boolean isEmpty() { return name.isEmpty() && icon == null; }
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Map<String, Entry> ENTRIES = new HashMap<>();

    private WindowNames() {}

    static Entry get(String key)
    {
        return ENTRIES.getOrDefault(key, Entry.NONE);
    }

    static void rename(String key, String name)
    {
        put(key, new Entry(name, get(key).icon()));
    }

    static void setIcon(String key, Item icon)
    {
        put(key, new Entry(get(key).name(), icon));
    }

    private static void put(String key, Entry entry)
    {
        if (entry.equals(get(key))) return;
        if (entry.isEmpty()) ENTRIES.remove(key);
        else ENTRIES.put(key, entry);
        save();
    }

    private static Path file()
    {
        return Platform.getConfigFolder().resolve("windowed-guis").resolve("names.json");
    }

    public static void load()
    {
        if (!Files.exists(file())) return;
        try
        {
            JsonObject root = JsonParser.parseString(Files.readString(file())).getAsJsonObject();
            for (Map.Entry<String, JsonElement> saved : root.entrySet())
            {
                JsonObject entry = saved.getValue().getAsJsonObject();
                ResourceLocation icon = entry.has("icon") ? ResourceLocation.tryParse(entry.get("icon").getAsString()) : null;
                ENTRIES.put(saved.getKey(), new Entry(entry.has("name") ? entry.get("name").getAsString() : "",
                    icon == null ? null : McCompat.itemFromKey(icon)));
            }
        }
        catch (IOException | RuntimeException e)
        {
            WindowedGuisMod.LOGGER.warn("Reading {} failed", file(), e);
        }
    }

    private static void save()
    {
        JsonObject root = new JsonObject();
        ENTRIES.forEach((key, entry) ->
        {
            JsonObject saved = new JsonObject();
            if (entry.hasName()) saved.addProperty("name", entry.name());
            if (entry.icon() != null) saved.addProperty("icon", McCompat.itemKey(entry.icon()).toString());
            root.add(key, saved);
        });
        try
        {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), GSON.toJson(root));
        }
        catch (IOException e)
        {
            WindowedGuisMod.LOGGER.warn("Writing {} failed", file(), e);
        }
    }
}
