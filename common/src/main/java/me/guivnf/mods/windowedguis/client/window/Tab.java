package me.guivnf.mods.windowedguis.client.window;

import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import me.guivnf.mods.windowedguis.WindowedGuisMod;
import me.guivnf.mods.windowedguis.api.WindowedGuisApi;
import me.guivnf.mods.windowedguis.client.compat.BlockPicker;
import me.guivnf.mods.windowedguis.client.compat.ScreenEventBridge;
import me.guivnf.mods.windowedguis.compat.IconRenderCompat;
import me.guivnf.mods.windowedguis.compat.inventoryprofiles.InventoryProfilesCompat;
import me.guivnf.mods.windowedguis.compat.trashslot.TrashSlotCompat;
import me.guivnf.mods.windowedguis.compat.trashslot.TrashSlotView;
import me.guivnf.mods.windowedguis.config.WindowedGuisConfig;
import me.guivnf.mods.windowedguis.mixin.accessor.AbstractContainerScreenAccessor;
import me.guivnf.mods.windowedguis.mixin.accessor.ScreenAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import me.guivnf.mods.windowedguis.client.draw.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeUpdateListener;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.UUID;

public final class Tab
{
    private static final int CREATIVE_TAB_H = 28;
    private static final int MAX_REFITS = 4;
    private static final int TITLE_MARGIN = 16;
    private static final int RECIPE_BOOK_SCREEN_W = 379;

    public final AbstractContainerScreen<?> child;
    public final Object stateKey;
    final String savedKey;
    public int naturalW;
    public int naturalH;
    public boolean initialized;

    public int tintColor;
    private final Component originalTitle;
    private ContainerStatus status = ContainerStatus.IDLE;
    private long statusTick = -1;
    private final boolean showsArmor;
    List<?> profileButtons;
    List<RaisedTabs> raisedTabs = List.of();
    List<SideArea> sideAreas = List.of();
    private InventoryCrop crop;
    private int cropLayout;
    private boolean overlaid;
    TrashSlotView trashSlot;
    private int profileButtonsTop;

    public Tab(AbstractContainerScreen<?> child, Object stateKey)
    {
        this.child = child;
        this.stateKey = stateKey == null ? child.getClass() : stateKey;
        this.savedKey = SavedKey.of(this.stateKey);
        this.originalTitle = child.getTitle() == null ? TextComponent.EMPTY.copy() : child.getTitle();
        this.tintColor = WindowStatePersistence.tabColor(savedKey);
        this.showsArmor = child.getMenu().slots.stream().anyMatch(Tab::isArmorSlot);
    }

    void paint(int color)
    {
        tintColor = color;
        WindowStatePersistence.setTabColor(savedKey, color);
    }

    private static boolean isArmorSlot(Slot slot)
    {
        int index = slot.getContainerSlot();
        return slot.container instanceof Inventory inventory
            && index >= inventory.items.size() && index < inventory.items.size() + inventory.armor.size();
    }

    public void initOnce(Minecraft mc)
    {
        if (initialized) return;
        readNaturalSize();
        showName();
        child.init(mc, screenW(), naturalH);
        afterInit();
        WindowManager.getOrCreateDesktop().scheduleWidgetSeparation();
        initialized = true;
        refit(mc);
    }

    Component originalTitle()
    {
        return originalTitle;
    }

    private void showName()
    {
        WindowNames.Entry named = WindowNames.get(savedKey);
        String name = Minecraft.getInstance().font.plainSubstrByWidth(named.name(), naturalW - TITLE_MARGIN);
        ((ScreenAccessor) child).windowedguis$setTitle(named.hasName() ? new TextComponent(name) : originalTitle);
    }

    void applyName()
    {
        showName();
        child.resize(Minecraft.getInstance(), screenW(), naturalH);
        afterInit();
        WindowManager.getOrCreateDesktop().scheduleWidgetSeparation();
    }

    Component label()
    {
        WindowNames.Entry named = WindowNames.get(savedKey);
        if (named.hasName()) return new TextComponent(named.name());
        if (isPlayerInventory()) return new TranslatableComponent("container.inventory");
        String title = originalTitle.getString().isEmpty() ? child.getClass().getSimpleName() : originalTitle.getString();
        return new TextComponent(stateKey instanceof BlockPos pos ? title + " @ " + pos.toShortString() : title);
    }

    ContainerStatus status()
    {
        long now = Minecraft.getInstance().level == null ? 0 : Minecraft.getInstance().level.getGameTime();
        if (now != statusTick) status = ContainerStatus.of(child.getMenu());
        statusTick = now;
        return status;
    }

    private void afterInit()
    {
        trashSlot = TrashSlotCompat.afterInit(child);
        createProfileButtons();
    }

    private void createProfileButtons()
    {
        profileButtonsTop = TrashDock.bottomOf(this);
        ScreenContext.runMenuOnly(this, () -> profileButtons =
            InventoryProfilesCompat.createWindowButtons(child, naturalH, naturalH, profileButtonsTop));
    }

    void refreshProfileButtons()
    {
        if (profileButtons != null && TrashDock.bottomOf(this) != profileButtonsTop) createProfileButtons();
    }

    private boolean readNaturalSize()
    {
        AbstractContainerScreenAccessor access = (AbstractContainerScreenAccessor) child;
        int width = access.windowedguis$getImageWidth();
        int height = access.windowedguis$getImageHeight();
        boolean changed = width != naturalW || height != naturalH;
        naturalW = width;
        naturalH = height;
        return changed;
    }

    public boolean isPlayerInventory()
    {
        return child instanceof CreativeModeInventoryScreen || child.getMenu() instanceof InventoryMenu
            || showsArmor && stateKey instanceof Class<?>;
    }

    InventoryCrop crop()
    {
        boolean wanted = WindowedGuisConfig.hideInventoryInContainers && initialized && !isPlayerInventory() && child.width == naturalW
            && !WindowedGuisApi.keepsInventoryVisible(child.getClass());
        if (!wanted) return null;
        int layout = layoutHash();
        if (layout != cropLayout)
        {
            cropLayout = layout;
            crop = InventoryCropFinder.find(child, naturalW, naturalH,
                gg -> HeldTooltips.during(() -> render(gg, -InventoryCrop.FAR_OUT, -InventoryCrop.FAR_OUT, 0f)));
        }
        return overlaid ? null : crop;
    }

    void render(GuiGraphics gg, int mouseX, int mouseY, float partial)
    {
        try
        {
            TrashSlotCompat.withoutHint(() ->
                ScreenContext.runMenuOnly(this, () ->
                {
                    InventoryProfilesCompat.showButtons(profileButtons);
                    WindowManager.getOrCreateDesktop().withFrameOf(child, () -> child.render(gg.pose(), mouseX, mouseY, partial));
                }));
        }
        finally
        {
            InventoryProfilesCompat.showButtons(null);
        }
    }

    void updateCrop()
    {
        overlaid = false;
        InventoryCrop found = crop();
        overlaid = found != null && found.isOverlaid(child);
        raisedTabs = found == null || overlaid ? List.of() : RaisedTabs.find(child, found, naturalW);
        sideAreas = found == null || overlaid ? List.of() : RaisedTabs.findUnmoved(child, found, raisedTabs);
    }

    private int layoutHash()
    {
        int hash = 31 * (31 * naturalW + naturalH) + WindowManager.textureVersion();
        for (Slot slot : child.getMenu().slots) hash = 31 * hash + (slot.isActive() ? slot.x * 1009 + slot.y : 1);
        for (GuiEventListener listener : child.children())
        {
            if (listener instanceof AbstractWidget widget && widget.visible) hash = 31 * hash + widget.y * 1009 + widget.getHeight();
        }
        return hash;
    }

    boolean refit(Minecraft mc)
    {
        if (!initialized || !readNaturalSize() && child.width == screenW()) return false;
        int attempts = 0;
        do child.resize(mc, screenW(), naturalH);
        while ((readNaturalSize() || child.width != screenW()) && ++attempts < MAX_REFITS);
        afterInit();
        WindowManager.getOrCreateDesktop().scheduleWidgetSeparation();
        return true;
    }

    private RecipeBookComponent recipeBook()
    {
        return child instanceof RecipeUpdateListener screen ? screen.getRecipeBookComponent() : null;
    }

    private boolean isRecipeBookOpen()
    {
        RecipeBookComponent book = recipeBook();
        return book != null && book.isVisible();
    }

    private int screenW()
    {
        return isRecipeBookOpen() ? Math.max(naturalW, RECIPE_BOOK_SCREEN_W) : naturalW;
    }

    public int originX()
    {
        return child.width == naturalW ? 0 : ((AbstractContainerScreenAccessor) child).windowedguis$getLeftPos();
    }

    boolean ownsOutside(double x, double y)
    {
        double cmx = x - originX();
        int reach = Math.max(64, Math.max(naturalW, naturalH));
        if (isRecipeBookOpen() && x >= 0 && cmx < 0 && y >= 0 && y < naturalH) return true;
        if (cmx < -reach || cmx >= naturalW + reach || y < -reach || y >= naturalH + reach) return false;
        if (child instanceof CreativeModeInventoryScreen)
        {
            return cmx >= 0 && cmx < naturalW && y >= -CREATIVE_TAB_H && y < naturalH + CREATIVE_TAB_H;
        }
        if (InventoryProfilesCompat.isOver(profileButtons, x, y)) return true;
        AbstractContainerScreenAccessor access = (AbstractContainerScreenAccessor) child;
        int left = access.windowedguis$getLeftPos();
        int top = access.windowedguis$getTopPos();
        return access.windowedguis$hasClickedOutside(-reach, -reach, left, top, 0)
            && !access.windowedguis$hasClickedOutside(x, y, left, top, 0);
    }

    void removeChild()
    {
        ShiftTarget.forget(this);
        WindowManager.beginSuppressClose();
        try
        {
            ScreenEventBridge.closing(child);
            child.removed();
        }
        catch (RuntimeException e)
        {
            WindowedGuisMod.LOGGER.error("Closing {} failed", child.getClass().getName(), e);
        }
        finally
        {
            WindowManager.endSuppressClose();
        }
    }

    private BlockState iconState;
    private ItemStack blockIcon;

    private ItemStack cachedEntityIcon;

    private LivingEntity cachedLivingEntity;
    private long lastEntityResolveMs;
    private static final long ENTITY_RESOLVE_RETRY_MS = 1000L;

    private LivingEntity resolveLivingEntity()
    {
        if (!(stateKey instanceof UUID uuid)) return null;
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
        if (findEntity(uuid) instanceof LivingEntity living) cachedLivingEntity = living;
        return cachedLivingEntity;
    }

    private static Entity findEntity(UUID uuid)
    {
        for (Entity entity : Minecraft.getInstance().level.entitiesForRendering())
        {
            if (uuid.equals(entity.getUUID())) return entity;
        }
        return null;
    }

    private static final ResourceLocation
        WINDOWEDGUIS_GLINT = new ResourceLocation(
            "textures/misc/enchanted_glint_item.png");

    private static final int GLINT_TEX = 128;
    private static final long GLINT_U_PERIOD_MS = 13750L;
    private static final long GLINT_V_PERIOD_MS = 3750L;

    private boolean renderPlayerFace(GuiGraphics gg,
                                                   int x, int y, int size, boolean glint)
    {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        ResourceLocation skin = mc.player.getSkinTextureLocation();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);

        gg.blit(skin, x, y, size, size, 8f, 8f, 8, 8, 64, 64);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        gg.blit(skin, x, y, size, size, 40f, 8f, 8, 8, 64, 64);
        RenderSystem.disableBlend();

        if (glint)
        {
            RenderSystem.enableBlend();
            RenderSystem.blendFuncSeparate(
                GlStateManager.SourceFactor.SRC_COLOR,
                GlStateManager.DestFactor.ONE,
                GlStateManager.SourceFactor.ZERO,
                GlStateManager.DestFactor.ONE);
            RenderSystem.setShaderColor(0.55f, 0.5f, 0.95f, 1.0f);
            long now = System.currentTimeMillis();
            float uOff = (now % GLINT_U_PERIOD_MS) / (float) GLINT_U_PERIOD_MS * GLINT_TEX;
            float vOff = (now % GLINT_V_PERIOD_MS) / (float) GLINT_V_PERIOD_MS * GLINT_TEX;
            int window = Math.max(8, Math.min(GLINT_TEX, size * 2));
            gg.blit(WINDOWEDGUIS_GLINT,
                x, y, size, size, uOff, vOff, window, window, GLINT_TEX, GLINT_TEX);
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
        }
        return true;
    }

    public void renderIcon(GuiGraphics gg, int x, int y, int size)
    {
        Item chosen = WindowNames.get(savedKey).icon();
        if (chosen != null)
        {
            renderItemIcon(gg, new ItemStack(chosen), x, y, size);
            return;
        }
        if (isPlayerInventory() && renderPlayerFace(gg, x, y, size, child instanceof CreativeModeInventoryScreen)) return;

        LivingEntity le = resolveLivingEntity();
        if (le != null)
        {
            float fit = Math.max(le.getBbHeight(), le.getBbWidth());
            int modelScale = Math.max(2, Math.round((size * 0.85f) / Math.max(0.25f, fit)));
            int anchorX = x + size / 2;
            int anchorY = y + size - Math.max(1, size / 16);
            if (IconRenderCompat
                    .renderEntity(gg.pose(), anchorX, anchorY, modelScale, le)) return;
        }
        renderItemIcon(gg, taskbarIcon(), x, y, size);
    }

    private static void renderItemIcon(GuiGraphics gg, ItemStack icon, int x, int y, int size)
    {
        if (icon.isEmpty()) return;
        if (size == 16)
        {
            IconRenderCompat.renderItem(gg.pose(), icon, x, y);
            return;
        }
        float scale = size / 16.0f;
        PoseStack mv =
            RenderSystem.getModelViewStack();
        mv.pushPose();
        mv.translate(x, y, 0.0);
        mv.scale(scale, scale, 1.0f);
        RenderSystem.applyModelViewMatrix();
        IconRenderCompat.renderItem(gg.pose(), icon, 0, 0);
        mv.popPose();
        RenderSystem.applyModelViewMatrix();
    }

    public ItemStack taskbarIcon()
    {
        Minecraft mc = Minecraft.getInstance();
        if (stateKey instanceof BlockPos pos && mc.level != null)
        {
            BlockState state = mc.level.getBlockState(pos);
            if (state != iconState)
            {
                iconState = state;
                blockIcon = BlockPicker.pick(mc.player, mc.level, state, pos);
                if (blockIcon.isEmpty()) blockIcon = new ItemStack(state.getBlock());
                if (blockIcon.isEmpty())
                    blockIcon = new ItemStack(Registry.ITEM.get(Registry.BLOCK.getKey(state.getBlock())));
            }
            if (!blockIcon.isEmpty()) return blockIcon;
        }
        if (stateKey instanceof UUID uuid)
        {
            if (cachedEntityIcon == null && mc.level != null)
            {
                Entity entity = findEntity(uuid);
                SpawnEggItem egg = entity == null ? null : SpawnEggItem.byId(entity.getType());
                if (egg != null) cachedEntityIcon = new ItemStack(egg);
            }
            if (cachedEntityIcon != null) return cachedEntityIcon;
        }
        if (stateKey instanceof Item it)
        {
            return new ItemStack(it);
        }

        if (child instanceof CreativeModeInventoryScreen)
            return new ItemStack(Items.GRASS_BLOCK);
        if (isPlayerInventory())
            return new ItemStack(Items.LEATHER_CHESTPLATE);
        if (child instanceof MerchantScreen)
            return new ItemStack(Items.EMERALD);
        return new ItemStack(Items.PAPER);
    }
}
