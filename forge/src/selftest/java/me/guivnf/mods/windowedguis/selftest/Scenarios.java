package me.guivnf.mods.windowedguis.selftest;

import me.guivnf.mods.windowedguis.client.window.DesktopScreen;
import me.guivnf.mods.windowedguis.client.window.Tab;
import me.guivnf.mods.windowedguis.client.window.Window;
import me.guivnf.mods.windowedguis.client.window.WindowManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.List;
import java.util.Map;
import java.util.Random;

final class Scenarios
{
    static final Block[] BLOCKS = {
        Blocks.CHEST, Blocks.CRAFTING_TABLE, Blocks.BARREL, Blocks.FURNACE, Blocks.CRAFTING_TABLE, Blocks.HOPPER
    };

    static final class SplitMenu extends AbstractContainerMenu
    {
        final ResultContainer result = new ResultContainer();
        final Slot extra = new Slot(result, 0, 0, 0);

        SplitMenu(Inventory inventory)
        {
            super(null, 0);
            addSlot(new Slot(inventory, 0, 0, 0));
            extra.index = 1;
        }

        @Override
        public Slot getSlot(int index) { return index == 1 ? extra : super.getSlot(index); }

        @Override
        public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }

        @Override
        public boolean stillValid(Player player) { return true; }
    }

    static void runAll(SelfTest t)
    {
        t.scenario("slots-outside-the-slot-list", () -> t.client(() ->
        {
            SplitMenu menu = new SplitMenu(new Inventory(t.mc.player));
            menu.initializeContents(1, List.of(ItemStack.EMPTY, new ItemStack(Items.EGG, 2)), ItemStack.EMPTY);
            SelfTest.check(menu.result.getItem(0).getCount() == 2, "the full update lost the result");
            menu.setItem(1, 2, new ItemStack(Items.EGG, 5));
            SelfTest.check(menu.result.getItem(0).getCount() == 5, "the slot update lost the result");
            return null;
        }));

        t.scenario("open-many", () ->
        {
            t.give(0, Items.ROTTEN_FLESH, 40);
            for (int i = 0; i < BLOCKS.length; i++) t.open(t.place(i, BLOCKS[i]));
            t.openInventory();
            t.synced();
            SelfTest.check(t.server(() -> SelfTest.serverMenus(t.sp()).size()) == BLOCKS.length, "not all menus stayed open");
        });

        t.scenario("move-across-windows", () ->
        {
            BlockPos a = t.place(0, Blocks.CHEST), b = t.place(1, Blocks.BARREL);
            t.put(a, 3, Items.EGG, 11);
            Map<String, Integer> before = t.census();
            Window wa = t.open(a), wb = t.open(b);
            t.click(wa, 3, 0);
            t.click(wb, 5, 0);
            t.synced();
            t.same(before);
            SelfTest.check(t.server(() -> ((net.minecraft.world.Container) t.sp().server.overworld()
                .getBlockEntity(b)).getItem(5).getCount()) == 11, "eggs never arrived in the barrel");
        });

        t.scenario("close-window-while-carrying", () ->
        {
            Window wa = t.open(t.place(0, Blocks.CHEST));
            Window wb = t.open(t.place(1, Blocks.BARREL));
            Window wc = t.open(t.place(2, Blocks.CRAFTING_TABLE));
            t.give(0, Items.ROTTEN_FLESH, 20);
            t.settle();
            Map<String, Integer> before = t.census();
            t.click(wa, t.invSlot(wa, 0), 0);
            t.settle();
            t.client(() -> { wb.close(); return null; });
            t.settle();
            t.client(() -> { wa.close(); return null; });
            t.settle();
            t.client(() -> { wc.close(); return null; });
            t.synced();
            t.same(before);
            SelfTest.check(t.server(() -> t.sp().inventoryMenu.getCarried().isEmpty()), "cursor item left behind");
        });

        t.scenario("container-broken-while-carrying", () ->
        {
            BlockPos a = t.place(0, Blocks.CHEST), b = t.place(1, Blocks.BARREL);
            t.put(a, 0, Items.EGG, 7);
            t.put(b, 0, Items.ENDER_PEARL, 9);
            Map<String, Integer> before = t.census();
            Window wa = t.open(a), wb = t.open(b);
            t.click(wa, 0, 0);
            t.settle();
            t.server(() -> t.sp().server.overworld().destroyBlock(b, false));
            t.synced();
            SelfTest.check(t.client(() -> t.mc.screen instanceof DesktopScreen && t.windowAt(a) != null),
                "breaking one container closed the others");
            t.server(() -> t.sp().server.overworld().destroyBlock(a, false));
            t.synced();
            Map<String, Integer> now = t.census();
            now.remove("chest"); now.remove("barrel");
            SelfTest.check(now.equals(before), "items changed: before=" + before + " after=" + now);
        });

        t.scenario("hide-while-carrying", () ->
        {
            Window wa = t.open(t.place(0, Blocks.CHEST));
            t.open(t.place(1, Blocks.BARREL));
            t.give(4, Items.SADDLE, 1);
            t.settle();
            Map<String, Integer> before = t.census();
            t.click(wa, t.invSlot(wa, 4), 0);
            t.settle();
            t.client(() -> { WindowManager.hideAll(); return null; });
            t.synced();
            t.same(before);
            SelfTest.check(t.server(() -> t.sp().inventoryMenu.getCarried().isEmpty()
                && t.sp().containerMenu.getCarried().isEmpty()), "cursor item stranded with no screen open");
        });

        t.scenario("disconnect-while-carrying", () ->
        {
            Window wa = t.open(t.place(0, Blocks.CHEST));
            Window ct = t.open(t.place(1, Blocks.CRAFTING_TABLE));
            Window ct2 = t.open(t.place(2, Blocks.CRAFTING_TABLE));
            t.give(0, Items.ROTTEN_FLESH, 30);
            t.give(1, Items.EGG, 5);
            t.give(2, Items.ENDER_PEARL, 6);
            t.settle();
            Map<String, Integer> before = t.census();
            t.click(ct, t.invSlot(ct, 0), 0);
            t.click(ct, 1, 0);
            t.click(ct2, t.invSlot(ct2, 1), 0);
            t.click(ct2, 2, 0);
            t.click(wa, t.invSlot(wa, 2), 0);
            t.settle();
            t.same(before);
            t.rejoin();
            t.synced();
            t.same(before);
        });

        t.scenario("death-with-open-windows", () ->
        {
            Window ct = t.open(t.place(1, Blocks.CRAFTING_TABLE));
            Window ct2 = t.open(t.place(2, Blocks.CRAFTING_TABLE));
            Window inv = t.openInventory();
            t.give(0, Items.ROTTEN_FLESH, 30);
            t.give(1, Items.EGG, 5);
            t.give(2, Items.ENDER_PEARL, 6);
            t.give(3, Items.SADDLE, 1);
            t.settle();
            Map<String, Integer> before = t.census();
            t.click(ct, t.invSlot(ct, 0), 0);
            t.click(ct, 1, 0);
            t.click(ct2, t.invSlot(ct2, 1), 0);
            t.click(ct2, 2, 0);
            t.click(inv, t.invSlot(inv, 3), 0);
            t.click(inv, 1, 0);
            t.click(ct2, t.invSlot(ct2, 2), 0);
            t.settle();
            t.same(before);
            t.server(() -> { t.sp().kill(); return null; });
            Thread.sleep(500);
            t.respawn();
            t.settle();
            t.same(before);
            t.synced();
            t.give(9, Items.POISONOUS_POTATO, 12);
            t.openInventory();
            t.synced();
        });

        t.scenario("dimension-change", () ->
        {
            Window ct = t.open(t.place(1, Blocks.CRAFTING_TABLE));
            t.openInventory();
            t.give(0, Items.ROTTEN_FLESH, 30);
            t.settle();
            Map<String, Integer> before = t.census();
            t.click(ct, t.invSlot(ct, 0), 0);
            t.click(ct, 1, 1);
            t.settle();
            t.server(() ->
            {
                t.sp().teleportTo(t.sp().server.getLevel(Level.NETHER), 0.5, 128, 0.5, 0, 0);
                return null;
            });
            t.until("nether", 60, () -> t.client(() -> t.mc.level.dimension() == Level.NETHER));
            t.until("terrain", 60, () -> t.client(() -> !(t.mc.screen
                instanceof net.minecraft.client.gui.screens.ReceivingLevelScreen)));
            t.settle();
            t.same(before);
            t.give(20, Items.EGG, 3);
            t.openInventory();
            t.synced();
        });

        t.scenario("container-id-wraparound", () ->
        {
            BlockPos chest = t.place(0, Blocks.CHEST);
            Window ct = t.open(t.place(1, Blocks.CRAFTING_TABLE));
            t.give(0, Items.ROTTEN_FLESH, 17);
            t.settle();
            Map<String, Integer> before = t.census();
            t.click(ct, t.invSlot(ct, 0), 0);
            t.click(ct, 5, 0);
            t.settle();
            for (int i = 0; i < 105; i++)
            {
                t.server(() ->
                {
                    ServerPlayer p = t.sp();
                    p.openMenu(p.server.overworld().getBlockState(chest).getMenuProvider(p.server.overworld(), chest));
                    return null;
                });
                int n = i;
                t.until("chest " + n, 10, () -> t.client(() -> t.all().size() > 1));
                t.client(() ->
                {
                    for (Window w : t.all()) if (w != ct) w.close();
                    return null;
                });
                t.until("chest closed " + n, 10, () -> t.server(() -> SelfTest.serverMenus(t.sp()).size()) <= 1);
            }
            t.settle();
            t.same(before);
            t.synced();
        });

        t.scenario("offhand-and-armor-while-chest-active", () ->
        {
            Window inv = t.openInventory();
            Window wa = t.open(t.place(0, Blocks.CHEST));
            t.click(wa, 0, 0);
            t.server(() ->
            {
                t.sp().setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                t.sp().setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.EGG, 4));
                return null;
            });
            t.synced();
            int expected = t.server(() -> t.sp().inventoryMenu.getSlot(45).getItem().getCount());
            SelfTest.check(t.client(() -> inv.getChild().getMenu().getSlot(45).getItem().getCount()) == expected, "offhand stale");
        });

        t.scenario("pickup-while-windows-open", () ->
        {
            t.openInventory();
            Window wa = t.open(t.place(0, Blocks.CHEST));
            t.click(wa, 0, 0);
            t.server(() ->
            {
                for (int i = 0; i < 12; i++) t.sp().getInventory().add(new ItemStack(Items.ROTTEN_FLESH));
                return null;
            });
            t.synced();
            t.client(() -> { WindowManager.hideAll(); return null; });
            t.server(() ->
            {
                for (int i = 0; i < 12; i++) t.sp().getInventory().add(new ItemStack(Items.EGG));
                return null;
            });
            t.synced();
            t.openInventory();
            t.synced();
        });

        t.scenario("reopen-same-block", () ->
        {
            BlockPos p = t.place(1, Blocks.CRAFTING_TABLE);
            Window ct = t.open(p);
            t.give(0, Items.ROTTEN_FLESH, 17);
            t.settle();
            Map<String, Integer> before = t.census();
            t.click(ct, t.invSlot(ct, 0), 0);
            t.click(ct, 5, 0);
            t.settle();
            t.client(() -> { WindowManager.hideAll(); return null; });
            t.settle();
            Window again = t.open(p);
            t.click(again, 5, 0);
            t.click(again, 6, 0);
            t.synced();
            t.same(before);
            SelfTest.check(t.server(() -> SelfTest.serverMenus(t.sp()).size()) == 1, "leaked a server menu");
        });

        t.scenario("close-inventory-returns-grid", () ->
        {
            Window inv = t.openInventory();
            Window wa = t.open(t.place(0, Blocks.CHEST));
            t.give(0, Items.ROTTEN_FLESH, 17);
            t.settle();
            Map<String, Integer> before = t.census();
            t.click(inv, t.invSlot(inv, 0), 0);
            t.click(inv, 2, 0);
            t.settle();
            t.client(() -> { inv.close(); return null; });
            t.synced();
            t.same(before);
            SelfTest.check(t.server(() -> t.sp().inventoryMenu.getCraftSlots().isEmpty()), "grid items stranded");
        });

        t.scenario("drag-onto-other-window-keeps-item", () ->
        {
            Window wa = t.open(t.place(0, Blocks.CHEST));
            Window wb = t.open(t.place(1, Blocks.BARREL));
            t.give(0, Items.ROTTEN_FLESH, 17);
            t.client(() -> { wa.setPosition(0, 20); wb.setPosition(230, 20); return null; });
            t.settle();
            t.click(wa, t.invSlot(wa, 0), 0);
            t.client(() ->
            {
                DesktopScreen d = (DesktopScreen) t.mc.screen;
                d.focusWindow(wa);
                double[] from = t.at(wa, wa.getChild().getMenu().getSlot(0));
                double[] to = t.at(wb, wb.getChild().getMenu().getSlot(4));
                d.mouseClicked(from[0], from[1], 0);
                d.mouseReleased(to[0], to[1], 0);
                return null;
            });
            t.synced();
            SelfTest.check(t.server(() -> SelfTest.drops(t.sp().server.overworld()).isEmpty()), "item was thrown on the ground");
        });

        t.scenario("server-closes-container", () ->
        {
            Window ct = t.open(t.place(1, Blocks.CRAFTING_TABLE));
            t.open(t.place(0, Blocks.CHEST));
            t.give(0, Items.ROTTEN_FLESH, 17);
            t.settle();
            Map<String, Integer> before = t.census();
            t.click(ct, t.invSlot(ct, 0), 0);
            t.click(ct, 5, 1);
            t.settle();
            t.server(() -> { t.sp().closeContainer(); return null; });
            t.synced();
            t.same(before);
        });

        t.scenario("click-in-window-server-already-closed", () ->
        {
            BlockPos pos = t.place(0, Blocks.CHEST);
            t.give(2, Items.ENDER_PEARL, 8);
            t.give(3, Items.EGG, 5);
            Window chest = t.open(pos);
            Window table = t.open(t.place(1, Blocks.CRAFTING_TABLE));
            int pearls = t.invSlot(chest, 2);
            Map<String, Integer> before = t.census();
            t.lag(150);
            try
            {
                t.server(() -> { t.sp().server.overworld().removeBlock(pos, false); return null; });
                Thread.sleep(100);
                t.raw(chest, pearls, 0, ClickType.QUICK_MOVE);
                t.raw(table, t.invSlot(table, 3), 0, ClickType.PICKUP);
                t.synced();
                t.same(before);
            }
            finally { t.lag(0); }
        });

        t.scenario("crafting-tables-keep-their-own-result", () ->
        {
            Window a = t.open(t.place(0, Blocks.CRAFTING_TABLE));
            Window b = t.open(t.place(1, Blocks.CRAFTING_TABLE));
            t.give(0, Items.OAK_LOG, 8);
            t.give(1, Items.ROTTEN_FLESH, 8);
            t.settle();
            t.raw(a, t.invSlot(a, 0), 0, ClickType.PICKUP);
            t.raw(a, 1, 1, ClickType.PICKUP);
            t.raw(b, t.invSlot(b, 0), 0, ClickType.PICKUP);
            t.synced();
            SelfTest.check(t.client(() -> a.getChild().getMenu().getSlot(0).hasItem()), "no result shown");
            int flesh = t.invSlot(b, 1);
            for (int i = 1; i <= 4; i++)
            {
                int slot = i;
                t.client(() ->
                {
                    t.rawNow(b, flesh, 0, ClickType.PICKUP);
                    t.rawNow(b, slot, 1, ClickType.PICKUP);
                    t.rawNow(b, flesh, 0, ClickType.PICKUP);
                    t.rawNow(a, 5, 0, ClickType.PICKUP);
                    return null;
                });
                t.synced();
            }
        });

        t.scenario("walk-away", () ->
        {
            Window ct = t.open(t.place(1, Blocks.CRAFTING_TABLE));
            t.open(t.place(0, Blocks.CHEST));
            t.give(0, Items.ROTTEN_FLESH, 17);
            t.settle();
            Map<String, Integer> before = t.census();
            t.click(ct, t.invSlot(ct, 0), 0);
            t.click(ct, 5, 0);
            t.settle();
            t.server(() -> { t.sp().teleportTo(60.5, -60, 0.5); return null; });
            t.synced();
            t.same(before);
            SelfTest.check(t.server(() -> SelfTest.serverMenus(t.sp()).isEmpty()), "remote menus stayed open");
        });

        UiScenarios.runAll(t);

        List<Block> modded = new java.util.ArrayList<>();
        for (String id : new String[]{"ironchest:iron_chest", "ironchest:diamond_chest", "sophisticatedstorage:barrel",
            "sophisticatedstorage:chest", "ae2:sky_stone_chest", "mekanism:bronze_barrel", "metalbarrels:iron_barrel",
            "sophisticatedbackpacks:backpack", "travelersbackpack:standard"})
        {
            var key = new net.minecraft.resources.ResourceLocation(id);
            if (net.minecraft.core.registries.BuiltInRegistries.BLOCK.containsKey(key))
                modded.add(net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(key));
        }
        SelfTest.log("modded blocks: " + modded);
        for (Block b : modded)
            t.scenario("modded-block-" + net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(b).toString()
                .replace(':', '.'), () ->
            {
                t.give(0, Items.ROTTEN_FLESH, 40);
                Window ct = t.open(t.place(1, Blocks.CRAFTING_TABLE));
                Window w = t.open(t.place(0, b));
                t.settle();
                Map<String, Integer> before = t.census();
                t.raw(w, t.invSlot(w, 0), 0, ClickType.QUICK_MOVE);
                t.settle();
                SelfTest.check(t.server(() -> t.sp().getInventory().getItem(0).isEmpty()), "shift click did nothing");
                t.raw(ct, 1, 0, ClickType.PICKUP);
                t.synced();
                t.same(before);
                t.raw(w, 0, 0, ClickType.PICKUP);
                t.raw(ct, 1, 1, ClickType.PICKUP);
                t.synced();
                t.same(before);
            });

        for (int lag : new int[]{0, 120})
            for (String id : new String[]{"sophisticatedbackpacks:backpack", "sophisticatedstorage:barrel"})
            {
                var key = new net.minecraft.resources.ResourceLocation(id);
                var upgrade = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(key.withPath("crafting_upgrade"));
                Block block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(key);
                if (upgrade == Items.AIR) continue;
                t.scenario("crafting-upgrade-" + key.getNamespace() + "-lag" + lag, () -> craftingUpgrade(t, block, upgrade, lag));
            }

        List<net.minecraft.world.item.Item> packs = new java.util.ArrayList<>();
        for (String id : new String[]{"sophisticatedbackpacks:backpack", "travelersbackpack:standard"})
        {
            var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(new net.minecraft.resources.ResourceLocation(id));
            if (item != Items.AIR) packs.add(item);
        }
        for (var pack : packs)
        {
            String name = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(pack).getNamespace();
            t.scenario("backpack-item-moved-while-open-" + name, () ->
            {
                t.give(0, pack, 1);
                t.give(1, Items.EGG, 16);
                t.settle();
                Window bp = useItem(t, 0);
                t.raw(bp, t.invSlot(bp, 1), 0, ClickType.QUICK_MOVE);
                t.settle();
                Window chest = t.open(t.place(0, Blocks.CHEST));
                Map<String, Integer> before = t.census();
                String held = t.server(() -> t.sp().getInventory().getItem(0).save(new CompoundTag()).toString());
                SelfTest.check(before.getOrDefault("egg", 0) == 16, "eggs not in backpack " + before + " held=" + held);
                t.raw(chest, t.invSlot(chest, 0), 0, ClickType.QUICK_MOVE);
                t.synced();
                t.same(before);
                t.raw(chest, t.invSlot(chest, 0), 0, ClickType.THROW);
                t.synced();
                t.same(before);
            });
            t.scenario("two-backpacks-" + name, () ->
            {
                t.give(0, pack, 1);
                t.give(1, pack, 1);
                t.give(2, Items.EGG, 16);
                t.settle();
                Window a = useItem(t, 0);
                t.raw(a, t.invSlot(a, 2), 0, ClickType.QUICK_MOVE);
                t.settle();
                Window b = useItem(t, 1);
                t.synced();
                Map<String, Integer> before = t.census();
                t.raw(b, 0, 0, ClickType.PICKUP);
                t.raw(b, 1, 0, ClickType.PICKUP);
                t.synced();
                t.same(before);
                t.client(() -> { WindowManager.hideAll(); return null; });
                t.synced();
                t.same(before);
            });
        }

        for (int lag : new int[]{0, 100})
            t.scenario("pick-up-items-with-windows-open-lag" + lag, () ->
            {
                t.openInventory2();
                Window chest = t.open(t.place(0, Blocks.CHEST));
                t.lag(lag);
                try
                {
                    for (int i = 0; i < 12; i++)
                    {
                        t.server(() ->
                        {
                            var p = t.sp();
                            var drop = new net.minecraft.world.entity.item.ItemEntity(p.level(), p.getX(), p.getY(), p.getZ(),
                                new ItemStack(Items.WHITE_WOOL, 5));
                            p.level().addFreshEntity(drop);
                            return null;
                        });
                        Thread.sleep(40);
                        if (i % 3 == 2) t.raw(chest, t.invSlot(chest, 0), 0, ClickType.QUICK_MOVE);
                    }
                    t.settle();
                    t.synced();
                    SelfTest.check(t.census().getOrDefault("white_wool", 0) == 60, "picked up " + t.census());
                }
                finally { t.lag(0); }
            });
        EquippedScenarios.runAll(t);
        for (ClickType type : new ClickType[]{ClickType.QUICK_MOVE, ClickType.THROW, ClickType.SWAP})
            for (boolean inventoryOpen : new boolean[]{true, false})
                t.scenario("late-update-then-close-" + type + (inventoryOpen ? "-with-inventory" : ""), () ->
                {
                    t.give(26, Items.EGG, 1);
                    t.settle();
                    if (inventoryOpen) t.openInventory2();
                    Window w = t.open(t.place(0, Blocks.CHEST));
                    int slot = t.invSlot(w, 26);
                    t.lag(300);
                    try
                    {
                        t.give(26, Items.EGG, 2);
                        Thread.sleep(120);
                        t.client(() ->
                        {
                            t.rawNow(w, slot, type == ClickType.THROW ? 1 : 0, type);
                            w.close();
                            return null;
                        });
                        t.synced();
                    }
                    finally { t.lag(0); }
                });

        List<Block> reopened = new java.util.ArrayList<>(List.of(Blocks.CHEST));
        modded.stream().filter(b -> net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(b).toString()
            .equals("sophisticatedstorage:chest")).forEach(reopened::add);
        for (Block b : reopened)
        {
            t.scenario("open-another-before-reply-" + net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(b).toString()
                .replace(':', '.'), () -> openBeforeReply(t, b));
        }

        int rounds = Integer.getInteger("wg.rounds", 6);
        for (int lag : new int[]{0, 40, 120})
            for (int seed = 1; seed <= rounds; seed++)
            {
                int s = seed;
                t.scenario("fuzz-survival-lag" + lag + "-seed" + s, () ->
                {
                    t.lag(lag);
                    try { fuzz(t, new Random(s * 7919L + lag), Integer.getInteger("wg.steps", 300), BLOCKS, List.of()); }
                    finally { t.lag(0); }
                });
                if (modded.isEmpty()) continue;
                t.scenario("fuzz-modded-lag" + lag + "-seed" + s, () ->
                {
                    t.lag(lag);
                    Random r = new Random(s * 104729L + lag);
                    Block[] blocks = new Block[7];
                    blocks[0] = Blocks.CHEST;
                    blocks[1] = Blocks.CRAFTING_TABLE;
                    for (int i = 2; i < blocks.length; i++) blocks[i] = modded.get(r.nextInt(modded.size()));
                    SelfTest.log("blocks " + List.of(blocks));
                    try { fuzz(t, r, Integer.getInteger("wg.steps", 300), blocks, packs); }
                    finally { t.lag(0); }
                });
            }
        for (int seed = 1; seed <= rounds; seed++)
        {
            int s = seed;
            t.scenario("fuzz-creative-seed" + s, () -> creative(t, new Random(s * 31L)));
        }
    }

    static void openBeforeReply(SelfTest t, Block block) throws Exception
    {
        BlockPos first = t.place(0, block), second = t.place(3, block);
        t.give(0, Items.EGG, 3);
        t.give(1, Items.SADDLE, 1);
        for (BlockPos pos : List.of(first, second))
        {
            Window w = t.open(pos);
            t.settle();
            t.raw(w, t.slotOf(w, pos == first ? Items.EGG : Items.SADDLE), 0, ClickType.QUICK_MOVE);
            t.settle();
            t.client(() -> { w.close(); return null; });
            t.settle();
        }
        Map<String, Integer> before = t.census();
        t.lag(120);
        try
        {
            for (BlockPos pos : List.of(first, first, second)) t.client(() ->
            {
                t.mc.gameMode.useItemOn(t.mc.player, net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos),
                        net.minecraft.core.Direction.UP, pos, false));
                return null;
            });
            t.settle();
            t.settle();
            int windows = t.client(() -> WindowManager.getAllOpenWindows().size());
            SelfTest.check(windows == 2, "expected one window per block, got " + windows);
            for (BlockPos pos : List.of(first, second))
            {
                net.minecraft.world.item.Item expected = pos == first ? Items.EGG : Items.SADDLE;
                SelfTest.check(t.client(() -> t.windowAt(pos) != null
                    && t.windowAt(pos).getChild().getMenu().getSlot(0).getItem().is(expected)), "wrong window for " + pos);
            }
            t.same(before);
            t.synced();
        }
        finally { t.lag(0); }
    }

    static Window useItem(SelfTest t, int hotbar) throws Exception
    {
        t.client(() ->
        {
            t.mc.player.getInventory().selected = hotbar;
            t.mc.gameMode.useItem(t.mc.player, net.minecraft.world.InteractionHand.MAIN_HAND);
            return null;
        });
        t.settle();
        return t.client(() ->
        {
            SelfTest.check(t.mc.screen instanceof DesktopScreen, "no window opened, screen=" + t.mc.screen);
            return ((DesktopScreen) t.mc.screen).getFocusedWindow();
        });
    }

    static void fuzz(SelfTest t, Random r, int steps, Block[] blocks, List<net.minecraft.world.item.Item> packs) throws Exception
    {
        BlockPos[] pos = new BlockPos[blocks.length];
        for (int i = 0; i < blocks.length; i++) pos[i] = t.place(i, blocks[i]);
        t.seedInventory(r);
        for (int i = 0; i < packs.size(); i++)
        {
            t.give(i, packs.get(i), 1);
            t.give(i + 4, packs.get(i), 1);
        }
        t.settle();
        for (int i = 0; i < 6; i++) t.put(pos[0], r.nextInt(27), SelfTest.LOOT[r.nextInt(4)], 1 + r.nextInt(16));
        t.server(() ->
        {
            t.sp().setInvulnerable(true);
            return null;
        });
        Map<String, Integer> before = t.census();
        StringBuffer trace = new StringBuffer();
        t.watch(() -> trace.substring(Math.max(0, trace.length() - 90)));
        for (int step = 0; step < steps; step++)
        {
            String did = step(t, r, pos);
            trace.append(step).append(':').append(did).append(' ');
            if (r.nextInt(4) == 0) Thread.sleep(r.nextInt(60));
            if (step % 50 == 49)
            {
                t.settle();
                try { t.same(before); t.synced(); }
                catch (AssertionError e)
                {
                    String tr = trace.toString();
                    throw new AssertionError(e.getMessage() + " at step " + step + " | "
                        + tr.substring(Math.max(0, tr.length() - 1400)));
                }
            }
        }
    }

    static String step(SelfTest t, Random r, BlockPos[] pos) throws Exception
    {
        int roll = r.nextInt(100);
        boolean desk = t.client(() -> t.mc.screen instanceof DesktopScreen d && !d.getWindows().isEmpty());
        if (!desk && r.nextInt(3) == 0)
        {
            int h = r.nextInt(9);
            t.client(() ->
            {
                t.mc.player.getInventory().selected = h;
                if (net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(
                    t.mc.player.getInventory().getSelected().getItem()).toString().contains("backpack"))
                    t.mc.gameMode.useItem(t.mc.player, net.minecraft.world.InteractionHand.MAIN_HAND);
                return null;
            });
            Thread.sleep(20 + 2L * t.lagMs);
            return "use" + h;
        }
        if (!desk || roll < 8)
        {
            int i = r.nextInt(pos.length + 1);
            t.client(() ->
            {
                if (i == pos.length) t.mc.setScreen(new InventoryScreen(t.mc.player));
                else t.mc.gameMode.useItemOn(t.mc.player, net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos[i]),
                        net.minecraft.core.Direction.UP, pos[i], false));
                return null;
            });
            if (!desk) Thread.sleep(20 + 2L * t.lagMs);
            return "open" + i;
        }
        return t.client(() ->
        {
            if (!(t.mc.screen instanceof DesktopScreen d) || d.getWindows().isEmpty()) return "none";
            List<Window> ws = d.getWindows();
            Window w = ws.get(r.nextInt(ws.size()));
            AbstractContainerMenu m = w.getChild().getMenu();
            String tag = "#" + m.containerId;
            if (roll < 12) { w.close(); return "close" + tag; }
            if (roll < 14) { WindowManager.hideAll(); return "hide"; }
            if (roll < 16) { w.setMinimized(true); WindowManager.minimizeWindow(w); return "min" + tag; }
            if (roll < 19)
            {
                if (WindowManager.getMinimized().isEmpty()) return "none";
                WindowManager.focusOrRestore(WindowManager.getMinimized().get(0));
                return "restore";
            }
            if (roll < 22 && ws.size() > 1)
            {
                Window o = ws.get(r.nextInt(ws.size()));
                if (o == w) return "none";
                for (Tab x : new java.util.ArrayList<>(w.getTabs())) o.addTab(x);
                w.getTabs().clear();
                d.removeWindow(w);
                d.focusWindow(o);
                return "merge" + tag;
            }
            if (roll < 25 && w.getTabs().size() > 1)
            {
                int k = r.nextInt(w.getTabs().size());
                if (r.nextBoolean()) WindowManager.detachTab(w, k, 50, 50);
                else w.setActiveIndex(k);
                return "tab" + tag;
            }
            int slot = r.nextInt(m.slots.size());
            int kind = r.nextInt(10);
            if (kind < 5) { int b = r.nextInt(2); t.clickNow(w, slot, b); return "click" + tag + "/" + slot + "b" + b; }
            if (kind < 7) { t.rawNow(w, slot, 0, ClickType.QUICK_MOVE); return "shift" + tag + "/" + slot; }
            if (kind == 7)
            {
                int b = r.nextInt(10) == 9 ? 40 : r.nextInt(9);
                t.rawNow(w, slot, b, ClickType.SWAP);
                return "swap" + tag + "/" + slot + "k" + b;
            }
            if (kind == 8)
            {
                if (!m.getCarried().isEmpty()) { t.rawNow(w, slot, 0, ClickType.PICKUP_ALL); return "all" + tag; }
                t.rawNow(w, slot, r.nextInt(2), ClickType.THROW);
                return "throw" + tag + "/" + slot;
            }
            if (m.getCarried().isEmpty()) return "none";
            int type = r.nextInt(2);
            t.rawNow(w, -999, AbstractContainerMenu.getQuickcraftMask(0, type), ClickType.QUICK_CRAFT);
            for (int i = 0; i < 4; i++)
            {
                int q = r.nextInt(m.slots.size());
                Slot s = m.getSlot(q);
                if (AbstractContainerMenu.canItemQuickReplace(s, m.getCarried(), true) && s.mayPlace(m.getCarried())
                    && m.canDragTo(s))
                    t.rawNow(w, q, AbstractContainerMenu.getQuickcraftMask(1, type), ClickType.QUICK_CRAFT);
            }
            t.rawNow(w, -999, AbstractContainerMenu.getQuickcraftMask(2, type), ClickType.QUICK_CRAFT);
            return "drag" + tag;
        });
    }

    static void craftingUpgrade(SelfTest t, Block block, net.minecraft.world.item.Item upgrade, int lag) throws Exception
    {
        BlockPos first = t.place(0, block), second = t.place(1, block), chest = t.place(2, Blocks.CHEST);
        t.give(0, upgrade, 1);
        t.give(1, upgrade, 1);
        t.give(2, Items.OAK_LOG, 8);
        t.settle();
        t.lag(lag);
        try
        {
            Window a = t.open(first), b = t.open(second);
            t.open(chest);
            for (Window w : List.of(a, b))
            {
                int upgradeSlot = t.client(() -> w.getChild().getMenu().slots.size());
                t.raw(w, t.invSlot(w, w == a ? 0 : 1), 0, ClickType.PICKUP);
                t.raw(w, upgradeSlot, 0, ClickType.PICKUP);
                t.synced();
            }
            int result = resultSlot(t, a);
            t.raw(a, t.invSlot(a, 2), 0, ClickType.PICKUP);
            t.raw(a, result - 9, 0, ClickType.PICKUP);
            t.synced();
            SelfTest.check(resultOf(t, a).is(Items.OAK_PLANKS), "no planks offered: " + resultOf(t, a));
            SelfTest.check(resultOf(t, b).isEmpty(), "the other window shows a result: " + resultOf(t, b));
            t.raw(a, result, 0, ClickType.PICKUP);
            t.raw(b, t.invSlot(b, 20), 0, ClickType.PICKUP);
            t.synced();
            t.raw(a, result, 0, ClickType.QUICK_MOVE);
            t.synced();
            SelfTest.check(resultOf(t, a).isEmpty(), "a used up recipe still shows " + resultOf(t, a));
            Map<String, Integer> after = t.census();
            SelfTest.check(after.getOrDefault("oak_planks", 0) == 32 && !after.containsKey("oak_log"),
                "eight logs turned into " + after);
        }
        finally { t.lag(0); }
    }

    static int resultSlot(SelfTest t, Window window) throws Exception
    {
        return t.client(() -> SelfTest.allSlots(window.getChild().getMenu()).stream()
            .filter(slot -> slot.container instanceof ResultContainer).findFirst()
            .orElseThrow(() -> new AssertionError("no crafting result slot")).index);
    }

    static ItemStack resultOf(SelfTest t, Window window) throws Exception
    {
        int result = resultSlot(t, window);
        return t.client(() -> window.getChild().getMenu().getSlot(result).getItem().copy());
    }

    static void creative(SelfTest t, Random r) throws Exception
    {
        BlockPos a = t.place(0, Blocks.CHEST), b = t.place(1, Blocks.BARREL);
        t.server(() -> { t.sp().setGameMode(GameType.CREATIVE); return null; });
        t.settle();
        t.openInventory2();
        t.open(a);
        t.open(b);
        for (int i = 0; i < 150; i++)
        {
            t.client(() ->
            {
                if (!(t.mc.screen instanceof DesktopScreen d) || d.getWindows().isEmpty()) return null;
                Window w = d.getWindows().get(r.nextInt(d.getWindows().size()));
                AbstractContainerMenu m = w.getChild().getMenu();
                t.clickNow(w, r.nextInt(m.slots.size()), r.nextInt(2));
                return null;
            });
            if (r.nextInt(3) == 0) Thread.sleep(r.nextInt(60));
        }
        t.synced();
    }
}
