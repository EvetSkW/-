package ru.white.module.impl.combat;

import ru.white.manager.event_impl.PacketEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.packet.s2c.play.UpdateSelectedSlotS2CPacket;

@ModuleInfoAnnotation(
   name = "No Slot Change",
   desc = "Запрещает серверу свапать предметы",
   category = ModuleCategory.COMBAT
)
@Environment(EnvType.CLIENT)
public class NoSlotChangeModule extends Module {
   @PriorityAnnotation
   public void onEvent(PacketEvent var1) {
      if (var1.getPacket() instanceof UpdateSelectedSlotS2CPacket) {
         var1.setCancelled(true);
      }
   }
}
