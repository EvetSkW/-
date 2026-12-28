package ru.white.module.impl.movement;

import ru.white.manager.event_impl.PacketEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.manager.rotation.PositionRotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.module.impl.combat.AttackAura;
import ru.white.utils.SpeedProvider;
import ru.white.utils.TickCounter;
import ru.white.utils.math.Timer;
import ru.white.utils.player.MovementStrafe;
import ru.white.utils.player.MovementUtils;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

@ModuleInfoAnnotation(
   name = "Speed",
   desc = "Увеличивает скорость игрока",
   category = ModuleCategory.MOVEMENT
)
@Environment(EnvType.CLIENT)
public class Speed extends Module {
   public ModeSetting type = new ModeSetting(this, "Режим", "Vanilla", "Meta");
   public FloatSetting speed = new FloatSetting(this, "Скорость", 1.0F, 0.3F, 2.0F, 0.1F)
      .setVisible(() -> this.type.is("Vanilla"));
   private int ticks = 0;
   private int groundTicks = 0;
   public float tick = 1.0F;
   public Timer timerUtil = new Timer();

   @PriorityAnnotation
   public void onEvent(PositionRotation var1) {
      if (mc.player != null && mc.level != null) {
         if (this.type.is("Grim Box") && !mc.player.isUnderWater()) {
            double var2 = 0.02F;
            if (var2 <= 0.0) {
               return;
            }

            Entity var4 = null;
            double var5 = Double.MAX_VALUE;
            double var7 = 0.1F;

            for (Entity var10 : mc.level.entitiesForRendering()) {
               if (var10 != mc.player) {
                  if (var10 == AttackAura.target) {
                     double var11 = var10.getX() - mc.player.getX();
                     double var13 = var10.getZ() - mc.player.getZ();
                     double var15 = var11 * var11 + var13 * var13;
                     if (var15 <= var7 && var15 < var5) {
                        var5 = var15;
                        var4 = var10;
                     }
                  }

                  if (var4 != null) {
                     double[] var23 = this.getDirectionToPoint(mc.player.position(), var4.position(), var2);
                     mc.player.push(var23[0], 0.0, var23[1]);
                  }
               }
            }
         }

         if (this.type.is("Meta")) {
            if (mc.player.hasEffect(MobEffects.SLOWNESS)) {
               return;
            }

            String var17 = mc.player.getOffhandItem().getHoverName().getString();
            byte[] var3 = var17.getBytes(StandardCharsets.UTF_8);
            String var18 = Arrays.toString(var3);
            boolean var19 = var18.equals("[-48, -88, -48, -80, -47, -128, 32, 75, 73, 78, 71]");
            boolean var6 = var18.equals(
               "[-48, -94, -48, -72, -48, -77, -47, -128, -48, -72, -48, -67, -48, -67, -48, -80, -47, -113, 32, -48, -77, -48, -66, -48, -69, -48, -66, -48, -78, -48, -80]"
            );
            MobEffectInstance var20 = mc.player.getEffect(MobEffects.SPEED);
            boolean var8 = mc.player.hasEffect(MobEffects.SPEED);
            boolean var21 = mc.player.onGround();
            float var22 = (float)mc.player.fallDistance;
            if (var8 && var20 != null && var20.getAmplifier() == 2 && var22 <= 0.2F && !var21) {
               MovementUtils.setSpeed(var19 ? 0.72F : (var6 ? 0.7F : 0.58F));
            } else if (var8 && var20 != null && var20.getAmplifier() == 2 && var21) {
               MovementUtils.setSpeed(var19 ? 0.5 : (var6 ? 0.49F : 0.42F));
            } else if (var8 && var20 != null && var20.getAmplifier() == 3 && var22 <= 0.2F && !var21) {
               MovementUtils.setSpeed(0.7F);
            } else if (var8 && var20 != null && var20.getAmplifier() == 3 && var21) {
               MovementUtils.setSpeed(0.49F);
            } else if (var8 && var20 != null && var20.getAmplifier() == 1 && var22 <= 0.2F && !var21) {
               MovementUtils.setSpeed(0.52F);
            } else if (var8 && var20 != null && var20.getAmplifier() == 1 && var21) {
               MovementUtils.setSpeed(0.36F);
            } else if (var22 <= 0.2F && !var21 || var22 <= 0.2F && var8) {
               MovementUtils.setSpeed(0.36F);
            }
         }

         if (this.type.is("Vanilla") && !mc.player.isUnderWater()) {
            if (mc.player.onGround()) {
               MovementUtils.setSpeed(0.3F);
            } else {
               MovementUtils.setSpeed((double)this.speed.getValue().floatValue());
            }
         }

         if (this.type.is("RW")) {
            this.handleRW();
         }
      }
   }

   @PriorityAnnotation
   public void onEvent(MovementStrafe var1) {
   }

   @PriorityAnnotation
   public void onEvent(PacketEvent var1) {
      if (this.type.is("RW") && var1.getPacket() instanceof ClientboundPlayerPositionPacket && this.ticks % 2 == 1) {
         this.ticks++;
      }
   }

   private void handleRW() {
      if (mc.getDeltaTracker() instanceof SpeedProvider var1) {
         long var8 = this.timerUtil.getTime();
         float var5;
         if (var8 < 100L) {
            boolean var4 = true;
            var5 = 1.15F;
         } else if (var8 < 500L) {
            var5 = 1.4F;
         } else if (var8 < 520L) {
            var5 = 1.6F;
         } else if (var8 < 540L) {
            boolean var9 = false;
            var5 = 0.25F;
         } else {
            this.timerUtil.reset();
            boolean var10 = true;
            var5 = 0.5F;
         }

         var1.setSpeed(var5);
         double var6 = 0.03;
      }
   }

   private boolean canUseRW() {
      return mc.player != null
         && mc.level != null
         && mc.player.connection != null
         && MovementUtils.isMoving()
         && !mc.player.isPassenger()
         && !mc.player.getAbilities().flying;
   }

   private void resetRWState(boolean var1) {
      this.ticks = 0;
      this.groundTicks = 0;
      if (var1) {
         mc.player.flyDist = 0.0F;
      }
   }

   private double[] getDirectionToPoint(Vec3 var1, Vec3 var2, double var3) {
      double var5 = var2.x - var1.x;
      double var7 = var2.z - var1.z;
      double var9 = Math.sqrt(var5 * var5 + var7 * var7);
      return var9 == 0.0 ? new double[]{0.0, 0.0} : new double[]{var5 / var9 * var3, var7 / var9 * var3};
   }

   @Override
   public void onEnable() {
      this.resetRWState(true);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      if (mc.getDeltaTracker() instanceof SpeedProvider var1) {
         var1.setSpeed(1.0F);
      }

      this.resetRWState(true);
      TickCounter.tick = 20.0F;
      super.onDisable();
   }
}
