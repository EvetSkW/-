package ru.white.utils.math;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class TimerHelper {
   private long lastMS = -1L;

   public TimerHelper() {
      this.lastMS = System.currentTimeMillis();
   }

   public boolean hasReached(double var1) {
      return (double)(System.currentTimeMillis() - this.lastMS) >= var1;
   }

   public boolean hasReached(boolean var1, double var2) {
      return var1 || this.hasReached(var2);
   }

   public long getLastMS() {
      return this.lastMS;
   }

   public void reset() {
      this.lastMS = System.currentTimeMillis();
   }

   public long getTimePassed() {
      return System.currentTimeMillis() - this.lastMS;
   }

   public long getCurrentTime() {
      return System.nanoTime() / 1000000L;
   }

   public void setTime(long var1) {
      this.lastMS = var1;
   }
}
