package ru.white.utils.math;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class SimpleTimer {
   public long lastMS = System.currentTimeMillis();

   public SimpleTimer() {
      this.reset();
   }

   public void reset() {
      this.lastMS = System.currentTimeMillis();
   }

   public boolean isReached(long var1) {
      return System.currentTimeMillis() - this.lastMS > var1;
   }

   public void setLastMS(long var1) {
      this.lastMS = System.currentTimeMillis() + var1;
   }

   public void setTime(long var1) {
      this.lastMS = var1;
   }

   public long getTime() {
      return System.currentTimeMillis() - this.lastMS;
   }

   public boolean isRunning() {
      return System.currentTimeMillis() - this.lastMS <= 0L;
   }

   public boolean hasTimeElapsed(long var1) {
      return System.currentTimeMillis() - this.lastMS > var1;
   }

   public boolean hasTimeElapsed() {
      return this.lastMS < System.currentTimeMillis();
   }

   public boolean hasTimeElapsed(long var1, boolean var3) {
      boolean var4 = System.currentTimeMillis() - this.lastMS >= var1;
      if (var4 && var3) {
         this.reset();
      }

      return var4;
   }

      public long getLastMS() {
      return this.lastMS;
   }
}
