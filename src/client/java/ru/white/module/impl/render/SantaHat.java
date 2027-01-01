package ru.white.module.impl.render;

import ru.white.module.api.ModuleCategory;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.ModuleRegistry;

@ModuleInfoAnnotation(
        name = "Santa Hat",
        desc = "Новогодняя шапка Санты",
        category = ModuleCategory.RENDER
)
public class SantaHat extends Module {

    public final BoolSetting friends = new BoolSetting(this, "На друзей", true);

    public static SantaHat getInstance() {
        return ModuleRegistry.get(SantaHat.class);
    }
}
