package com.cloudmon;

import java.util.List;
import static com.cloudmon.Species.*;

/** Лидеры арен: по одному на каждый тип, от самого слабого к самому сильному. */
public enum Gyms {
    GRASS(Element.GRASS, "Лидер Флора", 8, MUSTAFRA, TURTOL),
    WATER(Element.WATER, "Лидер Марина", 12, AKVAN, BUL),
    FIRE(Element.FIRE, "Лидер Игнат", 17, FAIKOAL, FIREROD),
    ELECTRIC(Element.ELECTRIC, "Лидер Вольт", 21, ELEKTRO, LIGHTBLITZ, YELLOUBANI),
    ICE(Element.ICE, "Лидер Зима", 24, SNEZHIK, AISPIN),
    ROCK(Element.ROCK, "Лидер Гранит", 28, KAMNYUK, PANCIR, ROK),
    FIGHT(Element.FIGHT, "Лидер Борис", 32, YELLOUBANI, FITFOT, COMBATBRO),
    DARK(Element.DARK, "Лидер Мрак", 36, NIGHT, FIREWOLF, NIGHTING);

    public final Element element;
    public final String leader;
    public final int level;
    public final List<Species> team;

    Gyms(Element element, String leader, int level, Species... team) {
        this.element = element;
        this.leader = leader;
        this.level = level;
        this.team = List.of(team);
    }
}
