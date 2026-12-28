package ru.white.module.impl.render;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.event_impl.RenderContextEvent;
import ru.white.manager.event_impl.WorldRenderEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.math.ProjectionUtils;
import ru.white.utils.render.font.FontRegistry;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

@ModuleInfoAnnotation(
   name = "HP Counter",
   desc = "Показывает изменение здоровья игроков",
   category = ModuleCategory.RENDER
)
@Environment(EnvType.CLIENT)
public final class HpCounterModule extends Module {
   private static final long LIFETIME_MS = 900L;
   private static final Vec3d[] OFFSETS = new Vec3d[]{
      new Vec3d(-0.36, -0.08, 0.12),
      new Vec3d(-0.12, 0.1, -0.3),
      new Vec3d(0.22, -0.14, -0.22),
      new Vec3d(0.4, 0.04, 0.09),
      new Vec3d(0.11, 0.16, 0.33),
      new Vec3d(-0.28, -0.18, 0.27)
   };
   private final Map<Integer, Float> previousHealth = new HashMap<>();
   private final List<HpCounterModule.MoluchClient> numbers = new ArrayList<>();
   private final List<HpCounterModule.MoluchClient> screenNumbers = new ArrayList<>();
   private int nextOffset;

   @PriorityAnnotation
   public void onTick(CooldownTickEvent var1) {
      if (mc.player != null && mc.world != null) {
         long var2 = System.currentTimeMillis();

         for (PlayerEntity var5 : mc.world.getPlayers()) {
            if (var5 != mc.player && this.isVisible(var5)) {
               Float var6 = this.previousHealth.put(var5.getId(), var5.getHealth());
               if (var6 != null && !(Math.abs(var5.getHealth() - var6) < 0.01F)) {
                  float var7 = var5.getHealth() - var6;
                  Vec3d var8 = OFFSETS[this.nextOffset++ % OFFSETS.length];
                  Vec3d var9 = var5.getEntityPos().add(var8.x, (double)var5.getHeight() * 0.55 + var8.y, var8.z);
                  this.numbers.add(new HpCounterModule.MoluchClient(var9, Math.abs(var7), var7 > 0.0F, var2));
               }
            }
         }

         this.previousHealth.keySet().removeIf(var0 -> mc.world.getEntityById(var0) == null);
         this.numbers.removeIf(var2x -> var2 - var2x.createdAt > 900L);
      } else {
         this.previousHealth.clear();
         this.numbers.clear();
      }
   }

   @PriorityAnnotation
   public void onWorldRender(WorldRenderEvent var1) {
      this.screenNumbers.clear();
      if (mc.player != null && !this.numbers.isEmpty()) {
         long var2 = System.currentTimeMillis();
         Vec3d var4 = mc.gameRenderer.getCamera().getCameraPos();

         for (HpCounterModule.MoluchClient var6 : this.numbers) {
            float var7 = MathHelper.clamp((float)(var2 - var6.createdAt) / 900.0F, 0.0F, 1.0F);
            Vec3d var8 = ProjectionUtils.worldSpaceToScreenSpace(var6.position.add(0.0, (double)var7 * 0.65, 0.0));
            if (Double.isFinite(var8.x) && Double.isFinite(var8.y) && !(var8.z < 0.0)) {
               float var9 = MathHelper.clamp((float)(7.0 / Math.sqrt(var4.squaredDistanceTo(var6.position))), 0.38F, 1.05F);
               var6.screenX = (float)var8.x;
               var6.screenY = (float)var8.y;
               var6.screenProgress = var7;
               var6.screenScale = var9;
               this.screenNumbers.add(var6);
            }
         }
      }
   }

   @PriorityAnnotation
   public void onDisplay(RenderContextEvent var1) {
      DrawContext var2 = var1.getDrawContext();

      for (HpCounterModule.MoluchClient var4 : this.screenNumbers) {
         float var5 = smooth(MathHelper.clamp(var4.screenProgress / 0.14F, 0.0F, 1.0F))
            * smooth(MathHelper.clamp((1.0F - var4.screenProgress) / 0.35F, 0.0F, 1.0F));
         if (!(var5 <= 0.0F)) {
            String var7 = (var4.heal ? "+" : "-") + format(var4.amount);
            float var8 = 10.0F * var4.screenScale * (0.88F + 0.12F * var5);
            float var9 = FontRegistry.sf_medium.getWidth(var7, var8);
            float var10 = var4.screenX - var9 / 2.0F;
            FontRegistry.sf_medium
               .draw(var7, var10 + 0.7F, var4.screenY + 0.7F, var8, ColorUtils.replAlpha(ColorUtils.BLACK, var5 * 0.55F));
            FontRegistry.sf_medium
               .draw(
                  var7,
                  var10,
                  var4.screenY,
                  var8,
                  ColorUtils.replAlpha(var4.heal ? ColorUtils.getColor(90, 230, 120) : ColorUtils.getColor(255, 90, 90), var5)
               );
         }
      }
   }

   @Override
   protected void onDisable() {
      this.previousHealth.clear();
      this.numbers.clear();
      this.screenNumbers.clear();
   }

   private boolean isVisible(PlayerEntity var1) {
      return var1.isAlive() && !var1.isInvisible() && mc.player.canSee(var1);
   }

   private static float smooth(float var0) {
      return var0 * var0 * (3.0F - 2.0F * var0);
   }

   private static String format(float var0) {
      return Math.abs(var0 - (float)Math.round(var0)) < 0.05F ? Integer.toString(Math.round(var0)) : String.format(Locale.ROOT, "%.1f", var0);
   }

   @Environment(EnvType.CLIENT)
   static final class MoluchClient {
      final Vec3d position;
      final float amount;
      final boolean heal;
      final long createdAt;
      float screenX;
      float screenY;
      float screenProgress;
      float screenScale;

      MoluchClient(Vec3d var1, float var2, boolean var3, long var4) {
         this.position = var1;
         this.amount = var2;
         this.heal = var3;
         this.createdAt = var4;
      }
   }
}

