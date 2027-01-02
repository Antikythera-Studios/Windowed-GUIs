package me.guivnf.mods.windowedguis.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.architectury.platform.Platform;
import me.guivnf.mods.windowedguis.WindowedGuisMod;
import me.guivnf.mods.windowedguis.api.ScreenMode;
import me.guivnf.mods.windowedguis.api.WindowedGuisApi;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ScreenBlacklist
{
    private static final String FILE_NAME = "blacklist.json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static final Set<String> BLACKLISTED = new LinkedHashSet<>();
    private static final Set<String> SEEN = new LinkedHashSet<>();
    private static final Map<String, String> LABELS = new HashMap<>();

    private ScreenBlacklist() {}

    public static Path file()
    {
        return Platform.getConfigFolder().resolve("windowed-guis").resolve(FILE_NAME);
    }

    public static synchronized boolean isBlacklisted(Class<?> screen)
    {
        return screen != null && BLACKLISTED.contains(screen.getName());
    }

    public static synchronized void markSeen(Class<?> screen)
    {
        if (screen == null) return;
        String fqcn = screen.getName();
        boolean changed = SEEN.add(fqcn);
        if (changed && WindowedGuisApi.defaultMode(screen) == ScreenMode.FULL_SCREEN) BLACKLISTED.add(fqcn);
        String label = screen.getSimpleName();
        if (label == null || label.isEmpty()) label = fqcn;
        changed |= !label.equals(LABELS.put(fqcn, label));
        if (changed) save();
    }

    public static synchronized void setBlacklisted(String fqcn, boolean on)
    {
        if (fqcn == null || fqcn.isEmpty()) return;
        boolean changed = on ? BLACKLISTED.add(fqcn) : BLACKLISTED.remove(fqcn);
        if (changed) save();
    }

    public static synchronized boolean isBlacklisted(String fqcn)
    {
        return fqcn != null && BLACKLISTED.contains(fqcn);
    }

    public static synchronized List<Entry> getSeen()
    {
        List<Entry> out = new ArrayList<>(SEEN.size());
        for (String fqcn : SEEN)
        {
            out.add(new Entry(fqcn, LABELS.getOrDefault(fqcn, simpleName(fqcn)),
                              BLACKLISTED.contains(fqcn)));
        }
        return out;
    }

    private static String simpleName(String fqcn)
    {
        int dot = fqcn.lastIndexOf('.');
        return dot < 0 ? fqcn : fqcn.substring(dot + 1);
    }

    public static synchronized void load()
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
            BLACKLISTED.clear();
            SEEN.clear();
            LABELS.clear();
            if (o.has("blacklisted") && o.get("blacklisted").isJsonArray())
            {
                for (JsonElement e : o.getAsJsonArray("blacklisted"))
                {
                    BLACKLISTED.add(e.getAsString());
                }
            }
            if (o.has("seen") && o.get("seen").isJsonArray())
            {
                for (JsonElement e : o.getAsJsonArray("seen"))
                {
                    SEEN.add(e.getAsString());
                }
            }
            if (o.has("labels") && o.get("labels").isJsonObject())
            {
                JsonObject labelObj = o.getAsJsonObject("labels");
                for (String k : labelObj.keySet())
                {
                    LABELS.put(k, labelObj.get(k).getAsString());
                }
            }
            WindowedGuisMod.debug(
                "[WG] screen-blacklist loaded ({} blacklisted, {} seen)",
                BLACKLISTED.size(), SEEN.size());
        }
        catch (Throwable t)
        {
            WindowedGuisMod.LOGGER.warn("[WG] failed to load screen blacklist from {}", f, t);
        }
    }

    public static synchronized void save()
    {
        Path f = file();
        JsonObject o = new JsonObject();
        JsonArray bl = new JsonArray();
        for (String s : BLACKLISTED) bl.add(s);
        o.add("blacklisted", bl);
        JsonArray seen = new JsonArray();
        for (String s : SEEN) seen.add(s);
        o.add("seen", seen);
        JsonObject labels = new JsonObject();
        for (Map.Entry<String, String> e : LABELS.entrySet())
        {
            labels.addProperty(e.getKey(), e.getValue());
        }
        o.add("labels", labels);
        try
        {
            Files.createDirectories(f.getParent());
            Files.writeString(f, GSON.toJson(o));
        }
        catch (IOException e)
        {
            WindowedGuisMod.LOGGER.warn("[WG] failed to save screen blacklist to {}", f, e);
        }
    }

    public static final class Entry
    {
        public final String fqcn;
        public final String label;
        public final boolean blacklisted;

        public Entry(String fqcn, String label, boolean blacklisted)
        {
            this.fqcn = fqcn;
            this.label = label;
            this.blacklisted = blacklisted;
        }
    }
}
