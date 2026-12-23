package com.cloudmon;

/** Состояние бойца в бою. Проходит после боя. */
public enum Status {
    NONE(""), BURN("ожог"), FREEZE("заморозка"), PARALYSIS("паралич"), SLEEP("сон");

    public final String title;

    Status(String title) { this.title = title; }
}
