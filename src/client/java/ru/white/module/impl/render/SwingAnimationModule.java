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

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.network.SequencedPacketCreator;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerInteractItemC2SPacket;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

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

   public static void interactItem(Hand var0) {
      mc.player.swingHand(Hand.MAIN_HAND);
      sendSequencedPacket(var1 -> new PlayerInteractItemC2SPacket(var0, var1, mc.player.getYaw(), mc.player.getPitch()));
   }

   public static void sendSequencedPacket(SequencedPacketCreator var0) {
      mc.interactionManager.sendSequencedPacket(mc.world, var0);
   }

   @PriorityAnnotation
   public void onSwingDuration(SwingDurationEvent var1) {
      if (this.auraCheck()) {
         Item var2 = mc.player.getStackInHand(Hand.MAIN_HAND).getItem();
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
            boolean var2 = var1.getArm() == Arm.RIGHT;
            ModeSetting var3 = this.swingMode;
            if (var1.getArm() == mc.player.getMainArm()) {
               ItemStack var4 = mc.player.getStackInHand(var1.getHand());
               MatrixStack var5 = var1.getMatrices();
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

               float var10 = MathHelper.sin((double)(var8 * var8 * (float) Math.PI));
               float var11 = MathHelper.sin((double)(MathHelper.sqrt(var8) * (float) Math.PI));
               float var12 = var10 * var11;
               if (this.easeSwin.is("Третий")) {
                  var12 = (float)Math.sin((double)var6 * (Math.PI / 2) * 2.0);
               }

               float var13 = this.animSize.getValue();
               Arm var14 = var1.getArm();
               String var15 = var3.getValue();
               switch (var15) {
                  case "Первый":
                     var5.translate((float)var7 * 0.56F, -0.52F, -0.72F);
                     var5.multiply(RotationAxis.POSITIVE_X.rotationDegrees(var12 * -180.0F * var13 / 10.0F));
                     var5.multiply(RotationAxis.NEGATIVE_Z.rotationDegrees(var12 * (var2 ? -60.0F * var13 / 10.0F : 60.0F * var13 / 10.0F)));
                     var5.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(var12 * (var2 ? -60.0F * var13 / 10.0F : 60.0F * var13 / 10.0F)));
                     break;
                  case "Второй":
                     var5.translate((float)var7 * 0.56F, -0.42F, -0.72F);
                     var5.multiply(RotationAxis.POSITIVE_X.rotationDegrees(var12 * -(24.0F * var13)));
                     var5.translate(0.0, -0.1, 0.0);
                     break;
                  case "Третий":
                     var5.translate((double)((float)var7 * 0.7F), -0.35F, -0.9);
                     var5.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float)(var7 * 60)));
                     var5.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float)(var7 * -60)));
                     var5.multiply(
                        RotationAxis.POSITIVE_X
                           .rotationDegrees(-this.swingPowessss.getValue() - (this.typeSwing.is("Первый") ? var13 * 24.0F * var12 : -(var13 * 24.0F) * var12))
                     );
                     break;
                  case "Четвёртый":
                     var5.translate(
                        (double)var7 * (0.2F - 0.1 * (double)var12 * (double)(0.25F * var13)), 0.0, -0.2F - 0.2 * (double)var12 * (double)(0.25F * var13)
                     );
                     this.applyEquipOffset(var5, var14, 0.0F);
                     var5.multiply(RotationAxis.POSITIVE_X.rotationDegrees(50.0F - 4.0F * var12 * 0.35F * var13));
                     var5.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float)var7 * (-60.0F + 0.6F * var13 * var12)));
                     var5.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float)var7 * (110.0F + 40.0F * var12 * 0.2F * var13)));
                     break;
                  case "Пятый":
                     var5.translate((float)var7 * 0.56F, -0.42F, -0.72F);
                     var5.multiply(RotationAxis.POSITIVE_X.rotationDegrees(0.0F + var8 * 360.0F));
                     var5.translate(0.0, -0.1, 0.0);
                     break;
                  case "Шестой":
                     var5.translate((double)((float)var7 * 0.7F), -0.35F, -0.9);
                     var5.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float)(var7 * 65)));
                     var5.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float)(var7 * -10)));
                     var5.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-90.0F - var13 * 24.0F * var12));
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

   public void onEatAnimsHands(MatrixStack var1, float var2, Arm var3, ItemStack var4, PlayerEntity var5) {
      float var6 = (float)var5.getItemUseTimeLeft() - var2 + 1.0F;
      float var7 = var6 / (float)var4.getMaxUseTime(var5);
      if (var7 < 0.8F) {
         float var8 = MathHelper.abs(MathHelper.cos((double)(var6 / 5.0F * (float) Math.PI)) * 0.015F);
         var1.translate(0.0F, var8, 0.0F);
      }

      float var10 = 1.0F - (float)Math.pow((double)var7, 27.0);
      int var9 = var3 == Arm.RIGHT ? 1 : -1;
      var1.translate(var10 * 0.6F * (float)var9, var10 * -0.5F, var10 * 0.0F);
      var1.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float)var9 * var10 * 90.0F));
      var1.multiply(RotationAxis.POSITIVE_X.rotationDegrees(var10 * 10.0F));
      var1.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float)var9 * var10 * 30.0F));
   }

   private void applyEquipOffset(MatrixStack var1, Arm var2, float var3) {
      int var4 = var2 == Arm.RIGHT ? 1 : -1;
      var1.translate((float)var4 * 0.56F, -0.52F + var3 * -0.6F, -0.72F);
   }
}
