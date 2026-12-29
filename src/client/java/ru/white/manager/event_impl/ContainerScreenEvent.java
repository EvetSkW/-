package ru.white.manager.event_impl;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

@Environment(EnvType.CLIENT)
public class ContainerScreenEvent extends BaseEvent {
   private GuiGraphicsExtractor drawContext;
   private AbstractContainerScreen<?> screen;
   private int mouseX;
   private int mouseY;

      public GuiGraphicsExtractor getDrawContext() {
      return this.drawContext;
   }

      public AbstractContainerScreen<?> getScreen() {
      return this.screen;
   }

      public int getMouseX() {
      return this.mouseX;
   }

      public int getMouseY() {
      return this.mouseY;
   }

      public ContainerScreenEvent(GuiGraphicsExtractor var1, AbstractContainerScreen<?> var2, int var3, int var4) {
      this.drawContext = var1;
      this.screen = var2;
      this.mouseX = var3;
      this.mouseY = var4;
   }
}
