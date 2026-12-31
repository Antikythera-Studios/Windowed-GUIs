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

public final class WindowedGuisConfig
{
    private static final String FILE_NAME = "client.json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static final int    DEF_MAX_VISIBLE_TABS     = 7;
    public static final int    MIN_MAX_VISIBLE_TABS     = 2;
    public static final int    MAX_MAX_VISIBLE_TABS     = 16;
    public static final boolean DEF_HIDE_TASKBAR        = false;
    public static final boolean DEF_SHOW_OPTIONS_BTN    = true;
    public static final boolean DEF_SHOW_MINIMIZE_BTN   = true;
    public static final boolean DEF_SHOW_CLOSE_BTN      = true;

    public static final boolean DEF_CHROME_ON_TAB_ROW   = false;
    public static final boolean DEF_TRANSPARENT_CHROME_BG = false;

    public static final boolean DEF_HIDE_INV_IN_CONTAINERS = false;

    public static final TaskbarSide DEF_TASKBAR_SIDE = TaskbarSide.TOP;
    public static final int MIN_TASKBAR_SIZE = 16;
    public static final int MAX_TASKBAR_SIZE = 48;
    public static final int DEF_TASKBAR_SIZE = 24;
    public static final boolean DEF_AUTO_HIDE_TASKBAR = false;
    public static final boolean DEF_SNAP_WINDOWS = true;

    public static int    maxVisibleTabs    = DEF_MAX_VISIBLE_TABS;
    public static boolean hideTaskbar      = DEF_HIDE_TASKBAR;
    public static boolean showOptionsBtn   = DEF_SHOW_OPTIONS_BTN;
    public static boolean showMinimizeBtn  = DEF_SHOW_MINIMIZE_BTN;
    public static boolean showCloseBtn     = DEF_SHOW_CLOSE_BTN;
    public static boolean chromeOnTabRow   = DEF_CHROME_ON_TAB_ROW;
    public static boolean transparentChromeBg = DEF_TRANSPARENT_CHROME_BG;
    public static boolean hideInventoryInContainers = DEF_HIDE_INV_IN_CONTAINERS;
    public static TaskbarSide taskbarSide = DEF_TASKBAR_SIDE;
    public static int taskbarSize = DEF_TASKBAR_SIZE;
    public static boolean autoHideTaskbar = DEF_AUTO_HIDE_TASKBAR;
    public static boolean snapWindows = DEF_SNAP_WINDOWS;

    public static boolean debugLogging = false;

    private WindowedGuisConfig() {}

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
            maxVisibleTabs    = clampInt(getInt(o, "maxVisibleTabs", DEF_MAX_VISIBLE_TABS),
                                         MIN_MAX_VISIBLE_TABS, MAX_MAX_VISIBLE_TABS);
            hideTaskbar       = getBool(o, "hideTaskbar",       DEF_HIDE_TASKBAR);
            showOptionsBtn    = getBool(o, "showOptionsBtn",    DEF_SHOW_OPTIONS_BTN);
            showMinimizeBtn   = getBool(o, "showMinimizeBtn",   DEF_SHOW_MINIMIZE_BTN);
            showCloseBtn      = getBool(o, "showCloseBtn",      DEF_SHOW_CLOSE_BTN);
            chromeOnTabRow    = getBool(o, "chromeOnTabRow",    DEF_CHROME_ON_TAB_ROW);
            transparentChromeBg = getBool(o, "transparentChromeBg", DEF_TRANSPARENT_CHROME_BG);
            hideInventoryInContainers = getBool(o, "hideInventoryInContainers", DEF_HIDE_INV_IN_CONTAINERS);
            taskbarSide = o.has("taskbarSide") ? TaskbarSide.byName(o.get("taskbarSide").getAsString(), DEF_TASKBAR_SIDE) : DEF_TASKBAR_SIDE;
            taskbarSize = clampInt(getInt(o, "taskbarSize", DEF_TASKBAR_SIZE), MIN_TASKBAR_SIZE, MAX_TASKBAR_SIZE);
            autoHideTaskbar = getBool(o, "autoHideTaskbar", DEF_AUTO_HIDE_TASKBAR);
            snapWindows = getBool(o, "snapWindows", DEF_SNAP_WINDOWS);
            debugLogging = getBool(o, "debugLogging", false);
            WindowedGuisMod.DEBUG_LOGGING = debugLogging || Boolean.getBoolean("windowedguis.debug");
            WindowedGuisMod.debug("[WG] config loaded from {}", f);
        }
        catch (Throwable t)
        {
            WindowedGuisMod.LOGGER.warn("[WG] failed to load config from {} - using defaults", f, t);
        }
    }

    public static void save()
    {
        Path f = file();
        JsonObject o = new JsonObject();
        o.addProperty("maxVisibleTabs", maxVisibleTabs);
        o.addProperty("hideTaskbar", hideTaskbar);
        o.addProperty("debugLogging", debugLogging);
        o.addProperty("showOptionsBtn", showOptionsBtn);
        o.addProperty("showMinimizeBtn", showMinimizeBtn);
        o.addProperty("showCloseBtn", showCloseBtn);
        o.addProperty("chromeOnTabRow", chromeOnTabRow);
        o.addProperty("transparentChromeBg", transparentChromeBg);
        o.addProperty("hideInventoryInContainers", hideInventoryInContainers);
        o.addProperty("taskbarSide", taskbarSide.name());
        o.addProperty("taskbarSize", taskbarSize);
        o.addProperty("autoHideTaskbar", autoHideTaskbar);
        o.addProperty("snapWindows", snapWindows);
        try
        {
            Files.createDirectories(f.getParent());
            Files.writeString(f, GSON.toJson(o));
        }
        catch (IOException e)
        {
            WindowedGuisMod.LOGGER.warn("[WG] failed to save config to {}", f, e);
        }
    }

    public static void resetToDefaults()
    {
        maxVisibleTabs    = DEF_MAX_VISIBLE_TABS;
        hideTaskbar       = DEF_HIDE_TASKBAR;
        showOptionsBtn    = DEF_SHOW_OPTIONS_BTN;
        showMinimizeBtn   = DEF_SHOW_MINIMIZE_BTN;
        showCloseBtn      = DEF_SHOW_CLOSE_BTN;
        chromeOnTabRow    = DEF_CHROME_ON_TAB_ROW;
        transparentChromeBg = DEF_TRANSPARENT_CHROME_BG;
        hideInventoryInContainers = DEF_HIDE_INV_IN_CONTAINERS;
        taskbarSide = DEF_TASKBAR_SIDE;
        taskbarSize = DEF_TASKBAR_SIZE;
        autoHideTaskbar = DEF_AUTO_HIDE_TASKBAR;
        snapWindows = DEF_SNAP_WINDOWS;
        save();
    }

    private static int clampInt(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }
    private static int getInt(JsonObject o, String k, int d) { return o.has(k) ? o.get(k).getAsInt() : d; }
    private static boolean getBool(JsonObject o, String k, boolean d) { return o.has(k) ? o.get(k).getAsBoolean() : d; }
}
