package com.yosip.client.core;

public enum Category {
    COMBAT("Combat"), MOVEMENT("Movement"), PLAYER("Player"), RENDER("Render"), WORLD("World"), MISC("Misc");

    public final String title;

    Category(String title) { this.title = title; }
}
