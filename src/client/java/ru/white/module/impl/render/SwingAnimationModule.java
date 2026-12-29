package ru.white.module.impl.render;

import ru.white.manager.event_impl.HandRenderContext;
import ru.white.manager.event_impl.SwingDurationEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.ModuleRegistry;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.module.impl.combat.AttackAura;
import ru.white.utils.animation.EasingFunctions;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.multiplayer.prediction.PredictiveAction;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

@ModuleInfoAnnotation(
   name = "Swing Animation",
   category = ModuleCategory.RENDER,
   desc = "Анимации взмаха руки"
)
@Environment(EnvType.CLIENT)
public class SwingAnimationModule extends Module {
   public ModeSetting swingMode = new ModeSetting(
      this, "Режим анимации", "Первый", "Второй", "Третий", "Четвёртый", "Пятый", "Шестой"
   );
   public ModeSetting typeSwing = new ModeSetting(this, "Тип", "Первый", "Второй").setVisible(() -> this.swingMode.is("Третий"));
   public FloatSetting swingPowessss = new FloatSetting(this, "Угол", 90.0F, -180.0F, 180.0F, 1.0F)
      .setVisible(() -> this.swingMode.is("Третий"));
   public ModeSetting easeSwin = new ModeSetting(this, "Режим интерполяции", "Первый", "Второй", "Третий");
   public BoolSetting auraOnly = new BoolSetting(this, "Только с аурой", false);
   public FloatSetting animSpeed = new FloatSetting(this, "Скорость анимации", 1.0F, 0.1F, 4.0F, 0.1F);
   public FloatSetting animSize = new FloatSetting(this, "Сила анимации", 6.0F, 0.1F, 10.0F, 0.1F);

    public static SwingAnimationModule get() {
      return ModuleRegistry.get(SwingAnimationModule.class);
   }

   public static void interactItem(InteractionHand var0) {
      mc.player.swingAndResetAttackStrength(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
      sendSequencedPacket(var1 -> new ServerboundUseItemPacket(var0, var1, mc.player.getYRot(), mc.player.getXRot()));
   }

   public static void sendSequencedPacket(PredictiveAction var0) {
      mc.gameMode.startPrediction(mc.level, var0);
   }

   @PriorityAnnotation
   public void onSwingDuration(SwingDurationEvent var1) {
      if (this.auraCheck()) {
         Item var2 = mc.player.getItemInHand(InteractionHand.MAIN_HAND).getItem();
         if (var2 != Items.AIR) {
            float var3 = this.animSpeed.getValue();
            var1.setAnimation(var3);
            var1.cancel();
         }
      }
   }

   @PriorityAnnotation
   public void onEvent(HandRenderContext var1) {
      if (this.isEnabled()) {
         if (this.auraCheck()) {
            boolean var2 = var1.getArm() == HumanoidArm.RIGHT;
            ModeSetting var3 = this.swingMode;
            if (var1.getArm() == mc.player.getMainArm()) {
               ItemStack var4 = mc.player.getItemInHand(var1.getHand());
               PoseStack var5 = var1.getMatrices();
               float var6 = var1.getSwingProgress();
               int var7 = var2 ? 1 : -1;
               float var8;
               if (this.easeSwin.is("Первый")) {
                  var8 = (float)EasingFunctions.SINE_OUT.ease((double)var6);
               } else if (this.easeSwin.is("Третий")) {
                  var8 = var6;
               } else {
                  var8 = (float)EasingFunctions.BACK_OUT.ease((double)var6);
               }

               float var10 = Mth.sin((double)(var8 * var8 * (float) Math.PI));
               float var11 = Mth.sin((double)(Mth.sqrt(var8) * (float) Math.PI));
               float var12 = var10 * var11;
               if (this.easeSwin.is("Третий")) {
                  var12 = (float)Math.sin((double)var6 * (Math.PI / 2) * 2.0);
               }

               float var13 = this.animSize.getValue();
               HumanoidArm var14 = var1.getArm();
               String var15 = var3.getValue();
               switch (var15) {
                  case "Первый":
                     var5.translate((float)var7 * 0.56F, -0.52F, -0.72F);
                     var5.rotate(Axis.XP.rotationDegrees(var12 * -180.0F * var13 / 10.0F));
                     var5.rotate(Axis.ZN.rotationDegrees(var12 * (var2 ? -60.0F * var13 / 10.0F : 60.0F * var13 / 10.0F)));
                     var5.rotate(Axis.YP.rotationDegrees(var12 * (var2 ? -60.0F * var13 / 10.0F : 60.0F * var13 / 10.0F)));
                     break;
                  case "Второй":
                     var5.translate((float)var7 * 0.56F, -0.42F, -0.72F);
                     var5.rotate(Axis.XP.rotationDegrees(var12 * -(24.0F * var13)));
                     var5.translate(0.0, -0.1, 0.0);
                     break;
                  case "Третий":
                     var5.translate((double)((float)var7 * 0.7F), -0.35F, -0.9);
                     var5.rotate(Axis.YP.rotationDegrees((float)(var7 * 60)));
                     var5.rotate(Axis.ZP.rotationDegrees((float)(var7 * -60)));
                     var5.rotate(
                        Axis.XP
                           .rotationDegrees(-this.swingPowessss.getValue() - (this.typeSwing.is("Первый") ? var13 * 24.0F * var12 : -(var13 * 24.0F) * var12))
                     );
                     break;
                  case "Четвёртый":
                     var5.translate(
                        (double)var7 * (0.2F - 0.1 * (double)var12 * (double)(0.25F * var13)), 0.0, -0.2F - 0.2 * (double)var12 * (double)(0.25F * var13)
                     );
                     this.applyEquipOffset(var5, var14, 0.0F);
                     var5.rotate(Axis.XP.rotationDegrees(50.0F - 4.0F * var12 * 0.35F * var13));
                     var5.rotate(Axis.YP.rotationDegrees((float)var7 * (-60.0F + 0.6F * var13 * var12)));
                     var5.rotate(Axis.ZP.rotationDegrees((float)var7 * (110.0F + 40.0F * var12 * 0.2F * var13)));
                     break;
                  case "Пятый":
                     var5.translate((float)var7 * 0.56F, -0.42F, -0.72F);
                     var5.rotate(Axis.XP.rotationDegrees(0.0F + var8 * 360.0F));
                     var5.translate(0.0, -0.1, 0.0);
                     break;
                  case "Шестой":
                     var5.translate((double)((float)var7 * 0.7F), -0.35F, -0.9);
                     var5.rotate(Axis.YP.rotationDegrees((float)(var7 * 65)));
                     var5.rotate(Axis.ZP.rotationDegrees((float)(var7 * -10)));
                     var5.rotate(Axis.XP.rotationDegrees(-90.0F - var13 * 24.0F * var12));
               }

               var1.cancel();
            }
         }
      }
   }

   public boolean auraCheck() {
      if (!this.auraOnly.getValue()) {
         return true;
      } else {
         AttackAura var1 = AttackAura.get();
         return var1 != null && var1.isEnabled() && AttackAura.target != null;
      }
   }

   public void onEatAnimsHands(PoseStack var1, float var2, HumanoidArm var3, ItemStack var4, Player var5) {
      float var6 = (float)var5.getUseItemRemainingTicks() - var2 + 1.0F;
      float var7 = var6 / (float)var4.getUseDuration(var5);
      if (var7 < 0.8F) {
         float var8 = Mth.abs(Mth.cos((double)(var6 / 5.0F * (float) Math.PI)) * 0.015F);
         var1.translate(0.0F, var8, 0.0F);
      }

      float var10 = 1.0F - (float)Math.pow((double)var7, 27.0);
      int var9 = var3 == HumanoidArm.RIGHT ? 1 : -1;
      var1.translate(var10 * 0.6F * (float)var9, var10 * -0.5F, var10 * 0.0F);
      var1.rotate(Axis.YP.rotationDegrees((float)var9 * var10 * 90.0F));
      var1.rotate(Axis.XP.rotationDegrees(var10 * 10.0F));
      var1.rotate(Axis.ZP.rotationDegrees((float)var9 * var10 * 30.0F));
   }

   private void applyEquipOffset(PoseStack var1, HumanoidArm var2, float var3) {
      int var4 = var2 == HumanoidArm.RIGHT ? 1 : -1;
      var1.translate((float)var4 * 0.56F, -0.52F + var3 * -0.6F, -0.72F);
   }
}
