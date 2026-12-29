package ru.white.utils.render;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphicsExtractor;

@Environment(EnvType.CLIENT)
public interface InventoryScreenOverlay {
   void renderClientOverlay(GuiGraphicsExtractor var1, int var2, int var3, float var4);
}
