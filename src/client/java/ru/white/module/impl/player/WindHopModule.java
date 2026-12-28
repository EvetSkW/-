package ru.white.module.impl.player;

import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.event_impl.PacketEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.BoolSetting;
import ru.white.utils.player.PlayerInputData;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerInteractItemC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket.LookAndOnGround;

@ModuleInfoAnnotation(
   name = "Wind Hop",
   desc = "Автоматически прыгает после использования заряда ветра",
   category = ModuleCategory.PLAYER
)
@Environment(EnvType.CLIENT)
public class WindHopModule extends Module {
   public final BoolSetting lookDown = new BoolSetting(this, "Поворачивать голову вниз", true);
   private int jumpDelay = -1;

   @PriorityAnnotation
   public void onPacket(PacketEvent var1) {
      if (var1.isSend() && var1.getPacket() instanceof PlayerInteractItemC2SPacket var2 && mc.player != null) {
         if (mc.player.getStackInHand(var2.getHand()).isOf(Items.WIND_CHARGE)) {
            if (mc.player.isOnGround()) {
               mc.player.jump();
            }

            if (this.lookDown.getValue()) {
               mc.player.setPitch(90.0F);
               mc.player
                  .networkHandler
                  .sendPacket(new LookAndOnGround(mc.player.getYaw(), 90.0F, mc.player.isOnGround(), mc.player.horizontalCollision));
            }

            this.jumpDelay = 2;
         }
      }
   }

   @PriorityAnnotation
   public void onTick(CooldownTickEvent var1) {
      if (this.jumpDelay > 0) {
         this.jumpDelay--;
      }
   }

   @PriorityAnnotation
   public void onInput(PlayerInputData var1) {
      if (this.jumpDelay == 0) {
         var1.setJumping(true);
         this.jumpDelay = -1;
      }
   }
}
