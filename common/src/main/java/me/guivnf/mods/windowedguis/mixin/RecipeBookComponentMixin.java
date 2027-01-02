package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.client.window.ChildInput;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeBookPage;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.inventory.RecipeBookType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;

@Mixin(RecipeBookComponent.class)
public abstract class RecipeBookComponentMixin
{
    @Unique
    private static final Map<RecipeBookType, WeakReference<RecipeBookComponentMixin>> windowedguis$SHOWN = new HashMap<>();

    @Shadow @Final private RecipeBookPage recipeBookPage;
    @Shadow protected RecipeBookMenu<?> menu;
    @Shadow private boolean visible;

    @Unique private boolean windowedguis$initialized;
    @Unique private int windowedguis$toggledBy = -1;

    @Inject(method = "updateCollections", at = @At("HEAD"))
    private void windowedguis$replaceOtherBook(boolean resetPage, CallbackInfo ci)
    {
        WeakReference<RecipeBookComponentMixin> shown = windowedguis$SHOWN.get(menu.getRecipeBookType());
        RecipeBookComponentMixin other = shown == null ? null : shown.get();
        if (other == this) return;
        windowedguis$SHOWN.put(menu.getRecipeBookType(), new WeakReference<>(this));
        if (other == null) return;
        other.visible = false;
        other.recipeBookPage.setInvisible();
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void windowedguis$markInitialized(CallbackInfo ci)
    {
        windowedguis$initialized = true;
    }

    @Inject(method = "isVisibleAccordingToBookData", at = @At("HEAD"), cancellable = true)
    private void windowedguis$stayClosed(CallbackInfoReturnable<Boolean> cir)
    {
        if (windowedguis$initialized && !visible) cir.setReturnValue(false);
    }

    @Inject(method = "setVisible", at = @At("HEAD"))
    private void windowedguis$rememberClick(boolean visible, CallbackInfo ci)
    {
        windowedguis$toggledBy = ChildInput.clicks();
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void windowedguis$ignoreOpeningClick(double mx, double my, int button, CallbackInfoReturnable<Boolean> cir)
    {
        if (windowedguis$toggledBy == ChildInput.clicks()) cir.setReturnValue(false);
    }
}
