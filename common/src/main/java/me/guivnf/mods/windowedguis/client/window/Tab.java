package me.guivnf.mods.windowedguis.client.window;

import me.guivnf.mods.windowedguis.compat.McCompat;

import me.guivnf.mods.windowedguis.mixin.accessor.AbstractContainerScreenAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class Tab
{
    public final AbstractContainerScreen<?> child;
    public Object stateKey;
    public int naturalW;
    public int naturalH;
    public boolean initialized;

    public int extentTop;
    public int extentBottom;
    public int extentLeft;
    public int extentRight;

    public int tintColor;

    public Tab(AbstractContainerScreen<?> child, Object stateKey)
    {
        this.child = child;
        this.stateKey = stateKey;
        this.tintColor = WindowManager.getTabColor(stateKey);
    }

    public void initOnce(Minecraft mc)
    {
        if (initialized) return;
        AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) child;
        naturalW = acc.windowedguis$getImageWidth();
        naturalH = acc.windowedguis$getImageHeight();
        child.init(mc, naturalW, naturalH);

        me.guivnf.mods.windowedguis.compat.ftblib.FtbLibSidebarCompat
            .stripFromChild(child);
        me.guivnf.mods.windowedguis.compat.darkmode.DarkModeEverywhereCompat
            .stripFromChild(child);
        if (stateKey == null) stateKey = child.getClass();
        initialized = true;

        recomputeExtents();

    }

    private String lastDetached;

    private int windowedguis$extentLimit()
    {
        return Math.max(64, Math.max(naturalW, naturalH));
    }

    private boolean windowedguis$withinReach(int rx, int ry, int rw, int rh)
    {
        if (rw <= 0 || rh <= 0) return false;
        int limit = windowedguis$extentLimit();
        if (rx + rw < -limit || rx > naturalW + limit) return false;
        if (ry + rh < -limit || ry > naturalH + limit) return false;
        return true;
    }

    private void windowedguis$accumulate(int[] e, int rx, int ry, int rw, int rh)
    {
        int limit = windowedguis$extentLimit();
        if (rx < 0) e[0] = Math.max(e[0], Math.min(limit, -rx));
        int rightOver = rx + rw - naturalW;
        if (rightOver > 0) e[1] = Math.max(e[1], Math.min(limit, rightOver));
        if (ry < 0) e[2] = Math.max(e[2], Math.min(limit, -ry));
        int bottomOver = ry + rh - naturalH;
        if (bottomOver > 0) e[3] = Math.max(e[3], Math.min(limit, bottomOver));
    }

    private void windowedguis$noteDetached(String what, int rx, int ry, int rw, int rh)
    {
        String key = what + "@" + rx + "," + ry + "," + rw + "," + rh;
        if (key.equals(lastDetached)) return;
        lastDetached = key;
        me.guivnf.mods.windowedguis.WindowedGuisMod.debug(
            "[WG] {} ignored for {} bounds {} outside {}x{}",
            what, child.getClass().getName(), key, naturalW, naturalH);
    }

    public void recomputeExtents()
    {
        int[] e = {0, 0, 0, 0};
        windowedguis$walk(child.children(), e, 0);

        net.minecraft.world.inventory.AbstractContainerMenu menu = child.getMenu();
        if (menu != null)
        {
            for (net.minecraft.world.inventory.Slot slot : menu.slots)
            {
                if (!windowedguis$withinReach(slot.x, slot.y, 18, 18))
                {
                    windowedguis$noteDetached("slot", slot.x, slot.y, 18, 18);
                    continue;
                }
                windowedguis$accumulate(e, slot.x, slot.y, 18, 18);
            }
        }

        if (child instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen)
        {
            e[2] = Math.max(e[2], 28);
        }

        if (child instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen
            && me.guivnf.mods.windowedguis.compat.trashslot.TrashSlotCompat.isPresent())
        {
            e[1] = Math.max(e[1],
                me.guivnf.mods.windowedguis.compat.trashslot.TrashSlotCompat
                    .WORKSPACE_PAD_RIGHT);
            e[3] = Math.max(e[3],
                me.guivnf.mods.windowedguis.compat.trashslot.TrashSlotCompat
                    .WORKSPACE_PAD_BOTTOM);
        }

        java.util.List<net.minecraft.client.renderer.Rect2i> extra =
            windowedguis$collectJeiCompatBounds();
        if (extra != null && !extra.isEmpty())
        {
            AbstractContainerScreenAccessor acc2 = (AbstractContainerScreenAccessor) child;
            int leftPos = acc2.windowedguis$getLeftPos();
            int topPos  = acc2.windowedguis$getTopPos();
            for (net.minecraft.client.renderer.Rect2i r : extra)
            {
                int rx = r.getX() - leftPos;
                int ry = r.getY() - topPos;
                int rw = r.getWidth();
                int rh = r.getHeight();
                if (!windowedguis$withinReach(rx, ry, rw, rh))
                {
                    windowedguis$noteDetached("panel", rx, ry, rw, rh);
                    continue;
                }
                windowedguis$accumulate(e, rx, ry, rw, rh);
            }
        }

        if (extentLeft != e[0] || extentRight != e[1]
            || extentTop != e[2] || extentBottom != e[3])
        {
            me.guivnf.mods.windowedguis.WindowedGuisMod.debug(
                "[WG] extents for {} now l={} r={} t={} b={} (gui {}x{})",
                child.getClass().getName(), e[0], e[1], e[2], e[3], naturalW, naturalH);
        }
        extentLeft = e[0];
        extentRight = e[1];
        extentTop = e[2];
        extentBottom = e[3];
    }

    private static final java.util.Map<Class<?>, java.lang.reflect.Method>
        JEI_BOUNDS_METHOD_CACHE = new java.util.HashMap<>();
    private static final java.lang.reflect.Method JEI_NO_METHOD;
    static
    {
        java.lang.reflect.Method sentinel;
        try { sentinel = Object.class.getMethod("hashCode"); }
        catch (NoSuchMethodException e) { throw new RuntimeException(e); }
        JEI_NO_METHOD = sentinel;
    }
    private static final String[] JEI_BOUND_METHOD_NAMES = {
        "getPanelBounds",
        "getExtraWindowBounds"
    };

    private java.util.List<net.minecraft.client.renderer.Rect2i> windowedguis$collectJeiCompatBounds()
    {
        java.lang.reflect.Method m = JEI_BOUNDS_METHOD_CACHE.computeIfAbsent(
            child.getClass(), Tab::windowedguis$findJeiBoundsMethod);
        if (m == JEI_NO_METHOD) return null;
        try
        {
            Object result = m.invoke(child);
            if (!(result instanceof java.util.List<?> raw)) return null;
            java.util.List<net.minecraft.client.renderer.Rect2i> out =
                new java.util.ArrayList<>(raw.size());
            for (Object o : raw)
            {
                if (o instanceof net.minecraft.client.renderer.Rect2i r) out.add(r);
            }
            return out;
        }
        catch (Throwable t)
        {
            return null;
        }
    }

    private static java.lang.reflect.Method windowedguis$findJeiBoundsMethod(Class<?> cls)
    {
        for (String name : JEI_BOUND_METHOD_NAMES)
        {
            try
            {
                java.lang.reflect.Method m = cls.getMethod(name);
                if (m.getParameterCount() == 0
                    && java.util.List.class.isAssignableFrom(m.getReturnType()))
                {
                    m.setAccessible(true);
                    return m;
                }
            }
            catch (NoSuchMethodException ignored) {}
        }
        return JEI_NO_METHOD;
    }

    private void windowedguis$walk(
        java.util.List<? extends net.minecraft.client.gui.components.events.GuiEventListener> listeners,
        int[] e, int depth)
    {
        if (depth > 4 || listeners == null) return;
        for (net.minecraft.client.gui.components.events.GuiEventListener l : listeners)
        {
            int[] b = windowedguis$readBounds(l);
            if (b != null && b[2] > 0 && b[3] > 0)
            {
                if (windowedguis$withinReach(b[0], b[1], b[2], b[3]))
                {
                    windowedguis$accumulate(e, b[0], b[1], b[2], b[3]);
                }
                else
                {
                    windowedguis$noteDetached(l.getClass().getName(), b[0], b[1], b[2], b[3]);
                }
            }
            if (l instanceof net.minecraft.client.gui.components.events.ContainerEventHandler ceh
                && !(l instanceof net.minecraft.client.gui.screens.Screen))
            {
                try { windowedguis$walk(ceh.children(), e, depth + 1); }
                catch (Throwable ignored) {}
            }
        }
    }

    private static final java.util.Map<Class<?>, java.lang.reflect.Method[]>
        BOUND_METHODS_CACHE = new java.util.HashMap<>();
    private static final java.lang.reflect.Method[] NO_METHODS = new java.lang.reflect.Method[0];

    private static int[] windowedguis$readBounds(
        net.minecraft.client.gui.components.events.GuiEventListener l)
    {

        if (l instanceof net.minecraft.client.gui.components.AbstractWidget aw)
        {
            return new int[]{McCompat.widgetX(aw), McCompat.widgetY(aw), aw.getWidth(), aw.getHeight()};
        }

        java.lang.reflect.Method[] ms = BOUND_METHODS_CACHE.computeIfAbsent(
            l.getClass(), Tab::windowedguis$findBoundMethods);
        if (ms == NO_METHODS) return null;
        try
        {
            return new int[]{
                (int) ms[0].invoke(l),
                (int) ms[1].invoke(l),
                (int) ms[2].invoke(l),
                (int) ms[3].invoke(l)
            };
        }
        catch (Throwable t)
        {
            return null;
        }
    }

    private static java.lang.reflect.Method[] windowedguis$findBoundMethods(Class<?> cls)
    {
        String[] names = {"getX", "getY", "getWidth", "getHeight"};
        java.lang.reflect.Method[] out = new java.lang.reflect.Method[4];
        for (int i = 0; i < 4; i++)
        {
            try
            {
                java.lang.reflect.Method m = cls.getMethod(names[i]);
                if (m.getReturnType() != int.class || m.getParameterCount() != 0) return NO_METHODS;
                m.setAccessible(true);
                out[i] = m;
            }
            catch (NoSuchMethodException e)
            {
                return NO_METHODS;
            }
        }
        return out;
    }

    private static java.lang.reflect.Method windowedguis$forgeCloneStackMethod;
    private static boolean windowedguis$forgeCloneStackResolved;

    private static ItemStack windowedguis$forgeCloneStack(
        net.minecraft.world.level.block.state.BlockState bs,
        net.minecraft.core.BlockPos pos,
        net.minecraft.client.multiplayer.ClientLevel level)
    {
        if (!windowedguis$forgeCloneStackResolved)
        {
            try
            {
                windowedguis$forgeCloneStackMethod = net.minecraft.world.level.block.Block.class
                    .getMethod("getCloneItemStack",
                        net.minecraft.world.level.block.state.BlockState.class,
                        net.minecraft.world.phys.HitResult.class,
                        net.minecraft.world.level.BlockGetter.class,
                        net.minecraft.core.BlockPos.class,
                        net.minecraft.world.entity.player.Player.class);
            }
            catch (NoSuchMethodException ignored) {}
            windowedguis$forgeCloneStackResolved = true;
        }
        if (windowedguis$forgeCloneStackMethod == null) return ItemStack.EMPTY;
        try
        {
            net.minecraft.client.player.LocalPlayer player = Minecraft.getInstance().player;

            net.minecraft.world.phys.BlockHitResult hit =
                new net.minecraft.world.phys.BlockHitResult(
                    new net.minecraft.world.phys.Vec3(
                        pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5),
                    net.minecraft.core.Direction.UP, pos, false);
            Object r = windowedguis$forgeCloneStackMethod.invoke(
                bs.getBlock(), bs, hit, level, pos, player);
            return r instanceof ItemStack stack ? stack : ItemStack.EMPTY;
        }
        catch (Throwable t)
        {
            return ItemStack.EMPTY;
        }
    }

    private ItemStack cachedEntityIcon;

    private net.minecraft.world.entity.LivingEntity cachedLivingEntity;
    private long lastEntityResolveMs;
    private static final long ENTITY_RESOLVE_RETRY_MS = 1000L;

    private net.minecraft.world.entity.LivingEntity windowedguis$resolveLivingEntity()
    {
        if (!(stateKey instanceof java.util.UUID uuid)) return null;
        if (cachedLivingEntity != null && !cachedLivingEntity.isRemoved()) return cachedLivingEntity;
        long now = System.currentTimeMillis();

        if (cachedLivingEntity == null && now - lastEntityResolveMs < ENTITY_RESOLVE_RETRY_MS)
        {
            return null;
        }
        lastEntityResolveMs = now;
        cachedLivingEntity = null;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        try
        {
            for (net.minecraft.world.entity.Entity ent : mc.level.entitiesForRendering())
            {
                if (!uuid.equals(ent.getUUID())) continue;
                if (ent instanceof net.minecraft.world.entity.LivingEntity le)
                {
                    cachedLivingEntity = le;
                    return le;
                }
                return null;
            }
        }
        catch (Throwable ignored) {}
        return null;
    }

    private static final net.minecraft.resources.ResourceLocation
        WINDOWEDGUIS_GLINT = new net.minecraft.resources.ResourceLocation(
            "textures/misc/enchanted_glint_item.png");

    private static final int GLINT_TEX = 128;
    private static final long GLINT_U_PERIOD_MS = 13750L;
    private static final long GLINT_V_PERIOD_MS = 3750L;

    private boolean windowedguis$renderPlayerFace(net.minecraft.client.gui.GuiGraphics gg,
                                                   int x, int y, int size, boolean glint)
    {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        net.minecraft.resources.ResourceLocation skin;
        try
        {
            skin = mc.player.getSkinTextureLocation();
        }
        catch (Throwable t)
        {
            return false;
        }
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1f, 1f, 1f, 1f);

        gg.blit(skin, x, y, size, size, 8f, 8f, 8, 8, 64, 64);

        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        gg.blit(skin, x, y, size, size, 40f, 8f, 8, 8, 64, 64);
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();

        if (glint)
        {

            com.mojang.blaze3d.systems.RenderSystem.enableBlend();
            com.mojang.blaze3d.systems.RenderSystem.blendFuncSeparate(
                com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_COLOR,
                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE,
                com.mojang.blaze3d.platform.GlStateManager.SourceFactor.ZERO,
                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);
            com.mojang.blaze3d.systems.RenderSystem.setShaderColor(0.55f, 0.5f, 0.95f, 1.0f);
            long now = System.currentTimeMillis();
            float uOff = (now % GLINT_U_PERIOD_MS) / (float) GLINT_U_PERIOD_MS * GLINT_TEX;
            float vOff = (now % GLINT_V_PERIOD_MS) / (float) GLINT_V_PERIOD_MS * GLINT_TEX;
            int window = Math.max(8, Math.min(GLINT_TEX, size * 2));
            gg.blit(WINDOWEDGUIS_GLINT,
                x, y, size, size, uOff, vOff, window, window, GLINT_TEX, GLINT_TEX);
            com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
            com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        }
        return true;
    }

    public void renderIcon(net.minecraft.client.gui.GuiGraphics gg, int x, int y, int size)
    {

        if (child instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen)
        {
            if (windowedguis$renderPlayerFace(gg, x, y, size, true)) return;
        }
        else if (child instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen)
        {
            if (windowedguis$renderPlayerFace(gg, x, y, size, false)) return;
        }

        net.minecraft.world.entity.LivingEntity le = windowedguis$resolveLivingEntity();
        if (le != null)
        {
            float fit = Math.max(le.getBbHeight(), le.getBbWidth());
            int modelScale = Math.max(2, Math.round((size * 0.85f) / Math.max(0.25f, fit)));
            int anchorX = x + size / 2;
            int anchorY = y + size - Math.max(1, size / 16);
            if (me.guivnf.mods.windowedguis.compat.IconRenderCompat
                    .renderEntity(gg, anchorX, anchorY, modelScale, le)) return;
        }
        ItemStack icon = taskbarIcon();
        if (icon.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (size == 16)
        {
            me.guivnf.mods.windowedguis.compat.IconRenderCompat.renderItem(gg, icon, x, y);
            return;
        }
        float scale = size / 16.0f;
        com.mojang.blaze3d.vertex.PoseStack mv =
            com.mojang.blaze3d.systems.RenderSystem.getModelViewStack();
        mv.pushPose();
        mv.translate(x, y, 0.0);
        mv.scale(scale, scale, 1.0f);
        com.mojang.blaze3d.systems.RenderSystem.applyModelViewMatrix();
        me.guivnf.mods.windowedguis.compat.IconRenderCompat.renderItem(gg, icon, 0, 0);
        mv.popPose();
        com.mojang.blaze3d.systems.RenderSystem.applyModelViewMatrix();
    }

    public ItemStack taskbarIcon()
    {
        Minecraft mc = Minecraft.getInstance();
        if (stateKey instanceof net.minecraft.core.BlockPos pos && mc.level != null)
        {
            try
            {
                var bs = mc.level.getBlockState(pos);

                ItemStack forge = windowedguis$forgeCloneStack(bs, pos, mc.level);
                if (!forge.isEmpty()) return forge;

                ItemStack picked = bs.getBlock().getCloneItemStack(mc.level, pos, bs);
                if (picked != null && !picked.isEmpty()) return picked;

                var item = bs.getBlock().asItem();
                if (item != Items.AIR) return new ItemStack(item);

                net.minecraft.resources.ResourceLocation blockId =
                    McCompat.blockKey(bs.getBlock());
                if (blockId != null)
                {
                    net.minecraft.world.item.Item byId =
                        McCompat.itemFromKey(blockId);
                    if (byId != null && byId != Items.AIR) return new ItemStack(byId);
                }
            }
            catch (Throwable ignored) {}
        }
        if (stateKey instanceof java.util.UUID uuid)
        {
            if (cachedEntityIcon != null) return cachedEntityIcon;
            if (mc.level != null)
            {
                try
                {
                    for (net.minecraft.world.entity.Entity ent : mc.level.entitiesForRendering())
                    {
                        if (!uuid.equals(ent.getUUID())) continue;
                        net.minecraft.world.item.SpawnEggItem egg =
                            net.minecraft.world.item.SpawnEggItem.byId(ent.getType());
                        if (egg != null)
                        {
                            cachedEntityIcon = new ItemStack(egg);
                            return cachedEntityIcon;
                        }
                        break;
                    }
                }
                catch (Throwable ignored) {}
            }
        }
        if (stateKey instanceof net.minecraft.world.item.Item it)
        {
            return new ItemStack(it);
        }

        if (child instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen)
            return new ItemStack(Items.GRASS_BLOCK);
        if (child instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen)
            return new ItemStack(Items.LEATHER_CHESTPLATE);
        if (child instanceof net.minecraft.client.gui.screens.inventory.MerchantScreen)
            return new ItemStack(Items.EMERALD);
        return new ItemStack(Items.PAPER);
    }
}
