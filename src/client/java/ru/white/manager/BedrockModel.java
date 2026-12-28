package ru.white.manager;

import ru.white.MoluchClient;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public final class BedrockModel {
   private final Identifier resource;
   private final Map<String, BedrockModel.MoluchClient> bones = new HashMap<>();
   private final List<BedrockModel.MoluchClient> roots = new ArrayList<>();
   public float textureWidth = 64.0F;
   public float textureHeight = 64.0F;
   private boolean loaded;

   public BedrockModel(Identifier var1) {
      this.resource = var1;
   }

   public void render(MatrixStack var1, VertexConsumer var2, float var3, float var4, float var5, boolean var6) {
      this.load();
      float var7 = var3 * 0.08F;
      float var8 = var4 * 0.75F;

      for (BedrockModel.MoluchClient var10 : this.roots) {
         this.renderBone(var10, var1, var2, var7, var8, var5, var6);
      }
   }

   private void load() {
      if (!this.loaded) {
         this.loaded = true;
         MinecraftClient.getInstance()
            .getResourceManager()
            .getResource(this.resource)
            .ifPresent(
               var1 -> {
                  try (InputStreamReader var2 = new InputStreamReader(var1.getInputStream(), StandardCharsets.UTF_8)) {
                     JsonObject var3 = JsonParser.parseReader(var2).getAsJsonObject().getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
                     JsonObject var4 = var3.getAsJsonObject("description");
                     this.textureWidth = var4.get("texture_width").getAsFloat();
                     this.textureHeight = var4.get("texture_height").getAsFloat();

                     for (JsonElement var6 : var3.getAsJsonArray("bones")) {
                        JsonObject var7 = var6.getAsJsonObject();
                        BedrockModel.MoluchClient var8 = new BedrockModel.MoluchClient(
                           var7.get("name").getAsString(), vector(var7, "pivot"), vector(var7, "rotation")
                        );
                        if (var7.has("cubes")) {
                           for (JsonElement var10 : var7.getAsJsonArray("cubes")) {
                              var8.cubes.add(new BedrockModel.iiliilliliilliliilliliillilliililliililiililli(var10.getAsJsonObject()));
                           }
                        }

                        this.bones.put(var8.name, var8);
                     }

                     for (JsonElement var15 : var3.getAsJsonArray("bones")) {
                        JsonObject var16 = var15.getAsJsonObject();
                        BedrockModel.MoluchClient var17 = new ArrayList<>(this.bones.values())
                           .stream()
                           .filter(var1x -> var1x.name.equals(var16.get("name").getAsString()))
                           .findFirst()
                           .orElseThrow();
                        if (var16.has("parent") && this.bones.containsKey(var16.get("parent").getAsString())) {
                           this.bones.get(var16.get("parent").getAsString()).children.add(var17);
                        } else {
                           this.roots.add(var17);
                        }
                     }
                  } catch (Exception var13) {
                     this.bones.clear();
                     this.roots.clear();
                  }
               }
            );
      }
   }

   private void renderBone(
      BedrockModel.MoluchClient var1,
      MatrixStack var2,
      VertexConsumer var3,
      float var4,
      float var5,
      float var6,
      boolean var7
   ) {
      if (!hidden(var1.name)) {
         var2.push();
         float[] var8 = this.animation(var1.name, var4, var5, var6, var7);
         var2.translate(var8[0] / 16.0F, var8[1] / 16.0F, var8[2] / 16.0F);
         transform(var2, var1.pivot, new float[]{var1.rotation[0] + var8[3], var1.rotation[1] + var8[4], var1.rotation[2] + var8[5]});

         for (BedrockModel.iiliilliliilliliilliliillilliililliililiililli var10 : var1.cubes) {
            var10.render(var2, var3);
         }

         for (BedrockModel.MoluchClient var12 : var1.children) {
            this.renderBone(var12, var2, var3, var4, var5, var6, var7);
         }

         var2.pop();
      }
   }

   private float[] animation(String var1, float var2, float var3, float var4, boolean var5) {
      float var6 = MathHelper.sin((double)(var2 * 2.0F));
      float var7 = MathHelper.sin((double)var3);
      boolean var8 = var4 < 0.05F && !var5;
      String var9 = this.resource.getPath();
      if (var9.contains("frog")) {
         float var10 = var5 ? Math.max(0.0F, MathHelper.sin((double)(var2 * 3.0F))) * 0.9F : 0.0F;
         float var11 = var8 ? Math.max(0.0F, MathHelper.sin((double)(var2 * 0.7F))) * 0.5F : 0.0F;
         float var12 = var8 ? MathHelper.sin((double)(var2 * 0.45F)) * 6.0F : 0.0F;
         if (var1.equals("body")) {
            return new float[]{0.0F, -var10 - var6 * 0.08F - var11, 0.0F, 0.0F, var12, var6 * 0.8F};
         }

         if (var1.equals("left_arm")) {
            return new float[]{
               0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -5.0F - var7 * var4 * 12.0F - (var8 ? MathHelper.sin((double)(var2 * 1.3F)) * 2.0F : 0.0F)
            };
         }

         if (var1.equals("right_arm")) {
            return new float[]{
               0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 5.0F + var7 * var4 * 12.0F + (var8 ? MathHelper.sin((double)(var2 * 1.3F)) * 2.0F : 0.0F)
            };
         }

         if (var1.equals("left_leg")) {
            return new float[]{0.0F, 0.0F, 0.0F, var7 * var4 * 22.0F, 0.0F, 0.0F};
         }

         if (var1.equals("right_leg")) {
            return new float[]{0.0F, 0.0F, 0.0F, -var7 * var4 * 22.0F, 0.0F, 0.0F};
         }
      } else if (var9.contains("robot")) {
         float var15 = var8 ? (MathHelper.sin((double)(var2 * 1.2F)) + 1.0F) * 0.75F : Math.abs(var7) * var4 * 1.4F;
         if (var1.equals("body")) {
            return new float[]{
               0.0F,
               var15,
               0.0F,
               var8 ? MathHelper.sin((double)(var2 * 0.55F)) * 4.0F : var7 * var4 * 6.0F,
               0.0F,
               var8 ? MathHelper.sin((double)(var2 * 0.4F)) * 5.0F : var6 * 3.0F
            };
         }
      } else if (var9.contains("owl")) {
         float var16 = var5 ? MathHelper.sin((double)(var2 * 5.0F)) * (18.0F + var4 * 10.0F) : 0.0F;
         boolean var17 = var4 > 0.05F;
         float var18 = var8 ? (float)Math.pow((double)Math.max(0.0F, MathHelper.sin((double)(var2 * 0.8F))), 16.0) * 14.0F : 0.0F;
         float var13 = var8 ? MathHelper.sin((double)(var2 * 0.35F)) * 28.0F : (var5 ? MathHelper.sin((double)(var2 * 0.45F)) * 4.0F : 0.0F);
         float var14 = var8 ? MathHelper.sin((double)(var2 * 0.21F)) * 7.0F : 0.0F;
         if (var1.equals("owl_root")) {
            return new float[]{
               0.0F, var5 ? var6 * 1.2F : (var8 ? MathHelper.sin((double)(var2 * 1.6F)) * 0.25F : 0.0F), 0.0F, 0.0F, 0.0F, var5 ? var6 * 1.2F : 0.0F
            };
         }

         if (var1.equals("head")) {
            return new float[]{0.0F, 0.0F, 0.0F, var5 ? var6 * 2.0F : 0.0F, var13, var14};
         }

         if (var1.equals("left_wing")) {
            return new float[]{0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -2.0F - var16 - var18};
         }

         if (var1.equals("right_wing")) {
            return new float[]{0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 2.0F + var16 + var18};
         }

         if (var1.equals("left_leg")) {
            return new float[]{0.0F, 0.0F, 0.0F, var17 ? var7 * var4 * 18.0F : 0.0F, 0.0F, 0.0F};
         }

         if (var1.equals("right_leg")) {
            return new float[]{0.0F, 0.0F, 0.0F, var17 ? -var7 * var4 * 18.0F : 0.0F, 0.0F, 0.0F};
         }
      }

      return new float[6];
   }

   private static boolean hidden(String var0) {
      return switch (var0) {
         case "body_merchant", "leaf", "gardener_hat", "watering_can", "sourcerer_hat", "pride", "umbrella", "umbrella2", "umbrella3", "fisherman_umbrella", "fisherman_umbrella2", "fisherman_umbrella3", "accessories", "guitar", "flute", "bongo", "bass" -> true;
         default -> false;
      };
   }

   static void transform(MatrixStack var0, float[] var1, float[] var2) {
      var0.translate(var1[0] / 16.0F, var1[1] / 16.0F, var1[2] / 16.0F);
      var0.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(var2[2]));
      var0.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(var2[1]));
      var0.multiply(RotationAxis.POSITIVE_X.rotationDegrees(var2[0]));
      var0.translate(-var1[0] / 16.0F, -var1[1] / 16.0F, -var1[2] / 16.0F);
   }

   static float[] vector(JsonObject var0, String var1) {
      float[] var2 = new float[3];
      if (!var0.has(var1)) {
         return var2;
      } else {
         JsonArray var3 = var0.getAsJsonArray(var1);

         for (int var4 = 0; var4 < 3; var4++) {
            var2[var4] = var3.get(var4).getAsFloat();
         }

         return var2;
      }
   }

   static void vertex(VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6) {
      var0.vertex(var1, var2, var3, var4).color(255, 255, 255, 255).texture(var5, var6);
   }

   @Environment(EnvType.CLIENT)
   final class iiliilliliilliliilliliillilliililliililiililli {
      private final float[] origin;
      private final float[] size;
      private final float[] pivot;
      private final float[] rotation;
      private final float inflate;
      private final boolean mirror;
      private final JsonElement uv;

      iiliilliliilliliilliliillilliililliililiililli(JsonObject var2) {
         this.origin = BedrockModel.vector(var2, "origin");
         this.size = BedrockModel.vector(var2, "size");
         this.pivot = var2.has("pivot") ? BedrockModel.vector(var2, "pivot") : (float[])this.origin.clone();
         this.rotation = BedrockModel.vector(var2, "rotation");
         this.inflate = var2.has("inflate") ? var2.get("inflate").getAsFloat() : 0.0F;
         this.mirror = var2.has("mirror") && var2.get("mirror").getAsBoolean();
         this.uv = var2.get("uv");
      }

      public void render(MatrixStack var1, VertexConsumer var2) {
         var1.push();
         BedrockModel.transform(var1, this.pivot, this.rotation);
         float var3 = (this.origin[0] - this.inflate) / 16.0F;
         float var4 = (this.origin[1] - this.inflate) / 16.0F;
         float var5 = (this.origin[2] - this.inflate) / 16.0F;
         float var6 = (this.origin[0] + this.size[0] + this.inflate) / 16.0F;
         float var7 = (this.origin[1] + this.size[1] + this.inflate) / 16.0F;
         float var8 = (this.origin[2] + this.size[2] + this.inflate) / 16.0F;
         if (this.uv != null && this.uv.isJsonObject()) {
            this.faceUv(var2, var1, "east", var6, var4, var8, var6, var4, var5, var6, var7, var5, var6, var7, var8);
            this.faceUv(var2, var1, "west", var3, var4, var5, var3, var4, var8, var3, var7, var8, var3, var7, var5);
            this.faceUv(var2, var1, "down", var6, var4, var8, var3, var4, var8, var3, var4, var5, var6, var4, var5);
            this.faceUv(var2, var1, "up", var6, var7, var5, var3, var7, var5, var3, var7, var8, var6, var7, var8);
            this.faceUv(var2, var1, "north", var6, var4, var5, var3, var4, var5, var3, var7, var5, var6, var7, var5);
            this.faceUv(var2, var1, "south", var3, var4, var8, var6, var4, var8, var6, var7, var8, var3, var7, var8);
         } else {
            JsonArray var9 = this.uv == null ? null : this.uv.getAsJsonArray();
            float var10 = var9 == null ? 0.0F : var9.get(0).getAsFloat();
            float var11 = var9 == null ? 0.0F : var9.get(1).getAsFloat();
            this.boxFaces(var2, var1.peek().getPositionMatrix(), var3, var4, var5, var6, var7, var8, var10, var11);
         }

         var1.pop();
      }

      private void faceUv(
         VertexConsumer var1,
         MatrixStack var2,
         String var3,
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
         float var15
      ) {
         JsonObject var16 = this.uv.getAsJsonObject();
         if (var16.has(var3)) {
            JsonObject var17 = var16.getAsJsonObject(var3);
            JsonArray var18 = var17.getAsJsonArray("uv");
            JsonArray var19 = var17.getAsJsonArray("uv_size");
            this.emit(
               var1,
               var2.peek().getPositionMatrix(),
               var4,
               var5,
               var6,
               var7,
               var8,
               var9,
               var10,
               var11,
               var12,
               var13,
               var14,
               var15,
               var18.get(0).getAsFloat(),
               var18.get(1).getAsFloat(),
               var19.get(0).getAsFloat(),
               var19.get(1).getAsFloat()
            );
         }
      }

      private void boxFaces(VertexConsumer var1, Matrix4f var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, float var10) {
         float var11 = this.size[0];
         float var12 = this.size[1];
         float var13 = this.size[2];
         this.emit(var1, var2, var6, var4, var8, var6, var4, var5, var6, var7, var5, var6, var7, var8, var9, var10 + var13, var13, var12);
         this.emit(var1, var2, var3, var4, var5, var3, var4, var8, var3, var7, var8, var3, var7, var5, var9 + var13 + var11, var10 + var13, var13, var12);
         this.emit(var1, var2, var6, var4, var8, var3, var4, var8, var3, var4, var5, var6, var4, var5, var9 + var13, var10, var11, var13);
         this.emit(var1, var2, var6, var7, var5, var3, var7, var5, var3, var7, var8, var6, var7, var8, var9 + var13 + var11, var10, var11, var13);
         this.emit(var1, var2, var6, var4, var5, var3, var4, var5, var3, var7, var5, var6, var7, var5, var9 + var13, var10 + var13, var11, var12);
         this.emit(var1, var2, var3, var4, var8, var6, var4, var8, var6, var7, var8, var3, var7, var8, var9 + var13 * 2.0F + var11, var10 + var13, var11, var12);
      }

      private void emit(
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
         float var19 = var15 / BedrockModel.this.textureWidth;
         float var20 = var16 / BedrockModel.this.textureHeight;
         float var21 = (var15 + var17) / BedrockModel.this.textureWidth;
         float var22 = (var16 + var18) / BedrockModel.this.textureHeight;
         if (this.mirror) {
            float var23 = var19;
            var19 = var21;
            var21 = var23;
         }

         BedrockModel.vertex(var1, var2, var3, var4, var5, var19, var20);
         BedrockModel.vertex(var1, var2, var6, var7, var8, var21, var20);
         BedrockModel.vertex(var1, var2, var9, var10, var11, var21, var22);
         BedrockModel.vertex(var1, var2, var3, var4, var5, var19, var20);
         BedrockModel.vertex(var1, var2, var9, var10, var11, var21, var22);
         BedrockModel.vertex(var1, var2, var12, var13, var14, var19, var22);
      }
   }

   @Environment(EnvType.CLIENT)
   final class MoluchClient {
      final String name;
      final float[] pivot;
      final float[] rotation;
      final List<BedrockModel.iiliilliliilliliilliliillilliililliililiililli> cubes = new ArrayList<>();
      final List<BedrockModel.MoluchClient> children = new ArrayList<>();

      MoluchClient(String var2, float[] var3, float[] var4) {
         this.name = var2;
         this.pivot = var3;
         this.rotation = var4;
      }
   }
}

