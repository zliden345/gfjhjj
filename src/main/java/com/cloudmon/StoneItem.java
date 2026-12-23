package com.cloudmon;

import net.minecraft.item.Item;

/** Камень-аксессуар одного типа. Надевается в ПК или правым кликом по своему клаудмону. */
public class StoneItem extends Item {
    public final Element element;

    public StoneItem(Element element, Settings settings) {
        super(settings);
        this.element = element;
    }
}
