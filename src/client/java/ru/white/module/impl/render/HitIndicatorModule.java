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
import ru.white.utils.math.ColorUtils;
import ru.white.utils.render.DrawHelper;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;

@ModuleInfoAnnotation(
   name = "Hit Indicator",
   desc = "Показывает направление полученного урона",
   category = ModuleCategory.RENDER
)
@Environment(EnvType.CLIENT)
public final class HitIndicatorModule extends Module {
   private final FloatSetting radius = new FloatSetting(this, "Радиус", 125.0F, 60.0F, 260.0F, 5.0F);
   private final FloatSetting arcLength = new FloatSetting(
      this, "Длина дуги", 76.0F, 30.0F, 150.0F, 1.0F
   );
   private final FloatSetting thickness = new FloatSetting(this, "Толщина", 2.4F, 1.0F, 7.0F, 0.1F);
   private final FloatSetting duration = new FloatSetting(
      this, "Время показа", 700.0F, 250.0F, 1600.0F, 25.0F
   );
   private final FloatSetting opacity = new FloatSetting(
      this, "Прозрачность", 0.9F, 0.2F, 1.0F, 0.05F
   );
   private final FloatSetting sourceRange = new FloatSetting(
      this, "Дистанция источника", 32.0F, 6.0F, 64.0F, 1.0F
   );
   private final BoolSetting glow = new BoolSetting(this, "Свечение", true);
   private final List<HitIndicatorModule.MoluchClient> indicators = new ArrayList<>();
   private float lastHealth = -1.0F;

   public HitIndicatorModule() {
      this.getSettings().addAll(List.of(this.radius, this.arcLength, this.thickness, this.duration, this.opacity, this.sourceRange, this.glow));
   }

   @Override
   protected void onEnable() {
      this.lastHealth = this.getTotalHealth();
      this.indicators.clear();
   }

   @Override
   protected void onDisable() {
      this.indicators.clear();
      this.lastHealth = -1.0F;
   }

   @PriorityAnnotation
   public void onTick(CooldownTickEvent var1) {
      if (mc.player != null && mc.world != null) {
         float var2 = this.getTotalHealth();
         if (this.lastHealth >= 0.0F && var2 + 0.01F < this.lastHealth) {
            Object var3 = mc.player.getAttacking();
            if (!this.valid((Entity)var3)) {
               var3 = this.nearestSource();
            }

            if (this.valid((Entity)var3)) {
               HitIndicatorModule.iiliilliliilliliilliliillilliililliililiililli var4 = new HitIndicatorModule.iiliilliliilliliilliliillilliililliililiililli(
                  ((net.minecraft.entity.Entity)var3).getX() - mc.player.getX(), ((net.minecraft.entity.Entity)var3).getZ() - mc.player.getZ()
               );
               if (var4.lengthSquared() > 1.0E-4) {
                  this.indicators
                     .add(
                        new HitIndicatorModule.MoluchClient(
                           (float)Math.toDegrees(Math.atan2(var4.z, var4.x)) - 90.0F, System.currentTimeMillis()
                        )
                     );

                  while (this.indicators.size() > 8) {
                     this.indicators.remove(0);
                  }
               }
            }
         }

         this.lastHealth = var2;
         long var5 = System.currentTimeMillis();
         this.indicators.removeIf(var3x -> (float)(var5 - var3x.time) > this.duration.getValue());
      } else {
         this.lastHealth = -1.0F;
         this.indicators.clear();
      }
   }

   @PriorityAnnotation
   public void onDisplay(RenderContextEvent var1) {
      if (mc.player != null && !this.indicators.isEmpty()) {
         DrawContext var2 = var1.getDrawContext();
         float var3 = (float)mc.getWindow().getScaledWidth();
         float var4 = (float)mc.getWindow().getScaledHeight();
         float var5 = var3 / 2.0F;
         float var6 = var4 / 2.0F;
         float var7 = Math.min(this.radius.getValue(), Math.max(24.0F, Math.min(var5, var6) - 8.0F));
         float var8 = mc.gameRenderer.getCamera().getYaw();
         long var9 = System.currentTimeMillis();

         for (HitIndicatorModule.MoluchClient var12 : this.indicators) {
            float var13 = (float)(var9 - var12.time);
            float var14 = MathHelper.clamp(var13 / this.duration.getValue(), 0.0F, 1.0F);
            float var15 = MathHelper.clamp(var13 / 90.0F, 0.0F, 1.0F);
            float var16 = this.opacity.getValue() * var15 * (1.0F - var14 * var14);
            if (!(var16 <= 0.02F)) {
               float var17 = MathHelper.wrapDegrees(var12.yaw - var8);
               if (this.glow.getValue()) {
                  this.drawArc(var2, var5, var6, var7, var17, this.arcLength.getValue(), this.thickness.getValue() + 3.2F, var16 * 0.22F);
               }

               this.drawArc(var2, var5, var6, var7, var17, this.arcLength.getValue(), this.thickness.getValue(), var16);
            }
         }
      }
   }

   private void drawArc(DrawContext var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8) {
      int var9 = Math.max(18, (int)(var6 / 3.0F));
      float var10 = var5 - var6 / 2.0F;
      int var11 = ColorUtils.getColor(255, 35, 45, var8);

      for (int var12 = 0; var12 <= var9; var12++) {
         float var13 = (float)var12 / (float)var9;
         float var14 = Math.min(var13, 1.0F - var13) * 2.0F;
         int var15 = ColorUtils.replAlpha(var11, var8 * (0.35F + 0.65F * var14));
         float var16 = (float)Math.toRadians((double)(var10 + var6 * var13));
         float var17 = var2 + MathHelper.sin((double)var16) * var4;
         float var18 = var3 - MathHelper.cos((double)var16) * var4;
         if (var12 > 0) {
            float var19 = (float)Math.toRadians((double)(var10 + var6 * ((float)(var12 - 1) / (float)var9)));
            float var20 = var2 + MathHelper.sin((double)var19) * var4;
            float var21 = var3 - MathHelper.cos((double)var19) * var4;
            DrawHelper.line(var1, var20, var21, var17, var18, var7, var15);
         }
      }
   }

   private float getTotalHealth() {
      return mc.player.getHealth() + mc.player.getAbsorptionAmount();
   }

   private Entity nearestSource() {
      Entity var1 = null;
      double var2 = (double)(this.sourceRange.getValue() * this.sourceRange.getValue());

      for (Entity var5 : mc.world.getEntities()) {
         if (var5 instanceof LivingEntity && this.valid(var5)) {
            double var6 = mc.player.squaredDistanceTo(var5);
            if (var6 < var2) {
               var2 = var6;
               var1 = var5;
            }
         }
      }

      return var1;
   }

   private boolean valid(Entity var1) {
      return var1 != null
         && var1 != mc.player
         && var1.isAlive()
         && mc.player.squaredDistanceTo(var1) <= (double)(this.sourceRange.getValue() * this.sourceRange.getValue());
   }

   @Environment(EnvType.CLIENT)
public final class iiliilliliilliliilliliillilliililliililiililli  {
      final double x;
      final double z;

      iiliilliliilliliilliliillilliililliililiililli(double var1, double var3) {
         this.x = var1;
         this.z = var3;
      }

      double lengthSquared() {
         return this.x * this.x + this.z * this.z;
      }
   }

   @Environment(EnvType.CLIENT)
public final class MoluchClient  {
      final float yaw;
      final long time;

      MoluchClient(float var1, long var2) {
         this.yaw = var1;
         this.time = var2;
      }
   }
}

