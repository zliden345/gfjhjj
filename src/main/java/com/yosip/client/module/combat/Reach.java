package com.yosip.client.module.combat;

import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class Reach extends Module {
    public final Setting.Num entity = num("Entity reach", 3.5, 3.0, 6.0, 0.1);
    public final Setting.Num block = num("Block reach", 5.0, 4.5, 6.0, 0.1);

    public Reach() { super("Reach", Category.COMBAT, "Увеличивает дистанцию взаимодействия"); }

    @Override public String suffix() { return entity.display(); }
}
