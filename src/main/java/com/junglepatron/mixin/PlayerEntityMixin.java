package com.junglepatron.mixin;

import com.junglepatron.sun.Accessories;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin implements Accessories.Holder {
    @Unique
    private SimpleInventory junglepatron$inventory;

    @Override
    public SimpleInventory junglepatron$accessories() {
        if (junglepatron$inventory == null) junglepatron$inventory = new SimpleInventory(4);
        return junglepatron$inventory;
    }

    @Inject(method = "writeCustomDataToNbt", at = @At("TAIL"))
    private void junglepatron$write(NbtCompound nbt, CallbackInfo ci) {
        PlayerEntity self = (PlayerEntity) (Object) this;
        NbtCompound tag = new NbtCompound();
        for (int i = 0; i < 4; i++) {
            ItemStack stack = junglepatron$accessories().getStack(i);
            if (!stack.isEmpty()) tag.put("s" + i, stack.toNbt(self.getRegistryManager()));
        }
        nbt.put("junglepatron_accessories", tag);
    }

    @Inject(method = "readCustomDataFromNbt", at = @At("TAIL"))
    private void junglepatron$read(NbtCompound nbt, CallbackInfo ci) {
        PlayerEntity self = (PlayerEntity) (Object) this;
        NbtCompound tag = nbt.getCompound("junglepatron_accessories");
        for (int i = 0; i < 4; i++)
            junglepatron$accessories().setStack(i, tag.contains("s" + i)
                ? ItemStack.fromNbtOrEmpty(self.getRegistryManager(), tag.getCompound("s" + i)) : ItemStack.EMPTY);
    }

    @Inject(method = "dropInventory", at = @At("TAIL"))
    private void junglepatron$drop(ServerWorld world, CallbackInfo ci) {
        if (world.getGameRules().getBoolean(GameRules.KEEP_INVENTORY)) return;
        PlayerEntity self = (PlayerEntity) (Object) this;
        for (int i = 0; i < 4; i++) {
            ItemStack stack = junglepatron$accessories().removeStack(i);
            if (!stack.isEmpty()) self.dropItem(stack, true, false);
        }
    }
}
