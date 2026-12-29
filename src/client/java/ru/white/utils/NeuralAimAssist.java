package ru.white.utils;

import ru.white.MoluchClient;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.BiConsumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import ru.white.utils.ClientPaths;

@Environment(EnvType.CLIENT)
public class NeuralAimAssist {
   public static final int IN = 8;
   public static final int H1 = 24;
   public static final int H2 = 16;
   public static final int OUT = 2;
   public static final float YAW_ERR_NORM = 180.0F;
   public static final float PITCH_ERR_NORM = 90.0F;
   public static final float DIST_NORM = 6.0F;
   public static final float SPEED_NORM = 0.3F;
   public static final float DELTA_YAW_NORM = 20.0F;
   public static final float DELTA_PITCH_NORM = 10.0F;
   public static final int MIN_SAMPLES = 300;
   private static final int MAX_SAMPLES = 40000;
   private static final Path MODEL_PATH = ClientPaths.NEURO_DIR.resolve("neuro_rotation.json");
   private static final Path SAMPLES_PATH = ClientPaths.NEURO_DIR.resolve("neuro_samples.bin");
   private static final Gson GSON = new GsonBuilder().create();
   private final float[][] w1 = new float[24][8];
   private final float[] b1 = new float[24];
   private final float[][] w2 = new float[16][24];
   private final float[] b2 = new float[16];
   private final float[][] w3 = new float[2][16];
   private final float[] b3 = new float[2];
   private final List<float[]> samples = new ArrayList<>();
   private volatile boolean trained = false;
   private volatile boolean training = false;

   public NeuralAimAssist() {
      this.reinit();
      this.load();
      this.loadSamples();
   }

   private void reinit() {
      Random var1 = new Random();
      initLayer(this.w1, this.b1, var1);
      initLayer(this.w2, this.b2, var1);
      initLayer(this.w3, this.b3, var1);
   }

   private boolean hasInvalidWeights() {
      return invalid(this.w1) || invalid(this.b1) || invalid(this.w2) || invalid(this.b2) || invalid(this.w3) || invalid(this.b3);
   }

   private static boolean invalid(float[][] var0) {
      for (float[] var4 : var0) {
         if (invalid(var4)) {
            return true;
         }
      }

      return false;
   }

   private static boolean invalid(float[] var0) {
      for (float var4 : var0) {
         if (Float.isNaN(var4) || Float.isInfinite(var4)) {
            return true;
         }
      }

      return false;
   }

   private static void initLayer(float[][] var0, float[] var1, Random var2) {
      float var3 = (float)Math.sqrt(2.0 / (double)var0[0].length);

      for (float[] var7 : var0) {
         for (int var8 = 0; var8 < var7.length; var8++) {
            var7[var8] = (float)(var2.nextGaussian() * (double)var3);
         }
      }

      Arrays.fill(var1, 0.0F);
   }

   public boolean isTrained() {
      return this.trained;
   }

   public boolean isTraining() {
      return this.training;
   }

   public int getSampleCount() {
      synchronized (this.samples) {
         return this.samples.size();
      }
   }

   public boolean hasMemory() {
      synchronized (this.samples) {
         return !this.samples.isEmpty();
      }
   }

   public void clearSamples() {
      synchronized (this.samples) {
         this.samples.clear();
      }

      try {
         Files.deleteIfExists(SAMPLES_PATH);
      } catch (Exception var3) {
      }
   }

   public void record(float[] var1, float var2, float var3) {
      if (var1.length == 8) {
         if (!invalid(var1) && !Float.isNaN(var2) && !Float.isNaN(var3) && !Float.isInfinite(var2) && !Float.isInfinite(var3)) {
            if (!(Math.abs(var2) > 120.0F) && !(Math.abs(var3) > 90.0F)) {
               float[] var4 = new float[10];
               System.arraycopy(var1, 0, var4, 0, 8);
               var4[8] = clamp(var2 / 20.0F, -1.5F, 1.5F);
               var4[9] = clamp(var3 / 10.0F, -1.5F, 1.5F);
               synchronized (this.samples) {
                  if (this.samples.size() >= 40000) {
                     this.samples.remove(0);
                  }

                  this.samples.add(var4);
               }
            }
         }
      }
   }

   public float[] predict(float[] var1) {
      float[] var2 = this.predictFromMemory(var1);
      if (var2 != null) {
         return var2;
      } else {
         float[] var3 = new float[24];
         float[] var4 = new float[16];
         float[] var5 = new float[2];
         this.forward(var1, var3, var4, var5);
         return !Float.isNaN(var5[0]) && !Float.isNaN(var5[1]) && !Float.isInfinite(var5[0]) && !Float.isInfinite(var5[1])
            ? new float[]{clamp(var5[0] * 20.0F, -30.0F, 30.0F), clamp(var5[1] * 10.0F, -18.0F, 18.0F)}
            : new float[]{0.0F, 0.0F};
      }
   }

   private float[] predictFromMemory(float[] var1) {
      if (var1.length != 8) {
         return null;
      } else {
         ArrayList var2;
         synchronized (this.samples) {
            if (this.samples.isEmpty()) {
               return null;
            }

            var2 = new ArrayList<>(this.samples);
         }

         int var13 = Math.min(5, var2.size());
         float[] var4 = new float[var13];
         float[] var5 = new float[var13];
         float[] var6 = new float[var13];
         Arrays.fill(var4, Float.MAX_VALUE);

         for (float[] var8 : (Iterable<float[]>)var2) {
            float var9 = sampleDistance(var1, var8);

            for (int var10 = 0; var10 < var13; var10++) {
               if (!(var9 >= var4[var10])) {
                  for (int var11 = var13 - 1; var11 > var10; var11--) {
                     var4[var11] = var4[var11 - 1];
                     var5[var11] = var5[var11 - 1];
                     var6[var11] = var6[var11 - 1];
                  }

                  var4[var10] = var9;
                  var5[var10] = var8[8] * 20.0F;
                  var6[var10] = var8[9] * 10.0F;
                  break;
               }
            }
         }

         float var14 = 0.0F;
         float var15 = 0.0F;
         float var16 = 0.0F;

         for (int var17 = 0; var17 < var13; var17++) {
            if (var4[var17] != Float.MAX_VALUE) {
               float var18 = 1.0F / (1.0E-4F + var4[var17] * var4[var17]);
               var14 += var5[var17] * var18;
               var15 += var6[var17] * var18;
               var16 += var18;
            }
         }

         return var16 <= 0.0F ? null : new float[]{clamp(var14 / var16, -30.0F, 30.0F), clamp(var15 / var16, -18.0F, 18.0F)};
      }
   }

   private static float sampleDistance(float[] var0, float[] var1) {
      float var2 = 0.0F;

      for (int var3 = 0; var3 < 8; var3++) {
         float var4 = switch (var3) {
            case 0 -> 4.0F;
            case 1 -> 3.0F;
            default -> 1.0F;
            case 6 -> 1.7F;
            case 7 -> 1.4F;
         };
         float var5 = var0[var3] - var1[var3];
         var2 += var5 * var5 * var4;
      }

      return var2;
   }

   private void forward(float[] var1, float[] var2, float[] var3, float[] var4) {
      for (int var5 = 0; var5 < 24; var5++) {
         float var6 = this.b1[var5];

         for (int var7 = 0; var7 < 8; var7++) {
            var6 += this.w1[var5][var7] * var1[var7];
         }

         var2[var5] = (float)Math.tanh((double)var6);
      }

      for (int var8 = 0; var8 < 16; var8++) {
         float var10 = this.b2[var8];

         for (int var12 = 0; var12 < 24; var12++) {
            var10 += this.w2[var8][var12] * var2[var12];
         }

         var3[var8] = (float)Math.tanh((double)var10);
      }

      for (int var9 = 0; var9 < 2; var9++) {
         float var11 = this.b3[var9];

         for (int var13 = 0; var13 < 16; var13++) {
            var11 += this.w3[var9][var13] * var3[var13];
         }

         var4[var9] = var11;
      }
   }

   public boolean trainAsync(BiConsumer<Boolean, Integer> var1) {
      if (this.training) {
         return false;
      } else {
         ArrayList var2;
         synchronized (this.samples) {
            var2 = new ArrayList<>(this.samples);
         }

         this.training = true;
         Thread var6 = new Thread(() -> {
            boolean var3 = false;

            try {
               this.saveSamples(var2);
               if (var2.size() >= 300) {
                  if (this.hasInvalidWeights()) {
                     this.reinit();
                  }

                  this.train(var2);
                  if (this.hasInvalidWeights()) {
                     this.reinit();
                     this.trained = false;
                  } else {
                     this.trained = true;
                     this.save();
                     var3 = true;
                  }
               }
            } catch (Throwable var8) {
               this.reinit();
               this.trained = false;
            } finally {
               this.training = false;
            }

            if (var1 != null) {
               var1.accept(var3, var2.size());
            }
         }, "neuro-rotation-train");
         var6.setDaemon(true);
         var6.start();
         return true;
      }
   }

   private void train(List<float[]> var1) {
      byte var2 = 60;
      float var3 = 0.004F;
      float var4 = 0.85F;
      float var5 = 3.0F;
      float[][] var6 = new float[24][8];
      float[] var7 = new float[24];
      float[][] var8 = new float[16][24];
      float[] var9 = new float[16];
      float[][] var10 = new float[2][16];
      float[] var11 = new float[2];
      float[] var12 = new float[24];
      float[] var13 = new float[16];
      float[] var14 = new float[2];
      float[] var15 = new float[2];
      float[] var16 = new float[16];
      float[] var17 = new float[24];
      Random var18 = new Random();
      ArrayList<float[]> var19 = new ArrayList<>(var1);

      for (int var20 = 0; var20 < var2; var20++) {
         Collections.shuffle(var19, var18);
         float var21 = var3 * (1.0F - (float)var20 / (float)var2 * 0.9F);

         for (float[] var23 : var19) {
            this.forward(var23, var12, var13, var14);

            for (int var24 = 0; var24 < 2; var24++) {
               var15[var24] = clamp(var14[var24] - var23[8 + var24], -var5, var5);
            }

            for (int var27 = 0; var27 < 2; var27++) {
               for (int var25 = 0; var25 < 16; var25++) {
                  var10[var27][var25] = var4 * var10[var27][var25] - var21 * var15[var27] * var13[var25];
                  this.w3[var27][var25] = this.w3[var27][var25] + var10[var27][var25];
               }

               var11[var27] = var4 * var11[var27] - var21 * var15[var27];
               this.b3[var27] = this.b3[var27] + var11[var27];
            }

            for (int var28 = 0; var28 < 16; var28++) {
               float var32 = 0.0F;

               for (int var26 = 0; var26 < 2; var26++) {
                  var32 += var15[var26] * this.w3[var26][var28];
               }

               var16[var28] = clamp(var32 * (1.0F - var13[var28] * var13[var28]), -var5, var5);
            }

            for (int var29 = 0; var29 < 16; var29++) {
               for (int var33 = 0; var33 < 24; var33++) {
                  var8[var29][var33] = var4 * var8[var29][var33] - var21 * var16[var29] * var12[var33];
                  this.w2[var29][var33] = this.w2[var29][var33] + var8[var29][var33];
               }

               var9[var29] = var4 * var9[var29] - var21 * var16[var29];
               this.b2[var29] = this.b2[var29] + var9[var29];
            }

            for (int var30 = 0; var30 < 24; var30++) {
               float var34 = 0.0F;

               for (int var36 = 0; var36 < 16; var36++) {
                  var34 += var16[var36] * this.w2[var36][var30];
               }

               var17[var30] = clamp(var34 * (1.0F - var12[var30] * var12[var30]), -var5, var5);
            }

            for (int var31 = 0; var31 < 24; var31++) {
               for (int var35 = 0; var35 < 8; var35++) {
                  var6[var31][var35] = var4 * var6[var31][var35] - var21 * var17[var31] * var23[var35];
                  this.w1[var31][var35] = this.w1[var31][var35] + var6[var31][var35];
               }

               var7[var31] = var4 * var7[var31] - var21 * var17[var31];
               this.b1[var31] = this.b1[var31] + var7[var31];
            }
         }
      }
   }

   private void saveSamples(List<float[]> var1) {
      try {
         Files.createDirectories(SAMPLES_PATH.getParent());

         try (DataOutputStream var2 = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(SAMPLES_PATH)))) {
            var2.writeInt(10);
            var2.writeInt(var1.size());

            for (float[] var4 : var1) {
               for (int var5 = 0; var5 < 10; var5++) {
                  var2.writeFloat(var4[var5]);
               }
            }
         }
      } catch (Exception var8) {
      }
   }

   private void loadSamples() {
      if (Files.exists(SAMPLES_PATH)) {
         try {
            label58: {
               try (DataInputStream var1 = new DataInputStream(new BufferedInputStream(Files.newInputStream(SAMPLES_PATH)))) {
                  int var2 = var1.readInt();
                  if (var2 == 10) {
                     int var3 = Math.min(var1.readInt(), 40000);
                     synchronized (this.samples) {
                        this.samples.clear();

                        for (int var5 = 0; var5 < var3; var5++) {
                           float[] var6 = new float[10];

                           for (int var7 = 0; var7 < var6.length; var7++) {
                              var6[var7] = var1.readFloat();
                           }

                           this.samples.add(var6);
                        }
                        break label58;
                     }
                  }
               }

               return;
            }
         } catch (Exception var12) {
         }
      }
   }

   public void save() {
      if (!this.hasInvalidWeights()) {
         try {
            Files.createDirectories(MODEL_PATH.getParent());
            JsonObject var1 = new JsonObject();
            var1.add("w1", matrixToJson(this.w1));
            var1.add("b1", vectorToJson(this.b1));
            var1.add("w2", matrixToJson(this.w2));
            var1.add("b2", vectorToJson(this.b2));
            var1.add("w3", matrixToJson(this.w3));
            var1.add("b3", vectorToJson(this.b3));

            try (BufferedWriter var2 = Files.newBufferedWriter(MODEL_PATH, StandardCharsets.UTF_8)) {
               GSON.toJson(var1, var2);
            }
         } catch (Exception var7) {
         }
      }
   }

   public void load() {
      if (Files.exists(MODEL_PATH)) {
         try {
            try (BufferedReader var1 = Files.newBufferedReader(MODEL_PATH, StandardCharsets.UTF_8)) {
               JsonObject var2 = JsonParser.parseReader(var1).getAsJsonObject();
               jsonToMatrix(var2.getAsJsonArray("w1"), this.w1);
               jsonToVector(var2.getAsJsonArray("b1"), this.b1);
               jsonToMatrix(var2.getAsJsonArray("w2"), this.w2);
               jsonToVector(var2.getAsJsonArray("b2"), this.b2);
               jsonToMatrix(var2.getAsJsonArray("w3"), this.w3);
               jsonToVector(var2.getAsJsonArray("b3"), this.b3);
               if (!this.hasInvalidWeights()) {
                  this.trained = true;
                  return;
               }

               this.reinit();
            }
         } catch (Exception var6) {
            this.reinit();
         }
      }
   }

   private static JsonArray matrixToJson(float[][] var0) {
      JsonArray var1 = new JsonArray();

      for (float[] var5 : var0) {
         var1.add(vectorToJson(var5));
      }

      return var1;
   }

   private static JsonArray vectorToJson(float[] var0) {
      JsonArray var1 = new JsonArray();

      for (float var5 : var0) {
         var1.add(var5);
      }

      return var1;
   }

   private static void jsonToMatrix(JsonArray var0, float[][] var1) {
      for (int var2 = 0; var2 < var1.length; var2++) {
         jsonToVector(var0.get(var2).getAsJsonArray(), var1[var2]);
      }
   }

   private static void jsonToVector(JsonArray var0, float[] var1) {
      for (int var2 = 0; var2 < var1.length; var2++) {
         var1[var2] = var0.get(var2).getAsFloat();
      }
   }

   private static float clamp(float var0, float var1, float var2) {
      return var0 < var1 ? var1 : Math.min(var0, var2);
   }
}
