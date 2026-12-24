package com.cloudmon;

import java.util.List;
import static com.cloudmon.Element.*;

public enum Species {
    FIREROD("firerod", "Файерод", FIRE, 100, 60,
        new Move("Искровой укус", FIRE, 22, 95, 0), new Move("Огненный хвост", FIRE, 32, 80, 0),
        new Move("Жаркое дыхание", FIRE, 26, 90, 0), new Move("Бросок", NORMAL, 18, 100, 0)),
    AKVAN("akvan", "Акван", WATER, 115, 45,
        new Move("Пузыри", WATER, 22, 100, 0), new Move("Большая волна", WATER, 34, 75, 0),
        new Move("Удар плавником", NORMAL, 18, 100, 0), new Move("Весёлая улыбка", NORMAL, 0, 100, 25)),
    MUSTAFRA("mustafra", "Мустафра", GRASS, 125, 35,
        new Move("Травяной хлыст", GRASS, 24, 95, 0), new Move("Листопад", GRASS, 30, 85, 0),
        new Move("Цветение", GRASS, 0, 100, 30), new Move("Бодание", NORMAL, 20, 95, 0)),
    BLITZ("blitz", "Блиц", ELECTRIC, 90, 80,
        new Move("Разряд", ELECTRIC, 24, 95, 0), new Move("Молния", ELECTRIC, 36, 70, 0),
        new Move("Царапка", NORMAL, 18, 100, 0), new Move("Быстрый прыжок", NORMAL, 22, 90, 0)),
    UGOLEK("ugolek", "Уголёк", FIRE, 95, 65,
        new Move("Уголёк-бросок", FIRE, 23, 95, 0), new Move("Вспышка", FIRE, 33, 75, 0),
        new Move("Теплый сон", FIRE, 0, 100, 22), new Move("Толчок", NORMAL, 19, 100, 0)),
    BUL("bul", "Буль", WATER, 110, 50,
        new Move("Плевок водой", WATER, 24, 95, 0), new Move("Ливень", WATER, 32, 80, 0),
        new Move("Прыжок", NORMAL, 20, 95, 0), new Move("Кваканье", NORMAL, 16, 100, 0)),
    SNEZHIK("snezhik", "Снежик", ICE, 105, 55,
        new Move("Снежок", ICE, 23, 100, 0), new Move("Метель", ICE, 34, 75, 0),
        new Move("Ледяной клюв", ICE, 27, 90, 0), new Move("Шлепок", NORMAL, 18, 100, 0)),
    KAMNYUK("kamnyuk", "Камнюк", ROCK, 135, 25,
        new Move("Камнепад", ROCK, 33, 80, 0), new Move("Каменный кулак", ROCK, 26, 95, 0),
        new Move("Отдых", ROCK, 0, 100, 30), new Move("Таран", NORMAL, 22, 90, 0)),
    AKVARIO("akvario", "Акварио", AKVAN, 160, 55, new Move("Цунами", WATER, 44, 80, 0)),
    BULKON("bulkon", "Булькон", BUL, 145, 75, new Move("Водный сюрикен", WATER, 40, 92, 0)),
    LIGHTBLITZ("lightblitz", "Лайтблиц", BLITZ, 130, 95, new Move("Громовой рывок", ELECTRIC, 42, 85, 0)),
    ROK("rok", "Рок", KAMNYUK, 185, 40, new Move("Рог-таран", ROCK, 44, 80, 0)),
    AISPIN("aispin", "Айспин", SNEZHIK, 150, 60, new Move("Ледяная буря", ICE, 42, 85, 0)),
    FAIKOAL("faikoal", "Файкоал", UGOLEK, 135, 80, new Move("Огненный вихрь", FIRE, 42, 85, 0)),
    BIGBUL("bigbul", "Бигбул", MUSTAFRA, 180, 45, new Move("Ярость чащи", GRASS, 43, 85, 0)),
    FIREWOLF("firewolf", "Файервулф", FIREROD, 175, 80, new Move("Волчье пламя", FIRE, 40, 90, 0)),
    FITFOT("fitfot", "Фит-Фот", FIGHT, 125, 55,
        new Move("Хук", FIGHT, 26, 95, 0), new Move("Мощный апперкот", FIGHT, 35, 75, 0),
        new Move("Водяной кулак", WATER, 28, 90, 0), new Move("Брызги", WATER, 20, 100, 0)),
    TURTOL("turtol", "Туртол", GRASS, 130, 30,
        new Move("Лиана", GRASS, 25, 95, 0), new Move("Семенная бомба", GRASS, 33, 80, 0),
        new Move("Панцирный отдых", GRASS, 0, 100, 28), new Move("Удар панцирем", NORMAL, 22, 95, 0)),
    NIGHT("night", "Найт", DARK, 100, 75,
        new Move("Теневые когти", DARK, 27, 95, 0), new Move("Жуткая улыбка", DARK, 21, 100, 0),
        new Move("Ночной кошмар", DARK, 36, 75, 0), new Move("Укус", NORMAL, 22, 95, 0)),
    ELEKTRO("elektro", "Электро", ELECTRIC, 105, 90,
        new Move("Искровой пинок", ELECTRIC, 27, 95, 0), new Move("Гром-прыжок", ELECTRIC, 36, 75, 0),
        new Move("Двойной удар", FIGHT, 26, 90, 0), new Move("Апперкот лапой", FIGHT, 31, 80, 0)),
    COMBATBRO("combatbro", "Комбатбро", FITFOT, 175, 65, new Move("Удар чемпиона", FIGHT, 44, 85, 0)),
    NIGHTING("nighting", "Найтинг", NIGHT, 145, 90, new Move("Бездонная тьма", DARK, 44, 85, 0)),
    YELLOUBANI("yelloubani", "Йелоубани", ELEKTRO, 150, 105, new Move("Громовой кросс", ELECTRIC, 43, 85, 0)),
    PANCIR("pancir", "Панцирь", TURTOL, 185, 40, new Move("Корневой таран", GRASS, 42, 88, 0)),
    AKVALOT("akvalot", "Аквалот", WATER, 115, 50,
        new Move("Водные брызги", WATER, 22, 100, 0), new Move("Кристальный поток", WATER, 32, 80, 0),
        new Move("Удар хвостиком", NORMAL, 19, 100, 0), new Move("Регенерация", WATER, 0, 100, 28)),
    GIDRALOT("gidralot", "Гидралот", AKVALOT, 175, 60, new Move("Ледяной кристалл", ICE, 43, 85, 0)),
    SHADOWLEAF("shadowleaf", "Шадоулиф", GRASS, 120, 35,
        new Move("Корни-хваталки", GRASS, 25, 95, 0), new Move("Тёмная листва", DARK, 31, 85, 0),
        new Move("Взгляд из дупла", DARK, 22, 100, 0), new Move("Соки земли", GRASS, 0, 100, 26)),
    SHADOWLEAFAN("shadowleafan", "Шадоулифан", SHADOWLEAF, 180, 45, new Move("Ветви кошмара", DARK, 44, 85, 0)),
    ROKROK("rokrok", "РокРок", ROCK, 125, 35,
        new Move("Каменный бросок", ROCK, 26, 90, 0), new Move("Крепкий кулак", FIGHT, 25, 95, 0),
        new Move("Обвал", ROCK, 33, 75, 0), new Move("Удар лбом", NORMAL, 21, 95, 0)),
    STOUNGOL("stoungol", "Стоунгол", ROKROK, 190, 40, new Move("Сокрушающий удар", FIGHT, 45, 82, 0)),
    FROST("frost", "Фрост", ICE, 95, 80,
        new Move("Морозные когти", ICE, 25, 95, 0), new Move("Ледяное дыхание", ICE, 31, 85, 0),
        new Move("Кошачий прыжок", NORMAL, 21, 95, 0), new Move("Мурлыканье", ICE, 0, 100, 22)),
    FROSTIGR("frostigr", "Фростигр", FROST, 150, 95, new Move("Клык мерзлоты", ICE, 44, 85, 0)),
    FAIR("fair", "Фейр", CHARM, 100, 70,
        new Move("Волшебная пыльца", CHARM, 24, 100, 0), new Move("Чарующий луч", CHARM, 33, 80, 0),
        new Move("Взмах крыльев", NORMAL, 18, 100, 0), new Move("Светлая мечта", CHARM, 0, 100, 28)),
    FIREFAIR("firefair", "ФайрФейр", FAIR, FIRE, 145, 85, new Move("Огненные чары", FIRE, 43, 85, 0)),
    AKVAFAIR("akvafair", "АкваФейр", FAIR, WATER, 160, 70, new Move("Чарующий прилив", WATER, 42, 88, 0)),
    ELEKTROFAIR("elektrofair", "ЭлектроФейр", FAIR, ELECTRIC, 135, 100, new Move("Искрящиеся чары", ELECTRIC, 43, 85, 0)),
    KLISO("kliso", "Клисо", ROCK, 130, 25,
        new Move("Камешек", ROCK, 24, 100, 0), new Move("Милая улыбка", CHARM, 25, 95, 0),
        new Move("Перекат", ROCK, 31, 80, 0), new Move("Целебная слизь", CHARM, 0, 100, 27)),
    KLIROSON("kliroson", "Клиросон", KLISO, 190, 30, new Move("Сияющий обвал", CHARM, 43, 85, 0));

    public final String id, title;
    public final Element element;
    public final int hp, speed;
    public final List<Move> moves;
    /** Новая атака эволюции и форма, из которой она получается. */
    public final Move newMove;
    public final Species base;

    Species(String id, String title, Element element, int hp, int speed, Move... moves) {
        this.id = id; this.title = title; this.element = element;
        this.hp = hp; this.speed = speed; this.moves = List.of(moves);
        this.newMove = null; this.base = null;
    }

    Species(String id, String title, Species base, int hp, int speed, Move newMove) {
        this.id = id; this.title = title; this.element = base.element;
        this.hp = hp; this.speed = speed; this.moves = base.moves;
        this.newMove = newMove; this.base = base;
    }

    /** Эволюция с другим основным типом (для Фейр). */
    Species(String id, String title, Species base, Element element, int hp, int speed, Move newMove) {
        this.id = id; this.title = title; this.element = element;
        this.hp = hp; this.speed = speed; this.moves = base.moves;
        this.newMove = newMove; this.base = base;
    }

    /** Фейр эволюционирует не сама по уровню, а от камня. */
    public Species stoneEvolution(Element stone) {
        if (this != FAIR) return null;
        return switch (stone) { case FIRE -> FIREFAIR; case WATER -> AKVAFAIR; case ELECTRIC -> ELEKTROFAIR; default -> null; };
    }

    /** Эволюция по уровню. */
    public Species evolution() {
        if (this == FAIR) return null;
        for (Species s : values()) if (s.base == this) return s;
        return null;
    }

    public double scale() { return this == FIREWOLF ? 1.7 : base == null ? 1.0 : 1.35; }
    public int evolveLevel() {
        return switch (this) {
            case FIREROD, FITFOT -> 21;
            case AKVALOT -> 17;
            case SHADOWLEAF -> 24;
            case FROST -> 19;
            case FAIR -> 26;
            case KLISO -> 22;
            case ROKROK -> 20;
            case NIGHT -> 20;
            case ELEKTRO -> 19;
            case TURTOL -> 17;
            default -> 16;
        };
    }
    public boolean rideable() { return this == FIREWOLF || this == AKVARIO || this == LIGHTBLITZ; }

    /** Где искать (для Клаудпедии). Должно совпадать с Habitats. */
    public String habitat() {
        if (base != null) return "Не встречается в дикой природе: эволюция " + base.title;
        return switch (this) {
            case FIREROD, UGOLEK -> "Пустыня, саванна, бесплодные земли";
            case AKVAN -> "Пляжи, реки, болота";
            case BUL -> "Болота, реки, джунгли";
            case FITFOT -> "Пляжи, реки, джунгли";
            case MUSTAFRA -> "Леса и равнины";
            case TURTOL -> "Леса, болота, джунгли";
            case BLITZ -> "Равнины и саванна";
            case ELEKTRO -> "Равнины и леса";
            case SNEZHIK -> "Снежные биомы";
            case KAMNYUK -> "Горы и холмы";
            case NIGHT -> "Везде, но только ночью";
            case AKVALOT -> "Реки и болота";
            case SHADOWLEAF -> "Тёмный лес";
            case ROKROK -> "Горы, холмы, бесплодные земли";
            case FROST -> "Снежные биомы";
            case FAIR -> "Цветочный лес, луга, вишнёвая роща";
            case KLISO -> "Горы и каменистые берега";
            default -> "Неизвестно";
        };
    }
    public Move secondMove() { return this == FIREWOLF ? new Move("Огненный кинжал", FIRE, 48, 80, 0) : null; }

    public Element secondary() {
        // Эволюция сохраняет оба типа своей первой формы.
        return switch (this) {
            case FITFOT, COMBATBRO -> WATER;
            case ELEKTRO, YELLOUBANI -> FIGHT;
            case GIDRALOT -> ICE;
            case SHADOWLEAF, SHADOWLEAFAN -> DARK;
            case ROKROK, STOUNGOL -> FIGHT;
            case FIREFAIR, AKVAFAIR, ELEKTROFAIR, KLISO, KLIROSON -> CHARM;
            default -> null;
        };
    }

    public List<Element> elements() {
        return secondary() == null ? List.of(element) : List.of(element, secondary());
    }

    public String types() {
        return element.title() + (secondary() == null ? "" : " / " + secondary().title());
    }

    public double weakness(Element attack) {
        return attack.against(element) * (secondary() == null ? 1.0 : attack.against(secondary()));
    }

    public static Species byId(String id) {
        for (Species s : values()) if (s.id.equals(id)) return s;
        return FIREROD;
    }
}
