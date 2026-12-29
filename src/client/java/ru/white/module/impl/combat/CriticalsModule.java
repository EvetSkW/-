package ru.white.module.impl.combat;

import ru.white.manager.event_impl.TickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.ModuleRegistry;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@ModuleInfoAnnotation(
   name = "Criticals",
   desc = "бьет критами с места",
   category = ModuleCategory.COMBAT
)
@Environment(EnvType.CLIENT)
public class CriticalsModule extends Module {
   public static CriticalsModule getInstance() {
      return ModuleRegistry.get(CriticalsModule.class);
   }

   @PriorityAnnotation
   public void onEvent(TickEvent var1) {
      if (mc.player != null
         && mc.player.getAttackStrengthScale(2.0F) >= 1.0F
         && mc.player.onGround()
         && AttackAura.target != null) {
         mc.player.setDeltaMovement(mc.player.getDeltaMovement().x, 0.04, mc.player.getDeltaMovement().z);
         mc.player.needsSync = true;
      }
   }

   public boolean canCritical() {
      return this.isEnabled() && mc.player.fallDistance <= 0.0 && !mc.player.onGround();
   }
}
