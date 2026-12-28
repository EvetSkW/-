package ru.white.mixin;

import ru.white.module.impl.render.ItemPhysicsModule;
import ru.white.utils.render.ItemEntityRenderStateAccessor;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntityRenderer.class)
public class ItemEntityRendererMixin {

    @Inject(
            method = "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V",
            at = @At("RETURN")
    )
    private void itemPhysics$updateState(ItemEntity var1, ItemEntityRenderState var2, float var3, CallbackInfo var4) {
        if (var2 instanceof ItemEntityRenderStateAccessor var5) {
            Vec3 var6 = var1.getDeltaMovement();
            boolean var7 = var1.onGround();

            if (!var7 && var1.level() != null && var6.y <= 0.05 && var6.y >= -0.15) {
                AABB var8 = var1.getBoundingBox().move(0.0, -0.06, 0.0);
                if (!var1.level().noCollision(var1, var8)) {
                    var7 = true;
                }
            }

            var5.itemPhysics$setOnGround(var7);
            var5.itemPhysics$setStack(var1.getItem());
            var5.itemPhysics$setVelocity(var6);
            var5.itemPhysics$setSubmergedInWater(var1.isUnderWater());
        }
    }

    @Inject(
            method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void itemPhysics$render(
            ItemEntityRenderState var1, PoseStack var2, SubmitNodeCollector var3, CameraRenderState var4, CallbackInfo var5
    ) {
        ItemPhysicsModule var6 = ItemPhysicsModule.get();
        if (var6 == null || !var6.isEnabled() || var1.item.isEmpty()) {
            return;
        }

        var2.pushPose();
        AABB var7 = var1.item.getModelBoundingBox();
        boolean var8 = var7.maxZ - var7.minZ > 0.1 || var1.item.usesBlockLight();
        boolean var9 = false;
        Vec3 var10 = Vec3.ZERO;
        if (var1 instanceof ItemEntityRenderStateAccessor var11) {
            var9 = var11.itemPhysics$isOnGround();
            var10 = var11.itemPhysics$getVelocity();
        }

        if (var6.size.getValue()) {
            var2.scale(0.5F, 0.5F, 0.5F);
        }

        boolean var12 = var9 || var10.horizontalDistanceSqr() < 0.001 && Math.abs(var10.y) < 0.05;
        if (var12) {
            float var13 = (float)Math.abs(var1.seed % 360);
            if (var8) {
                var2.translate(0.0F, (float)(-var7.minY) + 0.02F, 0.0F);
                var2.rotate(Axis.YP.rotationDegrees(var13));
            } else {
                var2.translate(0.0F, (float)Math.max(0.03F, -var7.minZ + 0.01F), 0.0F);
                var2.rotate(Axis.YP.rotationDegrees(var13));
                var2.rotate(Axis.XP.rotationDegrees(90.0F));
            }
        } else {
            var2.translate(0.0F, (float)(-var7.minY) + 0.0625F + 0.05F, 0.0F);
            float var14 = (float)Math.min(3.0D, 1.0D + var10.length() * 4.0D);
            float var15 = var1.ageInTicks * 12.0F * var14 + var1.bobOffset * 60.0F;
            var2.rotate(Axis.YP.rotationDegrees(var15 * 0.8F));
            var2.rotate(Axis.XP.rotationDegrees(var15));
            var2.rotate(Axis.ZP.rotationDegrees(var15 * 0.5F));
        }

        ItemEntityRenderer.submitMultipleFromCount(var2, var3, var1.lightCoords, var1, RandomSource.create(var1.seed), var7);
        var2.popPose();
        var5.cancel();
    }
}