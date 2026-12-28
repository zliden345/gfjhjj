package com.yosip.client.hud;

import java.util.ArrayDeque;
import java.util.Deque;

public final class Cps {
    private static final Deque<Long> LEFT = new ArrayDeque<>(), RIGHT = new ArrayDeque<>();

    private Cps() {}

    public static void click(int button) {
        if (button == 0) LEFT.add(System.currentTimeMillis());
        else if (button == 1) RIGHT.add(System.currentTimeMillis());
    }

    private static int count(Deque<Long> clicks) {
        long limit = System.currentTimeMillis() - 1000;
        while (!clicks.isEmpty() && clicks.peekFirst() < limit) clicks.pollFirst();
        return clicks.size();
    }

    public static int left() { return count(LEFT); }
    public static int right() { return count(RIGHT); }
}
