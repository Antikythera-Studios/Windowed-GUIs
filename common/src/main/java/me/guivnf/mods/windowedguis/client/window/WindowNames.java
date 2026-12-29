package me.guivnf.mods.windowedguis.client.window;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.architectury.platform.Platform;
import me.guivnf.mods.windowedguis.WindowedGuisMod;
import me.guivnf.mods.windowedguis.compat.McCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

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

    static Entry get(Object key)
    {
        return ENTRIES.getOrDefault(encode(key), Entry.NONE);
    }

    static void rename(Object key, String name)
    {
        put(key, new Entry(name, get(key).icon()));
    }

    static void setIcon(Object key, Item icon)
    {
        put(key, new Entry(get(key).name(), icon));
    }

    private static void put(Object key, Entry entry)
    {
        String encoded = encode(key);
        if (encoded == null || entry.equals(get(key))) return;
        if (entry.isEmpty()) ENTRIES.remove(encoded);
        else ENTRIES.put(encoded, entry);
        save();
    }

    private static String encode(Object key)
    {
        if (key instanceof BlockPos pos) return place() + "|" + dimension() + "|" + mainHalf(pos).toShortString();
        if (key instanceof UUID uuid) return place() + "|" + uuid;
        return WindowStatePersistence.encodeKey(key);
    }

    private static BlockPos mainHalf(BlockPos pos)
    {
        Minecraft mc = Minecraft.getInstance();
        BlockState state = mc.level == null ? null : mc.level.getBlockState(pos);
        if (state == null || !state.hasProperty(ChestBlock.TYPE) || state.getValue(ChestBlock.TYPE) != ChestType.RIGHT) return pos;
        return pos.relative(ChestBlock.getConnectedDirection(state));
    }

    private static String dimension()
    {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? "" : mc.level.dimension().location().toString();
    }

    private static String place()
    {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getSingleplayerServer() != null)
        {
            return "world:" + mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT).normalize().getFileName();
        }
        ServerData server = mc.getCurrentServer();
        return "server:" + (server == null ? "" : server.ip);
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
