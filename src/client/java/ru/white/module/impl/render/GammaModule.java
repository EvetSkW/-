package ru.white.module.impl.render;

import ru.white.manager.event_impl.TickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.effect.MobEffects;

@ModuleInfoAnnotation(
   name = "Gamma",
   desc = "Полная яркость (фуллбрайт)",
   category = ModuleCategory.RENDER
)
@Environment(EnvType.CLIENT)
public class GammaModule extends Module {
   @Override
   public void onEnable() {
      super.onEnable();
      if (mc.levelRenderer != null) {
         mc.levelExtractor.allChanged();
      }
   }

   @Override
   public void onDisable() {
      super.onDisable();
      if (mc.levelRenderer != null) {
         mc.levelExtractor.allChanged();
      }
   }

   @PriorityAnnotation
   public void onUpdate(TickEvent var1) {
      if (mc.player != null) {
         mc.player.removeEffect(MobEffects.NIGHT_VISION);
      }
   }
}
