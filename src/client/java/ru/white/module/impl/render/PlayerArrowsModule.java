package ru.white.module.impl.render;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.event_impl.RenderContextEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EasingFunctions;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.math.RenderMathUtils;

import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.option.Perspective;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.util.Identifier;

@ModuleInfoAnnotation(
   name = "Arrows",
   category = ModuleCategory.RENDER,
   desc = "Стрелки на игроков"
)
@Environment(EnvType.CLIENT)
public class PlayerArrowsModule extends Module {
   public BoolSetting onlyArmored = new BoolSetting(this, "Игнорировать голых", false);
   public BoolSetting showFriends = new BoolSetting(this, "Показывать друзей", true);
   public BoolSetting onlyFriends = new BoolSetting(this, "Только друзья", false);
   public FloatSetting size = new FloatSetting(this, "Размер", 30.0F, 12.0F, 80.0F, 1.0F);
   public FloatSetting radius = new FloatSetting(this, "Радиус от прицела", 50.0F, 20.0F, 80.0F, 1.0F);
   private final Animator animation = new Animator();
   private static final Identifier ARROW_TEX = Identifier.of("client", "textures/arrow1.png");

   @PriorityAnnotation
   public void onTick(CooldownTickEvent var1) {
      if (mc.player != null) {
         this.animation.run(mc.player.isSprinting() ? 1.0 : (mc.currentScreen == null ? 0.0 : 6.0), 0.1F, EasingFunctions.SINE_OUT);
      }
   }

   @PriorityAnnotation(
      priority = -500
   )
   public void onDisplay(RenderContextEvent var1) {
      if (mc.player != null && mc.world != null) {
         if (!mc.options.hudHidden && mc.options.getPerspective().equals(Perspective.FIRST_PERSON)) {
            List<AbstractClientPlayerEntity> var2 = (List<AbstractClientPlayerEntity>)(List<?>)mc.world.getPlayers().stream().filter(var0 -> var0 != mc.player).filter(var1x -> {
               boolean var2x = isFriend(var1x);
               return this.onlyFriends.getValue() ? var2x : this.showFriends.getValue() || !var2x;
            }).filter(var1x -> !this.onlyArmored.getValue() || hasArmor(var1x)).toList();
            if (!var2.isEmpty()) {
               this.animation.update();
               float var3 = 2.0F;
               float var4 = (float)mc.getWindow().getScaleFactor();
               float var5 = var3 / var4;
               int var6 = (int)((float)mc.getWindow().getScaledWidth() / var5);
               int var7 = (int)((float)mc.getWindow().getScaledHeight() / var5);
               float var8 = var1.getPartialTicks();
               float var9 = (float)var6 / 2.0F;
               float var10 = (float)var7 / 2.0F;
               float var11 = this.size.getValue() / 4.0F;
               float var12 = var10 - this.radius.getValue() - this.radius.getValue() / 4.0F * this.animation.get();
               float var13 = var12 + var11 / 2.0F - var10;

               for (AbstractClientPlayerEntity var15 : var2) {
                  int var16 = isFriend(var15) ? ColorUtils.getColor(80, 255, 120, 255) : ColorUtils.fade(1);
                  float var17 = getAngle(var15, var8) - mc.gameRenderer.getCamera().getYaw();
                  float var18 = (float)Math.toRadians((double)var17);
                  float var19 = var9 - var13 * (float)Math.sin((double)var18);
                  float var20 = var10 + var13 * (float)Math.cos((double)var18);
                  MoluchClient.get()
                     .render2D()
                     .getTexturePipeline()
                     .drawGlowTexture(
                        ARROW_TEX,
                        var19 - var11 / 2.0F,
                        var20 - var11 / 2.0F,
                        var11,
                        var11,
                        0.0F,
                        0.0F,
                        1.0F,
                        1.0F,
                        new int[]{var16, var16, var16, var16},
                        new float[]{0.0F, 0.0F, 0.0F, 0.0F},
                        1.0F,
                        var17
                     );
               }
            }
         }
      }
   }

   private static boolean hasArmor(AbstractClientPlayerEntity var0) {
      return !var0.getEquippedStack(EquipmentSlot.HEAD).isEmpty()
         || !var0.getEquippedStack(EquipmentSlot.CHEST).isEmpty()
         || !var0.getEquippedStack(EquipmentSlot.LEGS).isEmpty()
         || !var0.getEquippedStack(EquipmentSlot.FEET).isEmpty();
   }

   private static boolean isFriend(AbstractClientPlayerEntity var0) {
      return MoluchClient.get().friendManager().isFriend(var0.getName().getString())
         || MoluchClient.get().friendManager().isFriend(var0.getNameForScoreboard());
   }

   private static float getAngle(Entity var0, float var1) {
      double var2 = (double)(
         RenderMathUtils.interpolate(var0.lastRenderX, var0.getX(), (double)var1)
            - RenderMathUtils.interpolate(mc.player.lastRenderX, mc.player.getX(), (double)var1)
      );
      double var4 = (double)(
         RenderMathUtils.interpolate(var0.lastRenderZ, var0.getZ(), (double)var1)
            - RenderMathUtils.interpolate(mc.player.lastRenderZ, mc.player.getZ(), (double)var1)
      );
      return (float)(-(Math.atan2(var2, var4) * (180.0 / Math.PI)));
   }
}

