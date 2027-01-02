package me.guivnf.mods.windowedguis.client.window;

import com.google.gson.JsonObject;

record WindowState(int x, int y, float scale, boolean pinned, boolean guarded, int nubOffX, int nubOffY)
{
    static WindowState read(JsonObject saved)
    {
        return new WindowState(saved.get("x").getAsInt(), saved.get("y").getAsInt(), saved.get("scale").getAsFloat(),
            saved.has("pinned") && saved.get("pinned").getAsBoolean(), saved.has("guarded") && saved.get("guarded").getAsBoolean(),
            saved.has("nubOffX") ? saved.get("nubOffX").getAsInt() : 0, saved.has("nubOffY") ? saved.get("nubOffY").getAsInt() : 0);
    }

    JsonObject write()
    {
        JsonObject saved = new JsonObject();
        saved.addProperty("x", x);
        saved.addProperty("y", y);
        saved.addProperty("scale", scale);
        saved.addProperty("pinned", pinned);
        saved.addProperty("guarded", guarded);
        saved.addProperty("nubOffX", nubOffX);
        saved.addProperty("nubOffY", nubOffY);
        return saved;
    }
}
