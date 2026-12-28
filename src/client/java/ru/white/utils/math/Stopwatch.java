package ru.white.utils.math;

import ru.white.MoluchClient;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class Stopwatch {
   private long millis;

   public Stopwatch() {
      this.reset();
   }

   public boolean finished(long var1) {
      return System.currentTimeMillis() - var1 >= this.millis;
   }

   public void reset() {
      this.millis = System.currentTimeMillis();
   }

   public long getElapsedTime() {
      return System.currentTimeMillis() - this.millis;
   }

      public long getMillis() {
      return this.millis;
   }

      public void setMillis(long var1) {
      this.millis = var1;
   }

   @Environment(EnvType.CLIENT)
   public static class MoluchClient {
      private long time;

      public MoluchClient() {
         this.reset();
      }

      public boolean passedS(double var1) {
         return this.getMs(System.nanoTime() - this.time) >= (long)(var1 * 1000.0);
      }

      public boolean passedMs(long var1) {
         return this.getMs(System.nanoTime() - this.time) >= var1;
      }

      public boolean every(long var1) {
         boolean var3 = this.getMs(System.nanoTime() - this.time) >= var1;
         if (var3) {
            this.reset();
         }

         return var3;
      }

      public void setMs(long var1) {
         this.time = System.nanoTime() - var1 * 1000000L;
      }

      public long getPassedTimeMs() {
         return this.getMs(System.nanoTime() - this.time);
      }

      public void reset() {
         this.time = System.nanoTime();
      }

      public long getMs(long var1) {
         return var1 / 1000000L;
      }

      public long getTimeMs() {
         return this.getMs(System.nanoTime() - this.time);
      }
   }
}

