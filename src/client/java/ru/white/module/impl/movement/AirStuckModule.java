package ru.white.module.impl.movement;

import ru.white.manager.event_impl.PacketEvent;
import ru.white.manager.event_impl.TickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.manager.rotation.PositionRotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.ModuleRegistry;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;

@ModuleInfoAnnotation(
   name = "Air Stuck",
   category = ModuleCategory.MOVEMENT,
   desc = "Заморозка персонажа в воздухе"
)
@Environment(EnvType.CLIENT)
public class AirStuckModule extends Module {
   public static AirStuckModule getInstance() {
      return ModuleRegistry.get(AirStuckModule.class);
   }

   @PriorityAnnotation
   public void onUpdate(TickEvent var1) {
      if (!mc.player.onGround()) {
         mc.player.setDeltaMovement(0.0, 0.0, 0.0);
      }
   }

   @PriorityAnnotation
   public void onMotion(PositionRotation var1) {
      if (!mc.player.onGround()) {
         var1.ground(false);
      }
   }

   @PriorityAnnotation
   public void onPacket(PacketEvent var1) {
      if (!mc.player.onGround() && var1.getPacket() instanceof ServerboundMovePlayerPacket) {
         var1.cancel();
      }
   }
}
