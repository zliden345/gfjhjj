package com.junglepatron.mixin;

import com.junglepatron.sun.Accessories;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.screen.ingame.RecipeBookScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Щелчок по слотам аксессуаров слева от окна не должен выбрасывать предмет. */
@Mixin(RecipeBookScreen.class)
public abstract class RecipeBookScreenMixin {
    @Inject(method = "isClickOutsideBounds", at = @At("HEAD"), cancellable = true)
    private void junglepatron$inside(double mouseX, double mouseY, int left, int top, int button,
                                     CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof InventoryScreen && !Accessories.hidden
                && mouseX >= left + Accessories.X - 4 && mouseX < left
                && mouseY >= top + Accessories.Y - 4 && mouseY < top + Accessories.Y + 76)
            cir.setReturnValue(false);
    }
}
