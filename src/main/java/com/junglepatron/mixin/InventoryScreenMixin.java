package com.junglepatron.mixin;

import com.junglepatron.sun.Accessories;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.screen.ingame.RecipeBookScreen;
import net.minecraft.client.gui.screen.recipebook.RecipeBookWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin extends RecipeBookScreen<PlayerScreenHandler> {
    private InventoryScreenMixin(PlayerScreenHandler handler, RecipeBookWidget<?> book, PlayerInventory inventory, Text title) {
        super(handler, book, inventory, title);
    }

    @Inject(method = "drawBackground", at = @At("TAIL"))
    private void junglepatron$panel(DrawContext context, float delta, int mouseX, int mouseY, CallbackInfo ci) {
        Accessories.hidden = ((RecipeBookScreenAccessor) this).junglepatron$recipeBook().isOpen();
        if (Accessories.hidden) return;
        int left = this.x + Accessories.X, top = this.y + Accessories.Y;
        context.fill(left - 4, top - 4, left + 20, top + 74, 0xFFC6C6C6);
        for (int i = 0; i < 4; i++) {
            int sy = top + i * 18;
            context.fill(left - 1, sy - 1, left + 17, sy + 17, 0xFF373737);
            context.fill(left, sy, left + 17, sy + 17, 0xFFFFFFFF);
            context.fill(left, sy, left + 16, sy + 16, 0xFF8B8B8B);
        }
    }
}
