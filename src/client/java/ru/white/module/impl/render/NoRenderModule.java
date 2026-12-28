package ru.white.module.impl.render;

import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.ModuleRegistry;
import ru.white.module.api.settings.BoolSetting;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@ModuleInfoAnnotation(
   name = "No Render",
   desc = "Убирает всякую хуйню на твоем ебале.",
   category = ModuleCategory.RENDER
)
@Environment(EnvType.CLIENT)
public class NoRenderModule extends Module {
   public BoolSetting ignoreFire = new BoolSetting(this, "Убирать огонь", true);
   public BoolSetting ignoreLava = new BoolSetting(this, "Убирать туман лавы", true);
   public BoolSetting ignoreZalupa = new BoolSetting(this, "Убирать плохие эффекты", true);
   public BoolSetting ignoreBossBar = new BoolSetting(this, "Убирать Босс бар", false);
   public BoolSetting noCameraClip = new BoolSetting(this, "Камера сквозь блоки", false);
   public BoolSetting ignoreTotemPop = new BoolSetting(this, "Убирать тотем на экране", true);
   public BoolSetting removeCamreZalupa = new BoolSetting(this, "Убирать дерганее камеры", true);

   public static NoRenderModule getInstance() {
      return ModuleRegistry.get(NoRenderModule.class);
   }
}
