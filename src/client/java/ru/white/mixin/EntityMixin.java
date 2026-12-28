package ru.white.mixin;

import ru.white.MoluchClient;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.white.module.impl.render.CustomModel;
import ru.white.module.impl.render.ShaderESP;
import ru.white.module.impl.player.NoPushModule;
import ru.white.MoluchClient;
import ru.white.utils.MinecraftAccessor;
import ru.white.module.impl.combat.HitBoxesModule;

@Environment(EnvType.CLIENT)
@Mixin({Entity.class})
public class EntityMixin implements MinecraftAccessor {
   @ModifyExpressionValue(
      method = {"move"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/entity/Entity;isLogicalSideForUpdatingMovement()Z",
         ordinal = 1
      )}
   )
   public boolean fixFalldistanceValue(boolean var1) {
       return ((Entity)(Object)this) == mc.player ? true : var1;
   }

   @Inject(
      method = {"getTargetingMargin"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void client$getTargetingMargin(CallbackInfoReturnable<Float> var1) {
       Entity var2 = ((Entity)(Object)this);
       if (var2 instanceof PlayerEntity) {
         if (HitBoxesModule.get().isEnabled()) {
            if (var2 instanceof PlayerEntity var3
               && (
                  MoluchClient.get().friendManager().isFriend(var3.getName().getString())
                     || MoluchClient.get().friendManager().isFriend(var3.getNameForScoreboard())
               )) {
               return;
            }

            float var5 = (Float)var1.getReturnValue();
            float var4 = HitBoxesModule.get().size.getValue();
            var1.setReturnValue(var5 + var4);
         }
      }
   }

   @Inject(
      method = {"isGlowing"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void espMarkGlowing(CallbackInfoReturnable<Boolean> var1) {
       Entity var2 = ((Entity)(Object)this);
       CustomModel var3 = CustomModel.getInstance();
      if (var2 == mc.player && var3 != null && var3.isModelActive(mc.player)) {
         var1.setReturnValue(false);
      } else if (!(Boolean)var1.getReturnValue()) {
         ShaderESP var4 = ShaderESP.getInstance();
         if (var4 != null && var4.isEnabled() && ShaderESP.isEspTarget(var2)) {
            var1.setReturnValue(true);
         }
      }
   }

   @Inject(
      method = {"getTeamColorValue"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void espFriendTeamColor(CallbackInfoReturnable<Integer> var1) {
      ShaderESP var2 = ShaderESP.getInstance();
      if (var2 != null && var2.isEnabled()) {
          Entity var3 = ((Entity)(Object)this);
          if (var3 instanceof PlayerEntity var4) {
            if (MoluchClient.get().friendManager().isFriend(var4.getName().getString())
               || MoluchClient.get().friendManager().isFriend(var4.getNameForScoreboard())) {
               var1.setReturnValue(5635925);
            }
         }
      }
   }

   @Inject(
      method = {"pushAwayFrom"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onPushAwayFrom(Entity var1, CallbackInfo var2) {
       Entity var3 = ((Entity)(Object)this);
       if (var3 instanceof ClientPlayerEntity) {
         NoPushModule var4 = NoPushModule.get();
         if (var4 != null && var4.isEnabled()) {
            if (var1 instanceof PlayerEntity && var4.entity.getValue()) {
               var2.cancel();
            } else if (var1 instanceof LivingEntity && !(var1 instanceof PlayerEntity) && var4.entity.getValue()) {
               var2.cancel();
            }
         }
      }
   }
}

