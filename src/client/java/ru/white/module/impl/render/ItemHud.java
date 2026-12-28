package ru.white.module.impl.render;

import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.ModuleRegistry;
import ru.white.module.impl.player.ClickHelper;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.Item;
import org.joml.Vector2f;

@ModuleInfoAnnotation(
   name = "Item Helper",
   desc = "Отображение предметов и их биндов",
   category = ModuleCategory.RENDER
)
@Environment(EnvType.CLIENT)
public class ItemHud extends Module {
   public static ItemHud getInstance() {
      return ModuleRegistry.get(ItemHud.class);
   }

   public Vector2f getHudSize() {
      ClickHelper var1 = ClickHelper.getInstance();
      return var1 == null ? new Vector2f(0.0F, 0.0F) : var1.getHudSize();
   }

   public void renderHud(GuiGraphicsExtractor var1, float var2, float var3) {
      ClickHelper var4 = ClickHelper.getInstance();
      if (var4 != null) {
         var4.renderHud(var1, var2, var3);
      }
   }

   public Item[] getPreviewItems() {
      ClickHelper var1 = ClickHelper.getInstance();
      return var1 == null ? new Item[0] : var1.getPreviewItems();
   }

   public String[] getPreviewBindNames() {
      ClickHelper var1 = ClickHelper.getInstance();
      return var1 == null ? new String[0] : var1.getPreviewBindNames();
   }
}
