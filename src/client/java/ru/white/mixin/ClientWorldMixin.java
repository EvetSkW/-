package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientLevel.ClientLevelData;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.white.manager.event_impl.EmptyBaseEvent;
import ru.white.utils.MinecraftAccessor;

@Environment(EnvType.CLIENT)
@Mixin({ClientLevel.class})
public class ClientWorldMixin implements MinecraftAccessor {
   @Shadow
   @Final
   private ClientLevelData clientLevelData;

   @Inject(
      method = {"<init>"},
      at = {@At("RETURN")}
   )
   public void initHook(CallbackInfo var1) {
      new EmptyBaseEvent().hook();
   }
}
