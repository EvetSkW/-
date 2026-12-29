package ru.white.utils.render;

import java.util.ArrayDeque;
import java.util.Deque;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;

@Environment(EnvType.CLIENT)
public class GlScissorStack {
   private static final Minecraft mc = Minecraft.getInstance();
   private static final Deque<int[]> scissorStack = new ArrayDeque<>();

   public static void enable(float var0, float var1, float var2, float var3, float var4) {
      RenderBatchManager.flushPending();
      int framebufferWidth = mc.getWindow().getWidth();
      int framebufferHeight = mc.getWindow().getHeight();
      int left = Math.max(0, (int)(var0 * var4));
      int top = Math.max(0, (int)(var1 * var4));
      int right = Math.min(framebufferWidth, (int)((var0 + var2) * var4));
      int bottom = Math.min(framebufferHeight, (int)((var1 + var3) * var4));
      int rectLeft = left;
      int rectBottom = framebufferHeight - bottom;
      int rectRight = right;
      int rectTop = framebufferHeight - top;
      if (!scissorStack.isEmpty()) {
         int[] parent = scissorStack.peek();
         rectLeft = Math.max(rectLeft, parent[0]);
         rectBottom = Math.max(rectBottom, parent[1]);
         rectRight = Math.min(rectRight, parent[0] + parent[2]);
         rectTop = Math.min(rectTop, parent[1] + parent[3]);
      }

      int scissorX = rectLeft;
      int scissorY = rectBottom;
      int scissorWidth = Math.max(0, rectRight - rectLeft);
      int scissorHeight = Math.max(0, rectTop - rectBottom);
      scissorStack.push(new int[]{scissorX, scissorY, scissorWidth, scissorHeight});
      RenderBatchManager.setScissor(scissorX, scissorY, scissorWidth, scissorHeight);
   }

   public static void enable(float var0, float var1, float var2, float var3) {
      int var4 = mc.getWindow().calculateScale((Integer)mc.options.guiScale().get(), mc.isEnforceUnicode());
      enable(var0, var1, var2, var3, (float)var4);
   }

   public static void disable() {
      RenderBatchManager.flushPending();
      if (!scissorStack.isEmpty()) {
         scissorStack.pop();
      }

      if (scissorStack.isEmpty()) {
         RenderBatchManager.clearScissor();
      } else {
         int[] parent = scissorStack.peek();
         RenderBatchManager.setScissor(parent[0], parent[1], parent[2], parent[3]);
      }
   }

   public static void reset() {
      RenderBatchManager.flushPending();
      scissorStack.clear();
      RenderBatchManager.clearScissor();
   }
}
