package ru.white.module.impl.render;

import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.utils.EntityVisibilityCache;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;

@ModuleInfoAnnotation(
   name = "Optimization",
   desc = "Оптимизация дальности рендера и частиц",
   category = ModuleCategory.RENDER
)
@Environment(EnvType.CLIENT)
public final class OptimizationModule extends Module {
   private static final int[] RENDER_DISTANCE_CAP = new int[]{0, 12, 8};
   private static final double[] VIEW_SCALE = new double[]{1.0, 0.8, 0.6};
   private static final double[] PARTICLE_DIST_SQ = new double[]{2304.0, 1024.0, 484.0};
   private static final double[] BLOCK_ENTITY_DIST_SQ = new double[]{2304.0, 1296.0, 576.0};
   private static OptimizationModule instance;
   private final ModeSetting mode = new ModeSetting(this, "Режим", "Средний", "Низкий", "Ультра");
   private final BoolSetting entityCulling = new BoolSetting(this, "Куллинг сущностей", true);
   private final BoolSetting limitRenderDistance = new BoolSetting(this, "Ограничение прорисовки", true)
      .setVisible(() -> this.tier() >= 1);

   public OptimizationModule() {
      instance = this;
   }

   public static OptimizationModule getInstance() {
      return instance;
   }

   public static int capEffectiveRenderDistance(int var0) {
      if (active() && instance.limitRenderDistance.getValue()) {
         int var1 = RENDER_DISTANCE_CAP[instance.tier()];
         return var1 == 0 ? var0 : Math.min(var0, var1);
      } else {
         return var0;
      }
   }

   public static boolean allowBlockEntity(double var0) {
      return !active() || var0 <= BLOCK_ENTITY_DIST_SQ[instance.tier()];
   }

   public static boolean allowParticle(double var0, double var2, double var4) {
      if (active() && MinecraftClient.getInstance().gameRenderer != null) {
         Camera var6 = MinecraftClient.getInstance().gameRenderer.getCamera();
         Vec3d var7 = var6.getCameraPos();
         double var8 = var0 - var7.x;
         double var10 = var2 - var7.y;
         double var12 = var4 - var7.z;
         return var8 * var8 + var10 * var10 + var12 * var12 <= PARTICLE_DIST_SQ[instance.tier()];
      } else {
         return true;
      }
   }

   public static double scaleEntityViewScale(double var0) {
      return active() ? var0 * VIEW_SCALE[instance.tier()] : var0;
   }

   public static boolean hideEntityShadows() {
      return active() && instance.tier() >= 1;
   }

   public static boolean shouldRenderEntity(boolean var0, Entity var1, double var2, double var4, double var6) {
      return var0 && active() && instance.entityCulling.getValue()
         ? EntityVisibilityCache.isVisible(var1, var2, var4, var6, instance.tier())
         : var0;
   }

   public static boolean shaderTransparency(boolean var0) {
      return active() && instance.tier() >= 1 ? false : var0;
   }

   public static boolean cullClouds() {
      return active() && instance.tier() == 2;
   }

   private static boolean active() {
      return instance != null && instance.isEnabled();
   }

   private int tier() {
      return this.mode.getValue().equalsIgnoreCase("Ультра") ? 2 : (this.mode.getValue().equalsIgnoreCase("Средний") ? 1 : 0);
   }
}
