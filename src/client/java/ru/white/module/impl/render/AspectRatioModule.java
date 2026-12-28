package ru.white.module.impl.render;

import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.FloatSetting;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@ModuleInfoAnnotation(
   name = "Aspect Ratio",
   category = ModuleCategory.RENDER,
   desc = "Изменяет соотношение сторон проекции"
)
@Environment(EnvType.CLIENT)
public class AspectRatioModule extends Module {
   public final FloatSetting ratio = new FloatSetting(
      this, "Соотношение сторон", 1.0F, 0.1F, 2.0F, 0.1F
   );
}
