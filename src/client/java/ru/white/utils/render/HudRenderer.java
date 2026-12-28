package ru.white.utils.render;

import ru.white.module.api.settings.HudElementSetting;
import ru.white.module.impl.render.HudSettingsModule;
import ru.white.utils.MinecraftAccessor;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public interface HudRenderer extends MinecraftAccessor {
   void onRender(HudElementSetting var1, HudSettingsModule var2);

   default boolean isEmpty() {
      return false;
   }
}
