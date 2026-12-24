package com.cloudmon;

import java.util.Arrays;
import java.util.List;

public enum Element {
    NORMAL, FIRE, WATER, GRASS, ELECTRIC, ICE, ROCK, FIGHT, DARK, CHARM;

    public String title() {
        return switch (this) {
            case NORMAL -> "обычный"; case FIRE -> "огонь"; case WATER -> "вода"; case GRASS -> "трава";
            case ELECTRIC -> "электро"; case ICE -> "лёд"; case ROCK -> "камень"; case FIGHT -> "сила"; case DARK -> "ночь"; case CHARM -> "чары";
        };
    }

    /** По каким типам атаки этого типа бьют сильнее. */
    public List<Element> strongAgainst() {
        return switch (this) {
            case NORMAL -> List.of();
            case ELECTRIC -> List.of(WATER, DARK);
            case FIRE -> List.of(ICE, GRASS);
            case WATER -> List.of(FIRE, ROCK);
            case FIGHT -> List.of(CHARM, GRASS, ICE);
            case GRASS -> List.of(ROCK);
            case ICE -> List.of(WATER);
            case DARK -> List.of(CHARM, FIGHT, DARK);
            case CHARM -> List.of(CHARM, DARK);
            case ROCK -> List.of(ELECTRIC, FIRE);
        };
    }

    /** По каким типам урон слабее. */
    public List<Element> weakAgainst() {
        return switch (this) {
            case ELECTRIC -> List.of(ROCK, ICE);
            case FIRE, ROCK -> List.of(WATER);
            case WATER -> List.of(CHARM, DARK);
            case FIGHT -> List.of(DARK, FIRE);
            case DARK -> List.of(FIRE);
            case CHARM -> List.of(FIGHT);
            case NORMAL, GRASS, ICE -> List.of();
        };
    }

    /** Кто контрит этот тип. */
    public List<Element> counters() {
        return Arrays.stream(values()).filter(e -> e.strongAgainst().contains(this)).toList();
    }

    /** Множитель урона атаки этого типа по цели. */
    public double against(Element target) {
        if (strongAgainst().contains(target)) return 1.5;
        if (weakAgainst().contains(target)) return 0.6;
        return 1.0;
    }
}
