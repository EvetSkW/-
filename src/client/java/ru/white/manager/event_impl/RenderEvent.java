package ru.white.manager.event_impl;

import ru.white.MoluchClient;
import ru.white.manager.events.CancellableEvent;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.util.math.MatrixStack;

@Environment(EnvType.CLIENT)
public class RenderEvent extends CancellableEvent {
   private final RenderEvent.MoluchClient phase;
   private final MatrixStack matrices;
   private final float tickDelta;

   public RenderEvent(RenderEvent.MoluchClient var1, MatrixStack var2, float var3) {
      this.phase = var1;
      this.matrices = var2;
      this.tickDelta = var3;
   }

   public RenderEvent.MoluchClient getPhase() {
      return this.phase;
   }

   public MatrixStack getMatrices() {
      return this.matrices;
   }

   public float getTickDelta() {
      return this.tickDelta;
   }

   @Environment(EnvType.CLIENT)
   public static enum MoluchClient {
      PRE,
      POST;
   }
}

