package ru.white.module.impl.render;

import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.ModuleRegistry;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@ModuleInfoAnnotation(
   name = "China Hat",
   desc = "Китайская шляпа",
   category = ModuleCategory.COSMETICS,
   hidden = true
)
@Environment(EnvType.CLIENT)
public class ChinaHatModule extends Module {
   public static ChinaHatModule getInstance() {
      return ModuleRegistry.get(ChinaHatModule.class);
   }
}
