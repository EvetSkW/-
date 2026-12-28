package ru.white.mixin;

import ru.white.module.impl.render.ItemPhysicsModule;
import ru.white.utils.render.ItemEntityRenderStateAccessor;

import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.ItemEntityRenderer;
import net.minecraft.client.render.entity.state.ItemEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.ItemEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntityRenderer.class)
public class ItemEntityRendererMixin {

    @Inject(
            method = "updateRenderState(Lnet/minecraft/entity/ItemEntity;Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;F)V",
            at = @At("RETURN")
    )
    private void itemPhysics$updateState(ItemEntity var1, ItemEntityRenderState var2, float var3, CallbackInfo var4) {
        if (var2 instanceof ItemEntityRenderStateAccessor var5) {
            Vec3d var6 = var1.getVelocity();
            boolean var7 = var1.isOnGround();

            if (!var7 && var1.getEntityWorld() != null && var6.y <= 0.05 && var6.y >= -0.15) {
                Box var8 = var1.getBoundingBox().offset(0.0, -0.06, 0.0);
                if (!var1.getEntityWorld().isSpaceEmpty(var1, var8)) {
                    var7 = true;
                }
            }

            var5.itemPhysics$setOnGround(var7);
            var5.itemPhysics$setStack(var1.getStack());
            var5.itemPhysics$setVelocity(var6);
            var5.itemPhysics$setSubmergedInWater(var1.isSubmergedInWater());
        }
    }

    @Inject(
            method = "render(Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/render/state/CameraRenderState;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void itemPhysics$render(
            ItemEntityRenderState var1, MatrixStack var2, OrderedRenderCommandQueue var3, CameraRenderState var4, CallbackInfo var5
    ) {
        ItemPhysicsModule var6 = ItemPhysicsModule.get();
        if (var6 == null || !var6.isEnabled() || var1.itemRenderState.isEmpty()) {
            return;
        }

        var2.push();
        Box var7 = var1.itemRenderState.getModelBoundingBox();
        boolean var8 = var7.maxZ - var7.minZ > 0.1 || var1.itemRenderState.isSideLit();
        boolean var9 = false;
        Vec3d var10 = Vec3d.ZERO;
        if (var1 instanceof ItemEntityRenderStateAccessor var11) {
            var9 = var11.itemPhysics$isOnGround();
            var10 = var11.itemPhysics$getVelocity();
        }

        if (var6.size.getValue()) {
            var2.scale(0.5F, 0.5F, 0.5F);
        }

        boolean var12 = var9 || var10.horizontalLengthSquared() < 0.001 && Math.abs(var10.y) < 0.05;
        if (var12) {
            float var13 = (float)Math.abs(var1.seed % 360);
            if (var8) {
                var2.translate(0.0F, (float)(-var7.minY) + 0.02F, 0.0F);
                var2.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(var13));
            } else {
                var2.translate(0.0F, (float)Math.max(0.03F, -var7.minZ + 0.01F), 0.0F);
                var2.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(var13));
                var2.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0F));
            }
        } else {
            var2.translate(0.0F, (float)(-var7.minY) + 0.0625F + 0.05F, 0.0F);
            float var14 = (float)Math.min(3.0D, 1.0D + var10.length() * 4.0D);
            float var15 = var1.age * 12.0F * var14 + var1.uniqueOffset * 60.0F;
            var2.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(var15 * 0.8F));
            var2.multiply(RotationAxis.POSITIVE_X.rotationDegrees(var15));
            var2.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(var15 * 0.5F));
        }

        ItemEntityRenderer.render(var2, var3, var1.light, var1, Random.create(var1.seed), var7);
        var2.pop();
        var5.cancel();
    }
}