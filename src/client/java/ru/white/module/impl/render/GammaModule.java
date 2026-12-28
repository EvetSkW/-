package ru.white.module.impl.render;

import ru.white.manager.event_impl.TickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.effect.StatusEffects;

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
      if (mc.worldRenderer != null) {
         mc.worldRenderer.reload();
      }
   }

   @Override
   public void onDisable() {
      super.onDisable();
      if (mc.worldRenderer != null) {
         mc.worldRenderer.reload();
      }
   }

   @PriorityAnnotation
   public void onUpdate(TickEvent var1) {
      if (mc.player != null) {
         mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
      }
   }
}
