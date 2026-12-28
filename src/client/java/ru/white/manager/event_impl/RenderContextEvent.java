package ru.white.manager.event_impl;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public class RenderContextEvent extends BaseEvent {
   private DrawContext drawContext;
   private float partialTicks;

      public DrawContext getDrawContext() {
      return this.drawContext;
   }

      public float getPartialTicks() {
      return this.partialTicks;
   }

      public RenderContextEvent(DrawContext var1, float var2) {
      this.drawContext = var1;
      this.partialTicks = var2;
   }
}
