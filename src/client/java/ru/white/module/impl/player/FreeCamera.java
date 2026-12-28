package ru.white.module.impl.player;

import ru.white.manager.event_impl.CameraPositionEvent;
import ru.white.manager.event_impl.MoveEvent;
import ru.white.manager.event_impl.PacketEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.utils.math.RenderMathUtils;
import ru.white.utils.player.PlayerInputData;

import java.util.Objects;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.option.Perspective;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.GameJoinS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerRespawnS2CPacket;
import net.minecraft.util.math.Vec3d;

@ModuleInfoAnnotation(
   name = "Free Camera",
   desc = "Камера свободного палета",
   category = ModuleCategory.PLAYER
)
@Environment(EnvType.CLIENT)
public class FreeCamera extends Module {
   public Vec3d pos;
   public Vec3d prevPos;

   @Override
   public void onEnable() {
      this.prevPos = this.pos = new Vec3d(mc.getEntityRenderDispatcher().camera.getCameraPos().toVector3f());
      super.onEnable();
   }

   @PriorityAnnotation
   public void onPacket(PacketEvent var1) {
      Packet var10000 = var1.getPacket();
      Objects.requireNonNull(var10000);
      Object var2 = var10000;
      switch (var2) {
         case PlayerRespawnS2CPacket var4:
            this.setEnabled(false);
            break;
         case GameJoinS2CPacket var5:
            this.setEnabled(false);
            break;
         default:
            break;
      }
   }

   @PriorityAnnotation
   public void onMove(MoveEvent var1) {
      var1.setMovement(Vec3d.ZERO);
   }

   @PriorityAnnotation
   public void onInput(PlayerInputData var1) {
      float var2 = 1.5F;
      double[] var3 = this.calculateDirection((float)var1.forward(), var1.sideways(), (double)var2);
      this.prevPos = this.pos;
      this.pos = this.pos.add(var3[0], var1.getInput().jump() ? (double)var2 : (var1.getInput().sneak() ? (double)(-var2) : 0.0), var3[1]);
      var1.inputNone();
   }

   public double[] calculateDirection(float var1, float var2, double var3) {
      float var5 = mc.player.getYaw();
      if (var1 != 0.0F) {
         if (var2 > 0.0F) {
            var5 += var1 > 0.0F ? -45.0F : 45.0F;
         } else if (var2 < 0.0F) {
            var5 += var1 > 0.0F ? 45.0F : -45.0F;
         }

         var2 = 0.0F;
         var1 = var1 > 0.0F ? 1.0F : -1.0F;
      }

      double var6 = Math.sin(Math.toRadians((double)(var5 + 90.0F)));
      double var8 = Math.cos(Math.toRadians((double)(var5 + 90.0F)));
      double var10 = (double)var1 * var3 * var8 + (double)var2 * var3 * var6;
      double var12 = (double)var1 * var3 * var6 - (double)var2 * var3 * var8;
      return new double[]{var10, var12};
   }

   @PriorityAnnotation
   public void onCameraPosition(CameraPositionEvent var1) {
      var1.setPos(RenderMathUtils.interpolate(this.prevPos, this.pos));
      mc.options.setPerspective(Perspective.FIRST_PERSON);
   }
}
