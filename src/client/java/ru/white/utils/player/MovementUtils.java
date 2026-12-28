package ru.white.utils.player;

import ru.white.module.impl.combat.AttackAura;
import ru.white.utils.MinecraftAccessor;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.PlayerInput;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec2f;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public final class MovementUtils implements MinecraftAccessor {
   public static boolean isMoving() {
      return mc.player == null
         ? false
         : mc.player.input.getMovementInput().y != 0.0F || mc.player.input.getMovementInput().x != 0.0F;
   }

   public static float getDirection() {
      float var0 = mc.player.getYaw();
      float var1 = 0.0F;
      if (mc.player.input.playerInput.forward()) {
         var1 = 1.0F;
      }

      if (mc.player.input.playerInput.backward()) {
         var1 = -1.0F;
      }

      if (var1 == 0.0F) {
         if (mc.player.input.playerInput.left()) {
            var0 -= 90.0F;
         }

         if (mc.player.input.playerInput.right()) {
            var0 += 90.0F;
         }
      } else {
         if (mc.player.input.playerInput.left()) {
            var0 -= 45.0F * var1;
         }

         if (mc.player.input.playerInput.right()) {
            var0 += 45.0F * var1;
         }
      }

      if (var1 < 0.0F) {
         var0 -= 180.0F;
      }

      return (float)Math.toRadians((double)var0);
   }

   public static double getDegreesRelativeToView(Vec3d var0, float var1) {
      float var2 = (float)Math.atan2(-var0.x, var0.z);
      double var3 = Math.toRadians((double)MathHelper.wrapDegrees(var1));
      return Math.toDegrees(MathHelper.wrapDegrees((double)var2 - var3));
   }

   public static PlayerInput getDirectionalInputForDegrees(PlayerInput var0, double var1) {
      return getDirectionalInputForDegrees(var0, var1, 20.0F);
   }

   public static void setSpeed(double var0) {
      if (mc.player != null) {
         float var2 = mc.player.getYaw();
         double var3 = Math.toRadians((double)var2);
         double var5 = 0.0;
         double var7 = 0.0;
         Vec2f var9 = mc.player.input.getMovementInput();
         float var10 = var9.y;
         float var11 = var9.x;
         if (var10 > 0.0F) {
            var5 -= Math.sin(var3) * var0;
            var7 += Math.cos(var3) * var0;
         }

         if (var10 < 0.0F) {
            var5 += Math.sin(var3) * var0;
            var7 -= Math.cos(var3) * var0;
         }

         if (var11 > 0.0F) {
            var5 += Math.cos(var3) * var0;
            var7 += Math.sin(var3) * var0;
         }

         if (var11 < 0.0F) {
            var5 -= Math.cos(var3) * var0;
            var7 -= Math.sin(var3) * var0;
         }

         if (var11 > 0.0F && var10 > 0.0F) {
            var5 = Math.cos(Math.toRadians((double)(var2 + 45.0F))) * var0;
            var7 = Math.sin(Math.toRadians((double)(var2 + 45.0F))) * var0;
         }

         if (var11 < 0.0F && var10 > 0.0F) {
            var5 = -Math.cos(Math.toRadians((double)(var2 - 45.0F))) * var0;
            var7 = -Math.sin(Math.toRadians((double)(var2 - 45.0F))) * var0;
         }

         if (var11 > 0.0F && var10 < 0.0F) {
            var5 = -Math.cos(Math.toRadians((double)(var2 + 135.0F))) * var0;
            var7 = -Math.sin(Math.toRadians((double)(var2 + 135.0F))) * var0;
         }

         if (var11 < 0.0F && var10 < 0.0F) {
            var5 = Math.cos(Math.toRadians((double)(var2 - 135.0F))) * var0;
            var7 = Math.sin(Math.toRadians((double)(var2 - 135.0F))) * var0;
         }

         mc.player.setVelocity(var5, mc.player.getVelocity().y, var7);
      }
   }

   public static PlayerInput getDirectionalInputForDegrees(PlayerInput var0, double var1, float var3) {
      boolean var4 = var0.forward();
      boolean var5 = var0.backward();
      boolean var6 = var0.left();
      boolean var7 = var0.right();
      if (var1 >= (double)(-90.0F + var3) && var1 <= (double)(90.0F - var3)) {
         var4 = true;
      } else if (var1 < (double)(-90.0F - var3) || var1 > (double)(90.0F + var3)) {
         var5 = true;
      }

      if (var1 >= (double)(0.0F + var3) && var1 <= (double)(180.0F - var3)) {
         var7 = true;
      } else if (var1 >= (double)(-180.0F + var3) && var1 <= (double)(0.0F - var3)) {
         var6 = true;
      }

      return new PlayerInput(var4, var5, var6, var7, var0.jump(), var0.sneak(), var0.sprint());
   }

   public static void targetMovement() {
      float[] var0 = getMovementFromKeys();
      float var1 = var0[0];
      float var2 = var0[1];
      if (var1 != 0.0F || var2 != 0.0F) {
         Box var3 = AttackAura.target.getBoundingBox();
         double var4 = MathHelper.lerp(Math.random(), var3.minX, var3.maxX);
         double var6 = MathHelper.lerp(Math.random(), var3.minY, var3.maxY);
         double var8 = MathHelper.lerp(Math.random(), var3.minZ, var3.maxZ);
         var6 = MathHelper.clamp(
            var6,
            AttackAura.target.getY() + 0.2,
            AttackAura.target.getY() + (double)AttackAura.target.getHeight() - 0.2
         );
         Vec3d var10 = new Vec3d(var4, var6, var8);
         Vec3d var11 = var10.subtract(mc.player.getEyePos()).normalize();
         float var12 = (float)MathHelper.wrapDegrees(Math.toDegrees(Math.atan2(var11.z, var11.x)) - 90.0);
         double var13 = MathHelper.wrapDegrees(Math.toDegrees(direction(mc.player.isFlyingVehicle() ? mc.player.getYaw() : var12, var1, var2)));
         float var15 = 0.0F;
         float var16 = 0.0F;
         float var17 = Float.MAX_VALUE;

         for (float var18 = -1.0F; var18 <= 1.0F; var18++) {
            for (float var19 = -1.0F; var19 <= 1.0F; var19++) {
               if (var19 != 0.0F || var18 != 0.0F) {
                  double var20 = MathHelper.wrapDegrees(Math.toDegrees(direction(mc.player.getYaw(), var18, var19)));
                  double var22 = Math.abs(var13 - var20);
                  if (var22 < (double)var17) {
                     var17 = (float)var22;
                     var15 = var18;
                     var16 = var19;
                  }
               }
            }
         }

         mc.options.forwardKey.setPressed(var15 > 0.0F);
         mc.options.backKey.setPressed(var15 < 0.0F);
         mc.options.leftKey.setPressed(var16 > 0.0F);
         mc.options.rightKey.setPressed(var16 < 0.0F);
      }
   }

   public static float[] getMovementFromKeys() {
      float var0 = 0.0F;
      float var1 = 0.0F;
      if (InputUtil.isKeyPressed(mc.getWindow(), mc.options.forwardKey.getDefaultKey().getCode())) {
         var0++;
      }

      if (InputUtil.isKeyPressed(mc.getWindow(), mc.options.backKey.getDefaultKey().getCode())) {
         var0--;
      }

      if (InputUtil.isKeyPressed(mc.getWindow(), mc.options.leftKey.getDefaultKey().getCode())) {
         var1++;
      }

      if (InputUtil.isKeyPressed(mc.getWindow(), mc.options.rightKey.getDefaultKey().getCode())) {
         var1--;
      }

      return new float[]{var0, var1};
   }

   public static double[] calculateDirection(double var0) {
      float[] var2 = getMovementFromKeys();
      return calculateDirection(var2[0], var2[1], var0);
   }

   public static double[] calculateDirection(float var0, float var1, double var2) {
      float var4 = mc.player.getYaw();
      if (var0 != 0.0F) {
         if (var1 > 0.0F) {
            var4 += var0 > 0.0F ? -45.0F : 45.0F;
         } else if (var1 < 0.0F) {
            var4 += var0 > 0.0F ? 45.0F : -45.0F;
         }

         var1 = 0.0F;
         var0 = var0 > 0.0F ? 1.0F : -1.0F;
      }

      double var5 = Math.sin(Math.toRadians((double)(var4 + 90.0F)));
      double var7 = Math.cos(Math.toRadians((double)(var4 + 90.0F)));
      double var9 = (double)var0 * var2 * var7 + (double)var1 * var2 * var5;
      double var11 = (double)var0 * var2 * var5 - (double)var1 * var2 * var7;
      return new double[]{var9, var11};
   }

   public static void fixMovementTest(MovementStrafe var0, float var1, float var2) {
      float var3 = var0.getForward();
      float var4 = var0.getStrafe();
      double var5 = MathHelper.wrapDegrees(Math.toDegrees(direction(mc.player.isGliding() ? var1 : var2, var3, var4)));
      if (var3 != 0.0F || var4 != 0.0F) {
         float var7 = 0.0F;
         float var8 = 0.0F;
         float var9 = Float.MAX_VALUE;

         for (float var10 = -1.0F; var10 <= 1.0F; var10++) {
            for (float var11 = -1.0F; var11 <= 1.0F; var11++) {
               if (var11 != 0.0F || var10 != 0.0F) {
                  double var12 = MathHelper.wrapDegrees(Math.toDegrees(direction(var1, var10, var11)));
                  double var14 = Math.abs(var5 - var12);
                  if (var14 < (double)var9) {
                     var9 = (float)var14;
                     var7 = var10;
                     var8 = var11;
                  }
               }
            }
         }

         var0.setForward(var7);
         var0.setStrafe(var8);
      }
   }

   public static void fixMovement(MovementStrafe var0, float var1, float var2) {
      float var3 = var0.getForward();
      float var4 = var0.getStrafe();
      double var5 = MathHelper.wrapDegrees(Math.toDegrees(direction(mc.player.isGliding() ? var1 : var2, var3, var4)));
      if (var3 != 0.0F || var4 != 0.0F) {
         float var7 = 0.0F;
         float var8 = 0.0F;
         float var9 = Float.MAX_VALUE;

         for (float var10 = -1.0F; var10 <= 1.0F; var10++) {
            for (float var11 = -1.0F; var11 <= 1.0F; var11++) {
               if (var11 != 0.0F || var10 != 0.0F) {
                  double var12 = MathHelper.wrapDegrees(Math.toDegrees(direction(var1, var10, var11)));
                  double var14 = Math.abs(var5 - var12);
                  if (var14 < (double)var9) {
                     var9 = (float)var14;
                     var7 = var10;
                     var8 = var11;
                  }
               }
            }
         }

         var0.setForward(var7);
         var0.setStrafe(var8);
      }
   }

   public static double direction(float var0, float var1, float var2) {
      if (var1 < 0.0F) {
         var0 += 180.0F;
      }

      float var3 = 1.0F;
      if (var1 < 0.0F) {
         var3 = -0.5F;
      }

      if (var1 > 0.0F) {
         var3 = 0.5F;
      }

      if (var2 > 0.0F) {
         var0 -= 90.0F * var3;
      }

      if (var2 < 0.0F) {
         var0 += 90.0F * var3;
      }

      return Math.toRadians((double)var0);
   }

      private MovementUtils() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}
