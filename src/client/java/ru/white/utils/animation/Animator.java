package ru.white.utils.animation;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class Animator {
   private long start;
   private double duration;
   private double fromValue;
   private double toValue;
   private double value;
   private double prevValue;
   private EasingFunction easing = EasingFunctions.LINEAR;
   private boolean debug = false;
   private Runnable finishAction;

   public Animator run(double var1, double var3) {
      return this.run(var1, var3, EasingFunctions.LINEAR, false);
   }

   public Animator run(double var1, double var3, EasingFunction var5) {
      return this.run(var1, var3, var5, false);
   }

   public Animator run(double var1, double var3, boolean var5) {
      return this.run(var1, var3, EasingFunctions.LINEAR, var5);
   }

   public Animator run(double var1, double var3, EasingFunction var5, boolean var6) {
      if (this.check(var6, var1)) {
         if (this.isDebug()) {
            System.out.println("Animate cancelled due to target val equals from val");
         }
      } else {
         this.setEasing(var5).setDuration(var3 * 1000.0).setStart(System.currentTimeMillis()).setFromValue(this.getValue()).setToValue(var1);
         if (this.isDebug()) {
            System.out
               .println(
                  "#animate {\n    to value: " + this.getToValue() + "\n    from value: " + this.getValue() + "\n    duration: " + this.getDuration() + "\n}"
               );
         }
      }

      return this;
   }

   public boolean update() {
      this.setPrevValue(this.getValue());
      boolean var1 = this.isAlive();
      if (var1) {
         this.setValue(this.interpolate(this.getFromValue(), this.getToValue(), this.getEasing().ease(this.calculatePart())));
      } else {
         this.setStart(0L);
         this.setValue(this.getToValue());
         if (this.finishAction != null) {
            this.finishAction.run();
            this.finishAction = null;
         }
      }

      return var1;
   }

   public boolean isAlive() {
      return !this.isFinished();
   }

   public boolean isFinished() {
      return this.calculatePart() >= 1.0;
   }

   public double calculatePart() {
      return (double)(System.currentTimeMillis() - this.getStart()) / this.getDuration();
   }

   public boolean check(boolean var1, double var2) {
      return var1 && this.isAlive() && (var2 == this.getFromValue() || var2 == this.getToValue() || var2 == this.getValue());
   }

   public double interpolate(double var1, double var3, double var5) {
      return var1 + (var3 - var1) * var5;
   }

   public Animator setStart(long var1) {
      this.start = var1;
      return this;
   }

   public Animator setDuration(double var1) {
      this.duration = var1;
      return this;
   }

   public Animator setFromValue(double var1) {
      this.fromValue = var1;
      return this;
   }

   public Animator setToValue(double var1) {
      this.toValue = var1;
      return this;
   }

   public Animator setValue(double var1) {
      this.value = var1;
      return this;
   }

   public Animator setPrevValue(double var1) {
      this.prevValue = var1;
      return this;
   }

   public Animator setEasing(EasingFunction var1) {
      this.easing = var1;
      return this;
   }

   public Animator setDebug(boolean var1) {
      this.debug = var1;
      return this;
   }

   public Animator onFinished(Runnable var1) {
      this.finishAction = var1;
      return this;
   }

   public float get() {
      return (float)this.getValue();
   }

   public float getPrev() {
      return (float)this.getPrevValue();
   }

   public void set(double var1) {
      this.run(var1, 0.0);
      this.update();
      this.setValue(var1);
   }

      public long getStart() {
      return this.start;
   }

      public double getDuration() {
      return this.duration;
   }

      public double getFromValue() {
      return this.fromValue;
   }

      public double getToValue() {
      return this.toValue;
   }

      public double getValue() {
      return this.value;
   }

      public double getPrevValue() {
      return this.prevValue;
   }

      public EasingFunction getEasing() {
      return this.easing;
   }

      public boolean isDebug() {
      return this.debug;
   }

      public Runnable getFinishAction() {
      return this.finishAction;
   }
}
