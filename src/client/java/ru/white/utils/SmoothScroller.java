package ru.white.utils;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

@Environment(EnvType.CLIENT)
public class SmoothScroller {
   private final MinecraftClient mc = MinecraftClient.getInstance();
   private float target;
   private float scroll;
   private float max;
   private float speed = 8.0F;
   private boolean enabled;
   private double wheel;
   float barHeight;

   public SmoothScroller() {
      this.setEnabled(true);
      GLFW.glfwSetScrollCallback(this.mc.getWindow().getHandle(), (var1, var3, var5) -> this.wheel += var5);
   }

   public void update() {
      float var1 = (float)this.wheel * this.speed * 10.0F;
      float var2 = 0.0F;
      this.scroll = this.lerp(this.scroll, this.target, (double)(this.speed / 100.0F));
      if (!this.enabled) {
         this.wheel = 0.0;
      } else {
         this.target = Math.min(Math.max(this.target + var1 / 2.0F, this.max - (var1 == 0.0F ? 0.0F : var2)), var1 == 0.0F ? 0.0F : var2);
         this.wheel = 0.0;
      }
   }

   public void render(float var1, float var2, float var3, float var4, float var5) {
      if (this.max != 0.0F) {
         float var6 = this.getScroll() / this.getMax();
         this.barHeight = this.lerp(var4 - this.getMax() / (this.getMax() - var4) * var4, this.barHeight, 0.9F);
         boolean var7 = this.barHeight < var4;
         if (var7) {
            float var9 = var2 + var4 * var6 - this.barHeight * var6;
         }
      }
   }

   public void reset() {
      this.scroll = 0.0F;
      this.target = 0.0F;
   }

   public void setMax(float var1, float var2) {
      this.max = -var1 + var2;
   }

   public float lerp(float var1, float var2, double var3) {
      return (float)((double)var1 + var3 * (double)(var2 - var1));
   }

   public float clamp(float var1, float var2, float var3) {
      return Math.max(var2, Math.min(var3, var1));
   }

   public float getScroll() {
      return this.scroll;
   }

   public float getMax() {
      return this.max;
   }

   public void setMax(float var1) {
      this.max = var1;
   }

   public void setEnabled(boolean var1) {
      this.enabled = var1;
   }
}
