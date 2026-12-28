package ru.white.module.impl.utils;

import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.ModuleRegistry;
import ru.white.module.api.settings.FloatSetting;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@ModuleInfoAnnotation(
   name = "Item Scroller",
   desc = "Помогает скролить предметы",
   category = ModuleCategory.OTHER
)
@Environment(EnvType.CLIENT)
public class ItemScrollerModule extends Module {
   public FloatSetting delay = new FloatSetting(this, "Задержка", 50.0F, 0.0F, 100.0F, 1.0F);

   public static ItemScrollerModule getInstance() {
      return ModuleRegistry.get(ItemScrollerModule.class);
   }
}
