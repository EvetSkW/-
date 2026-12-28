package ru.white.module.impl.render;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.AttackTargetEvent;
import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.event_impl.EmptyBaseEvent;
import ru.white.manager.event_impl.PacketEvent;
import ru.white.manager.event_impl.WorldRenderEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.preview.ModulePreview;
import ru.white.module.api.preview.PreviewContext;
import ru.white.module.api.preview.PreviewSettings;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.impl.ButtonSetting;
import ru.white.module.api.settings.impl.ColorSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.theme.Theme;
import ru.white.utils.math.ColorUtils;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.VertexFormat.DrawMode;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.VertexConsumerProvider.Immediate;
import net.minecraft.client.util.BufferAllocator;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

@ModuleInfoAnnotation(
   name = "Kill Effect",
   desc = "Soft beam on killed target",
   category = ModuleCategory.RENDER
)
@Environment(EnvType.CLIENT)
public class KillEffectModule extends Module implements ModulePreview {
   public ButtonSetting previewButton = PreviewSettings.button(this);
   public ModeSetting typeColor = new ModeSetting(this, "Color mode", "Theme", "Custom");
   public ColorSetting tintColor = new ColorSetting(this, "Color", -16711681).setVisible(() -> this.typeColor.is("Custom"));
   public FloatSetting duration = new FloatSetting(this, "Duration", 2.2F, 1.0F, 5.0F, 0.1F);
   public FloatSetting beamHeight = new FloatSetting(this, "Beam height", 5.2F, 1.5F, 12.0F, 0.5F);
   public FloatSetting beamWidth = new FloatSetting(this, "Beam width", 0.42F, 0.08F, 1.2F, 0.02F);
   private final PreviewSettings previewSettings = PreviewSettings.of(this, 4.0F, 0.0F, 2.5F);
   private static final byte DEATH_STATUS = 3;
   private static final long KILL_WINDOW_MS = 6500L;
   private static final long DUPLICATE_WINDOW_MS = 750L;
   private final List<KillEffectModule.MoluchClient> beams = new ArrayList<>();
   private final BufferAllocator allocator = new BufferAllocator(32768);
   private LivingEntity lastTarget;
   private KillEffectModule.iiliilliliilliliilliliillilliililliililiililli lastPoint;
   private int lastTargetId = -1;
   private long lastAttackTime;
   private int lastSpawnedId = -1;
   private long lastSpawnTime;
   private static final RenderPipeline BEAM_PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[]{RenderPipelines.POSITION_COLOR_SNIPPET})
         .withLocation(Identifier.of("client", "kill_effect_beam"))
         .withVertexFormat(VertexFormats.POSITION_COLOR, DrawMode.QUADS)
         .withCull(false)
         .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
         .withDepthWrite(false)
         .withBlend(BlendFunction.LIGHTNING)
         .build()
   );
   private static final RenderLayer BEAM_LAYER = RenderLayer.of(
      "kill_effect_beam", RenderSetup.builder(BEAM_PIPELINE).expectedBufferSize(32768).build()
   );

   public int getColor() {
      return this.typeColor.is("Theme") ? ColorUtils.getClientColor1(1) : this.tintColor.getValue();
   }

   @Override
   protected void onDisable() {
      this.clearState();
   }

   @PriorityAnnotation
   public void onWorldLoad(EmptyBaseEvent var1) {
      this.clearState();
   }

   @Override
   public PreviewSettings previewSettings() {
      return this.previewSettings;
   }

   @Override
   public boolean previewNeedsDummy() {
      return true;
   }

   @Override
   public void previewSpawn(PreviewContext var1) {
      OtherClientPlayerEntity var2 = var1.dummy();
      KillEffectModule.iiliilliliilliliilliliillilliililliililiililli var3 = var2 != null
         ? this.point(var2)
         : new KillEffectModule.iiliilliliilliliilliliillilliililliililiililli(var1.anchor(), 0.65F);
      this.beams.add(new KillEffectModule.MoluchClient(var3));
   }

   @Override
   public void previewStop() {
      this.clearState();
   }

   @PriorityAnnotation
   public void onAttack(AttackTargetEvent var1) {
      if (var1.getTarget() instanceof LivingEntity var2 && var2 != mc.player) {
         this.lastTarget = var2;
         this.lastTargetId = var2.getId();
         this.lastAttackTime = System.currentTimeMillis();
         this.lastPoint = this.point(var2);
         return;
      }
   }

   @PriorityAnnotation
   public void onPacket(PacketEvent var1) {
      if (var1.getPacket() instanceof EntityStatusS2CPacket var2) {
         if (var2.getStatus() == 3 && mc.world != null) {
            if (var2.getEntity(mc.world) instanceof LivingEntity var4) {
               this.trySpawn(var4, false);
            }
         }
      }
   }

   @PriorityAnnotation
   public void onTick(CooldownTickEvent var1) {
      if (this.lastTarget != null) {
         if (System.currentTimeMillis() - this.lastAttackTime > 6500L) {
            this.lastTarget = null;
            this.lastPoint = null;
         } else {
            if (!this.lastTarget.isAlive() || this.lastTarget.isRemoved() || this.lastTarget.getHealth() <= 0.0F) {
               this.trySpawn(this.lastTarget, true);
            }
         }
      }
   }

   private void trySpawn(LivingEntity var1, boolean var2) {
      long var3 = System.currentTimeMillis();
      if (var1.getId() == this.lastTargetId && var3 - this.lastAttackTime <= 6500L) {
         if (this.lastSpawnedId != var1.getId() || var3 - this.lastSpawnTime >= 750L) {
            KillEffectModule.iiliilliliilliliilliliillilliililliililiililli var5 = var2 && this.lastPoint != null
               ? this.lastPoint
               : this.point(var1);
            this.beams.add(new KillEffectModule.MoluchClient(var5));
            this.lastSpawnedId = var1.getId();
            this.lastSpawnTime = var3;
            this.lastTarget = null;
            this.lastPoint = null;
         }
      }
   }

   private KillEffectModule.iiliilliliilliliilliliillilliililliililiililli point(LivingEntity var1) {
      return new KillEffectModule.iiliilliliilliliilliliillilliililliililiililli(
         var1.getEntityPos(), Math.max(0.65F, var1.getWidth())
      );
   }

   @PriorityAnnotation
   public void onRender3D(WorldRenderEvent var1) {
      if (!this.beams.isEmpty() && mc.player != null && mc.world != null) {
         long var2 = System.currentTimeMillis();
         long var4 = (long)(this.duration.getValue() * 1000.0F);
         int var6 = this.getColor();
         int var7 = var6 >> 16 & 0xFF;
         int var8 = var6 >> 8 & 0xFF;
         int var9 = var6 & 0xFF;
         MatrixStack var10 = var1.getMatrixStack();
         Matrix4f var11 = var10.peek().getPositionMatrix();
         Vec3d var12 = mc.gameRenderer.getCamera().getCameraPos();
         Iterator var13 = this.beams.iterator();

         while (var13.hasNext()) {
            KillEffectModule.MoluchClient var14 = (KillEffectModule.MoluchClient)var13.next();
            float var15 = (float)(var2 - var14.start) / (float)var4;
            if (var15 >= 1.0F) {
               var13.remove();
            } else {
               float var16 = MathHelper.clamp(var15 * 5.5F, 0.0F, 1.0F);
               float var17 = var15 > 0.5F ? 1.0F - (var15 - 0.5F) / 0.5F : 1.0F;
               var14.alpha = smooth(var16) * smooth(var17);
               var14.progress = var15;
            }
         }

         if (!this.beams.isEmpty()) {
            Immediate var19 = VertexConsumerProvider.immediate(this.allocator);
            VertexConsumer var20 = var19.getBuffer(BEAM_LAYER);
            float var21 = 0.9F + 0.1F * MathHelper.sin((double)((float)(var2 % 1600L) / 1600.0F * (float) (Math.PI * 2)));

            for (KillEffectModule.MoluchClient var18 : this.beams) {
               this.drawBeam(var20, var11, var12, var18, var7, var8, var9, var21);
            }

            var19.draw();
         }
      }
   }

   private void drawBeam(
      VertexConsumer var1,
      Matrix4f var2,
      Vec3d var3,
      KillEffectModule.MoluchClient var4,
      int var5,
      int var6,
      int var7,
      float var8
   ) {
      if (!(var4.alpha <= 0.01F)) {
         float var9 = smooth(Math.min(var4.progress * 3.5F, 1.0F));
         float var10 = this.beamHeight.getValue() * var9;
         float var11 = this.beamWidth.getValue() * var4.radius;
         float var12 = (float)(var4.x - var3.x);
         float var13 = (float)(var4.y - var3.y + 0.035F);
         float var14 = (float)(var4.z - var3.z);
         float var15 = (float)(System.currentTimeMillis() - var4.start) / 1000.0F * 0.85F;
         float var16 = 150.0F * var4.alpha * var8;
         float var17 = 54.0F * var4.alpha;
         drawVerticalPetals(var1, var2, var12, var13, var14, var10, var11 * 0.72F, var15, var5, var6, var7, (int)var16, 6);
         drawVerticalPetals(var1, var2, var12, var13, var14, var10 * 0.82F, var11 * 1.28F, -var15 * 0.55F, var5, var6, var7, (int)var17, 8);
         float var18 = 0.55F + 0.45F * var9;
         drawSoftDisc(var1, var2, var12, var13 + 0.01F, var14, var11 * 2.25F * var18, var5, var6, var7, (int)(42.0F * var4.alpha));
         drawSoftDisc(var1, var2, var12, var13 + var10 * 0.98F, var14, var11 * 0.92F * var4.alpha, var5, var6, var7, (int)(28.0F * var4.alpha));

         for (int var19 = 0; var19 < 3; var19++) {
            float var20 = (var4.progress + (float)var19 * 0.22F) % 1.0F;
            float var21 = var11 * (1.05F + var20 * 2.25F);
            int var22 = (int)(52.0F * var4.alpha * (1.0F - var20));
            drawRing(var1, var2, var12, var13 + (float)var19 * 0.025F, var14, var21, 0.035F + var20 * 0.045F, var5, var6, var7, var22);
         }
      }
   }

   private static void drawVerticalPetals(
      VertexConsumer var0,
      Matrix4f var1,
      float var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      int var8,
      int var9,
      int var10,
      int var11,
      int var12
   ) {
      if (var11 > 0 && !(var5 <= 0.01F)) {
         for (int var13 = 0; var13 < var12; var13++) {
            float var14 = var7 + (float)var13 / (float)var12 * (float) (Math.PI * 2);
            float var15 = MathHelper.cos((double)var14) * var6;
            float var16 = MathHelper.sin((double)var14) * var6;
            int var17 = Math.max(0, var11 / 3);
            var0.vertex(var1, var2 - var15, var3, var4 - var16).color(var8, var9, var10, var17);
            var0.vertex(var1, var2, var3 + var5 * 0.08F, var4).color(var8, var9, var10, var11);
            var0.vertex(var1, var2, var3 + var5, var4).color(var8, var9, var10, 0);
            var0.vertex(var1, var2 + var15, var3, var4 + var16).color(var8, var9, var10, var17);
         }
      }
   }

   private static void drawSoftDisc(VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5, int var6, int var7, int var8, int var9) {
      if (var9 > 0 && !(var5 <= 0.01F)) {
         byte var10 = 56;

         for (int var11 = 0; var11 < var10; var11++) {
            float var12 = (float)var11 / (float)var10 * (float) (Math.PI * 2);
            float var13 = (float)(var11 + 1) / (float)var10 * (float) (Math.PI * 2);
            var0.vertex(var1, var2, var3, var4).color(var6, var7, var8, var9);
            var0.vertex(var1, var2 + MathHelper.cos((double)var12) * var5, var3, var4 + MathHelper.sin((double)var12) * var5)
               .color(var6, var7, var8, 0);
            var0.vertex(var1, var2 + MathHelper.cos((double)var13) * var5, var3, var4 + MathHelper.sin((double)var13) * var5)
               .color(var6, var7, var8, 0);
            var0.vertex(var1, var2, var3, var4).color(var6, var7, var8, var9);
         }
      }
   }

   private static void drawRing(
      VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6, int var7, int var8, int var9, int var10
   ) {
      if (var10 > 0 && !(var5 <= var6)) {
         byte var11 = 64;

         for (int var12 = 0; var12 < var11; var12++) {
            float var13 = (float)var12 / (float)var11 * (float) (Math.PI * 2);
            float var14 = (float)(var12 + 1) / (float)var11 * (float) (Math.PI * 2);
            float var15 = MathHelper.cos((double)var13);
            float var16 = MathHelper.sin((double)var13);
            float var17 = MathHelper.cos((double)var14);
            float var18 = MathHelper.sin((double)var14);
            var0.vertex(var1, var2 + var15 * (var5 - var6), var3, var4 + var16 * (var5 - var6)).color(var7, var8, var9, 0);
            var0.vertex(var1, var2 + var15 * var5, var3, var4 + var16 * var5).color(var7, var8, var9, var10);
            var0.vertex(var1, var2 + var17 * var5, var3, var4 + var18 * var5).color(var7, var8, var9, var10);
            var0.vertex(var1, var2 + var17 * (var5 - var6), var3, var4 + var18 * (var5 - var6)).color(var7, var8, var9, 0);
         }
      }
   }

   private static float smooth(float var0) {
      var0 = MathHelper.clamp(var0, 0.0F, 1.0F);
      return var0 * var0 * (3.0F - 2.0F * var0);
   }

   private void clearState() {
      this.beams.clear();
      this.lastTarget = null;
      this.lastPoint = null;
      this.lastTargetId = -1;
      this.lastSpawnedId = -1;
   }

   @Environment(EnvType.CLIENT)
public final class iiliilliliilliliilliliillilliililliililiililli  {
      final Vec3d pos;
      final float radius;

      iiliilliliilliliilliliillilliililliililiililli(Vec3d var1, float var2) {
         this.pos = var1;
         this.radius = var2;
      }
   }

   @Environment(EnvType.CLIENT)
   static class MoluchClient {
      final double x;
      final double y;
      final double z;
      final float radius;
      final long start;
      float alpha;
      float progress;

      MoluchClient(KillEffectModule.iiliilliliilliliilliliillilliililliililiililli var1) {
         this.x = var1.pos.x;
         this.y = var1.pos.y;
         this.z = var1.pos.z;
         this.radius = var1.radius;
         this.start = System.currentTimeMillis();
      }
   }
}

