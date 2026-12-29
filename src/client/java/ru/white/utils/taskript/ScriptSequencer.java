package ru.white.utils.taskript;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.alt.AltManager;
import ru.white.manager.ChestSortManager;
import ru.white.utils.RunnableAction;
import ru.white.utils.math.PulseTimer;

import com.google.common.collect.Lists;
import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class ScriptSequencer {
   private final PulseTimer time = new PulseTimer();
   private final List<ScriptSequencer.AltManager> scriptSteps = Lists.newCopyOnWriteArrayList();
   private final List<ScriptSequencer.ChestSortManager> scriptTickSteps = Lists.newCopyOnWriteArrayList();
   private int currentStepIndex;
   private int currentTickStepIndex;
   private boolean interrupt;
   private ScriptSequencer.AccountData loopStrategy = new ScriptSequencer.MoluchClient(1);

   public ScriptSequencer() {
      this.cleanup();
   }

   public ScriptSequencer addStep(int var1, RunnableAction var2) {
      return this.addStep(var1, var2, () -> true, 0);
   }

   public ScriptSequencer addStep(int var1, RunnableAction var2, BooleanSupplier var3) {
      return this.addStep(var1, var2, var3, 0);
   }

   public ScriptSequencer addStep(int var1, RunnableAction var2, int var3) {
      return this.addStep(var1, var2, () -> true, var3);
   }

   public ScriptSequencer addStep(int var1, RunnableAction var2, BooleanSupplier var3, int var4) {
      this.scriptSteps.add(new ScriptSequencer.AltManager(var1, var2, var3, var4));
      Collections.sort(this.scriptSteps);
      return this;
   }

   public ScriptSequencer addTickStep(int var1, RunnableAction var2) {
      return this.addTickStep(var1, var2, () -> true, 0);
   }

   public ScriptSequencer addTickStep(int var1, RunnableAction var2, BooleanSupplier var3) {
      return this.addTickStep(var1, var2, var3, 0);
   }

   public ScriptSequencer addTickStep(int var1, RunnableAction var2, int var3) {
      return this.addTickStep(var1, var2, () -> true, var3);
   }

   public ScriptSequencer addTickStep(int var1, RunnableAction var2, BooleanSupplier var3, int var4) {
      this.scriptTickSteps.add(new ScriptSequencer.ChestSortManager(var1, var2, var3, var4));
      Collections.sort(this.scriptTickSteps);
      return this;
   }

   public void resetTime() {
      this.time.reset();
   }

   public void resetStepIndex() {
      this.currentStepIndex = 0;
      this.currentTickStepIndex = 0;
   }

   public ScriptSequencer cleanup() {
      this.scriptSteps.clear();
      this.scriptTickSteps.clear();
      this.resetTime();
      this.resetStepIndex();
      return this;
   }

   public void update() {
      if ((!this.scriptSteps.isEmpty() || !this.scriptTickSteps.isEmpty()) && !this.interrupt) {
         this.scriptSteps.forEach(var1 -> {
            if (this.currentStepIndex < this.scriptSteps.size()) {
               ScriptSequencer.AltManager var2 = this.scriptSteps.get(this.currentStepIndex);
               if (var2.condition().getAsBoolean() && this.time.finished((double)var2.delay())) {
                  var2.action().perform();
                  this.currentStepIndex++;
                  this.resetTime();
                  if (this.loopStrategy.shouldLoop(this.currentStepIndex, this.scriptSteps.size())) {
                     this.resetStepIndex();
                     this.loopStrategy.onLoop();
                  }
               }
            }
         });
         this.scriptTickSteps.forEach(var1 -> {
            if (this.currentTickStepIndex < this.scriptTickSteps.size()) {
               ScriptSequencer.ChestSortManager var2 = this.scriptTickSteps.get(this.currentTickStepIndex);
               if (var2.condition().getAsBoolean() && var2.ticks() <= 0) {
                  var2.action().perform();
                  this.currentTickStepIndex++;
                  this.resetTime();
                  if (this.loopStrategy.shouldLoop(this.currentTickStepIndex, this.scriptTickSteps.size())) {
                     this.resetStepIndex();
                     this.loopStrategy.onLoop();
                  }
               }

               var2.decrementTicks();
            }
         });
         this.currentStepIndex = Math.min(this.currentStepIndex, this.scriptSteps.size());
         this.currentTickStepIndex = Math.min(this.currentTickStepIndex, this.scriptTickSteps.size());
      }
   }

   public ScriptSequencer setLoopStrategy(ScriptSequencer.AccountData var1) {
      this.loopStrategy = var1;
      return this;
   }

   public boolean isFinished() {
      return this.currentStepIndex >= this.scriptSteps.size()
         && this.currentTickStepIndex >= this.scriptTickSteps.size()
         && !this.interrupt
         && this.loopStrategy.isFinished();
   }

      public PulseTimer getTime() {
      return this.time;
   }

      public List<ScriptSequencer.AltManager> getScriptSteps() {
      return this.scriptSteps;
   }

      public List<ScriptSequencer.ChestSortManager> getScriptTickSteps() {
      return this.scriptTickSteps;
   }

      public int getCurrentStepIndex() {
      return this.currentStepIndex;
   }

      public int getCurrentTickStepIndex() {
      return this.currentTickStepIndex;
   }

      public boolean isInterrupt() {
      return this.interrupt;
   }

      public ScriptSequencer.AccountData getLoopStrategy() {
      return this.loopStrategy;
   }

      public void setCurrentStepIndex(int var1) {
      this.currentStepIndex = var1;
   }

      public void setCurrentTickStepIndex(int var1) {
      this.currentTickStepIndex = var1;
   }

      public void setInterrupt(boolean var1) {
      this.interrupt = var1;
   }

   @Environment(EnvType.CLIENT)
   public static class iiliilliliilliliilliliillilliililliililiililli implements ScriptSequencer.AccountData {
      @Override
      public boolean shouldLoop(int var1, int var2) {
         return var1 >= var2;
      }

      @Override
      public void onLoop() {
      }

      @Override
      public boolean isFinished() {
         return false;
      }
   }

   @Environment(EnvType.CLIENT)
   public interface AccountData {
      boolean shouldLoop(int var1, int var2);

      void onLoop();

      boolean isFinished();
   }

   @Environment(EnvType.CLIENT)
public final class AltManager implements Comparable<ScriptSequencer.AltManager> {
      private int delay;
      private RunnableAction action;
      private BooleanSupplier condition;
      private int priority;

      public AltManager(int var1, RunnableAction var2, BooleanSupplier var3, int var4) {
         this.delay = var1;
         this.action = var2;
         this.condition = var3;
         this.priority = var4;
      }

      public int compareTo(ScriptSequencer.AltManager var1) {
         return Integer.compare(var1.priority(), this.priority());
      }

            public int delay() {
         return this.delay;
      }

            public RunnableAction action() {
         return this.action;
      }

            public BooleanSupplier condition() {
         return this.condition;
      }

            public int priority() {
         return this.priority;
      }

            public ScriptSequencer.AltManager delay(int var1) {
         this.delay = var1;
         return this;
      }

            public ScriptSequencer.AltManager action(RunnableAction var1) {
         this.action = var1;
         return this;
      }

            public ScriptSequencer.AltManager condition(BooleanSupplier var1) {
         this.condition = var1;
         return this;
      }

            public ScriptSequencer.AltManager priority(int var1) {
         this.priority = var1;
         return this;
      }
   }

   @Environment(EnvType.CLIENT)
   public static class MoluchClient implements ScriptSequencer.AccountData {
      private final int loopCount;
      private int currentLoop;

      public MoluchClient(int var1) {
         this.loopCount = var1 - 1;
      }

      @Override
      public boolean shouldLoop(int var1, int var2) {
         return var1 >= var2 && this.currentLoop < this.loopCount;
      }

      @Override
      public void onLoop() {
         this.currentLoop++;
      }

      @Override
      public boolean isFinished() {
         return this.currentLoop >= this.loopCount;
      }
   }

   @Environment(EnvType.CLIENT)
public final class ChestSortManager
      implements Comparable<ScriptSequencer.ChestSortManager> {
      private int ticks;
      private RunnableAction action;
      private BooleanSupplier condition;
      private int priority;

      public ChestSortManager(int var1, RunnableAction var2, BooleanSupplier var3, int var4) {
         this.ticks = var1;
         this.action = var2;
         this.condition = var3;
         this.priority = var4;
      }

      public int compareTo(ScriptSequencer.ChestSortManager var1) {
         return Integer.compare(var1.priority(), this.priority());
      }

      public void decrementTicks() {
         this.ticks--;
      }

            public int ticks() {
         return this.ticks;
      }

            public RunnableAction action() {
         return this.action;
      }

            public BooleanSupplier condition() {
         return this.condition;
      }

            public int priority() {
         return this.priority;
      }

            public ScriptSequencer.ChestSortManager ticks(int var1) {
         this.ticks = var1;
         return this;
      }

            public ScriptSequencer.ChestSortManager action(RunnableAction var1) {
         this.action = var1;
         return this;
      }

            public ScriptSequencer.ChestSortManager condition(BooleanSupplier var1) {
         this.condition = var1;
         return this;
      }

            public ScriptSequencer.ChestSortManager priority(int var1) {
         this.priority = var1;
         return this;
      }
   }
}

