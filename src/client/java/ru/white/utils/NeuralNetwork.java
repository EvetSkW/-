package ru.white.utils;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class NeuralNetwork {
   public final int in;
   public final int hid;
   public final int out;
   public final double[][] w1;
   public final double[] b1;
   public final double[][] w2;
   public final double[] b2;
   private static final Random RND = new Random();

   public NeuralNetwork(int var1, int var2, int var3) {
      this.in = var1;
      this.hid = var2;
      this.out = var3;
      this.w1 = new double[var2][var1];
      this.b1 = new double[var2];
      this.w2 = new double[var3][var2];
      this.b2 = new double[var3];
      double var4 = Math.sqrt(2.0 / (double)var1);
      double var6 = Math.sqrt(2.0 / (double)var2);

      for (int var8 = 0; var8 < var2; var8++) {
         for (int var9 = 0; var9 < var1; var9++) {
            this.w1[var8][var9] = (RND.nextDouble() * 2.0 - 1.0) * var4;
         }
      }

      for (int var10 = 0; var10 < var3; var10++) {
         for (int var11 = 0; var11 < var2; var11++) {
            this.w2[var10][var11] = (RND.nextDouble() * 2.0 - 1.0) * var6;
         }
      }
   }

   private static double sigmoid(double var0) {
      return 1.0 / (1.0 + Math.exp(-var0));
   }

   public double[] forward(double[] var1) {
      double[] var2 = new double[this.hid];

      for (int var3 = 0; var3 < this.hid; var3++) {
         double var4 = this.b1[var3];

         for (int var6 = 0; var6 < this.in; var6++) {
            var4 += this.w1[var3][var6] * var1[var6];
         }

         var2[var3] = Math.tanh(var4);
      }

      double[] var8 = new double[this.out];

      for (int var9 = 0; var9 < this.out; var9++) {
         double var5 = this.b2[var9];

         for (int var7 = 0; var7 < this.hid; var7++) {
            var5 += this.w2[var9][var7] * var2[var7];
         }

         var8[var9] = sigmoid(var5);
      }

      return var8;
   }

   private double train1(double[] var1, double[] var2, double var3) {
      double[] var5 = new double[this.hid];

      for (int var6 = 0; var6 < this.hid; var6++) {
         double var7 = this.b1[var6];

         for (int var9 = 0; var9 < this.in; var9++) {
            var7 += this.w1[var6][var9] * var1[var9];
         }

         var5[var6] = Math.tanh(var7);
      }

      double[] var15 = new double[this.out];

      for (int var16 = 0; var16 < this.out; var16++) {
         double var8 = this.b2[var16];

         for (int var10 = 0; var10 < this.hid; var10++) {
            var8 += this.w2[var16][var10] * var5[var10];
         }

         var15[var16] = sigmoid(var8);
      }

      double var17 = 0.0;
      double[] var18 = new double[this.out];

      for (int var19 = 0; var19 < this.out; var19++) {
         double var11 = var15[var19] - var2[var19];
         var17 += var11 * var11;
         var18[var19] = var11 * var15[var19] * (1.0 - var15[var19]);
      }

      double[] var20 = new double[this.hid];

      for (int var21 = 0; var21 < this.hid; var21++) {
         double var12 = 0.0;

         for (int var14 = 0; var14 < this.out; var14++) {
            var12 += var18[var14] * this.w2[var14][var21];
         }

         var20[var21] = var12 * (1.0 - var5[var21] * var5[var21]);
      }

      for (int var22 = 0; var22 < this.out; var22++) {
         for (int var24 = 0; var24 < this.hid; var24++) {
            this.w2[var22][var24] = this.w2[var22][var24] - var3 * var18[var22] * var5[var24];
         }

         this.b2[var22] = this.b2[var22] - var3 * var18[var22];
      }

      for (int var23 = 0; var23 < this.hid; var23++) {
         for (int var25 = 0; var25 < this.in; var25++) {
            this.w1[var23][var25] = this.w1[var23][var25] - var3 * var20[var23] * var1[var25];
         }

         this.b1[var23] = this.b1[var23] - var3 * var20[var23];
      }

      return var17;
   }

   public double train(double[][] var1, double[][] var2, int var3, double var4) {
      double var6 = 0.0;
      int var8 = var1.length;

      for (int var9 = 0; var9 < var3; var9++) {
         double var10 = 0.0;

         for (int var12 = 0; var12 < var8; var12++) {
            var10 += this.train1(var1[var12], var2[var12], var4);
         }

         var6 = var10 / (double)Math.max(1, var8);
      }

      return var6;
   }

   public String serialize() {
      StringBuilder var1 = new StringBuilder();
      var1.append(this.in).append(' ').append(this.hid).append(' ').append(this.out).append('\n');

      for (double[] var5 : this.w1) {
         for (double var9 : var5) {
            var1.append(var9).append(' ');
         }
      }

      var1.append('\n');

      for (double var20 : this.b1) {
         var1.append(var20).append(' ');
      }

      var1.append('\n');

      for (double[] var21 : this.w2) {
         for (double var26 : var21) {
            var1.append(var26).append(' ');
         }
      }

      var1.append('\n');

      for (double var22 : this.b2) {
         var1.append(var22).append(' ');
      }

      var1.append('\n');
      return var1.toString();
   }

   public static NeuralNetwork deserialize(String var0) {
      String[] var1 = var0.split("\n");
      String[] var2 = var1[0].trim().split("\\s+");
      int var3 = Integer.parseInt(var2[0]);
      int var4 = Integer.parseInt(var2[1]);
      int var5 = Integer.parseInt(var2[2]);
      NeuralNetwork var6 = new NeuralNetwork(var3, var4, var5);
      double[] var7 = parse(var1[1]);
      int var8 = 0;

      for (int var9 = 0; var9 < var4; var9++) {
         for (int var10 = 0; var10 < var3; var10++) {
            var6.w1[var9][var10] = var7[var8++];
         }
      }

      double[] var14 = parse(var1[2]);

      for (int var15 = 0; var15 < var4; var15++) {
         var6.b1[var15] = var14[var15];
      }

      double[] var16 = parse(var1[3]);
      var8 = 0;

      for (int var11 = 0; var11 < var5; var11++) {
         for (int var12 = 0; var12 < var4; var12++) {
            var6.w2[var11][var12] = var16[var8++];
         }
      }

      double[] var17 = parse(var1[4]);

      for (int var18 = 0; var18 < var5; var18++) {
         var6.b2[var18] = var17[var18];
      }

      return var6;
   }

   private static double[] parse(String var0) {
      String[] var1 = var0.trim().split("\\s+");
      double[] var2 = new double[var1.length];

      for (int var3 = 0; var3 < var1.length; var3++) {
         var2[var3] = Double.parseDouble(var1[var3]);
      }

      return var2;
   }
}
