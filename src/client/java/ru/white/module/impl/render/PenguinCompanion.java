package ru.white.module.impl.render;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.WorldRenderEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.impl.combat.AttackAura;
import ru.white.utils.ChatMessageUtils;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.VertexFormat.DrawMode;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.VertexConsumerProvider.Immediate;
import net.minecraft.client.util.BufferAllocator;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.resource.Resource;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@ModuleInfoAnnotation(
   name = "Penguin Companion",
   desc = "Renders the gugu gaga penguin model near the player",
   category = ModuleCategory.RENDER
)
@Environment(EnvType.CLIENT)
public class PenguinCompanion extends Module {
   private static final Logger LOGGER = LoggerFactory.getLogger("client/PenguinCompanion");
   private static final Identifier MODEL_ID = Identifier.of("client", "model_new/companion_mesh.bin");
   private static final String TEXTURE_PREFIX = "model_new/textures/";
   public FloatSetting scale = new FloatSetting(this, "Scale", 2.45F, 0.35F, 4.0F, 0.05F);
   private final BufferAllocator allocator = new BufferAllocator(1048576);
   private PenguinCompanion.iiliilliliilliliilliliillilliililliililiililli mesh;
   private boolean loadAttempted;
   private Vec3d companionPos;
   private float companionYaw;
   private float walkCycle;
   private float walkAmount;
   private long lastFrameNanos;
   private static final Map<Identifier, RenderLayer> LAYERS = new HashMap<>();
   private static final RenderPipeline MODEL_PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[]{RenderPipelines.POSITION_TEX_COLOR_SNIPPET})
         .withLocation(Identifier.of("client", "nanaly_model"))
         .withVertexFormat(VertexFormats.POSITION_TEXTURE_COLOR, DrawMode.TRIANGLES)
         .withCull(false)
         .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
         .withDepthWrite(true)
         .withBlend(BlendFunction.TRANSLUCENT)
         .build()
   );

   @Override
   protected void onEnable() {
      this.companionPos = null;
      this.walkCycle = 0.0F;
      this.walkAmount = 0.0F;
   }

   @PriorityAnnotation
   public void onRender3D(WorldRenderEvent var1) {
      if (mc.player != null && mc.world != null) {
         PenguinCompanion.iiliilliliilliliilliliillilliililliililiililli var2 = this.getMesh();
         if (var2 != null) {
            MatrixStack var3 = var1.getMatrixStack();
            Vec3d var4 = mc.gameRenderer.getCamera().getCameraPos();
            LivingEntity var5 = this.getFollowTarget();
            Vec3d var6 = this.getDesiredPosition(var5, var1.getTickDelta());
            this.updateCompanionPosition(var6, var5);
            Vec3d var7 = this.companionPos;
            Vec3d var8 = var7.subtract(var4);
            var3.push();
            var3.translate(var8.x, var8.y, var8.z);
            var3.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(90.0F - this.companionYaw));
            var3.scale(this.scale.getValue(), this.scale.getValue(), this.scale.getValue());
            Matrix4f var9 = var3.peek().getPositionMatrix();
            Immediate var10 = VertexConsumerProvider.immediate(this.allocator);

            for (PenguinCompanion.MoluchClient var14 : var2.groups) {
               VertexConsumer var15 = var10.getBuffer(layer(var14.texture));

               for (byte var16 = 0; var16 < var14.vertices.length; var16 += 8) {
                  float var17 = var14.vertices[var16];
                  float var18 = var14.vertices[var16 + 1];
                  float var19 = var14.vertices[var16 + 2];
                  float var20 = var14.vertices[var16 + 3];
                  float var21 = var14.vertices[var16 + 4];
                  float var23 = var19 - var2.minY;
                  float var24 = -(var18 - var2.centerDepth);
                  float[] var25 = foldArms(var2, var14.texture, var17, var19, var17, var23, var24);
                  float[] var26 = animateWalk(var2, var14.texture, var17, var19, var25[0], var25[1], var25[2], this.walkCycle, this.walkAmount);
                  var15.vertex(var9, var26[0], var26[1], var26[2]).color(255, 255, 255, 255).texture(var20, var21);
               }
            }

            var10.draw();
            var3.pop();
         }
      }
   }

   private LivingEntity getFollowTarget() {
      AttackAura var1 = AttackAura.get();
      return (LivingEntity)(var1 != null
            && var1.isEnabled()
            && AttackAura.target != null
            && AttackAura.target.isAlive()
         ? AttackAura.target
         : mc.player);
   }

   private Vec3d getDesiredPosition(LivingEntity var1, float var2) {
      Vec3d var3 = var1.getLerpedPos(var2);
      if (var1 == mc.player) {
         float var9 = mc.player.getYaw();
         double var5 = Math.toRadians((double)var9);
         Vec3d var7 = new Vec3d(-Math.sin(var5), 0.0, Math.cos(var5));
         return var3.add(var7.multiply(1.15));
      } else {
         Vec3d var4 = var3.subtract(mc.player.getLerpedPos(var2));
         if (var4.horizontalLengthSquared() < 1.0E-4) {
            var4 = new Vec3d(0.0, 0.0, 1.0);
         } else {
            var4 = var4.normalize();
         }

         return var3.add(var4.multiply(0.95));
      }
   }

   private void updateCompanionPosition(Vec3d var1, LivingEntity var2) {
      long var3 = System.nanoTime();
      float var5 = this.lastFrameNanos == 0L ? 0.05F : MathHelper.clamp((float)(var3 - this.lastFrameNanos) / 1.0E9F, 0.0F, 0.08F);
      this.lastFrameNanos = var3;
      Vec3d var6 = this.companionPos;
      if (this.companionPos != null && !(this.companionPos.squaredDistanceTo(var1) > 256.0)) {
         Vec3d var7 = var1.subtract(this.companionPos);
         double var8 = Math.sqrt(var7.x * var7.x + var7.z * var7.z);
         if (var8 > 0.24) {
            double var10 = var2 == mc.player ? 4.6 : 6.2;
            double var12 = Math.min(var8, var10 * (double)var5);
            this.companionPos = this.companionPos.add(new Vec3d(var7.x / var8 * var12, 0.0, var7.z / var8 * var12));
         }

         this.companionPos = new Vec3d(this.companionPos.x, var1.y, this.companionPos.z);
      } else {
         this.companionPos = var1;
      }

      double var14 = 0.0;
      if (var6 != null) {
         double var9 = this.companionPos.x - var6.x;
         double var11 = this.companionPos.z - var6.z;
         var14 = Math.sqrt(var9 * var9 + var11 * var11);
      }

      float var15 = var5 <= 0.0F ? 0.0F : MathHelper.clamp((float)(var14 / (double)var5) * 0.22F, 0.0F, 1.0F);
      this.walkAmount = MathHelper.lerp(0.2F, this.walkAmount, var15);
      if (this.walkAmount < 0.03F) {
         this.walkAmount = 0.0F;
      }

      this.walkCycle += (float)var14 * 9.0F;
      Vec3d var16 = var2.getEntityPos().add(0.0, (double)var2.getHeight() * 0.45, 0.0);
      Vec3d var17 = var16.subtract(this.companionPos);
      float var18 = (float)Math.toDegrees(Math.atan2(var17.x, var17.z));
      this.companionYaw = lerpAngle(this.companionYaw, var18, 0.2F);
   }

   private static float[] foldArms(
      PenguinCompanion.iiliilliliilliliilliliillilliililliililiililli var0,
      Identifier var1,
      float var2,
      float var3,
      float var4,
      float var5,
      float var6
   ) {
      float var7 = (var3 - var0.minY) / Math.max(var0.maxY - var0.minY, 1.0E-4F);
      float var8 = Math.abs(var2);
      String var9 = var1.getPath();
      boolean var10 = var9.contains("cloth");
      if (var10 && !(var8 < 0.16F) && !(var7 < 0.22F) && !(var7 > 0.72F)) {
         float var11 = Math.signum(var2);
         float var12 = smoothStep(0.16F, 0.42F, var8);
         float var13 = smoothBand(var7, 0.22F, 0.34F, 0.58F, 0.72F);
         float var14 = var12 * var13 * 0.72F;
         float var15 = var11 * 0.15F;
         float var16 = var6 + 0.08F;
         return new float[]{MathHelper.lerp(var14, var4, var15), var5 - 0.015F * var14, MathHelper.lerp(var14, var6, var16)};
      } else {
         return new float[]{var4, var5, var6};
      }
   }

   private static float[] animateWalk(
      PenguinCompanion.iiliilliliilliliilliliillilliililliililiililli var0,
      Identifier var1,
      float var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8
   ) {
      if (var8 <= 0.0F) {
         return new float[]{var4, var5, var6};
      } else {
         float var9 = (var3 - var0.minY) / Math.max(var0.maxY - var0.minY, 1.0E-4F);
         float var10 = Math.abs(var2);
         float var11 = var2 >= 0.0F ? 1.0F : -1.0F;
         float var12 = MathHelper.sin((double)(var7 + (var11 > 0.0F ? 0.0F : (float) Math.PI)));
         float var13 = Math.max(var12, 0.0F);
         String var14 = var1.getPath();
         if (var14.contains("cloth") && var9 < 0.2F && var10 > 0.025F && var10 < 0.22F) {
            float var17 = smoothBand(var9, 0.0F, 0.03F, 0.16F, 0.22F);
            return new float[]{var4 + var11 * 0.01F * var13 * var17 * var8, var5 + 0.045F * var13 * var17 * var8, var6 + var12 * 0.07F * var17 * var8};
         } else if (var14.contains("cloth") && var9 >= 0.22F && var9 <= 0.62F && var10 > 0.16F) {
            float var16 = smoothBand(var9, 0.22F, 0.34F, 0.54F, 0.66F) * smoothStep(0.16F, 0.38F, var10);
            return new float[]{var4 + var11 * 0.012F * var12 * var16 * var8, var5 + 0.01F * var13 * var16 * var8, var6 - var12 * 0.035F * var16 * var8};
         } else if (var9 > 0.18F && var9 < 0.78F && var10 < 0.34F) {
            float var15 = smoothBand(var9, 0.18F, 0.36F, 0.62F, 0.78F);
            return new float[]{var4 + var11 * 0.002F * var12 * var15 * var8, var5, var6 - Math.abs(var12) * 0.01F * var15 * var8};
         } else {
            return new float[]{var4, var5, var6};
         }
      }
   }

   private static float lerpAngle(float var0, float var1, float var2) {
      float var3 = MathHelper.wrapDegrees(var1 - var0);
      return var0 + var3 * var2;
   }

   private static float smoothStep(float var0, float var1, float var2) {
      float var3 = MathHelper.clamp((var2 - var0) / Math.max(var1 - var0, 1.0E-4F), 0.0F, 1.0F);
      return var3 * var3 * (3.0F - 2.0F * var3);
   }

   private static float smoothBand(float var0, float var1, float var2, float var3, float var4) {
      return smoothStep(var1, var2, var0) * (1.0F - smoothStep(var3, var4, var0));
   }

   private PenguinCompanion.iiliilliliilliliilliliillilliililliililiililli getMesh() {
      if (this.mesh == null && !this.loadAttempted) {
         this.loadAttempted = true;

         try {
            Optional var1 = MinecraftClient.getInstance().getResourceManager().getResource(MODEL_ID);
            if (var1.isEmpty()) {
               LOGGER.warn("Nanaly mesh not found: {}", MODEL_ID);
               if (mc.player != null) {
                  ChatMessageUtils.addChatMessage("§cPenguin Companion: mesh не найден §7" + MODEL_ID);
               }

               return null;
            }

            try (InputStream var2 = ((Resource)var1.get()).getInputStream()) {
               this.mesh = PenguinCompanion.iiliilliliilliliilliliillilliililliililiililli.read(var2.readAllBytes());
               LOGGER.info("Loaded Nanaly mesh with {} groups", this.mesh.groups.length);
               if (mc.player != null) {
                  ChatMessageUtils.addChatMessage("§aPenguin Companion: mesh загружен §7(" + this.mesh.groups.length + " groups)");
               }
            }
         } catch (RuntimeException | IOException var7) {
            LOGGER.error("Failed to load Nanaly mesh", var7);
            if (mc.player != null) {
               ChatMessageUtils.addChatMessage("§cPenguin Companion: ошибка загрузки mesh, смотри latest.log");
            }
         }

         return this.mesh;
      } else {
         return this.mesh;
      }
   }

   private static RenderLayer layer(Identifier var0) {
      return LAYERS.computeIfAbsent(
         var0,
         var0x -> RenderLayer.of(
               "nanaly_model_" + var0x.getPath().replace('/', '_').replace('.', '_'),
               RenderSetup.builder(MODEL_PIPELINE).texture("Sampler0", var0x).translucent().expectedBufferSize(1048576).build()
            )
      );
   }

   @Environment(EnvType.CLIENT)
   static class iiliilliliilliliilliliillilliililliililiililli {
      final PenguinCompanion.MoluchClient[] groups;
      final float minY;
      final float maxY;
      final float centerDepth;

      iiliilliliilliliilliliillilliililliililiililli(PenguinCompanion.MoluchClient[] var1, float var2, float var3, float var4) {
         this.groups = var1;
         this.minY = var2;
         this.maxY = var3;
         this.centerDepth = var4;
      }

      static PenguinCompanion.iiliilliliilliliilliliillilliililliililiililli read(byte[] var0) {
         ByteBuffer var1 = ByteBuffer.wrap(var0).order(ByteOrder.LITTLE_ENDIAN);
         byte[] var2 = new byte[5];
         var1.get(var2);
         if (!"NMSH1".equals(new String(var2, StandardCharsets.US_ASCII))) {
            throw new IllegalArgumentException("Bad Nanaly mesh magic");
         } else {
            int var3 = var1.getInt();
            PenguinCompanion.MoluchClient[] var4 = new PenguinCompanion.MoluchClient[var3];
            float var5 = Float.POSITIVE_INFINITY;
            float var6 = Float.NEGATIVE_INFINITY;
            float var7 = Float.POSITIVE_INFINITY;
            float var8 = Float.NEGATIVE_INFINITY;

            for (int var9 = 0; var9 < var3; var9++) {
               int var10 = Short.toUnsignedInt(var1.getShort());
               byte[] var11 = new byte[var10];
               var1.get(var11);
               String var12 = new String(var11, StandardCharsets.UTF_8);
               int var13 = var1.getInt();
               float[] var14 = new float[var13 * 8];

               for (int var15 = 0; var15 < var14.length; var15++) {
                  var14[var15] = var1.getFloat();
               }

               for (byte var16 = 0; var16 < var14.length; var16 += 8) {
                  var7 = Math.min(var7, var14[var16 + 1]);
                  var8 = Math.max(var8, var14[var16 + 1]);
                  var5 = Math.min(var5, var14[var16 + 2]);
                  var6 = Math.max(var6, var14[var16 + 2]);
               }

               Identifier var17 = Identifier.of("client", "model_new/textures/" + var12);
               var4[var9] = new PenguinCompanion.MoluchClient(var17, var14);
            }

            return new PenguinCompanion.iiliilliliilliliilliliillilliililliililiililli(var4, var5, var6, (var7 + var8) * 0.5F);
         }
      }
   }

   @Environment(EnvType.CLIENT)
public static final class MoluchClient  {
      final Identifier texture;
      final float[] vertices;

      MoluchClient(Identifier var1, float[] var2) {
         this.texture = var1;
         this.vertices = var2;
      }
   }
}
