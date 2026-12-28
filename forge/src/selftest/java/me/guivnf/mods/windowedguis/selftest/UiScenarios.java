package me.guivnf.mods.windowedguis.selftest;

import dev.architectury.event.events.client.ClientGuiEvent;
import me.guivnf.mods.windowedguis.mixin.accessor.AbstractContainerScreenAccessor;
import me.guivnf.mods.windowedguis.client.window.DesktopScreen;
import me.guivnf.mods.windowedguis.client.window.Taskbar;
import me.guivnf.mods.windowedguis.client.window.Window;
import me.guivnf.mods.windowedguis.client.window.WindowManager;
import me.guivnf.mods.windowedguis.mixin.accessor.MouseHandlerAccessor;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.fml.ModList;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

final class UiScenarios
{
    static final String[] SCREENS = {
        "minecraft:chest", "minecraft:furnace", "minecraft:crafting_table", "minecraft:anvil", "minecraft:beacon",
        "minecraft:stonecutter", "minecraft:loom", "minecraft:brewing_stand", "minecraft:enchanting_table",
        "sophisticatedstorage:chest", "sophisticatedstorage:barrel", "sophisticatedbackpacks:backpack",
        "travelersbackpack:standard", "mekanism:enrichment_chamber", "mekanism:basic_energy_cube",
        "mekanism:personal_chest", "mekanism:electric_pump", "mekanism:formulaic_assemblicator",
        "ae2:inscriber", "ae2:drive", "ae2:chest", "ae2:interface", "ae2:molecular_assembler",
        "refinedstorage:controller", "refinedstorage:grid", "refinedstorage:crafting_grid",
        "refinedstorage:disk_drive", "ironchest:diamond_chest"
    };

    static void runAll(SelfTest t)
    {
        t.scenario("ui-block-opened-right-after-a-click", () -> openAfterClick(t));
        t.scenario("ui-decorations-stay-on-their-window", () -> frames(t));
        t.scenario("ui-drop-highlight", () -> highlight(t, Blocks.CHEST, Blocks.BARREL));
        for (String id : SCREENS)
        {
            Block b = block(id);
            if (b == null) continue;
            String name = id.replace(':', '.');
            t.scenario("ui-widgets-" + name, () -> widgets(t, b, name));
        }
        t.scenario("ui-widgets-inventory", () ->
        {
            Window w = t.openInventory();
            t.client(() -> { w.setPosition(180, 60); return null; });
            clickAll(t, w, "inventory");
        });
        for (String id : new String[]{"sophisticatedstorage:chest", "travelersbackpack:standard", "mekanism:enrichment_chamber"})
        {
            Block b = block(id);
            if (b != null) t.scenario("ui-drop-highlight-" + id.replace(':', '.'), () -> highlight(t, Blocks.CHEST, b));
        }
        t.scenario("ui-overlays", () -> overlays(t));
        t.scenario("ui-global-button-once", () -> globalButton(t));
        t.scenario("ui-close-while-holding", () -> closeWhileHolding(t));
        t.scenario("ui-throw-on-desktop", () -> throwOnDesktop(t));
        t.scenario("ui-drop-target-closes", () -> closesDuringDrag(t, true));
        t.scenario("ui-dragged-window-closes", () -> closesDuringDrag(t, false));
        t.scenario("ui-hide-during-drag", () -> hideDuringDrag(t));
        t.scenario("ui-recipe-lookup", () -> lookup(t, false));
        t.scenario("ui-recipe-lookup-after-turning-page", () -> lookup(t, true));
        t.scenario("ui-recipe-book", () -> recipeBook(t));
        t.scenario("ui-replaced-inventory", () -> replacedInventory(t));
        if (ModList.get().isLoaded("trashslot"))
            t.scenario("ui-trash-slot-only-in-inventory", () -> trashSlot(t));
    }

    static Block block(String id)
    {
        ResourceLocation key = new ResourceLocation(id);
        return BuiltInRegistries.BLOCK.containsKey(key) ? BuiltInRegistries.BLOCK.get(key) : null;
    }

    static void highlight(SelfTest t, Block from, Block to) throws Exception
    {
        Window a = t.open(t.place(0, from));
        Window b = t.open(t.place(1, to));
        t.client(() ->
        {
            a.setPosition(0, 120);
            b.setPosition(230, 40);
            return null;
        });
        double[] grab = t.client(() -> new double[]{a.contentX() + a.contentW() - 20, a.contentY() + 4});
        double[] drop = t.client(() -> new double[]{b.contentX() + b.contentW() - 20, b.contentY() + 6});
        t.client(() -> { press(t, grab[0], grab[1], 0); return null; });
        t.client(() -> { drag(t, grab, drop); return null; });
        Thread.sleep(430);
        t.client(() -> { drag(t, drop, drop); return null; });
        t.until("the drop target to be highlighted", 5, () -> t.client(() -> WindowManager.isDragTarget(b)));
        shot(t, "highlight-" + BuiltInRegistries.BLOCK.getKey(to).getPath());
        double[] away = {t.mc.getWindow().getGuiScaledWidth() - 4, t.mc.getWindow().getGuiScaledHeight() - 4};
        t.client(() -> { drag(t, drop, away); return null; });
        SelfTest.check(t.client(() -> !WindowManager.isDragTarget(b)), "highlight stuck away from the window");
        t.client(() -> { drag(t, away, drop); return null; });
        Thread.sleep(430);
        t.client(() -> { drag(t, drop, drop); release(t, drop[0], drop[1], 0); return null; });
        t.synced();
        SelfTest.check(t.client(() -> b.getTabs().size() == 2 && a.getTabs().isEmpty()), "windows did not merge");
        shot(t, "merged-" + BuiltInRegistries.BLOCK.getKey(to).getPath());
    }

    static final class LateSizedButton extends AbstractWidget
    {
        LateSizedButton() { super(0, 0, 0, 0, Component.empty()); }

        @Override
        public void renderWidget(GuiGraphics gg, int mouseX, int mouseY, float partial)
        {
            width = 34;
            height = 17;
            gg.fill(getX(), getY(), getX() + width, getY() + height, 0xFFFF00FF);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {}
    }

    static void globalButton(SelfTest t) throws Exception
    {
        ClientGuiEvent.ScreenInitPost add = (screen, access) ->
        {
            if (screen instanceof AbstractContainerScreen<?>) access.addRenderableWidget(new LateSizedButton());
        };
        t.client(() -> { ClientGuiEvent.INIT_POST.register(add); return null; });
        try
        {
            t.open(t.place(0, Blocks.CHEST));
            t.pause(300);
            t.open(t.place(1, Blocks.BARREL));
            t.pause(300);
            t.openInventory();
            t.pause(300);
            shot(t, "global-button");
            SelfTest.check(t.client(() -> lateSizedButtons(t.mc.screen)) == 1, "the desktop does not have the button once");
            for (Window window : t.client(() -> List.copyOf(WindowManager.getAllOpenWindows())))
                SelfTest.check(t.client(() -> lateSizedButtons(window.getChild())) == 0,
                    "the button was repeated in " + window.getChild().getClass().getSimpleName());
        }
        finally
        {
            t.client(() -> { ClientGuiEvent.INIT_POST.unregister(add); return null; });
        }
    }

    static long lateSizedButtons(Screen screen)
    {
        return screen.children().stream().filter(LateSizedButton.class::isInstance).count();
    }

    static void overlays(SelfTest t) throws Exception
    {
        t.client(() -> { WindowManager.getOrCreateDesktop(); return null; });
        BlockPos pos = t.place(0, Blocks.CHEST);
        t.put(pos, 3, Items.EGG, 3);
        t.put(pos, 20, Items.EGG, 4);
        Window chest = t.open(pos);
        Window inventory = t.openInventory();
        int height = t.client(() -> Taskbar.HEIGHT);
        try
        {
            for (int size : new int[]{height, 44})
            {
                t.client(() ->
                {
                    Taskbar.HEIGHT = size;
                    chest.setPosition(4, size + 60);
                    inventory.setPosition(200, size + 60);
                    move(t, 4, t.mc.getWindow().getGuiScaledHeight() / 2);
                    return null;
                });
                t.pause(1500);
                shot(t, "overlays-windows-" + size);
                t.client(() ->
                {
                    chest.setPosition(-120, size + 200);
                    inventory.setPosition(-120, size + 200);
                    return null;
                });
                t.pause(500);
                shot(t, "overlays-desktop-" + size);
            }
        }
        finally
        {
            t.client(() -> { Taskbar.HEIGHT = height; return null; });
        }
        t.client(() -> { chest.setPosition(4, 82); inventory.setPosition(200, 82); return null; });
        if (ModList.get().isLoaded("inventoryprofilesnext")) sortButton(t, chest);
        if (ModList.get().isLoaded("inventoryprofilesnext"))
        {
            lockedSlots(t);
        }
        if (ModList.get().isLoaded("mindfuldarkness")) themeButton(t);
        t.synced();
    }

    static void sortButton(SelfTest t, Window chest) throws Exception
    {
        Map<String, Integer> before = t.census();
        double[] sort = t.client(() -> new double[]{chest.contentX() + 126, chest.contentY() + 9});
        t.client(() -> { move(t, sort[0], sort[1]); return null; });
        t.pause(700);
        shot(t, "overlays-sort-tooltip");
        t.client(() -> { scroll(t, sort[0], sort[1], 1); return null; });
        t.pause(700);
        shot(t, "overlays-sort-scrolled");
        t.client(() -> { scroll(t, sort[0], sort[1], -1); return null; });
        t.client(() -> { press(t, sort[0], sort[1], 0); release(t, sort[0], sort[1], 0); return null; });
        t.until("the sort button to sort the chest", 5, () ->
            t.client(() -> chest.getChild().getMenu().getSlot(0).getItem().getCount() == 7));
        t.settle();
        shot(t, "overlays-sorted");
        t.same(before);
    }

    @SuppressWarnings("unchecked")
    static void lockedSlots(SelfTest t) throws Exception
    {
        Class<?> handler = Class.forName("org.anti_ad.mc.ipnext.event.LockSlotsHandler");
        var locked = (java.util.Set<Integer>) handler.getMethod("getLockedInvSlotsStoredValue").invoke(handler.getField("INSTANCE").get(null));
        t.client(() -> { for (int i = 0; i < 18; i++) locked.add(i); return null; });
        t.pause(300);
        shot(t, "overlays-locked-slots");
        t.client(() -> { locked.clear(); return null; });
    }

    static void openAfterClick(SelfTest t) throws Exception
    {
        BlockPos chest = t.place(0, Blocks.CHEST);
        Window inventory = t.openInventory();
        double[] at = t.client(() -> t.at(inventory, inventory.getChild().getMenu().getSlot(20)));
        t.client(() -> { press(t, at[0], at[1], 0); release(t, at[0], at[1], 0); return null; });
        Window opened = t.open(chest);
        SelfTest.check(t.client(() -> opened != inventory && t.all().size() == 2), "the chest took over the inventory window");
    }

    static void frames(SelfTest t) throws Exception
    {
        List<String> wrong = java.util.Collections.synchronizedList(new java.util.ArrayList<>());
        ClientGuiEvent.ContainerScreenRenderForeground check = (screen, gg, mouseX, mouseY, partial) ->
        {
            if (screen instanceof DesktopScreen || !(t.mc.screen instanceof DesktopScreen desktop)) return;
            var drawn = (AbstractContainerScreenAccessor) screen;
            var shown = (AbstractContainerScreenAccessor) desktop;
            if (drawn.windowedguis$getLeftPos() != shown.windowedguis$getLeftPos()
                || drawn.windowedguis$getTopPos() != shown.windowedguis$getTopPos()) wrong.add(screen.getClass().getSimpleName());
        };
        t.client(() -> { ClientGuiEvent.RENDER_CONTAINER_FOREGROUND.register(check); return null; });
        try
        {
            t.open(t.place(0, Blocks.CHEST));
            t.openInventory();
            t.pause(200);
        }
        finally { t.client(() -> { ClientGuiEvent.RENDER_CONTAINER_FOREGROUND.unregister(check); return null; }); }
        SelfTest.check(wrong.isEmpty(), "decorations drawn away from " + new java.util.TreeSet<>(wrong));
    }

    static void themeButton(SelfTest t) throws Exception
    {
        for (String name : new String[]{"first", "second"})
        {
            double x = t.client(() -> t.mc.getWindow().getGuiScaledWidth() - 36.0);
            double y = Taskbar.HEIGHT / 2.0;
            t.client(() -> { press(t, x, y, 0); release(t, x, y, 0); return null; });
            t.pause(800);
            t.client(() -> { move(t, x, y); return null; });
            t.pause(200);
            shot(t, "overlays-theme-" + name);
        }
    }

    static double[] closeButton(Window w)
    {
        for (int y = w.contentY() - 40; y < w.contentY() + w.contentH(); y++)
        {
            for (int x = w.contentX() - 40; x < w.contentX() + w.contentW() + 40; x++)
            {
                if (w.hitCloseBtn(x, y) && w.hitCloseBtn(x + 2, y + 2)) return new double[]{x + 2, y + 2};
            }
        }
        throw new AssertionError("no close button");
    }

    static Window holding(SelfTest t, Window other) throws Exception
    {
        t.give(0, Items.EGG, 16);
        Window inventory = t.openInventory();
        t.client(() -> { inventory.setPosition(10, 60); other.setPosition(260, 60); return null; });
        t.settle();
        t.click(inventory, t.slotOf(inventory, Items.EGG), 0);
        t.settle();
        SelfTest.check(t.client(() -> t.mc.player.containerMenu.getCarried().is(Items.EGG)), "not holding the eggs");
        return inventory;
    }

    static int thrown(SelfTest t) throws Exception
    {
        t.settle();
        return t.server(() -> SelfTest.drops(t.sp().server.overworld()).size());
    }

    static void closeWhileHolding(SelfTest t) throws Exception
    {
        Window chest = t.open(t.place(0, Blocks.CHEST));
        holding(t, chest);
        Map<String, Integer> before = t.census();
        double[] close = t.client(() -> closeButton(chest));
        t.client(() -> { press(t, close[0], close[1], 0); return null; });
        t.settle();
        t.client(() -> { release(t, close[0], close[1], 0); return null; });
        SelfTest.check(thrown(t) == 0, "closing a window threw the held item");
        SelfTest.check(t.client(() -> t.mc.player.containerMenu.getCarried().is(Items.EGG)), "held item lost");
        t.same(before);
        t.synced();
    }

    static void throwOnDesktop(SelfTest t) throws Exception
    {
        Window chest = t.open(t.place(0, Blocks.CHEST));
        holding(t, chest);
        double x = t.mc.getWindow().getGuiScaledWidth() - 4;
        double y = t.mc.getWindow().getGuiScaledHeight() - 4;
        t.client(() -> { press(t, x, y, 0); release(t, x, y, 0); return null; });
        SelfTest.check(thrown(t) == 1, "clicking the empty desktop did not throw the held item");
        t.synced();
    }

    static void closesDuringDrag(SelfTest t, boolean target) throws Exception
    {
        BlockPos from = t.place(0, Blocks.CHEST);
        BlockPos to = t.place(1, Blocks.BARREL);
        Window a = t.open(from);
        Window b = t.open(to);
        t.client(() -> { a.setPosition(0, 120); b.setPosition(230, 40); return null; });
        double[] grab = t.client(() -> new double[]{a.contentX() + a.contentW() - 20, a.contentY() + 4});
        double[] drop = t.client(() -> new double[]{b.contentX() + b.contentW() - 20, b.contentY() + 6});
        t.client(() -> { press(t, grab[0], grab[1], 0); drag(t, grab, drop); return null; });
        Thread.sleep(430);
        t.until("the drop target to be highlighted", 5, () -> t.client(() -> WindowManager.isDragTarget(b)));
        t.server(() -> t.sp().server.overworld().destroyBlock(target ? to : from, false));
        t.until("window closed", 10, () -> t.client(() -> !t.all().contains(target ? b : a)));
        SelfTest.check(t.client(() -> !WindowManager.isDragTarget(b)), "highlight stuck after a window closed");
        t.client(() -> { release(t, drop[0], drop[1], 0); return null; });
        t.settle();
        Window left = target ? a : b;
        SelfTest.check(t.client(() -> t.all().contains(left) && left.getTabs().size() == 1), "remaining window vanished");
        t.synced();
    }

    static void hideDuringDrag(SelfTest t) throws Exception
    {
        Window a = t.open(t.place(0, Blocks.CHEST));
        t.client(() -> { a.setPosition(20, 60); return null; });
        double[] grab = t.client(() -> new double[]{a.contentX() + a.contentW() - 20, a.contentY() + 4});
        double[] moved = {grab[0] + 40, grab[1] + 20};
        t.client(() -> { press(t, grab[0], grab[1], 0); drag(t, grab, moved); return null; });
        t.client(() -> { WindowManager.hideAll(); return null; });
        t.client(() -> { release(t, moved[0], moved[1], 0); return null; });
        t.settle();
        t.openInventory();
        t.settle();
        SelfTest.check(t.client(() -> !WindowManager.isDragSource(a)), "window still marked as dragged");
        int[] at = t.client(() -> { WindowManager.focusOrRestore(a); return new int[]{a.contentX(), a.contentY()}; });
        double[] empty = {t.mc.getWindow().getGuiScaledWidth() - 4, t.mc.getWindow().getGuiScaledHeight() - 4};
        double[] elsewhere = {empty[0] - 60, empty[1] - 4};
        t.client(() -> { press(t, empty[0], empty[1], 0); drag(t, empty, elsewhere); release(t, elsewhere[0], elsewhere[1], 0); return null; });
        SelfTest.check(t.client(() -> a.contentX() == at[0] && a.contentY() == at[1]), "window kept following the mouse");
    }

    static void widgets(SelfTest t, Block block, String name) throws Exception
    {
        t.give(0, Items.ROTTEN_FLESH, 20);
        BlockPos pos = t.place(0, block);
        Window w;
        try { w = t.open(pos); }
        catch (AssertionError e)
        {
            SelfTest.log("SKIP " + name + " opens no container screen: " + e.getMessage());
            return;
        }
        t.client(() -> { w.setPosition(150, 40); return null; });
        clickAll(t, w, name);
    }

    static void clickAll(SelfTest t, Window w, String name) throws Exception
    {
        Screen desktop = t.client(() -> t.mc.screen);
        Map<String, Integer> before = t.census();
        t.client(() -> { move(t, 4, 4); return null; });
        t.settle();
        shot(t, "screen-" + name);
        fits(t, w, "opening " + name);
        SelfTest.check(!t.client(() -> w.activeTab().taskbarIcon()).is(Items.PAPER), name + " has no icon of its own");
        int count = t.client(() -> spots(w).size());
        List<String> clicked = new ArrayList<>();
        for (int i = 0; i < count; i++)
        {
            int n = i;
            String what = t.client(() ->
            {
                List<Spot> now = spots(w);
                if (n >= now.size() || w.isClosed()) return null;
                Spot s = now.get(n);
                move(t, s.x, s.y);
                boolean owned = ((DesktopScreen) desktop).isOverOwnArea(s.x, s.y);
                press(t, s.x, s.y, 0);
                release(t, s.x, s.y, 0);
                return s.name + (owned ? "" : " NOT-OWNED");
            });
            if (what == null) break;
            clicked.add(what);
            t.pause(200);
            if (t.client(Screen::hasShiftDown))
            {
                t.client(() -> { Spot s = spots(w).get(n); press(t, s.x, s.y, 0); release(t, s.x, s.y, 0); return null; });
                clicked.add("(shift lock undone)");
            }
            for (int k = 0; k < 4 && t.client(() -> t.mc.screen != null && t.mc.screen != desktop && t.mc.screen.isPauseScreen()); k++)
            {
                clicked.add("-> " + t.client(() -> t.mc.screen.getClass().getName()));
                t.client(() -> { key(t, GLFW.GLFW_KEY_ESCAPE); return null; });
                t.pause(200);
            }
            t.settle();
            if (i == 0 || i == count / 2) shot(t, "click-" + name + "-" + i);
            String screen = t.client(() -> t.mc.screen == null ? "none" : t.mc.screen.getClass().getName());
            if (!t.client(() -> t.mc.screen == desktop))
            {
                clicked.add("-> " + screen);
                shot(t, "opened-" + name + "-" + i);
                for (int k = 0; k < 4 && !t.client(() -> t.mc.screen == desktop); k++)
                {
                    t.client(() -> { if (t.mc.screen != null) key(t, GLFW.GLFW_KEY_ESCAPE); return null; });
                    t.settle();
                    if (t.client(() -> t.mc.screen == null)) t.openInventory2();
                }
                break;
            }
            if (t.client(w::isClosed)) break;
            fits(t, w, "clicking " + what + " in " + name);
        }
        SelfTest.log("CLICKED " + name + " " + clicked);
        SelfTest.log("AROUND " + t.server(t::surroundings));
        t.synced();
        t.same(before);
        SelfTest.check(clicked.stream().noneMatch(s -> s.contains("RecipesGui") || s.contains("RecipeScreen")
            || s.contains("DisplayViewingScreen")), "click fell through to the recipe viewer: " + clicked);
        SelfTest.check(clicked.stream().noneMatch(s -> s.endsWith("NOT-OWNED")), "unreachable widgets: " + clicked);
    }

    record Spot(String name, double x, double y) {}

    static List<Spot> spots(Window w)
    {
        List<Spot> found = new ArrayList<>();
        if (!w.isClosed()) collect(w, w.getChild().children(), found, 0);
        return found;
    }

    static void collect(Window w, List<? extends GuiEventListener> children, List<Spot> found, int depth)
    {
        double scale = w.contentW() / (double) w.activeTab().naturalW;
        for (GuiEventListener g : children)
        {
            if (g instanceof AbstractWidget a && a.visible && a.active && a.getWidth() > 0 && a.getHeight() > 0)
                found.add(new Spot(a.getClass().getSimpleName(), w.contentX() + (a.getX() - w.activeTab().originX() + a.getWidth() / 2.0) * scale,
                    w.contentY() + (a.getY() + a.getHeight() / 2.0) * scale));
            if (depth < 4 && g instanceof ContainerEventHandler c && !(g instanceof Screen))
                collect(w, c.children(), found, depth + 1);
        }
    }

    static void trashSlot(SelfTest t) throws Exception
    {
        Slot trash = (Slot) Class.forName("net.blay09.mods.trashslot.client.TrashSlotGuiHandler").getMethod("getTrashSlot").invoke(null);
        for (int button = 0; button < 2; button++)
        {
            t.give(0, Items.EGG, 16);
            Map<String, Integer> before = t.census();
            Window inventory = t.openInventory();
            Window chest = t.open(t.place(0, Blocks.CHEST));
            t.client(() -> { inventory.setPosition(10, 60); chest.setPosition(260, 60); return null; });
            t.pause(500);
            SelfTest.log("trash slot at " + trash.x + "," + trash.y);
            t.click(inventory, t.slotOf(inventory, Items.EGG), 0);
            t.settle();
            for (int i = 0; i < 2; i++)
            {
                clickOn(t, chest, trash, button);
                t.same(before);
                t.synced();
            }
            t.client(() -> { WindowManager.hideAll(); return null; });
            t.settle();
        }

        t.give(0, Items.SADDLE, 1);
        Map<String, Integer> before = t.census();
        Window inventory = t.openInventory();
        t.pause(500);
        t.click(inventory, t.slotOf(inventory, Items.SADDLE), 0);
        t.settle();
        clickOn(t, inventory, trash, 0);
        SelfTest.check(!t.census().containsKey("saddle"), "trash slot in the inventory did not delete " + t.census());
        shot(t, "trash-slot");
        clickOn(t, inventory, trash, 0);
        t.same(before);
        t.synced();
    }

    static void clickOn(SelfTest t, Window w, Slot slot, int button) throws Exception
    {
        t.client(() ->
        {
            DesktopScreen d = (DesktopScreen) t.mc.screen;
            d.focusWindow(w);
            double[] a = t.at(w, slot);
            d.mouseClicked(a[0], a[1], button);
            d.mouseReleased(a[0], a[1], button);
            return null;
        });
        t.settle();
    }

    static void replacedInventory(SelfTest t) throws Exception
    {
        t.give(0, Items.WHEAT, 8);
        Window inventory = t.openInventory();
        t.client(() -> { inventory.setPosition(200, 60); return null; });
        Map<String, Integer> before = t.census();
        int count = t.client(() -> spots(inventory).size());
        for (int i = 0; i < count; i++)
        {
            int n = i;
            boolean opened = t.client(() ->
            {
                List<Spot> now = spots(inventory);
                if (n >= now.size()) return false;
                press(t, now.get(n).x(), now.get(n).y(), 0);
                release(t, now.get(n).x(), now.get(n).y(), 0);
                return true;
            });
            if (!opened) break;
            t.settle();
            if (!t.client(() -> t.mc.screen instanceof DesktopScreen)) break;
            Window replaced = t.client(() -> WindowManager.getAllOpenWindows().stream()
                .filter(w -> w.getChild().getMenu().containerId != 0).findFirst().orElse(null));
            if (replaced == null) continue;
            shot(t, "replaced-inventory");
            SelfTest.log("REPLACED " + replaced.getChild().getClass().getName());
            SelfTest.check(t.client(() -> replaced.activeTab().isPlayerInventory()), "not recognised as the inventory");
            fits(t, replaced, "replaced inventory");
            t.synced();
            t.same(before);
            return;
        }
        SelfTest.log("SKIP replaced inventory, no mod offers one");
    }

    static void toggleBook(SelfTest t, Window w) throws Exception
    {
        Spot toggle = t.client(() -> spots(w).stream().filter(s -> s.name().equals("ImageButton")).findFirst().orElseThrow());
        t.client(() ->
        {
            press(t, toggle.x(), toggle.y(), 0);
            release(t, toggle.x(), toggle.y(), 0);
            return null;
        });
        t.settle();
    }

    static void recipeBook(SelfTest t) throws Exception
    {
        t.server(() ->
        {
            var recipes = t.sp().server.getRecipeManager().getRecipes().stream()
                .filter(recipe -> recipe.getId().getNamespace().equals("minecraft")).toList();
            t.sp().awardRecipes(recipes);
            t.sp().getRecipeBook().setOpen(net.minecraft.world.inventory.RecipeBookType.CRAFTING, false);
            t.sp().getRecipeBook().sendInitialRecipeBook(t.sp());
            return null;
        });
        t.give(0, Items.WHEAT, 8);
        Window table = t.open(t.place(0, Blocks.CRAFTING_TABLE));
        Window inventory = t.openInventory();
        t.client(() -> { table.setPosition(200, 70); inventory.setPosition(420, 70); return null; });
        Map<String, Integer> before = t.census();
        if (ModList.get().isLoaded("emi") || t.client(() -> spots(table).stream().noneMatch(s -> s.name().equals("ImageButton"))))
        {
            SelfTest.log("SKIP recipe book, another mod replaces the button");
            return;
        }
        Spot toggle = t.client(() -> spots(table).stream().filter(s -> s.name().equals("ImageButton")).findFirst().orElseThrow());
        t.client(() -> { press(t, toggle.x(), toggle.y(), 0); release(t, toggle.x(), toggle.y(), 0); return null; });
        t.settle();
        shot(t, "recipe-book-open");
        SelfTest.check(t.client(() -> table.activeTab().originX() > 170), "recipe book did not open beside the table: "
            + t.client(() -> "width=" + table.getChild().width + " origin=" + table.activeTab().originX() + " visible="
                + ((net.minecraft.client.gui.screens.recipebook.RecipeUpdateListener) table.getChild()).getRecipeBookComponent().isVisible()
                + " open=" + t.mc.player.getRecipeBook().isOpen(net.minecraft.world.inventory.RecipeBookType.CRAFTING)));
        SelfTest.check(t.client(() -> inventory.activeTab().originX() == 0), "a second recipe book opened");
        fits(t, table, "opening the recipe book");
        double[] search = t.client(() -> new double[]{table.contentX() - 110, table.contentY() + 20});
        SelfTest.check(t.client(() -> ((DesktopScreen) t.mc.screen).isOverOwnArea(search[0], search[1])), "recipe book does not take clicks");
        t.client(() -> { press(t, search[0], search[1], 0); release(t, search[0], search[1], 0); return null; });
        t.client(() ->
        {
            key(t, GLFW.GLFW_KEY_E);
            for (char c : "bread".toCharArray()) t.mc.screen.charTyped(c, 0);
            return null;
        });
        t.settle();
        shot(t, "recipe-book-search");
        SelfTest.check(t.client(() -> t.mc.screen instanceof DesktopScreen && !table.isClosed()), "typing closed the window");
        double[] first = t.client(() -> new double[]{table.contentX() - 148 + 11 + 12, table.contentY() + 31 + 12});
        t.client(() -> { press(t, first[0], first[1], 0); release(t, first[0], first[1], 0); return null; });
        t.synced();
        shot(t, "recipe-book-placed");
        SelfTest.check(t.client(() -> table.getChild().getMenu().getSlot(0).getItem().is(Items.BREAD)),
            "clicking the recipe did not fill the table: " + t.client(() -> SelfTest.slots(table.getChild().getMenu()).toString()));
        t.same(before);
        Spot again = t.client(() -> spots(table).stream().filter(s -> s.name().equals("ImageButton")).findFirst().orElseThrow());
        t.client(() -> { press(t, again.x(), again.y(), 0); release(t, again.x(), again.y(), 0); return null; });
        t.settle();
        SelfTest.check(t.client(() -> table.activeTab().originX() == 0 && inventory.activeTab().originX() == 0), "recipe book did not close");
        t.synced();
        toggleBook(t, table);
        SelfTest.check(t.client(() -> table.activeTab().originX() > 170), "recipe book did not open again");
        toggleBook(t, inventory);
        shot(t, "recipe-book-inventory");
        SelfTest.check(t.client(() -> table.activeTab().originX() == 0 && inventory.activeTab().originX() > 170), "recipe book did not move to the inventory");
        toggleBook(t, inventory);
        t.client(() -> { t.mc.player.getRecipeBook().setFiltering(net.minecraft.world.inventory.RecipeBookType.CRAFTING, true); return null; });
        for (int i = 0; i < 6; i++)
        {
            toggleBook(t, i % 2 == 0 ? table : inventory);
            t.give(1 + i, i % 2 == 0 ? Items.OAK_LOG : Items.IRON_INGOT, 9);
            t.pause(300);
        }
        Window second = t.open(t.place(1, Blocks.CRAFTING_TABLE));
        t.settle();
        SelfTest.check(t.client(() -> second.activeTab().originX() > 170 && table.activeTab().originX() == 0
            && inventory.activeTab().originX() == 0), "a new window did not take over the recipe book");
        toggleBook(t, second);
        Map<String, Integer> after = t.census();
        t.synced();
        t.same(after);
    }

    static void lookup(SelfTest t, boolean turnPage) throws Exception
    {
        BlockPos chestPos = t.place(0, Blocks.CHEST);
        t.put(chestPos, 13, Items.STICK, 3);
        t.give(0, Items.OAK_PLANKS, 16);
        Window table = t.open(t.place(1, Blocks.CRAFTING_TABLE));
        Window chest = t.open(chestPos);
        t.client(() -> { table.setPosition(20, 40); chest.setPosition(200, 70); return null; });
        Map<String, Integer> before = t.census();
        double[] at = t.client(() -> t.at(chest, chest.getChild().getMenu().getSlot(13)));
        t.client(() -> { move(t, at[0], at[1]); return null; });
        t.settle();
        shot(t, "viewer-hover");
        if (turnPage)
        {
            double pageX = t.client(() -> t.mc.getWindow().getGuiScaledWidth() - 15.0);
            double pageY = me.guivnf.mods.windowedguis.client.window.Taskbar.HEIGHT + 12;
            SelfTest.check(t.client(() -> !((DesktopScreen) t.mc.screen).isOverOwnArea(pageX, pageY)),
                "the taskbar blocks the viewer's page arrow");
            t.client(() -> { press(t, pageX, pageY, 0); release(t, pageX, pageY, 0); return null; });
            t.settle();
            shot(t, "viewer-next-page");
            t.client(() -> { move(t, at[0], at[1]); return null; });
            t.settle();
        }
        boolean sortsWithR = ModList.get().isLoaded("inventoryprofilesnext") && ModList.get().isLoaded("jei");
        for (int key : sortsWithR ? new int[]{GLFW.GLFW_KEY_U} : new int[]{GLFW.GLFW_KEY_R, GLFW.GLFW_KEY_U})
        {
            Screen desktop = t.client(() -> t.mc.screen);
            t.client(() -> { key(t, key); return null; });
            t.settle();
            String opened = t.client(() -> String.valueOf(t.mc.screen == null ? null : t.mc.screen.getClass().getName()));
            shot(t, "viewer-" + (key == GLFW.GLFW_KEY_R ? "recipes" : "uses"));
            SelfTest.log("LOOKUP " + opened);
            SelfTest.check(t.client(() -> t.mc.screen != null && t.mc.screen != desktop), "lookup opened nothing");
            t.client(() -> { key(t, GLFW.GLFW_KEY_ESCAPE); return null; });
            t.settle();
            SelfTest.check(t.client(() -> t.mc.screen instanceof DesktopScreen d && d.getWindows().size() == 2),
                "desktop not restored after lookup: " + t.client(() -> String.valueOf(t.mc.screen)));
        }
        t.synced();
        t.same(before);
    }

    static void move(SelfTest t, double x, double y)
    {
        var win = t.mc.getWindow();
        MouseHandlerAccessor mouse = (MouseHandlerAccessor) t.mc.mouseHandler;
        mouse.windowedguis$setXpos(x * win.getScreenWidth() / win.getGuiScaledWidth());
        mouse.windowedguis$setYpos(y * win.getScreenHeight() / win.getGuiScaledHeight());
    }

    static void fits(SelfTest t, Window w, String when) throws Exception
    {
        String problem = t.client(() ->
        {
            var child = w.getChild();
            var size = (AbstractContainerScreenAccessor) child;
            boolean ok = size.windowedguis$getTopPos() >= 0 && child.height == size.windowedguis$getImageHeight()
                && w.getTabs().get(0).naturalH == size.windowedguis$getImageHeight();
            return ok ? null : "top=" + size.windowedguis$getTopPos() + " screen=" + child.height
                + " image=" + size.windowedguis$getImageHeight() + " window=" + w.getTabs().get(0).naturalH;
        });
        SelfTest.check(problem == null, "content does not fit its window after " + when + ": " + problem);
    }

    static void press(SelfTest t, double x, double y, int button) { button(t, x, y, button, GLFW.GLFW_PRESS); }

    static void release(SelfTest t, double x, double y, int button) { button(t, x, y, button, GLFW.GLFW_RELEASE); }

    static void button(SelfTest t, double x, double y, int button, int action)
    {
        move(t, x, y);
        call(t, "m_91530_", new Class<?>[]{long.class, int.class, int.class, int.class},
            t.mc.getWindow().getWindow(), button, action, 0);
    }

    static void drag(SelfTest t, double[] from, double[] to)
    {
        move(t, from[0], from[1]);
        var win = t.mc.getWindow();
        call(t, "m_91561_", new Class<?>[]{long.class, double.class, double.class}, win.getWindow(),
            to[0] * win.getScreenWidth() / win.getGuiScaledWidth(), to[1] * win.getScreenHeight() / win.getGuiScaledHeight());
    }

    static void scroll(SelfTest t, double x, double y, double amount)
    {
        move(t, x, y);
        call(t, "m_91526_", new Class<?>[]{long.class, double.class, double.class}, t.mc.getWindow().getWindow(), 0.0, amount);
    }

    static void call(SelfTest t, String name, Class<?>[] types, Object... args)
    {
        try { ObfuscationReflectionHelper.findMethod(MouseHandler.class, name, types).invoke(t.mc.mouseHandler, args); }
        catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
    }

    static void key(SelfTest t, int key)
    {
        long window = t.mc.getWindow().getWindow();
        t.mc.keyboardHandler.keyPress(window, key, GLFW.glfwGetKeyScancode(key), GLFW.GLFW_PRESS, 0);
        t.mc.keyboardHandler.keyPress(window, key, GLFW.glfwGetKeyScancode(key), GLFW.GLFW_RELEASE, 0);
    }

    static void shot(SelfTest t, String name) throws Exception
    {
        t.pause(150);
        t.client(() ->
        {
            Screenshot.grab(t.mc.gameDirectory, name + ".png", t.mc.getMainRenderTarget(), c -> {});
            return null;
        });
    }
}
