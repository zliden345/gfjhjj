package com.yosip.client.module.movement;

import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class Sprint extends Module {
    private final Setting.Bool allDirections = bool("All directions", false);

    public Sprint() { super("Sprint", Category.MOVEMENT, "Автоматический спринт"); }

    @Override public void onTick() {
        var input = mc.player.input;
        boolean moving = allDirections.get()
                ? input.movementForward != 0 || input.movementSideways != 0
                : input.movementForward > 0;
        if (moving && !mc.player.isSneaking() && !mc.player.horizontalCollision && !mc.player.isUsingItem()
                && mc.player.getHungerManager().getFoodLevel() > 6) {
            mc.player.setSprinting(true);
        }
    }
}
