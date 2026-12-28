package ru.white.module.impl.movement;

import ru.white.manager.event_impl.TickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.utils.player.PlayerUtil;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@ModuleInfoAnnotation(
   name = "No Web",
   desc = "хуй знает как обяснить что оно делает",
   category = ModuleCategory.MOVEMENT
)
@Environment(EnvType.CLIENT)
public class NoWebModule extends Module {
   @PriorityAnnotation
   public void onEvent(TickEvent var1) {
      if (!PlayerUtil.nullCheck() && PlayerUtil.isPlayerInWeb()) {
         double[] var2 = PlayerUtil.calculateDirection(0.5);
         mc.player.setVelocity(var2[0], mc.options.jumpKey.isPressed() ? 1.2 : (mc.options.sneakKey.isPressed() ? -2.0 : 0.0), var2[1]);
      }
   }
}
