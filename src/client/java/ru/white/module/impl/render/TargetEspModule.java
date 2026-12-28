package ru.white.module.impl.render;

import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.impl.ButtonSetting;
import ru.white.module.impl.combat.AttackAura;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@ModuleInfoAnnotation(
   name = "Target Esp",
   desc = "Настройки отображения цели находятся в Attack Aura",
   category = ModuleCategory.RENDER
)
@Environment(EnvType.CLIENT)
public final class TargetEspModule extends Module {
   public final ButtonSetting configureiiliilliliiliil = new ButtonSetting(
      this, "Настроить Target ESP", () -> {
         if (mc.currentScreen instanceof ClickGuiScreen var0) {
            var0.openModuleSettings(AttackAura.class);
         }
      }
   );
}
