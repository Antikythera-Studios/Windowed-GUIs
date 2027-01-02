package me.guivnf.mods.windowedguis.client.window;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import me.guivnf.mods.windowedguis.compat.trashslot.TrashSlotCompat;
import me.guivnf.mods.windowedguis.compat.trashslot.TrashSlotView;
import net.minecraft.client.Minecraft;
import me.guivnf.mods.windowedguis.client.draw.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

final class TrashDock
{
    private static final int SIZE = 28;
    private static final int THICKNESS = 22;
    private static final int LOOSE_REACH = 48;
    private static final int ATTACH_REACH = 24;
    private static final int CORNER_SNAP = 6;
    private static final int MIDDLE_SNAP = 3;
    private static final int MAX_SPOTS = 64;
    private static final int FAR_AWAY = -10000;
    private static final int UNATTACHED = -60;
    private static final int ABOVE_ITEMS = 232;

    enum Side { BOTTOM, TOP, LEFT, RIGHT, LOOSE }

    record Spot(String window, Side side, int x, int y) {}

    private record Point(int x, int y) {}

    private record Landing(Window window, Spot spot, double distance) {}

    private static final List<Spot> SPOTS = new ArrayList<>();
    private static boolean[] savedSwitches;
    private static Window host;
    private static Window fallback;
    private static Spot spot;
    private static Rect2i bounds;

    private static boolean dragging;
    private static TrashSlotView dragged;
    private static float dragScale;
    private static double grabX;
    private static double grabY;
    private static Landing landing;

    private TrashDock() {}

    static boolean canAttach(Window window)
    {
        return window.activeTab().trashSlot != null && TrashSlotCompat.isUsable();
    }

    static boolean isAttached(Window window)
    {
        return host == window;
    }

    static boolean isLocked()
    {
        return TrashSlotCompat.isLocked();
    }

    static void toggleLocked()
    {
        TrashSlotCompat.setLocked(!isLocked());
        WindowStatePersistence.scheduleSave();
    }

    static void toggle(Window window)
    {
        boolean attach = !isAttached(window);
        if (attach) remember(spotFor(window));
        TrashSlotCompat.setEnabled(attach);
        WindowStatePersistence.scheduleSave();
    }

    static void forgetSpot(Window window)
    {
        if (SPOTS.removeIf(known -> known.window().equals(window.activeTab().savedKey))) WindowStatePersistence.scheduleSave();
    }

    private static void remember(Spot chosen)
    {
        SPOTS.removeIf(known -> known.window().equals(chosen.window()));
        SPOTS.add(0, chosen);
        while (SPOTS.size() > MAX_SPOTS) SPOTS.remove(SPOTS.size() - 1);
        WindowStatePersistence.scheduleSave();
    }

    static void forgetWindows()
    {
        host = null;
        fallback = null;
        cancelDrag();
    }

    static void cancelDrag()
    {
        dragging = false;
        dragged = null;
        landing = null;
    }

    static void update(List<Window> windows)
    {
        host = null;
        if (dragging)
        {
            if (landing == null || !windows.contains(landing.window())) return;
            host = landing.window();
            spot = landing.spot();
            return;
        }
        if (!TrashSlotCompat.isUsable()) return;
        restoreSwitches();
        if (!TrashSlotCompat.isEnabled()) return;
        for (Spot known : SPOTS)
        {
            host = windows.stream().filter(window -> holds(window, known) && canAttach(window)).findFirst().orElse(null);
            if (host == null) continue;
            spot = known;
            return;
        }
        fallback = findFallback(windows);
        host = fallback;
        if (host != null) spot = ownSpot(host);
    }

    private static boolean holds(Window window, Spot known)
    {
        return window.getTabs().stream().anyMatch(tab -> tab.savedKey.equals(known.window()));
    }

    private static boolean suits(Window window)
    {
        return canAttach(window) && window.activeTab().trashSlot.isWanted();
    }

    private static Window findFallback(List<Window> windows)
    {
        for (Window window : windows) if (window.getChild() instanceof InventoryScreen && suits(window)) return window;
        if (fallback != null && windows.contains(fallback) && suits(fallback)) return fallback;
        for (int i = windows.size() - 1; i >= 0; i--) if (suits(windows.get(i))) return windows.get(i);
        return null;
    }

    private static Spot spotFor(Window window)
    {
        String key = window.activeTab().savedKey;
        return SPOTS.stream().filter(known -> known.window().equals(key)).findFirst().orElseGet(() -> ownSpot(window));
    }

    private static Spot ownSpot(Window window)
    {
        Tab tab = window.activeTab();
        int[] own = tab.trashSlot.ownPosition();
        return nearestEdge(window, own[0], own[1] >= tab.naturalH ? window.naturalH() : own[1], tab.savedKey);
    }

    private static Side usable(Window window, Side side)
    {
        if (side == Side.TOP && window.hasMultipleTabs()) return Side.BOTTOM;
        if (side == Side.LEFT && window.activeTab().originX() > 0) return Side.RIGHT;
        return side;
    }

    private static Point positionOf(Window window, Spot spot)
    {
        int width = window.naturalW();
        int height = window.naturalH();
        int x = Mth.clamp(spot.x(), 0, Math.max(0, width - SIZE));
        int y = Mth.clamp(spot.y(), 0, Math.max(0, height - SIZE));
        return switch (usable(window, spot.side()))
        {
            case BOTTOM -> new Point(x, height);
            case TOP -> new Point(window.besideButtons(x, SIZE), -SIZE);
            case LEFT -> new Point(-SIZE, y);
            case RIGHT -> new Point(width, y);
            case LOOSE -> new Point(spot.x(), spot.y());
        };
    }

    private static Spot nearestEdge(Window window, double x, double y, String key)
    {
        Spot best = null;
        double closest = Double.MAX_VALUE;
        for (Side side : Side.values())
        {
            if (side == Side.LOOSE || usable(window, side) != side) continue;
            Spot candidate = new Spot(key, side, (int) Math.round(x), (int) Math.round(y));
            Point at = positionOf(window, candidate);
            double distance = Math.hypot(at.x() - x, at.y() - y);
            if (distance >= closest) continue;
            closest = distance;
            best = new Spot(key, side, at.x(), at.y());
        }
        return best;
    }

    static int bottomOf(Tab tab)
    {
        if (host == null || host.activeTab() != tab || usable(host, spot.side()) != Side.BOTTOM) return 0;
        return host.naturalH() + THICKNESS;
    }

    static boolean contains(Window window, double mx, double my)
    {
        if (host != window || bounds == null || dragging) return false;
        double x = window.frameX(mx);
        double y = window.frameY(my);
        return x >= bounds.getX() && x < bounds.getX() + bounds.getWidth()
            && y >= bounds.getY() && y < bounds.getY() + bounds.getHeight();
    }

    static Area area(Window window)
    {
        if (host != window || bounds == null) return null;
        float scale = window.scale();
        return new Area(window.x() + Math.round(bounds.getX() * scale), window.y() + Math.round(bounds.getY() * scale),
            Math.round(bounds.getWidth() * scale), Math.round(bounds.getHeight() * scale));
    }

    static boolean isOverSlot(Window window, double mx, double my)
    {
        return contains(window, mx, my) && TrashSlotView.isOverSlot(window.frameX(mx), window.frameY(my));
    }

    static void render(Window window, GuiGraphics gg, int mouseX, int mouseY)
    {
        if (host != window) return;
        TrashSlotView view = window.activeTab().trashSlot;
        if (view == null) return;
        Point at = positionOf(window, spot);
        boolean hovered = !dragging && contains(window, mouseX, mouseY);
        double mx = hovered ? window.frameX(mouseX) : FAR_AWAY;
        double my = hovered ? window.frameY(mouseY) : FAR_AWAY;
        drawAt(window.x(), window.y(), window.scale(), () -> ScreenContext.runMenuOnly(window.activeTab(), () ->
        {
            bounds = view.draw(gg, window.naturalH(), at.x(), at.y(), mx, my);
            if (hovered && window.activeTab().crop() != null) renderHeldItem(gg, window, (int) mx, (int) my);
        }), gg);
    }

    private static void renderHeldItem(GuiGraphics gg, Window window, int x, int y)
    {
        ItemStack held = window.getChild().getMenu().getCarried();
        if (held.isEmpty()) return;
        gg.pose().pushPose();
        gg.pose().translate(0f, 0f, ABOVE_ITEMS);
        gg.renderItem(held, x - 8, y - 8);
        gg.renderItemDecorations(Minecraft.getInstance().font, held, x - 8, y - 8);
        gg.pose().popPose();
    }

    static void renderDragged(GuiGraphics gg, int mouseX, int mouseY)
    {
        if (!dragging || host != null) return;
        double x = mouseX - (grabX + UNATTACHED) * dragScale;
        double y = mouseY - (grabY + UNATTACHED) * dragScale;
        drawAt(x, y, dragScale, () -> dragged.draw(gg, SIZE, UNATTACHED, UNATTACHED, FAR_AWAY, FAR_AWAY), gg);
    }

    private static void drawAt(double x, double y, float scale, Runnable action, GuiGraphics gg)
    {
        gg.flush();
        PoseStack modelView = RenderSystem.getModelViewStack();
        modelView.pushPose();
        modelView.translate(x, y, 0.0);
        modelView.scale(scale, scale, 1f);
        RenderSystem.applyModelViewMatrix();
        try
        {
            action.run();
        }
        finally
        {
            gg.flush();
            modelView.popPose();
            RenderSystem.applyModelViewMatrix();
        }
    }

    static boolean renderTooltip(Window window, GuiGraphics gg, int mouseX, int mouseY)
    {
        if (!contains(window, mouseX, mouseY)) return false;
        ItemStack trashed = TrashSlotCompat.slot().getItem();
        if (isOverSlot(window, mouseX, mouseY) && !trashed.isEmpty() && window.getChild().getMenu().getCarried().isEmpty())
        {
            gg.renderTooltip(Minecraft.getInstance().font, trashed, mouseX, mouseY);
        }
        return true;
    }

    static boolean mouseClicked(Window window, double mx, double my, int button)
    {
        if (!contains(window, mx, my)) return false;
        window.promoteToActive();
        boolean holding = !window.getChild().getMenu().getCarried().isEmpty();
        boolean takesBack = isOverSlot(window, mx, my) && TrashSlotCompat.slot().hasItem();
        if (button == 0 && !holding && !takesBack)
        {
            if (!isLocked()) beginDrag(window, mx, my);
            return true;
        }
        TrashSlotView view = window.activeTab().trashSlot;
        ScreenContext.run(window.activeTab(), () -> view.click(window.naturalH(), window.frameX(mx), window.frameY(my), button));
        return true;
    }

    static boolean useMouseKey(Window window, int button)
    {
        TrashSlotView view = window.activeTab().trashSlot;
        if (view == null || !TrashSlotCompat.isUsable()) return false;
        boolean[] used = new boolean[1];
        ScreenContext.run(window.activeTab(), () -> used[0] = view.useMouseKey(button));
        if (used[0]) WindowStatePersistence.scheduleSave();
        return used[0];
    }

    static boolean duringKey(Window window, double mx, double my, BooleanSupplier action)
    {
        TrashSlotView view = window.activeTab().trashSlot;
        if (view == null || !TrashSlotCompat.isUsable()) return action.getAsBoolean();
        boolean shown = TrashSlotCompat.isEnabled();
        boolean locked = TrashSlotCompat.isLocked();
        boolean used = view.duringKey(isOverSlot(window, mx, my), mx, my, action);
        if (shown != TrashSlotCompat.isEnabled() || locked != TrashSlotCompat.isLocked()) WindowStatePersistence.scheduleSave();
        return used;
    }

    private static void beginDrag(Window window, double mx, double my)
    {
        Point at = positionOf(window, spot);
        dragging = true;
        dragged = window.activeTab().trashSlot;
        dragScale = window.scale();
        grabX = window.frameX(mx) - at.x();
        grabY = window.frameY(my) - at.y();
        landing = new Landing(window, spot, 0);
    }

    static boolean mouseDragged(double mx, double my, List<Window> windows)
    {
        if (!dragging) return false;
        landing = findLanding(mx, my, windows);
        return true;
    }

    static boolean mouseReleased()
    {
        if (!dragging) return false;
        if (landing != null) remember(landing.spot());
        cancelDrag();
        return true;
    }

    private static Landing findLanding(double mx, double my, List<Window> windows)
    {
        Landing closest = null;
        for (int i = windows.size() - 1; i >= 0; i--)
        {
            Window window = windows.get(i);
            if (!canAttach(window)) continue;
            boolean inside = window.hitFrame(mx, my);
            Landing found = landingOn(window, mx, my, inside);
            if (inside) return found;
            if (found != null && (closest == null || found.distance() < closest.distance())) closest = found;
        }
        return closest;
    }

    private static Landing landingOn(Window window, double mx, double my, boolean inside)
    {
        double x = window.frameX(mx) - grabX;
        double y = window.frameY(my) - grabY;
        String key = window.activeTab().savedKey;
        Spot edge = nearestEdge(window, x, y, key);
        double distance = Math.hypot(edge.x() - x, edge.y() - y) * window.scale();
        if (Screen.hasShiftDown())
        {
            boolean outside = x >= window.naturalW() || x + SIZE <= 0 || y >= window.naturalH() || y + SIZE <= 0;
            if (inside || !outside) return new Landing(window, edge, distance);
            return distance > LOOSE_REACH ? null : new Landing(window, new Spot(key, Side.LOOSE, (int) x, (int) y), distance);
        }
        if (!inside && distance > ATTACH_REACH) return null;
        boolean across = edge.side() == Side.BOTTOM || edge.side() == Side.TOP;
        return new Landing(window, new Spot(key, edge.side(), across ? snap(edge.x(), window.naturalW()) : edge.x(),
            across ? edge.y() : snap(edge.y(), window.naturalH())), distance);
    }

    private static int snap(int offset, int length)
    {
        int end = Math.max(0, length - SIZE);
        if (offset <= CORNER_SNAP) return 0;
        if (offset >= end - CORNER_SNAP) return end;
        return Math.abs(offset - end / 2) <= MIDDLE_SNAP ? end / 2 : offset;
    }

    private static void restoreSwitches()
    {
        if (savedSwitches == null) return;
        TrashSlotCompat.setEnabled(savedSwitches[0]);
        TrashSlotCompat.setLocked(savedSwitches[1]);
        savedSwitches = null;
    }

    static void read(JsonObject saved)
    {
        SPOTS.clear();
        if (!saved.has("windows")) return;
        savedSwitches = new boolean[]{saved.get("shown").getAsBoolean(), saved.get("locked").getAsBoolean()};
        for (JsonElement element : saved.getAsJsonArray("windows"))
        {
            JsonObject known = element.getAsJsonObject();
            SPOTS.add(new Spot(known.get("window").getAsString(), Side.valueOf(known.get("side").getAsString()),
                known.get("x").getAsInt(), known.get("y").getAsInt()));
        }
    }

    static JsonObject write()
    {
        JsonObject saved = new JsonObject();
        if (!TrashSlotCompat.isPresent()) return saved;
        restoreSwitches();
        JsonArray windows = new JsonArray();
        for (Spot known : SPOTS)
        {
            JsonObject written = new JsonObject();
            written.addProperty("window", known.window());
            written.addProperty("side", known.side().name());
            written.addProperty("x", known.x());
            written.addProperty("y", known.y());
            windows.add(written);
        }
        saved.addProperty("shown", TrashSlotCompat.isEnabled());
        saved.addProperty("locked", TrashSlotCompat.isLocked());
        saved.add("windows", windows);
        return saved;
    }
}
