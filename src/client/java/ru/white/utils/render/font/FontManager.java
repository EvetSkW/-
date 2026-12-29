package ru.white.utils.render.font;

import ru.white.module.impl.render.MoggEffectModule;
import ru.white.utils.DebugLog;

import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.resources.Identifier;

@Environment(EnvType.CLIENT)
public class FontManager {
   private final MSDFTextRenderer pipeline;
   private final Map<String, FontAtlas> fonts;
   private boolean initialized = false;

   public FontManager() {
      this.pipeline = new MSDFTextRenderer();
      this.fonts = new HashMap<>();
   }

   public void loadFont(String var1, String var2) {
      Identifier var3 = Identifier.fromNamespaceAndPath("client", "fonts/" + var2 + ".json");
      Identifier var4 = Identifier.fromNamespaceAndPath("client", "fonts/" + var2 + ".png");
      FontAtlas var5 = new FontAtlas(var3, var4);
      this.fonts.put(var1, var5);
      DebugLog.print("Registered font: " + var1 + " -> " + var2);
   }

   public void loadAllFonts(Map<String, String> var1) {
      for (Entry var3 : var1.entrySet()) {
         this.loadFont((String)var3.getKey(), (String)var3.getValue());
      }
   }

   public void initialize() {
      if (!this.initialized) {
         DebugLog.print("Initializing " + this.fonts.size() + " fonts...");
         long var1 = System.currentTimeMillis();

         for (Entry var4 : this.fonts.entrySet()) {
            ((FontAtlas)var4.getValue()).forceLoad();
         }

         this.initialized = true;
         DebugLog.print("All fonts initialized in " + (System.currentTimeMillis() - var1) + "ms");
      }
   }

   public boolean isInitialized() {
      return this.initialized;
   }

   public FontAtlas getFont(String var1) {
      return this.fonts.get(var1);
   }

   public void drawText(String var1, String var2, float var3, float var4, float var5, int var6) {
      var2 = MoggEffectModule.transformText(var2, true);
      FontAtlas var7 = this.fonts.get(var1);
      if (var7 != null) {
         this.pipeline.drawText(var7, var2, var3, var4, var5, var6, 0.0F, 0, 0.0F);
      }
   }

   public void drawText(String var1, String var2, float var3, float var4, float var5, int var6, float var7) {
      var2 = MoggEffectModule.transformText(var2, true);
      FontAtlas var8 = this.fonts.get(var1);
      if (var8 != null) {
         this.pipeline.drawText(var8, var2, var3, var4, var5, var6, 0.0F, 0, var7);
      }
   }

   public void drawTextWithOutline(String var1, String var2, float var3, float var4, float var5, int var6, float var7, int var8) {
      var2 = MoggEffectModule.transformText(var2, true);
      FontAtlas var9 = this.fonts.get(var1);
      if (var9 != null) {
         this.pipeline.drawText(var9, var2, var3, var4, var5, var6, var7, var8, 0.0F);
      }
   }

   public void drawTextWithOutline(String var1, String var2, float var3, float var4, float var5, int var6, float var7, int var8, float var9) {
      var2 = MoggEffectModule.transformText(var2, true);
      FontAtlas var10 = this.fonts.get(var1);
      if (var10 != null) {
         this.pipeline.drawText(var10, var2, var3, var4, var5, var6, var7, var8, var9);
      }
   }

   public void drawTextFading(String var1, String var2, float var3, float var4, float var5, float var6, int var7) {
      var2 = MoggEffectModule.transformText(var2, true);
      FontAtlas var8 = this.fonts.get(var1);
      if (var8 != null) {
         this.pipeline.drawTextFading(var8, var2, var3, var4, var5, var6, var7);
      }
   }

   public void drawTextFadingReverse(String var1, String var2, float var3, float var4, float var5, float var6, int var7) {
      var2 = MoggEffectModule.transformText(var2, true);
      FontAtlas var8 = this.fonts.get(var1);
      if (var8 != null) {
         this.pipeline.drawTextFadingReverse(var8, var2, var3, var4, var5, var6, var7);
      }
   }

   public void drawTextRightAlignFadeLeft(String var1, String var2, float var3, float var4, float var5, float var6, int var7) {
      var2 = MoggEffectModule.transformText(var2, true);
      FontAtlas var8 = this.fonts.get(var1);
      if (var8 != null) {
         this.pipeline.drawTextRightAlignFadeLeft(var8, var2, var3, var4, var5, var6, var7);
      }
   }

   public void drawCenteredText(String var1, String var2, float var3, float var4, float var5, int var6) {
      var2 = MoggEffectModule.transformText(var2, true);
      FontAtlas var7 = this.fonts.get(var1);
      if (var7 != null) {
         float var8 = this.pipeline.getTextWidth(var7, var2, var5);
         this.pipeline.drawText(var7, var2, var3 - var8 / 2.0F, var4, var5, var6, 0.0F, 0, 0.0F);
      }
   }

   public void drawCenteredText(String var1, String var2, float var3, float var4, float var5, int var6, float var7) {
      var2 = MoggEffectModule.transformText(var2, true);
      FontAtlas var8 = this.fonts.get(var1);
      if (var8 != null) {
         float var9 = this.pipeline.getTextWidth(var8, var2, var5);
         float var10 = this.pipeline.getTextHeight(var8, var2, var5);
         float var12 = var4 + var10 / 2.0F;
         this.pipeline.drawTextRotatedAroundPoint(var8, var2, var3 - var9 / 2.0F, var4, var5, var6, 0.0F, 0, var7, var3, var12);
      }
   }

   public float getTextWidth(String var1, String var2, float var3) {
      var2 = MoggEffectModule.transformText(var2, true);
      FontAtlas var4 = this.fonts.get(var1);
      return var4 == null ? 0.0F : this.pipeline.getTextWidth(var4, var2, var3);
   }

   public float getLineHeight(String var1, float var2) {
      FontAtlas var3 = this.fonts.get(var1);
      return var3 == null ? var2 : var3.getLineHeight() / var3.getFontSize() * var2;
   }

   public void flush() {
      this.pipeline.flush();
   }

   public void close() {
      this.pipeline.close();
      this.fonts.clear();
      this.initialized = false;
   }
}