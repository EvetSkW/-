package ru.white.utils.render;

import ru.white.MoluchClient;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Optional;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

@Environment(EnvType.CLIENT)
public final class RenderBatchManager {
   private static final Vector4f COLOR_MODULATOR = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
   private static final Vector3f MODEL_OFFSET = new Vector3f(0.0F, 0.0F, 0.0F);
   private static final Matrix4f TEXTURE_MATRIX = new Matrix4f();
   private static final ArrayList<RenderBatchManager.MoluchClient> active = new ArrayList<>(8);
   private static boolean enabled = false;
   private static int[] scissor;

   private RenderBatchManager() {
   }

   public static boolean isEnabled() {
      return enabled;
   }

   public static void setScissor(int var0, int var1, int var2, int var3) {
      scissor = new int[]{var0, var1, var2, var3};
   }

   public static void clearScissor() {
      scissor = null;
   }

   private static boolean applyScissor(RenderPass var0) {
      if (scissor == null) {
         var0.disableScissor();
         return true;
      }
      if (scissor[2] <= 0 || scissor[3] <= 0) {
         var0.disableScissor();
         return false;
      }
      var0.enableScissor(scissor[0], scissor[1], scissor[2], scissor[3]);
      return true;
   }

   public static void setEnabled(boolean var0) {
      if (!var0) {
         flushPending();
      }

      enabled = var0;
   }

   public static void register(RenderBatchManager.MoluchClient var0) {
      if (!active.contains(var0)) {
         active.add(var0);
      }
   }

   // $VF: Could not verify finally blocks. A semaphore variable has been added to preserve control flow.
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   public static void flushPending() {
      if (!active.isEmpty()) {
         RenderBatchManager.MoluchClient[] var0 = active.toArray(
            new RenderBatchManager.MoluchClient[0]
         );
         active.clear();
         Arrays.sort(var0, Comparator.comparingInt(RenderBatchManager.MoluchClient::batchLayer));
         Minecraft var1 = Minecraft.getInstance();
         if (var1 != null && var1.gameRenderer.mainRenderTarget() != null) {
            CommandEncoder var21 = RenderSystem.getDevice().createCommandEncoder();

            for (RenderBatchManager.MoluchClient var6 : var0) {
               var6.uploadBatch(var21);
            }

            GpuBufferSlice var23 = writeDynamicTransforms();
            boolean var17 = false /* VF: Semaphore variable */;

            try {
               var17 = true;
               RenderPass var25 = var21.createRenderPass(
                  () -> "client:2d_batch", var1.gameRenderer.mainRenderTarget().getColorTextureView(), Optional.empty(), var1.gameRenderer.mainRenderTarget().getDepthTextureView(), OptionalDouble.empty()
               );

               try {
                  RenderSystem.bindDefaultUniforms(var25);
                  var25.setUniform("DynamicTransforms", var23);

                  for (RenderBatchManager.MoluchClient var8 : var0) {
                     if (applyScissor(var25)) {
                        var8.drawBatch(var25);
                     }
                  }
               } catch (Throwable var19) {
                  if (var25 != null) {
                     try {
                        var25.close();
                     } catch (Throwable var18) {
                        var19.addSuppressed(var18);
                     }
                  }

                  throw var19;
               }

               if (var25 != null) {
                  var25.close();
                  var17 = false;
               } else {
                  var17 = false;
               }
            } finally {
               if (var17) {
                  for (RenderBatchManager.MoluchClient var13 : var0) {
                     var13.discardBatch();
                  }
               }
            }

            for (RenderBatchManager.MoluchClient var32 : var0) {
               var32.discardBatch();
            }
         } else {
            for (RenderBatchManager.MoluchClient var5 : var0) {
               var5.discardBatch();
            }
         }
      }
   }

   public static void drawImmediate(RenderBatchManager.MoluchClient var0) {
      drawImmediate(var0, true);
   }

   public static void drawImmediate(RenderBatchManager.MoluchClient var0, boolean var1) {
      Minecraft var2 = Minecraft.getInstance();
      if (var2 != null && var2.gameRenderer.mainRenderTarget() != null) {
         CommandEncoder var3 = RenderSystem.getDevice().createCommandEncoder();
         if (var1) {
            var0.uploadBatch(var3);
         }

         GpuBufferSlice var4 = writeDynamicTransforms();

         try {
            RenderPass var5 = var3.createRenderPass(
               () -> "client:2d_immediate", var2.gameRenderer.mainRenderTarget().getColorTextureView(), Optional.empty(), var2.gameRenderer.mainRenderTarget().getDepthTextureView(), OptionalDouble.empty()
            );

            try {
               RenderSystem.bindDefaultUniforms(var5);
               var5.setUniform("DynamicTransforms", var4);
               if (applyScissor(var5)) {
                  var0.drawBatch(var5);
               }
            } catch (Throwable var13) {
               if (var5 != null) {
                  try {
                     var5.close();
                  } catch (Throwable var12) {
                     var13.addSuppressed(var12);
                  }
               }

               throw var13;
            }

            if (var5 != null) {
               var5.close();
            }
         } finally {
            var0.discardBatch();
         }
      } else {
         var0.discardBatch();
      }
   }

   private static GpuBufferSlice writeDynamicTransforms() {
      return RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy(), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);
   }

   @Environment(EnvType.CLIENT)
   public interface MoluchClient {
      default int batchLayer() {
         return 0;
      }

      void uploadBatch(CommandEncoder var1);

      void drawBatch(RenderPass var1);

      void discardBatch();
   }
}

