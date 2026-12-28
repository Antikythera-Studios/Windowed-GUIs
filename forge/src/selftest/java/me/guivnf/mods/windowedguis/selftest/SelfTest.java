package me.guivnf.mods.windowedguis.selftest;

import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.BundlePacket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.ConnectionProtocol;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPromise;
import me.guivnf.mods.windowedguis.client.window.DesktopScreen;
import me.guivnf.mods.windowedguis.client.window.Tab;
import me.guivnf.mods.windowedguis.client.window.Window;
import me.guivnf.mods.windowedguis.client.window.WindowManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.GenericDirtMessageScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.function.Supplier;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraft.world.inventory.ResultContainer;
import java.util.stream.Collectors;
import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

final class SelfTest implements Runnable
{
    interface Body { void run() throws Exception; }

    static final Item[] LOOT = {
        Items.ROTTEN_FLESH, Items.EGG, Items.POISONOUS_POTATO, Items.ENDER_PEARL, Items.SADDLE
    };
    private static final boolean REALTIME = Boolean.getBoolean("wg.realtime");
    private static final int LAG_SPEEDUP = 4;
    private static final int PAUSE_SPEEDUP = 3;
    static final String WORLD = "wgselftest";

    final Minecraft mc = Minecraft.getInstance();
    final List<String> failures = new ArrayList<>();
    final List<BlockPos> placed = new ArrayList<>();
    int passed;
    int lagMs;

    @Override
    public void run()
    {
        try
        {
            until("title screen", 600, () -> client(() -> mc.screen instanceof TitleScreen
                || mc.screen != null && mc.getOverlay() == null));
            client(() ->
            {
                mc.options.pauseOnLostFocus = false;
                mc.options.enableVsync().set(false);
                mc.options.framerateLimit().set(260);
                return null;
            });
            if (!REALTIME) hurry();
            createWorld();
            String session = System.getProperty("wg.session");
            if (session != null) Session.serve(java.nio.file.Path.of(session));
            Scenarios.runAll(this);
        }
        catch (Throwable t)
        {
            fail("harness", t);
        }
        log("DONE passed=" + passed + " failed=" + failures.size());
        for (String f : failures) log("FAILED " + f);
        try { quitWorld(); } catch (Throwable ignored) {}
        System.out.flush();
        Runtime.getRuntime().halt(failures.isEmpty() ? 0 : 1);
    }

    void runOnce() throws Exception
    {
        long start = System.nanoTime();
        for (int i = 0; i < 50; i++) client(() -> null);
        log("FRAME " + (System.nanoTime() - start) / 50_000 + " us, " + mc.getWindow().getWidth() + "x" + mc.getWindow().getHeight()
            + " distance=" + mc.options.renderDistance().get() + " graphics=" + mc.options.graphicsMode().get());
        Scenarios.runAll(this);
        reset();
        log("DONE passed=" + passed + " failed=" + failures.size() + " in " + (System.nanoTime() - start) / 1_000_000 + " ms");
        System.out.flush();
    }

    static void log(String s) { System.out.println("[SELFTEST] " + s); }

    void fail(String name, Throwable t)
    {
        failures.add(name + ": " + t);
        log("FAIL " + name + ": " + t);
        if (!(t instanceof AssertionError)) t.printStackTrace(System.out);
    }

    void scenario(String name, Body body)
    {
        String only = System.getProperty("wg.only");
        if (only != null && !name.matches(only)) return;
        long start = System.nanoTime();
        try
        {
            reset();
            body.run();
            passed++;
            log("PASS " + name);
        }
        catch (Throwable t) { fail(name, t); }
        log("TIME " + (System.nanoTime() - start) / 1_000_000 + " " + name);
    }

    <T> T client(Callable<T> c) throws Exception { return call(mc.submit(() -> wrap(c))); }

    <T> T server(Callable<T> c) throws Exception
    {
        MinecraftServer s = mc.getSingleplayerServer();
        if (s == null) throw new IllegalStateException("no server");
        return call(s.submit(() -> wrap(c)));
    }

    static <T> T wrap(Callable<T> c)
    {
        try { return c.call(); }
        catch (RuntimeException | Error e) { throw e; }
        catch (Exception e) { throw new RuntimeException(e); }
    }

    static <T> T call(java.util.concurrent.CompletableFuture<T> f) throws Exception
    {
        try { return f.get(600, TimeUnit.SECONDS); }
        catch (java.util.concurrent.ExecutionException e)
        {
            if (e.getCause() instanceof Error er) throw er;
            throw (Exception) e.getCause();
        }
    }

    void until(String what, int seconds, Callable<Boolean> c) throws Exception
    {
        long end = System.currentTimeMillis() + seconds * 1000L;
        while (System.currentTimeMillis() < end)
        {
            Boolean ok = null;
            try { ok = c.call(); } catch (TimeoutException | IllegalStateException | NullPointerException ignored) {}
            if (Boolean.TRUE.equals(ok)) return;
            Thread.sleep(2);
        }
        throw new AssertionError("timed out waiting for " + what);
    }

    void settle() throws Exception
    {
        for (int i = 0; i < 2; i++)
        {
            client(() -> null);
            Thread.sleep(lagMs + 5L);
            int from = server(() -> mc.getSingleplayerServer().getTickCount());
            until("server ticks", 60, () -> mc.getSingleplayerServer().getTickCount() >= from + 3);
            Thread.sleep(lagMs + 5L);
            client(() -> null);
        }
    }

    void pause(long ms) throws Exception
    {
        Thread.sleep(REALTIME ? ms : Math.max(20, ms / PAUSE_SPEEDUP));
        client(() -> null);
        client(() -> null);
    }

    private void hurry()
    {
        Thread thread = new Thread(() ->
        {
            while (true)
            {
                MinecraftServer server = mc.getSingleplayerServer();
                if (server != null && server.isReady() && !Boolean.getBoolean("wg.loading")) TickSpeed.hurry(server);
                java.util.concurrent.locks.LockSupport.parkNanos(1_000_000);
            }
        }, "wg-hurry");
        thread.setDaemon(true);
        thread.start();
    }

    ServerPlayer sp()
    {
        return mc.getSingleplayerServer().getPlayerList().getPlayers().get(0);
    }

    void createWorld() throws Exception
    {
        java.nio.file.Path old = mc.gameDirectory.toPath().resolve("saves").resolve(WORLD);
        if (java.nio.file.Files.exists(old))
            try (var files = java.nio.file.Files.walk(old))
            {
                files.sorted(java.util.Comparator.reverseOrder()).forEach(f -> f.toFile().delete());
            }
        client(() ->
        {
            GameRules rules = new GameRules();
            mc.createWorldOpenFlows().createFreshLevel(WORLD,
                new LevelSettings("wgselftest", GameType.SURVIVAL, false, Difficulty.PEACEFUL, true,
                    rules, WorldDataConfiguration.DEFAULT),
                new WorldOptions(1L, false, false),
                ra -> ra.registryOrThrow(Registries.WORLD_PRESET)
                    .getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
            return null;
        });
        joined();
    }

    void joined() throws Exception
    {
        until("join", 600, () -> client(() -> mc.player != null && mc.level != null
            && mc.getSingleplayerServer() != null && !mc.getSingleplayerServer().getPlayerList().getPlayers().isEmpty()));
        until("loading screens", 300, () -> client(() -> mc.screen == null
            || mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen
            || mc.screen instanceof DesktopScreen));
        for (int calm = 0; calm < 3; calm++)
        {
            until("a responsive client", 300, () -> client(() -> true));
            until("a responsive server", 300, () -> server(() -> true));
        }
        client(() -> { mc.setScreen(null); return null; });
        server(() ->
        {
            MinecraftServer s = mc.getSingleplayerServer();
            for (String g : new String[]{"doMobSpawning false", "doTileDrops true", "randomTickSpeed 0",
                "doImmediateRespawn true", "announceAdvancements false"})
                s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), "gamerule " + g);
            carveRoom(s.overworld());
            return null;
        });
        client(() ->
        {
            if (!Boolean.getBoolean("wg.nowire"))
                mc.getConnection().getConnection().channel().pipeline().addBefore("packet_handler", "wgwire", new Wire());
            return null;
        });
        if (lagMs > 0) applyLag();
        settle();
    }

    static void carveRoom(ServerLevel l)
    {
        for (BlockPos p : BlockPos.betweenClosed(-10, -61, -10, 10, -52, 10))
        {
            var state = (p.getY() == -61 ? Blocks.GRASS_BLOCK : Blocks.AIR).defaultBlockState();
            if (!l.getBlockState(p).is(state.getBlock())) l.setBlock(p, state, 2);
        }
    }

    void quitWorld() throws Exception
    {
        client(() ->
        {
            mc.level.disconnect();
            mc.clearLevel(new GenericDirtMessageScreen(Component.literal("bye")));
            mc.setScreen(new TitleScreen());
            return null;
        });
    }

    void rejoin() throws Exception
    {
        System.setProperty("wg.loading", "true");
        quitWorld();
        Thread.sleep(500);
        client(() -> { mc.createWorldOpenFlows().loadLevel(new TitleScreen(), WORLD); return null; });
        joined();
        System.setProperty("wg.loading", "false");
        log("REJOINED at server tick " + mc.getSingleplayerServer().getTickCount() + " holding " + census() + " drops=" + server(this::describeDrops));
    }

    void lag(int ms) throws Exception
    {
        lagMs = REALTIME ? ms : ms / LAG_SPEEDUP;
        applyLag();
    }

    private void applyLag() throws Exception
    {
        client(() ->
        {
            io.netty.channel.Channel ch = mc.getConnection().getConnection().channel();
            if (ch.pipeline().get("wglag") != null) ch.pipeline().remove("wglag");
            if (lagMs > 0) ch.pipeline().addBefore("packet_handler", "wglag", new Lag(lagMs));
            return null;
        });
    }

    static final Map<AbstractContainerMenu, List<ItemStack>> SEEN = java.util.Collections.synchronizedMap(new IdentityHashMap<>());

    static String name(Object msg)
    {
        if (msg instanceof net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket c)
        {
            var d = c.getData();
            StringBuilder b = new StringBuilder("custom " + c.getIdentifier() + " #");
            for (int i = 0; i < Math.min(28, d.readableBytes()); i++) b.append(d.getByte(d.readerIndex() + i)).append(',');
            return b.toString();
        }
        if (msg instanceof net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket p)
            return "setslot " + p.getContainerId() + "/" + p.getSlot() + "=" + p.getItem();
        if (msg instanceof net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket p)
            return "content " + p.getContainerId();
        return msg.getClass().getSimpleName();
    }

    static void traceServer(MinecraftServer s, String when)
    {
        ServerPlayer p = s.getPlayerList().getPlayers().get(0);
        StringBuilder b = new StringBuilder("TRACE server after " + when + " active=" + p.containerMenu.containerId
            + " state=" + p.inventoryMenu.getStateId() + " cursor=" + p.inventoryMenu.getCarried() + " |");
        for (AbstractContainerMenu m : serverMenus(p))
        {
            List<ItemStack> now = slots(m), old = SEEN.put(m, now);
            if (old == null || old.size() != now.size()) { b.append(" new ").append(m.containerId); continue; }
            for (int i = 0; i < now.size(); i++)
                if (!ItemStack.matches(old.get(i), now.get(i)))
                    b.append(' ').append(m.containerId).append('/').append(i).append(':').append(old.get(i)).append("->").append(now.get(i));
        }
        log(b.toString());
    }

    static void trace(String when)
    {
        if (when.contains("custom") && (when.contains("sophisticated") || when.contains("architectury")))
            log("TRACE ctx=" + Minecraft.getInstance().player.containerMenu.containerId + " " + when);
        if (Minecraft.getInstance().player == null) return;
        List<AbstractContainerMenu> menus = new ArrayList<>();
        menus.add(Minecraft.getInstance().player.inventoryMenu);
        for (Window w : WindowManager.getAllOpenWindows()) for (Tab t : w.getTabs())
            if (t.child.getMenu().getClass().getName().contains("p3pp3r")) menus.add(t.child.getMenu());
        for (AbstractContainerMenu m : menus)
        {
            List<ItemStack> now = slots(m), old = SEEN.put(m, now);
            if (old == null || old.size() != now.size()) { log("TRACE new menu " + m.containerId + " " + when); continue; }
            for (int i = 0; i < now.size(); i++)
                if (!ItemStack.matches(old.get(i), now.get(i)))
                    log("TRACE menu " + m.containerId + " slot " + i + " " + old.get(i) + " -> " + now.get(i) + " " + when);
        }
    }

    static final class Wire extends ChannelDuplexHandler
    {
        @Override
        public void channelRead(ChannelHandlerContext ctx, Object msg)
        {
            ctx.fireChannelRead(serialized(PacketFlow.CLIENTBOUND, msg));
        }

        @Override
        public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise p)
        {
            ctx.write(serialized(PacketFlow.SERVERBOUND, msg), p);
        }

        private static Object serialized(PacketFlow flow, Object msg)
        {
            if (!(msg instanceof Packet<?> packet) || msg instanceof BundlePacket<?>) return msg;
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            try
            {
                packet.write(buf);
                Packet<?> copy = ConnectionProtocol.PLAY.createPacket(flow, ConnectionProtocol.PLAY.getPacketId(flow, packet), buf);
                if (buf.isReadable()) throw new IllegalStateException(buf.readableBytes() + " bytes left");
                return copy;
            }
            catch (RuntimeException e)
            {
                log("WIRE " + msg.getClass().getName() + " " + e);
                return msg;
            }
        }
    }

    static final class Lag extends ChannelDuplexHandler
    {
        final int ms;
        Lag(int ms) { this.ms = ms; }
        @Override
        public void channelRead(ChannelHandlerContext ctx, Object msg)
        {
            ctx.executor().schedule(() ->
            {
                if (Boolean.getBoolean("wg.trace")) Minecraft.getInstance().execute(() -> trace("before " + name(msg)));
                ctx.fireChannelRead(msg);
                if (Boolean.getBoolean("wg.trace")) Minecraft.getInstance().execute(() -> trace("after " + name(msg)));
            }, ms, TimeUnit.MILLISECONDS);
        }
        @Override
        public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise p)
        {
            boolean trace = Boolean.getBoolean("wg.trace");
            String what = !trace ? null : msg instanceof net.minecraft.network.protocol.game.ServerboundContainerClickPacket c
                ? "click " + c.getContainerId() + "/" + c.getSlotNum() + " " + c.getClickType() + " state=" + c.getStateId()
                    + " carried=" + c.getCarriedItem() + " changed=" + c.getChangedSlots()
                : msg instanceof net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket c
                ? "payload " + c.getIdentifier() : null;
            if (what != null) log("TRACE send " + what);
            ctx.executor().schedule(() ->
            {
                ctx.writeAndFlush(msg, p);
                MinecraftServer s = Minecraft.getInstance().getSingleplayerServer();
                if (what != null) ctx.executor().schedule(() -> s.execute(() -> traceServer(s, what)), 1, TimeUnit.MILLISECONDS);
            }, ms, TimeUnit.MILLISECONDS);
        }
    }

    void reset() throws Exception
    {
        if (client(() -> mc.player == null)) rejoin();
        if (client(() -> mc.player.isDeadOrDying())) respawn();
        closeAllWindows();
        settle();
        server(() ->
        {
            ServerPlayer p = sp();
            p.setGameMode(GameType.SURVIVAL);
            ServerLevel l = p.server.overworld();
            for (BlockPos b : placed)
            {
                if (l.getBlockEntity(b) instanceof Container c) c.clearContent();
                l.setBlockAndUpdate(b, Blocks.AIR.defaultBlockState());
            }
            placed.clear();
            p.closeContainer();
            p.inventoryMenu.setCarried(ItemStack.EMPTY);
            p.inventoryMenu.getCraftSlots().clearContent();
            for (Slot worn : wornSlots(p)) worn.set(ItemStack.EMPTY);
            p.getInventory().clearContent();
            p.setHealth(20);
            p.teleportTo(l, 0.5, -60, 0.5, 0, 0);
            for (Mob e : l.getEntitiesOfClass(Mob.class, new AABB(-32, -70, -32, 32, -40, 32))) e.discard();
            p.removeAllEffects();
            for (ItemEntity e : drops(l)) e.discard();
            p.inventoryMenu.broadcastFullState();
            return null;
        });
        settle();
        client(() -> { mc.setScreen(null); return null; });
        settle();
        server(() ->
        {
            for (ItemEntity e : drops(sp().server.overworld())) e.discard();
            sp().getInventory().clearContent();
            return null;
        });
        settle();
    }

    static List<ItemEntity> drops(ServerLevel l)
    {
        return l.getEntitiesOfClass(ItemEntity.class, new AABB(-300, -100, -300, 300, 300, 300),
            e -> e.getOwner() != null || e.distanceToSqr(0, -60, 0) < 48 * 48);
    }

    void closeAllWindows() throws Exception
    {
        client(() ->
        {
            for (Window w : all()) try { w.close(); } catch (Throwable ignored) {}
            mc.setScreen(null);
            return null;
        });
        client(() ->
        {
            WindowManager.restoreHidden(WindowManager.getOrCreateDesktop());
            for (Window w : all()) try { w.close(); } catch (Throwable ignored) {}
            mc.setScreen(null);
            return null;
        });
    }

    List<Window> all() { return WindowManager.getAllOpenWindows(); }

    BlockPos place(int i, Block b) throws Exception
    {
        BlockPos p = new BlockPos(i % 2 == 0 ? 2 : -2, -60, i - 3);
        placed.add(p);
        server(() ->
        {
            ServerPlayer sp = sp();
            ServerLevel l = sp.server.overworld();
            if (BuiltInRegistries.BLOCK.getKey(b).getNamespace().equals("minecraft"))
            {
                l.setBlockAndUpdate(p, b.defaultBlockState());
                return null;
            }
            l.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
            ItemStack held = sp.getMainHandItem();
            ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(BuiltInRegistries.BLOCK.getKey(b)));
            sp.getInventory().setItem(sp.getInventory().selected, stack);
            sp.setShiftKeyDown(true);
            sp.setPose(Pose.CROUCHING);
            stack.useOn(new net.minecraft.world.item.context.UseOnContext(l, sp, InteractionHand.MAIN_HAND, stack,
                new BlockHitResult(Vec3.atCenterOf(p.below()).add(0, 0.5, 0), Direction.UP, p.below(), false)));
            sp.setShiftKeyDown(false);
            sp.setPose(Pose.STANDING);
            sp.getInventory().setItem(sp.getInventory().selected, held);
            check(l.getBlockState(p).is(b), "could not place " + b + ", found " + l.getBlockState(p) + " entities="
                + l.getEntities((Entity) null, new AABB(p).inflate(1)) + " stack=" + stack + " " + surroundings());
            return null;
        });
        settle();
        return p;
    }

    void give(int slot, Item item, int n) throws Exception
    {
        server(() ->
        {
            sp().getInventory().setItem(slot, new ItemStack(item, n));
            return null;
        });
    }

    void put(BlockPos p, int slot, Item item, int n) throws Exception
    {
        server(() ->
        {
            ((Container) sp().server.overworld().getBlockEntity(p)).setItem(slot, new ItemStack(item, n));
            return null;
        });
    }

    Window open(BlockPos p) throws Exception
    {
        client(() ->
        {
            mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(p), Direction.UP, p, false));
            return null;
        });
        try { until("window for " + p, 10, () -> client(() -> windowAt(p) != null)); }
        catch (AssertionError e)
        {
            throw new AssertionError(e.getMessage() + " clientScreen=" + client(() -> String.valueOf(mc.screen))
                + " keys=" + client(() ->
                {
                    List<Object> keys = new ArrayList<>();
                    for (Window w : all()) for (Tab t : w.getTabs()) keys.add(t.stateKey + "=" + t.child.getClass().getSimpleName());
                    return keys;
                }) + " serverMenu=" + server(() -> sp().containerMenu.getClass().getSimpleName())
                + " block=" + server(() -> sp().server.overworld().getBlockState(p).toString()));
        }
        settle();
        return client(() -> windowAt(p));
    }

    Window windowAt(BlockPos p)
    {
        DesktopScreen d = WindowManager.getCurrentDesktopOrNull();
        if (d == null || mc.screen != d) return null;
        for (Window w : d.getWindows())
            for (Tab t : w.getTabs()) if (p.equals(t.stateKey)) return w;
        return null;
    }

    Window openInventory() throws Exception
    {
        client(() -> { mc.setScreen(new InventoryScreen(mc.player)); return null; });
        settle();
        return client(() ->
        {
            for (Window w : all()) if (w.getChild() instanceof InventoryScreen) return w;
            throw new AssertionError("no inventory window");
        });
    }

    void openInventory2() throws Exception
    {
        client(() -> { mc.setScreen(new InventoryScreen(mc.player)); return null; });
        settle();
    }

    double[] at(Window w, Slot s)
    {
        AbstractContainerScreen<?> c = w.getChild();
        double sc = w.contentW() / (double) w.activeTab().naturalW;
        return new double[]{
            w.contentX() + (c.getGuiLeft() - w.activeTab().originX() + s.x + 8) * sc,
            w.contentY() + (c.getGuiTop() + s.y + 8) * sc};
    }

    void click(Window w, int slot, int button) throws Exception
    {
        client(() -> { clickNow(w, slot, button); return null; });
    }

    void clickNow(Window w, int slot, int button)
    {
        DesktopScreen d = (DesktopScreen) mc.screen;
        d.focusWindow(w);
        double[] a = at(w, w.getChild().getMenu().getSlot(slot));
        d.mouseClicked(a[0], a[1], button);
        d.mouseReleased(a[0], a[1], button);
    }

    void raw(Window w, int slot, int button, ClickType type) throws Exception
    {
        client(() -> { rawNow(w, slot, button, type); return null; });
    }

    void rawNow(Window w, int slot, int button, ClickType type)
    {
        ((DesktopScreen) mc.screen).focusWindow(w);
        activate(w);
        AbstractContainerMenu m = w.getChild().getMenu();
        mc.gameMode.handleInventoryMouseClick(m.containerId, slot, button, type, mc.player);
    }

    static void activate(Window w)
    {
        try
        {
            Method m = Window.class.getDeclaredMethod("promoteToActive");
            m.setAccessible(true);
            m.invoke(w);
        }
        catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
    }

    int slotOf(Window w, Item item) throws Exception
    {
        return client(() ->
        {
            for (Slot s : w.getChild().getMenu().slots) if (s.getItem().is(item)) return s.index;
            throw new AssertionError("no " + item + " in " + w.getChild().getClass().getSimpleName());
        });
    }

    int invSlot(Window w, int idx) throws Exception
    {
        return client(() ->
        {
            for (Slot s : w.getChild().getMenu().slots)
                if (s.container == mc.player.getInventory() && s.getContainerSlot() == idx) return s.index;
            throw new AssertionError("no inventory slot " + idx);
        });
    }

    @SuppressWarnings("unchecked")
    static Collection<AbstractContainerMenu> serverMenus(ServerPlayer p)
    {
        try
        {
            try
            {
                Class<?> c = Class.forName("me.guivnf.mods.windowedguis.server.MenuSession");
                Object s = c.getMethod("of", ServerPlayer.class).invoke(null, p);
                return new ArrayList<>((Collection<AbstractContainerMenu>) c.getMethod("menus").invoke(s));
            }
            catch (ClassNotFoundException e)
            {
                Class<?> c = Class.forName("me.guivnf.mods.windowedguis.server.ServerMenuTracker");
                Map<Integer, AbstractContainerMenu> m =
                    (Map<Integer, AbstractContainerMenu>) c.getMethod("get", ServerPlayer.class).invoke(null, p);
                return m == null ? List.of() : new ArrayList<>(m.values());
            }
        }
        catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
    }

    String surroundings()
    {
        ServerPlayer p = sp();
        return "health=" + p.getHealth() + " lastDamage=" + p.getLastDamageSource() + " effects=" + p.getActiveEffects()
            + " time=" + p.level().getDayTime() + " pos=" + p.position() + " in=" + p.getFeetBlockState()
            + " mobs=" + p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(24)).stream()
                .collect(Collectors.groupingBy(e -> e.getType().toShortString(), Collectors.counting()));
    }

    static void add(Map<String, Integer> m, ItemStack s)
    {
        if (s.isEmpty()) return;
        m.merge(BuiltInRegistries.ITEM.getKey(s.getItem()).getPath(), s.getCount(), Integer::sum);
        var handler = s.getCapability(ForgeCapabilities.ITEM_HANDLER);
        handler.ifPresent(h -> addAll(m, h));
        if (handler.isPresent() || !s.hasTag()) return;
        for (Tag t : s.getTag().getCompound("Inventory").getList("Items", Tag.TAG_COMPOUND))
        {
            CompoundTag item = (CompoundTag) t;
            if (!item.getString("id").equals("minecraft:air")) add(m, ItemStack.of(item));
        }
    }

    static void addAll(Map<String, Integer> m, IItemHandler h)
    {
        for (int i = 0; i < h.getSlots(); i++) add(m, h.getStackInSlot(i));
    }

    String describeDrops()
    {
        StringBuilder text = new StringBuilder();
        for (ServerLevel l : sp().server.getAllLevels())
            for (ItemEntity e : drops(l))
                text.append(e.getItem()).append('@').append(e.blockPosition().toShortString()).append(" age=").append(e.getAge())
                    .append(" owner=").append(e.getOwner() == null ? "none" : e.getOwner().getScoreboardName()).append("; ");
        return text.toString();
    }

    static void addBlock(Map<String, Integer> m, BlockEntity be)
    {
        if (be instanceof Container c) for (int i = 0; i < c.getContainerSize(); i++) add(m, c.getItem(i));
        else if (be != null) be.getCapability(ForgeCapabilities.ITEM_HANDLER).ifPresent(h -> addAll(m, h));
    }

    static List<Slot> wornSlots(ServerPlayer p)
    {
        return p.inventoryMenu.slots.stream().filter(s -> !(s.container instanceof Inventory)
            && !(s.container instanceof CraftingContainer) && !(s.container instanceof ResultContainer)).toList();
    }

    Map<String, Integer> census() throws Exception { return server(this::countItems); }

    Map<String, Integer> countItems()
    {
        ServerPlayer p = sp();
        Map<String, Integer> m = new TreeMap<>();
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) add(m, inv.getItem(i));
        add(m, p.containerMenu.getCarried());
        Map<Container, Boolean> seen = new IdentityHashMap<>();
        List<AbstractContainerMenu> menus = new ArrayList<>(serverMenus(p));
        menus.add(p.inventoryMenu);
        if (!menus.contains(p.containerMenu)) menus.add(p.containerMenu);
        for (AbstractContainerMenu menu : menus)
            for (Slot s : menu.slots)
                if (s.container instanceof CraftingContainer cc && seen.put(cc, true) == null)
                    for (int i = 0; i < cc.getContainerSize(); i++) add(m, cc.getItem(i));
        for (Slot worn : wornSlots(p)) add(m, worn.getItem());
        for (BlockPos b : placed)
            addBlock(m, p.server.overworld().getBlockEntity(b));
        for (ServerLevel l : p.server.getAllLevels())
            for (ItemEntity e : drops(l)) add(m, e.getItem());
        m.remove("grave_key");
        Integer fragments = m.remove("ender_pearl_fragment");
        if (fragments != null) m.merge("ender_pearl", fragments / 4, Integer::sum);
        if (fragments != null && fragments % 4 != 0) m.put("ender_pearl_fragment", fragments % 4);
        return m;
    }

    void watch(Supplier<String> now)
    {
        if (!Boolean.getBoolean("wg.watch")) return;
        watched = now;
        lastCount = null;
        if (watching) return;
        watching = true;
        watchPackets();
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent e) ->
        {
            if (e.phase != TickEvent.Phase.END || watched == null || e.getServer().getPlayerList().getPlayers().isEmpty()) return;
            Map<String, Integer> count = countItems();
            if (lastCount != null && !count.equals(lastCount))
                log("WATCH tick=" + e.getServer().getTickCount() + " " + difference(lastCount, count) + " during " + watched.get()
                    + " menus=" + serverMenus(sp()).stream().map(m -> m.containerId + ":" + m.getClass().getSimpleName()
                        + "/" + (m.slots.get(0).container instanceof ResultContainer ? m.slots.get(0).getItem() : "")).toList()
                    + " cursor=" + sp().containerMenu.getCarried() + " drops=" + describeDrops());
            lastCount = count;
        });
    }

    static io.netty.channel.Channel channelOf(Object listener)
    {
        Object at = listener;
        for (Class<?> wanted : new Class<?>[]{net.minecraft.network.Connection.class, io.netty.channel.Channel.class})
        {
            Object found = null;
            for (Class<?> c = at.getClass(); c != null && found == null; c = c.getSuperclass())
                for (var f : c.getDeclaredFields())
                    if (wanted.isAssignableFrom(f.getType()))
                        try { f.setAccessible(true); found = f.get(at); break; }
                        catch (IllegalAccessException e) { throw new RuntimeException(e); }
            at = found;
        }
        return (io.netty.channel.Channel) at;
    }

    private void watchPackets()
    {
        MinecraftServer server = mc.getSingleplayerServer();
        channelOf(sp().connection).pipeline().addBefore("packet_handler", "wgwatch", new ChannelDuplexHandler()
        {
            private Map<String, Integer> before;

            @Override
            public void channelRead(ChannelHandlerContext ctx, Object msg)
            {
                String text = msg instanceof net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket ? describe(msg) : null;
                server.execute(() -> before = countItems());
                ctx.fireChannelRead(msg);
                server.execute(() ->
                {
                    Map<String, Integer> after = countItems();
                    if (!after.equals(before)) log("PACKET " + (text == null ? describe(msg) : text) + " changed " + difference(before, after)
                        + " cursor=" + sp().containerMenu.getCarried());
                });
            }
        });
    }

    private String describe(Object msg)
    {
        if (msg instanceof net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket c)
            return "payload " + c.getIdentifier() + " " + io.netty.buffer.ByteBufUtil.hexDump(c.getData(), 0, c.getData().writerIndex());
        if (!(msg instanceof net.minecraft.network.protocol.game.ServerboundContainerClickPacket c)) return name(msg);
        AbstractContainerMenu menu = serverMenus(sp()).stream().filter(m -> m.containerId == c.getContainerId())
            .findFirst().orElse(sp().inventoryMenu);
        Slot slot = c.getSlotNum() >= 0 && c.getSlotNum() < menu.slots.size() ? menu.getSlot(c.getSlotNum()) : null;
        return "click " + c.getContainerId() + "/" + c.getSlotNum() + " " + c.getClickType() + " button=" + c.getButtonNum()
            + " carried=" + c.getCarriedItem() + " changed=" + c.getChangedSlots() + " menu=" + menu.getClass().getName()
            + " slot=" + (slot == null ? "none" : slot.getClass().getName() + " " + slot.getItem());
    }

    static String difference(Map<String, Integer> a, Map<String, Integer> b)
    {
        Map<String, Integer> d = new TreeMap<>(b);
        a.forEach((k, v) -> d.merge(k, -v, Integer::sum));
        d.values().removeIf(v -> v == 0);
        return d.toString();
    }

    private volatile Supplier<String> watched;
    private Map<String, Integer> lastCount;
    private boolean watching;

    void same(Map<String, Integer> before) throws Exception
    {
        Map<String, Integer> now = census();
        if (!now.equals(before)) throw new AssertionError("items changed: before=" + before + " after=" + now + " drops=" + server(this::describeDrops));
    }

    record Snap(int id, List<ItemStack> items) {}

    void synced() throws Exception
    {
        settle();
        List<ItemStack> sInv = server(() -> copy(sp().getInventory()));
        List<ItemStack> cInv = client(() -> copy(mc.player.getInventory()));
        for (int i = 0; i < sInv.size(); i++) eq("inventory[" + i + "]", sInv.get(i), cInv.get(i));
        eq("cursor", server(() -> sp().containerMenu.getCarried().copy()),
            client(() -> mc.player.containerMenu.getCarried().copy()));
        Map<Integer, List<ItemStack>> sm = server(() ->
        {
            Map<Integer, List<ItemStack>> m = new TreeMap<>();
            m.put(0, slots(sp().inventoryMenu));
            for (AbstractContainerMenu x : serverMenus(sp())) m.put(x.containerId, slots(x));
            return m;
        });
        Map<Integer, List<ItemStack>> cm = client(() ->
        {
            Map<Integer, List<ItemStack>> m = new TreeMap<>();
            m.put(0, slots(mc.player.inventoryMenu));
            List<Window> ws = new ArrayList<>(all());
            ws.addAll(hidden());
            for (Window w : ws) for (Tab t : w.getTabs())
                if (t.child.getMenu().containerId != 0) m.put(t.child.getMenu().containerId, slots(t.child.getMenu()));
                else if (t.child instanceof InventoryScreen && t.child.getMenu() != mc.player.inventoryMenu)
                    throw new AssertionError("inventory window bound to a dead player");
            return m;
        });
        if (!sm.keySet().equals(cm.keySet()))
            throw new AssertionError("open menus differ: server=" + sm.keySet() + " client=" + cm.keySet());
        Map<Integer, String> names = server(() ->
        {
            Map<Integer, String> m = new TreeMap<>();
            m.put(0, "inventory");
            for (AbstractContainerMenu x : serverMenus(sp())) m.put(x.containerId, x.getClass().getSimpleName());
            return m;
        });
        for (int id : sm.keySet())
            for (int i = 0; i < sm.get(id).size(); i++)
                eq("menu " + id + " " + names.get(id) + " slot " + i, sm.get(id).get(i), cm.get(id).get(i));
    }

    @SuppressWarnings("unchecked")
    static List<Window> hidden()
    {
        try
        {
            var f = WindowManager.class.getDeclaredField("HIDDEN");
            f.setAccessible(true);
            return (List<Window>) f.get(null);
        }
        catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
    }

    static List<ItemStack> copy(Container c)
    {
        List<ItemStack> l = new ArrayList<>();
        for (int i = 0; i < c.getContainerSize(); i++) l.add(c.getItem(i).copy());
        return l;
    }

    static List<Slot> allSlots(AbstractContainerMenu menu)
    {
        List<Slot> all = new ArrayList<>(menu.slots);
        try
        {
            Slot next = menu.getSlot(all.size());
            for (int i = all.size() + 1; next.index == i - 1; i++)
            {
                all.add(next);
                next = menu.getSlot(i);
            }
        }
        catch (IndexOutOfBoundsException ignored) {}
        return all;
    }

    static List<ItemStack> slots(AbstractContainerMenu menu)
    {
        return allSlots(menu).stream().map(slot -> withoutEmptyGrid(slot.getItem().copy())).toList();
    }

    static ItemStack withoutEmptyGrid(ItemStack stack)
    {
        if (stack.hasTag() && stack.getTag().contains("craftingInventory")
            && stack.getTag().getCompound("craftingInventory").getList("Items", Tag.TAG_COMPOUND).isEmpty())
            stack.removeTagKey("craftingInventory");
        return stack;
    }

    static void eq(String what, ItemStack server, ItemStack client)
    {
        ItemStack synced = server.copy();
        synced.setTag(server.getShareTag());
        if (!ItemStack.matches(server, client) && !ItemStack.matches(synced, client))
            throw new AssertionError(what + " differs: server=" + server + server.getTag()
                + " client=" + client + client.getTag());
    }

    static void check(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }

    void respawn() throws Exception
    {
        client(() -> { if (mc.player.isDeadOrDying()) mc.player.respawn(); return null; });
        until("respawn", 20, () -> client(() -> mc.player != null && mc.player.isAlive())
            && server(() -> sp().isAlive()));
        settle();
    }

    void seedInventory(Random r) throws Exception
    {
        for (int i = 0; i < 14; i++)
        {
            Item it = LOOT[r.nextInt(LOOT.length)];
            give(r.nextInt(36), it, 1 + r.nextInt(new ItemStack(it).getMaxStackSize()));
        }
        settle();
    }

}
