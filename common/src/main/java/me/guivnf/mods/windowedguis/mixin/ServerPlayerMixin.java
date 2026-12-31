package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.server.MenuSession;
import me.guivnf.mods.windowedguis.server.MenuSessionHolder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.OptionalInt;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin implements MenuSessionHolder
{
    @Shadow private int containerCounter;

    @Unique private MenuSession windowedguis$session;

    @Override
    public MenuSession windowedguis$menuSession()
    {
        if (windowedguis$session == null)
        {
            windowedguis$session = new MenuSession((ServerPlayer) (Object) this);
        }
        return windowedguis$session;
    }

    @Inject(method = "restoreFrom", at = @At("TAIL"))
    private void windowedguis$keepVersion(ServerPlayer before, boolean alive, CallbackInfo ci)
    {
        windowedguis$menuSession().keepVersion(((MenuSessionHolder) before).windowedguis$menuSession());
    }

    @Inject(method = "openMenu(Lnet/minecraft/world/MenuProvider;)Ljava/util/OptionalInt;", at = @At("HEAD"))
    private void windowedguis$beginOpenMenu(MenuProvider provider, CallbackInfoReturnable<OptionalInt> cir)
    {
        windowedguis$menuSession().setOpening(true);
    }

    @Inject(method = "openMenu(Lnet/minecraft/world/MenuProvider;)Ljava/util/OptionalInt;", at = @At("RETURN"))
    private void windowedguis$endOpenMenu(MenuProvider provider, CallbackInfoReturnable<OptionalInt> cir)
    {
        windowedguis$menuSession().setOpening(false);
    }

    @Inject(method = "openHorseInventory", at = @At("HEAD"))
    private void windowedguis$beginOpenHorse(AbstractHorse horse, Container container, CallbackInfo ci)
    {
        windowedguis$menuSession().setOpening(true);
    }

    @Inject(method = "openHorseInventory", at = @At("RETURN"))
    private void windowedguis$endOpenHorse(AbstractHorse horse, Container container, CallbackInfo ci)
    {
        windowedguis$menuSession().setOpening(false);
    }

    @Inject(method = "initMenu", at = @At("HEAD"))
    private void windowedguis$trackMenu(AbstractContainerMenu menu, CallbackInfo ci)
    {
        windowedguis$menuSession().track(menu);
    }

    @Inject(method = "nextContainerCounter", at = @At("TAIL"))
    private void windowedguis$assignId(CallbackInfo ci)
    {
        while (windowedguis$menuSession().isIdInUse(containerCounter))
        {
            containerCounter = containerCounter % 100 + 1;
        }
        windowedguis$menuSession().announceOrigin(containerCounter);
    }

    @Inject(method = "closeContainer", at = @At("HEAD"), cancellable = true)
    private void windowedguis$beginClose(CallbackInfo ci)
    {
        if (!windowedguis$menuSession().beginServerClose()) ci.cancel();
    }

    @Inject(method = "closeContainer", at = @At("RETURN"))
    private void windowedguis$endClose(CallbackInfo ci)
    {
        windowedguis$menuSession().endServerClose();
    }

    @Inject(method = "doCloseContainer", at = @At("HEAD"), cancellable = true)
    private void windowedguis$beforeRemoved(CallbackInfo ci)
    {
        if (!windowedguis$menuSession().beforeRemoved()) ci.cancel();
    }

    @Inject(method = "doCloseContainer", at = @At("TAIL"))
    private void windowedguis$afterRemoved(CallbackInfo ci)
    {
        windowedguis$menuSession().afterRemoved();
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void windowedguis$tickMenus(CallbackInfo ci)
    {
        windowedguis$menuSession().tick();
    }
}
