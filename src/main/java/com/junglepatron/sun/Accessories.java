package com.junglepatron.sun;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SimpleInventory;

/** Четыре слота аксессуаров: голова, тело, ноги, ступни. */
public final class Accessories {
    public static final int HEAD = 0, BODY = 1, LEGS = 2, FEET = 3;
    /** Положение столбца слотов относительно окна инвентаря. */
    public static final int X = -19, Y = 8;
    /** Клиент прячет слоты, пока открыта книга рецептов. */
    public static volatile boolean hidden;

    public interface Holder { SimpleInventory junglepatron$accessories(); }

    public static SimpleInventory of(PlayerEntity player) {
        return ((Holder) player).junglepatron$accessories();
    }
}
