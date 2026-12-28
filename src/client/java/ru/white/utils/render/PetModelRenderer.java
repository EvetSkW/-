package ru.white.utils.render;

import ru.white.manager.BedrockModel;
import ru.white.manager.CatCompanionController;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.VertexFormat.DrawMode;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public final class PetModelRenderer {
   private Identifier texture = Identifier.of("client", "textures/taksa.png");
   private float textureWidth = 60.0F;
   private float textureHeight = 36.0F;
   private String pet = "Такса";
   private final BedrockModel frog = new BedrockModel(
           Identifier.of("client", "geckolib/models/frog/custom_pet.geo.json")
   );
   private final BedrockModel robot = new BedrockModel(
           Identifier.of("client", "geckolib/models/robot/robot.geo.json")
   );
   private final BedrockModel owl = new BedrockModel(
           Identifier.of("client", "geckolib/models/owl/owl_jump_rope.geo.json")
   );
   private static final RenderPipeline PIPELINE = RenderPipelines.register(
           RenderPipeline.builder(new Snippet[]{RenderPipelines.POSITION_TEX_COLOR_SNIPPET})
                   .withLocation(Identifier.of("client", "taksa_model"))
                   .withVertexFormat(VertexFormats.POSITION_TEXTURE_COLOR, DrawMode.TRIANGLES)
                   .withCull(false)
                   .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                   .withDepthWrite(true)
                   .withBlend(BlendFunction.TRANSLUCENT)
                   .build()
   );
   private final Map<Identifier, RenderLayer> layers = new HashMap<>();
   private float headYaw;
   private float headPitch;
   private float bodyYaw;
   private float frontLeftLegX;
   private float frontRightLegX;
   private float backLeftLegX;
   private float backRightLegX;
   private float frontLeftLegY;
   private float frontRightLegY;
   private float backLeftLegY;
   private float backRightLegY;
   private float tailX;
   private float tailZ;
   private boolean laying;
   private float animationAge;
   private float animationLimbSwing;
   private float animationLimbAmount;
   private boolean animationAirborne;

   public void setTexture(Identifier var1) {
      if (!this.texture.equals(var1)) {
         this.texture = var1;
         this.textureWidth = var1.getPath().endsWith("frog.png") ? 128.0F : (var1.getPath().endsWith("taksa.png") ? 60.0F : 64.0F);
         this.textureHeight = var1.getPath().endsWith("frog.png") ? 128.0F : (var1.getPath().endsWith("taksa.png") ? 36.0F : 64.0F);
      }
   }

   public void setPet(String var1, Identifier var2) {
      this.pet = var1;
      this.setTexture(var2);
   }

   public void setRotationAngles(float var1, CatCompanionController var2) {
      // var1 = player.age + tickDelta, дробная часть = tickDelta
      float var3 = var1 - (float)Math.floor((double)var1);
      this.setRotationAngles(var1, var3, var2);
   }

   public void setRotationAngles(float var1, float var2, CatCompanionController var3) {
      this.animationAge = var1;
      this.animationLimbSwing = var3.getLimbSwing(var2);
      this.animationLimbAmount = var3.getLimbSwingAmount(var2);
      this.animationAirborne = var3.isAirborne();
      this.headYaw = var3.getHeadYaw(var2) * (float)(Math.PI / 180.0);
      this.headPitch = var3.getHeadPitch(var2) * (float)(Math.PI / 180.0);
      this.bodyYaw = var3.getBodyYaw(var2);
      this.laying = var3.isLaying();
      float var4 = this.animationLimbSwing;
      float var5 = this.animationLimbAmount;
      this.frontLeftLegX = MathHelper.cos((double)(var4 * 0.6662F)) * 1.4F * var5;
      this.frontRightLegX = MathHelper.cos((double)(var4 * 0.6662F + (float)Math.PI)) * 1.4F * var5;
      this.backLeftLegX = MathHelper.cos((double)(var4 * 0.6662F + (float)Math.PI)) * 1.4F * var5;
      this.backRightLegX = MathHelper.cos((double)(var4 * 0.6662F)) * 1.4F * var5;
      if (this.laying) {
         this.frontLeftLegX = this.frontRightLegX = (float)Math.toRadians(-90.0);
         this.backLeftLegX = this.backRightLegX = (float)Math.toRadians(90.0);
         this.frontLeftLegY = this.backRightLegY = (float)Math.toRadians(-22.0);
         this.frontRightLegY = this.backLeftLegY = (float)Math.toRadians(22.0);
         this.headPitch = this.headPitch + MathHelper.sin((double)(var1 * 0.05F)) * 0.08F;
         this.headYaw = this.headYaw + MathHelper.sin((double)(var1 * 0.031F)) * 0.12F;
      } else {
         this.frontLeftLegY = this.frontRightLegY = this.backLeftLegY = this.backRightLegY = 0.0F;
      }

      this.tailX = (float)Math.toRadians(this.laying ? 45.0 : 22.0);
      this.tailZ = MathHelper.cos((double)(var1 * (this.laying ? 0.32F : 0.15F))) * (this.laying ? 0.45F : 0.3F);
   }

   public void render(MatrixStack var1, VertexConsumerProvider var2, int var3) {
      VertexConsumer var4 = var2.getBuffer(
              this.layers
                      .computeIfAbsent(
                              this.texture,
                              var0 -> RenderLayer.of(
                                      "taksa_model_" + var0.getPath().replace('/', '_'),
                                      RenderSetup.builder(PIPELINE).texture("Sampler0", var0).translucent().expectedBufferSize(65536).build()
                              )
                      )
      );
      var1.push();
      var1.translate(0.0, this.pet.equals("Такса") ? (double)(1.4F - (this.laying ? 0.3F : 0.0F)) : 0.0, 0.0);
      if (this.pet.equals("Такса")) {
         var1.multiply(RotationAxis.POSITIVE_X.rotationDegrees(180.0F));
      }

      float var5 = this.pet.equals("Такса") ? this.bodyYaw : 180.0F - this.bodyYaw;
      var1.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(var5));
      String var6 = this.pet;
      switch (var6) {
         case "Лягушка":
            this.frog.render(var1, var4, this.animationAge, this.animationLimbSwing, this.animationLimbAmount, this.animationAirborne);
            break;
         case "Робот":
            this.robot.render(var1, var4, this.animationAge, this.animationLimbSwing, this.animationLimbAmount, this.animationAirborne);
            break;
         case "Сова":
            this.owl.render(var1, var4, this.animationAge, this.animationLimbSwing, this.animationLimbAmount, this.animationAirborne);
            break;
         default:
            this.renderHead(var1, var4);
            this.renderBody(var1, var4);
            this.renderLegs(var1, var4);
            this.renderTail(var1, var4);
      }

      var1.pop();
   }

   private void renderFrog(MatrixStack var1, VertexConsumer var2) {
      this.cube(var1, var2, -4.0F, 1.0F, -4.0F, 8.0F, 8.0F, 7.0F, 0.0F, 0.0F, false);
      this.cube(var1, var2, -5.0F, 7.0F, -2.0F, 4.0F, 4.0F, 3.0F, 14.0F, 15.0F, false);
      this.cube(var1, var2, 1.0F, 7.0F, -2.0F, 4.0F, 4.0F, 3.0F, 0.0F, 15.0F, false);
      this.cube(var1, var2, -3.0F, 8.0F, -6.0F, 6.0F, 4.0F, 3.0F, 32.0F, 0.0F, false);
      this.cube(var1, var2, -3.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F, 8.0F, 25.0F, false);
      this.cube(var1, var2, 1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F, 8.0F, 25.0F, true);
   }

   private void renderRobot(MatrixStack var1, VertexConsumer var2) {
      this.cube(var1, var2, -4.0F, 2.0F, -4.0F, 8.0F, 8.0F, 8.0F, 0.0F, 0.0F, false);
      this.cube(var1, var2, -4.5F, 1.5F, -4.5F, 9.0F, 9.0F, 9.0F, 32.0F, 0.0F, false);
      this.cube(var1, var2, -3.0F, 10.0F, -2.0F, 6.0F, 2.0F, 4.0F, 0.0F, 32.0F, false);
      this.cube(var1, var2, -6.0F, 3.0F, -2.0F, 2.0F, 5.0F, 4.0F, 0.0F, 48.0F, false);
      this.cube(var1, var2, 4.0F, 3.0F, -2.0F, 2.0F, 5.0F, 4.0F, 0.0F, 48.0F, true);
   }

   private void renderOwl(MatrixStack var1, VertexConsumer var2) {
      this.cube(var1, var2, -4.0F, 2.0F, -3.0F, 8.0F, 8.0F, 6.0F, 0.0F, 0.0F, false);
      this.cube(var1, var2, -3.0F, 9.0F, -3.0F, 6.0F, 6.0F, 6.0F, 0.0F, 16.0F, false);
      this.cube(var1, var2, -5.0F, 5.0F, 0.0F, 3.0F, 6.0F, 2.0F, 24.0F, 0.0F, true);
      this.cube(var1, var2, 2.0F, 5.0F, 0.0F, 3.0F, 6.0F, 2.0F, 24.0F, 0.0F, false);
      this.cube(var1, var2, -1.0F, 5.0F, -5.0F, 2.0F, 2.0F, 2.0F, 40.0F, 0.0F, false);
      this.cube(var1, var2, -3.0F, -1.0F, -2.0F, 2.0F, 3.0F, 2.0F, 40.0F, 8.0F, false);
      this.cube(var1, var2, 1.0F, -1.0F, -2.0F, 2.0F, 3.0F, 2.0F, 40.0F, 8.0F, true);
   }

   private void renderHead(MatrixStack var1, VertexConsumer var2) {
      var1.push();
      var1.translate(0.0F, 0.65625F, -0.425F);
      var1.multiply(RotationAxis.POSITIVE_Y.rotation(this.headYaw));
      var1.multiply(RotationAxis.POSITIVE_X.rotation(this.headPitch));
      this.cube(var1, var2, -3.0F, -3.0F, -4.0F, 6.0F, 6.0F, 4.0F, 0.0F, 0.0F, false);
      this.cube(var1, var2, -1.5F, 0.0F, -7.0F, 3.0F, 3.0F, 3.0F, 21.0F, 0.0F, false);
      this.cube(var1, var2, 3.0F, -5.0F, -1.5F, 1.0F, 3.0F, 3.0F, 32.0F, 4.0F, false);
      this.cube(var1, var2, -4.0F, -5.0F, -1.5F, 1.0F, 3.0F, 3.0F, 32.0F, 4.0F, true);
      var1.pop();
   }

   private void renderBody(MatrixStack var1, VertexConsumer var2) {
      var1.push();
      var1.translate(0.0F, 0.84375F, -0.125F);
      this.cube(var1, var2, -4.0F, -3.5F, -3.0F, 8.0F, 7.0F, 6.0F, 32.0F, 13.0F, false);
      this.cube(var1, var2, -3.0F, -3.0F, 2.5F, 6.0F, 6.0F, 11.0F, 3.0F, 19.0F, false);
      var1.pop();
   }

   private void renderLegs(MatrixStack var1, VertexConsumer var2) {
      this.leg(var1, var2, 0.09375F, -0.1875F, this.frontLeftLegX, this.frontLeftLegY, 42, false);
      this.leg(var1, var2, -0.09375F, -0.1875F, this.frontRightLegX, this.frontRightLegY, 42, true);
      this.leg(var1, var2, 0.09375F, 0.5625F, this.backLeftLegX, this.backLeftLegY, 52, false);
      this.leg(var1, var2, -0.09375F, 0.5625F, this.backRightLegX, this.backRightLegY, 52, true);
   }

   private void leg(MatrixStack var1, VertexConsumer var2, float var3, float var4, float var5, float var6, int var7, boolean var8) {
      var1.push();
      var1.translate(var3, 1.0F, var4);
      var1.multiply(RotationAxis.POSITIVE_Y.rotation(var6));
      var1.multiply(RotationAxis.POSITIVE_X.rotation(var5));
      this.cube(var1, var2, -1.0F, 0.0F, -1.0F, 2.0F, 5.0F, 2.0F, (float)var7, 0.0F, var8);
      var1.pop();
   }

   private void renderTail(MatrixStack var1, VertexConsumer var2) {
      var1.push();
      var1.translate(0.0F, 0.5625F, 0.625F);
      var1.multiply(RotationAxis.POSITIVE_X.rotation(this.tailX));
      var1.multiply(RotationAxis.POSITIVE_Z.rotation(this.tailZ));
      this.cube(var1, var2, -1.0F, 2.0F, -1.0F, 2.0F, 8.0F, 2.0F, 2.0F, 12.0F, false);
      var1.pop();
   }

   private void cube(
           MatrixStack var1, VertexConsumer var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, float var10, boolean var11
   ) {
      float var12 = var3 / 16.0F;
      float var13 = (var3 + var6) / 16.0F;
      float var14 = var4 / 16.0F;
      float var15 = (var4 + var7) / 16.0F;
      float var16 = var5 / 16.0F;
      float var17 = (var5 + var8) / 16.0F;
      if (var11) {
         float var18 = var12;
         var12 = var13;
         var13 = var18;
      }

      Matrix4f var19 = var1.peek().getPositionMatrix();
      this.face(var2, var19, var13, var14, var17, var13, var14, var16, var13, var15, var16, var13, var15, var17, var9, var10 + var8, var8, var7);
      this.face(var2, var19, var12, var14, var16, var12, var14, var17, var12, var15, var17, var12, var15, var16, var9 + var8 + var6, var10 + var8, var8, var7);
      this.face(var2, var19, var13, var14, var17, var12, var14, var17, var12, var14, var16, var13, var14, var16, var9 + var8, var10, var6, var8);
      this.face(var2, var19, var13, var15, var16, var12, var15, var16, var12, var15, var17, var13, var15, var17, var9 + var8 + var6, var10, var6, var8);
      this.face(var2, var19, var13, var14, var16, var12, var14, var16, var12, var15, var16, var13, var15, var16, var9 + var8, var10 + var8, var6, var7);
      this.face(
              var2, var19, var12, var14, var17, var13, var14, var17, var13, var15, var17, var12, var15, var17, var9 + var8 * 2.0F + var6, var10 + var8, var6, var7
      );
   }

   private void face(
           VertexConsumer var1,
           Matrix4f var2,
           float var3,
           float var4,
           float var5,
           float var6,
           float var7,
           float var8,
           float var9,
           float var10,
           float var11,
           float var12,
           float var13,
           float var14,
           float var15,
           float var16,
           float var17,
           float var18
   ) {
      float var19 = var15 / this.textureWidth;
      float var20 = var16 / this.textureHeight;
      float var21 = (var15 + var17) / this.textureWidth;
      float var22 = (var16 + var18) / this.textureHeight;
      vertex(var1, var2, var3, var4, var5, var19, var20);
      vertex(var1, var2, var6, var7, var8, var21, var20);
      vertex(var1, var2, var9, var10, var11, var21, var22);
      vertex(var1, var2, var3, var4, var5, var19, var20);
      vertex(var1, var2, var9, var10, var11, var21, var22);
      vertex(var1, var2, var12, var13, var14, var19, var22);
   }

   private static void vertex(VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6) {
      var0.vertex(var1, var2, var3, var4).color(215, 215, 215, 255).texture(var5, var6);
   }
}