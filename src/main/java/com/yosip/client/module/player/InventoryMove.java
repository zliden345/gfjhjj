package com.yosip.client.module.player;

import com.yosip.client.ui.ClickGuiScreen;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class InventoryMove extends Module {
    private final Setting.Bool jump = bool("Jump", true);
    private final Setting.Bool sprint = bool("Sprint", true);
    private final Setting.Bool gui = bool("In client menu", true);
    private boolean moved;

    public InventoryMove() { super("InventoryMove", Category.PLAYER, "Движение при открытом инвентаре"); }

    @Override public void onTick() {
        boolean allowed = mc.currentScreen instanceof HandledScreen<?>
                || (gui.get() && mc.currentScreen instanceof ClickGuiScreen menu && !menu.isTyping());
        if (!allowed) {
            if (moved && mc.currentScreen != null) KeyBinding.unpressAll();
            moved = false;
            return;
        }
        moved = true;
        var o = mc.options;
        press(o.forwardKey);
        press(o.backKey);
        press(o.leftKey);
        press(o.rightKey);
        if (jump.get()) press(o.jumpKey);
        if (sprint.get()) press(o.sprintKey);
    }

    private void press(KeyBinding binding) {
        InputUtil.Key key = KeyBindingHelper.getBoundKeyOf(binding);
        if (key.getCategory() != InputUtil.Type.KEYSYM || key.getCode() < 0) return;
        binding.setPressed(InputUtil.isKeyPressed(mc.getWindow().getHandle(), key.getCode()));
    }
}
