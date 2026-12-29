package ru.white.module.impl.combat;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.AttackTargetEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@ModuleInfoAnnotation(
   name = "No Friend Damage",
   desc = "Убирает удары по друзьям",
   category = ModuleCategory.COMBAT
)
@Environment(EnvType.CLIENT)
public class NoFriendDamageModule extends Module {
   @PriorityAnnotation
   public void onEvent(AttackTargetEvent var1) {
      if (MoluchClient.get().friendManager().isFriend(var1.getTarget().getName().getString())) {
         var1.cancel();
      }
   }
}

