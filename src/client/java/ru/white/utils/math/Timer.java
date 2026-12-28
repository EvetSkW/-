package ru.white.utils.math;

import ru.white.MoluchClient;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class Timer {
   private long startTime;
   public long lastMS = System.currentTimeMillis();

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

   public long elapsedTime() {
      return System.currentTimeMillis() - this.startTime;
   }

   public void setMs(long var1) {
      this.startTime = System.currentTimeMillis() - var1;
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
      if (System.currentTimeMillis() - this.lastMS > var1) {
         if (var3) {
            this.reset();
         }

         return true;
      } else {
         return false;
      }
   }

   public boolean hasReached(double var1) {
      return (double)this.getTimePassed() >= var1;
   }

   public long getTimePassed() {
      return System.currentTimeMillis() - this.lastMS;
   }

   public long setTimePassed(int var1) {
      return System.currentTimeMillis() + (long)var1;
   }

   public long getLastMS() {
      return this.lastMS;
   }

   public void setLastMC() {
      this.lastMS = System.currentTimeMillis();
   }

   public boolean finished(long var1) {
      return System.currentTimeMillis() - this.lastMS >= var1;
   }

   public boolean every(long var1) {
      if (System.currentTimeMillis() - this.lastMS >= var1) {
         this.reset();
         return true;
      } else {
         return false;
      }
   }

   public boolean passed(long var1) {
      return System.currentTimeMillis() - this.lastMS >= var1;
   }

      public long getStartTime() {
      return this.startTime;
   }

   @Environment(EnvType.CLIENT)
   public static class MoluchClient {
      private long lastMS;

      private MoluchClient() {
         this.reset();
      }

      public static Timer.MoluchClient create() {
         return new Timer.MoluchClient();
      }

      public void reset() {
         this.lastMS = System.currentTimeMillis();
      }

      public long elapsedTime() {
         return System.currentTimeMillis() - this.lastMS;
      }

      public boolean hasReached(long var1) {
         return this.elapsedTime() >= var1;
      }

      public boolean hasReached(long var1, boolean var3) {
         boolean var4 = this.elapsedTime() >= var1;
         if (var4 && var3) {
            this.reset();
         }

         return var4;
      }

      public boolean hasReached(double var1) {
         return (double)this.elapsedTime() >= var1;
      }

      public boolean delay(long var1) {
         boolean var3 = this.elapsedTime() - var1 >= 0L;
         if (var3) {
            this.reset();
         }

         return var3;
      }

            public void setLastMS(long var1) {
         this.lastMS = var1;
      }
   }
}

