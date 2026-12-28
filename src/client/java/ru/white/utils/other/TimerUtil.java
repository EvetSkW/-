package ru.white.utils.other;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class TimerUtil {
   private long startTime;

   public TimerUtil() {
      this.reset();
   }

   public boolean finished(double var1) {
      return (double)System.currentTimeMillis() - var1 >= (double)this.startTime;
   }

   public boolean every(double var1) {
      boolean var3 = this.finished(var1);
      if (var3) {
         this.reset();
      }

      return var3;
   }

   public void reset() {
      this.startTime = System.currentTimeMillis();
   }

   public long elapsedTime() {
      return System.currentTimeMillis() - this.startTime;
   }

   public void setMs(long var1) {
      this.startTime = System.currentTimeMillis() - var1;
   }

      public long getStartTime() {
      return this.startTime;
   }
}
