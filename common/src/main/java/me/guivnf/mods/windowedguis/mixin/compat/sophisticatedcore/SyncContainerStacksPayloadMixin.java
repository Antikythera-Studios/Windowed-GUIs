package me.guivnf.mods.windowedguis.mixin.compat.sophisticatedcore;

import me.guivnf.mods.windowedguis.WindowedGuisMod;
import me.guivnf.mods.windowedguis.client.window.WindowManager;
import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;
import java.util.List;

@Pseudo
@Mixin(targets = "net.p3pp3rf1y.sophisticatedcore.network.SyncContainerStacksPayload", remap = false)
public class SyncContainerStacksPayloadMixin
{
    @Unique private static Field windowedguis$WINDOW_ID;
    @Unique private static Field windowedguis$STATE_ID;
    @Unique private static Field windowedguis$ITEM_STACKS;
    @Unique private static Field windowedguis$CARRIED_STACK;
    @Unique private static boolean windowedguis$reflectInited;
    @Unique private static boolean windowedguis$reflectFailed;

    @Unique
    private static void windowedguis$initReflection(Class<?> cls)
    {
        if (windowedguis$reflectInited || windowedguis$reflectFailed) return;
        try
        {
            windowedguis$WINDOW_ID = cls.getDeclaredField("windowId");
            windowedguis$STATE_ID = cls.getDeclaredField("stateId");
            windowedguis$ITEM_STACKS = cls.getDeclaredField("itemStacks");
            windowedguis$CARRIED_STACK = cls.getDeclaredField("carriedStack");
            windowedguis$WINDOW_ID.setAccessible(true);
            windowedguis$STATE_ID.setAccessible(true);
            windowedguis$ITEM_STACKS.setAccessible(true);
            windowedguis$CARRIED_STACK.setAccessible(true);
            windowedguis$reflectInited = true;
        }
        catch (Throwable t)
        {
            WindowedGuisMod.LOGGER.warn(
                "[WG-compat-SB] reflection setup failed for SyncContainerStacksPayload - falling back to SB default", t);
            windowedguis$reflectFailed = true;
        }
    }

    @SuppressWarnings("unchecked")
    @Inject(method = "handlePayload", at = @At("HEAD"), cancellable = true, remap = false)
    private static void windowedguis$rerouteToTrackedMenu(@Coerce Object msg, @Coerce Object context, CallbackInfo ci)
    {
        try
        {
            if (msg == null) return;
            windowedguis$initReflection(msg.getClass());
            if (!windowedguis$reflectInited) return;
            int windowId = windowedguis$WINDOW_ID.getInt(msg);
            int stateId = windowedguis$STATE_ID.getInt(msg);
            List<ItemStack> itemStacks = (List<ItemStack>) windowedguis$ITEM_STACKS.get(msg);
            ItemStack carriedStack = (ItemStack) windowedguis$CARRIED_STACK.get(msg);

            if (Minecraft.getInstance().player == null) return;
            AbstractContainerMenu target = WindowManager.findMenuByContainerId(windowId);
            if (target == null) return;
            target.initializeContents(stateId, itemStacks, carriedStack);
            ci.cancel();
        }
        catch (Throwable t)
        {
            WindowedGuisMod.LOGGER.warn("[WG-compat-SB] rerouteToTrackedMenu failed - falling back to SB default", t);
        }
    }
}
