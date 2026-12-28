package ru.white.module.impl.render;

import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.ModuleRegistry;
import ru.white.module.api.settings.BoolSetting;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@ModuleInfoAnnotation(
        name = "Item Physics",
        desc = "Физика выброшенных предметов: лежат на земле под случайным углом",
        category = ModuleCategory.RENDER
)
@Environment(EnvType.CLIENT)
public class ItemPhysicsModule extends Module {
    public final BoolSetting size = new BoolSetting(this, "Уменьшить предметы", true);

    public static ItemPhysicsModule get() {
        return ModuleRegistry.get(ItemPhysicsModule.class);
    }
}