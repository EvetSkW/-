package ru.white.utils.math;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class StopwatchTimer {
   private long lastMS = System.currentTimeMillis();

   public void reset() {
      this.lastMS = System.currentTimeMillis();
   }

   public boolean hasTimePassed(long var1) {
      return System.currentTimeMillis() - this.lastMS >= var1;
   }

   public long getPassedTime() {
      return System.currentTimeMillis() - this.lastMS;
   }
}
