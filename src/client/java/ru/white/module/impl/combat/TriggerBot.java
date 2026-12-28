package ru.white.module.impl.combat;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.TickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.impl.ButtonSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.module.impl.render.ClickGuiScreen;
import ru.white.utils.aura.CombatAuraHelper;
import ru.white.utils.player.PlayerUtil;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

@ModuleInfoAnnotation(
   name = "TriggerBot",
   desc = "Автоматический атакует цель на которую вы навились",
   category = ModuleCategory.COMBAT
)
@Environment(EnvType.CLIENT)
public class TriggerBot extends Module {
   public FloatSetting attackRange = new FloatSetting(this, "Радиус атаки", 3.0F, 2.5F, 5.0F, 0.1F);
   public FloatSetting preRange = new FloatSetting(this, "Радиус обнаружения", 1.0F, 0.0F, 3.0F, 0.1F);
   public BoolSetting player = new BoolSetting(this, "Атаковать игроков", true);
   public BoolSetting golyPlayer = new BoolSetting(this, "Атаковать голых", true);
   public BoolSetting mobs = new BoolSetting(this, "Атаковать мобов", false);
   public BoolSetting friend = new BoolSetting(this, "Атаковать друзей", false);
   public ModeSetting typeSprint = new ModeSetting(this, "Тип спринта", "Packet", "Silent", "Legit");
   public BoolSetting smartCrit = new BoolSetting(this, "Умные криты", false);
   public BoolSetting hitOfBlock = new BoolSetting(this, "Бить через блоки", false);
   public BoolSetting nohitead = new BoolSetting(this, "Не бить при воздействие предметов", false);
   public ButtonSetting iiliilliliiliilSettings = new ButtonSetting(
      this, "Настроить Target ESP", () -> {
         if (mc.gui.screen() instanceof ClickGuiScreen var0) {
            var0.openModuleSettings(AttackAura.class);
         }
      }
   );
   public static LivingEntity targets = null;

   @PriorityAnnotation
   public void onUpdate(TickEvent var1) {
      targets = null;
      if (mc.player != null && mc.level != null) {
         LivingEntity var2 = this.resolveVisualTarget();
         if (var2 != null && this.isValidTarget(var2)) {
            targets = var2;
         }

         if (!this.nohitead.getValue() || !mc.player.isUsingItem()) {
            LivingEntity var3 = this.resolveTarget();
            if (var3 != null) {
               if (this.isValidTarget(var3)) {
                  this.attackEntity(var3);
               }
            }
         }
      }
   }

   @Override
   protected void onDisable() {
      targets = null;
      super.onDisable();
   }

   public float[] getRanges() {
      return new float[]{this.attackRange.getValue(), this.preRange.getValue()};
   }

   public void attackEntity(LivingEntity var1) {
      if (!(PlayerUtil.getStrictDistance(var1) >= (double)this.attackRange.getValue().floatValue())) {
         float[] var2 = new float[]{this.attackRange.getValue(), this.preRange.getValue(), this.attackRange.getValue() + this.preRange.getValue()};
         CombatAuraHelper.antiMissesHittingUpdate(var1, false, true, false);
         boolean var3 = CombatAuraHelper.shouldAttack(var1, true, true, true, 0L, var2);
         if (var3) {
            Runnable[] var4 = CombatAuraHelper.hitShieldBreakTaskForUse(var1, true);
            Runnable[] var5 = CombatAuraHelper.resetShieldSilentTaskForUse(true);
            Runnable[] var6 = CombatAuraHelper.skipSilentSprintingTaskForUse(this.typeSprint.is("Packet") || this.typeSprint.is("Silent"));
            Runnable var7 = () -> {
               var6[0].run();
               var5[0].run();
               var4[0].run();
            };
            Runnable var8 = () -> {
               var4[1].run();
               var5[1].run();
               var6[1].run();
            };
            CombatAuraHelper.useEntity(var1, var7, var8, InteractionHand.MAIN_HAND, false);
         }
      }
   }

   private LivingEntity resolveTarget() {
      if (!this.hitOfBlock.getValue()) {
         if (mc.hitResult instanceof EntityHitResult var19) {
            return var19.getEntity() instanceof LivingEntity var21 ? var21 : null;
         } else {
            return null;
         }
      } else {
         Vec3 var1 = mc.player.getEyePosition();
         Vec3 var2 = mc.player.getViewVector(1.0F).normalize();
         LivingEntity var3 = null;
         double var4 = Double.MAX_VALUE;
         double var6 = Math.toRadians(10.0);

         for (Entity var9 : mc.level.entitiesForRendering()) {
            if (var9 instanceof LivingEntity) {
               LivingEntity var10 = (LivingEntity)var9;
               if (!(var9 instanceof LocalPlayer) && var9.isAlive()) {
                  double var11 = (double)mc.player.distanceTo(var9);
                  if (!(var11 > (double)this.attackRange.getValue().floatValue())) {
                     Vec3 var13 = var9.getEyePosition().subtract(var1).normalize();
                     double var14 = Mth.clamp(var2.dot(var13), -1.0, 1.0);
                     double var16 = Math.acos(var14);
                     if (var16 <= var6 && var16 < var4) {
                        var4 = var16;
                        var3 = var10;
                     }
                  }
               }
            }
         }

         return var3;
      }
   }

   private LivingEntity resolveVisualTarget() {
      Vec3 var1 = mc.player.getEyePosition();
      Vec3 var2 = mc.player.getViewVector(1.0F).normalize();
      LivingEntity var3 = null;
      double var4 = Double.MAX_VALUE;
      double var6 = (double)(this.attackRange.getValue() + this.preRange.getValue());

      for (Entity var9 : mc.level.entitiesForRendering()) {
         if (var9 instanceof LivingEntity) {
            LivingEntity var10 = (LivingEntity)var9;
            if (var9 != mc.player && var10.isAlive() && !((double)mc.player.distanceTo(var10) > var6) && this.isValidTarget(var10)) {
               Vec3 var11 = var10.getEyePosition().subtract(var1).normalize();
               double var12 = Math.acos(Mth.clamp(var2.dot(var11), -1.0, 1.0));
               double var14 = var12 * 6.0 + (double)mc.player.distanceTo(var10) * 0.01;
               if (var14 < var4) {
                  var4 = var14;
                  var3 = var10;
               }
            }
         }
      }

      return var3;
   }

   private boolean isValidTarget(LivingEntity var1) {
      if (var1 instanceof Player var2) {
         if (!this.player.getValue()) {
            return false;
         }

         if (MoluchClient.get().friendManager().isFriend(var2.getName().getString()) && !this.friend.getValue()) {
            return false;
         }

         if (var2.getArmorCoverPercentage() <= 0.0F && !this.golyPlayer.getValue()) {
            return false;
         }

         if (var2.isCreative()) {
            return false;
         }
      }

      return !(var1 instanceof Mob) || this.mobs.getValue();
   }
}

