package ru.white.utils;

import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.event_impl.PacketEvent;
import ru.white.manager.event_impl.RotationLookEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.manager.rotation.CameraRotation;
import ru.white.utils.player.ServerInfoTracker;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.MathHelper;

@Environment(EnvType.CLIENT)
public class FreeLookController extends HudScreenAccessor {
   public static boolean active;
   public static boolean forced;
   public static float freeYaw;
   public static float freePitch;

   public static void setActive(boolean var0) {
      if (var0 || !forced) {
         active = var0;
      }
   }

   @PriorityAnnotation
   public void onEvent(RotationLookEvent var1) {
      if (active) {
         this.rotateTowards(var1.getYaw(), var1.getPitch());
         var1.cancel();
      }
   }

   @PriorityAnnotation
   public void onEvent(CameraRotation var1) {
      if (active) {
         var1.setYaw(freeYaw);
         var1.setPitch(freePitch);
      } else {
         freeYaw = var1.getYaw();
         freePitch = var1.getPitch();
      }
   }

   @PriorityAnnotation
   public void onEvent(CooldownTickEvent var1) {
      ServerInfoTracker.tick();
   }

   @PriorityAnnotation
   public void onPacket(PacketEvent var1) {
      ServerInfoTracker.packet(var1);
   }

   private void rotateTowards(double var1, double var3) {
      freePitch = MathHelper.clamp((float)((double)freePitch + var3 * 0.15), -90.0F, 90.0F);
      freeYaw = (float)((double)freeYaw + var1 * 0.15);
   }
}
