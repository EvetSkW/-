package ru.white.utils;

import ru.white.MoluchClient;
import ru.white.utils.animation.AnimationState;
import ru.white.utils.render.Render2D;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix3x2fStack;

@Environment(EnvType.CLIENT)
public class ItemRendererUtils {
   private static final Minecraft mc = Minecraft.getInstance();
   private static final Map<String, ItemRendererUtils.MoluchClient> SPRITE_CACHE = new ConcurrentHashMap<>();
   private static final RandomSource RANDOM = RandomSource.create();
   private static final int FORCED_GUI_SCALE = 2;

   private static int getCurrentGuiScale() {
      int var0 = (Integer)mc.options.guiScale().get();
      if (var0 == 0) {
         var0 = mc.getWindow().calculateScale(0, mc.isEnforceUnicode());
      }

      return var0;
   }

   private static float getScaleCompensation() {
      return 2.0F / (float)getCurrentGuiScale();
   }

   public static boolean isBlockItem(ItemStack var0) {
      return var0.getItem() instanceof BlockItem;
   }

   public static boolean isPotionItem(ItemStack var0) {
      return var0.getItem() == Items.POTION
         || var0.getItem() == Items.SPLASH_POTION
         || var0.getItem() == Items.LINGERING_POTION
         || var0.getItem() == Items.TIPPED_ARROW;
   }

   public static boolean hasGlint(ItemStack var0) {
      return var0.hasFoil();
   }

   public static boolean needsContextRender(ItemStack var0) {
      return isBlockItem(var0) || isPotionItem(var0) || hasGlint(var0);
   }

   public static void drawItem(ItemStack var0, float var1, float var2, float var3, float var4) {
      drawItem(var0, var1, var2, var3, var4, -1);
   }

   public static void drawItem(ItemStack var0, float var1, float var2, float var3, float var4, int var5) {
      if (!var0.isEmpty() && !(var4 <= 0.01F)) {
         if (!needsContextRender(var0)) {
            TextureAtlasSprite var6 = getSpriteForStack(var0);
            if (var6 != null) {
               int var7 = applyAlpha(var5, var4);
               float var8 = 16.0F * var3;
               Render2D.drawSprite(var6, var1, var2, var8, var8, var7, true);
            }
         }
      }
   }

   public static void drawBlockItem(GuiGraphicsExtractor var0, ItemStack var1, float var2, float var3, float var4, float var5) {
      if (!var1.isEmpty() && !(var5 <= 0.01F)) {
         float var6 = getScaleCompensation();
         float var7 = var4 * var6;
         float var8 = 16.0F * var4;
         float var9 = var2 + var8 / 2.0F;
         float var10 = var3 + var8 / 2.0F;
         Matrix3x2fStack var11 = var0.pose();
         var11.pushMatrix();
         var11.translate(var9, var10);
         var11.scale(var7, var7);
         var11.translate(-8.0F, -8.0F);
         var0.item(var1, 0, 0);
         var11.popMatrix();
      }
   }

   public static void drawItemWithContext(GuiGraphicsExtractor var0, ItemStack var1, float var2, float var3, float var4, float var5) {
      if (!var1.isEmpty() && !(var5 <= 0.01F)) {
         float var6 = getScaleCompensation();
         float var7 = var4 * var6;
         float var8 = 16.0F * var4;
         float var9 = var2 + var8 / 2.0F;
         float var10 = var3 + var8 / 2.0F;
         Matrix3x2fStack var11 = var0.pose();
         var11.pushMatrix();
         var11.translate(var9, var10);
         var11.scale(var7, var7);
         var11.translate(-8.0F, -8.0F);
         var0.item(var1, 0, 0);
         var11.popMatrix();
      }
   }

   public static void drawItemCentered(ItemStack var0, float var1, float var2, float var3, float var4) {
      float var5 = 16.0F * var3;
      float var6 = var1 - var5 / 2.0F;
      float var7 = var2 - var5 / 2.0F;
      drawItem(var0, var6, var7, var3, var4);
   }

   public static void drawItemCenteredWithContext(GuiGraphicsExtractor var0, ItemStack var1, float var2, float var3, float var4, float var5) {
      float var6 = 16.0F * var4;
      float var7 = var2 - var6 / 2.0F;
      float var8 = var3 - var6 / 2.0F;
      drawItemWithContext(var0, var1, var7, var8, var4, var5);
   }

   private static TextureAtlasSprite getSpriteForStack(ItemStack var0) {
      String var1 = getCacheKey(var0);
      ItemRendererUtils.MoluchClient var2 = SPRITE_CACHE.get(var1);
      if (var2 != null) {
         return var2.sprite;
      } else {
         try {
            ItemStackRenderState var3 = new ItemStackRenderState();
            mc.getItemModelResolver().updateForTopItem(var3, var0, ItemDisplayContext.GUI, mc.level, null, 0);
            TextureAtlasSprite var4 = var3.pickParticleMaterial(RANDOM).sprite();
            if (var4 != null) {
               SPRITE_CACHE.put(var1, new ItemRendererUtils.MoluchClient(var4));
               return var4;
            }
         } catch (Exception var5) {
         }

         return null;
      }
   }

   private static String getCacheKey(ItemStack var0) {
      return var0.getItem().toString() + "_" + var0.getComponents().hashCode();
   }

   private static int applyAlpha(int var0, float var1) {
      int var2 = (int)((float)(var0 >> 24 & 0xFF) * var1 * AnimationState.alpha());
      return var2 << 24 | var0 & 16777215;
   }

   public static void clearCache() {
      SPRITE_CACHE.clear();
   }

   @Environment(EnvType.CLIENT)
public static final class MoluchClient  {
      final TextureAtlasSprite sprite;

      MoluchClient(TextureAtlasSprite var1) {
         this.sprite = var1;
      }
   }
}

