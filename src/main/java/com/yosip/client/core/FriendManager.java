package com.yosip.client.core;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;

import java.util.LinkedHashSet;
import java.util.Set;

public final class FriendManager {
    private static final Set<String> FRIENDS = new LinkedHashSet<>();

    private FriendManager() {}

    public static boolean isFriend(Entity e) {
        return e instanceof PlayerEntity p && FRIENDS.contains(p.getGameProfile().getName());
    }

    /** @return true when the name is a friend after the call. */
    public static boolean toggle(String name) {
        if (FRIENDS.remove(name)) return false;
        FRIENDS.add(name);
        return true;
    }

    public static void add(String name) { FRIENDS.add(name); }
    public static void clear() { FRIENDS.clear(); }
    public static Set<String> all() { return FRIENDS; }
}
