package ru.white.utils.animation;

import ru.white.utils.math.TimerHelper;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public abstract class AnimationEasing {
   public TimerHelper timerUtil = new TimerHelper();
   protected int duration;
   protected double endPoint;
   protected EasingDirection direction;

   public AnimationEasing(int var1, double var2) {
      this.duration = var1;
      this.endPoint = var2;
      this.direction = EasingDirection.FORWARDS;
   }

   public AnimationEasing(int var1, double var2, EasingDirection var4) {
      this.duration = var1;
      this.endPoint = var2;
      this.direction = var4;
   }

   public boolean finished(EasingDirection var1) {
      return this.isDone() && this.direction.equals(var1);
   }

   public double getLinearOutput() {
      return 1.0 - (double)this.timerUtil.getTimePassed() / (double)this.duration * this.endPoint;
   }

   public double getEndPoint() {
      return this.endPoint;
   }

   public void setEndPoint(double var1) {
      this.endPoint = var1;
   }

   public void reset() {
      this.timerUtil.reset();
   }

   public boolean isDone() {
      return this.timerUtil.hasReached((double)this.duration);
   }

   public void changeDirection() {
      this.setDirection(this.direction.opposite());
   }

   public EasingDirection getDirection() {
      return this.direction;
   }

   public void setDirection(EasingDirection var1) {
      if (this.direction != var1) {
         this.direction = var1;
         this.timerUtil.setTime(System.currentTimeMillis() - ((long)this.duration - Math.min((long)this.duration, this.timerUtil.getTimePassed())));
      }
   }

   public void setDuration(int var1) {
      this.duration = var1;
   }

   protected boolean correctOutput() {
      return false;
   }

   public long getTimePassed() {
      return this.timerUtil.getTimePassed();
   }

   public float getOutput() {
      if (this.direction == EasingDirection.FORWARDS) {
         return this.isDone() ? (float)this.endPoint : (float)(this.getEquation((double)this.timerUtil.getTimePassed()) * this.endPoint);
      } else if (this.isDone()) {
         return 0.0F;
      } else if (this.correctOutput()) {
         double var1 = (double)Math.min((long)this.duration, Math.max(0L, (long)this.duration - this.timerUtil.getTimePassed()));
         return (float)(this.getEquation(var1) * this.endPoint);
      } else {
         return (float)((1.0 - this.getEquation((double)this.timerUtil.getTimePassed())) * this.endPoint);
      }
   }

   protected abstract double getEquation(double var1);
}
