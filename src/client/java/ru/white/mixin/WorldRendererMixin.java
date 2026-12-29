package ru.white.mixin;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.white.module.impl.render.ShaderSkyModule;
import ru.white.manager.event_impl.WorldRenderEvent;
import ru.white.utils.render.CustomSkyShader;
import ru.white.module.impl.render.ShaderESP;

@Environment(EnvType.CLIENT)
@Mixin({LevelRenderer.class})
public class WorldRendererMixin {
   @Shadow
   private RenderTarget entityOutlineTarget;

   @Inject(method = {"blitEntityOutline"}, at = {@At("HEAD")}, cancellable = true, require = 0)
   private void espCancelOutlineDraw(CallbackInfo ci) {
      ShaderESP module = ShaderESP.getInstance();
      if (module != null && module.isEnabled()) {
         ci.cancel();
      }
   }

   @Inject(method = {"render"}, at = {@At("RETURN")})
   private void publishWorldRenderEvent(
      GraphicsResourceAllocator allocator,
      boolean consistentDepth,
      CameraRenderState cameraState,
      GpuBufferSlice fog,
      Vector4f skyColor,
      boolean firstFlag,
      boolean secondFlag,
      CallbackInfo ci
   ) {
      PoseStack pose = new PoseStack();
      pose.mulPose(new Matrix4f(cameraState.viewRotationMatrix));
      new WorldRenderEvent(pose, cameraState.cameraEntityPartialTicks, cameraState.projectionMatrix).hook();
      ShaderESP.getInstance().customFboReference = this.entityOutlineTarget;
      if (ShaderESP.getInstance().isEnabled()) {
         ShaderESP.getInstance().onRender3D();
      }

      ShaderSkyModule skyModule = ShaderSkyModule.getInstance();
      if (skyModule != null && skyModule.isEnabled()) {
         CustomSkyShader.getInstance().renderSky();
      }
   }
}
