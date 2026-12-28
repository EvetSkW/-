package ru.white.module.impl.render;

import ru.white.MoluchClient;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.utils.CustomModelToggle;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;


@ModuleInfoAnnotation(
   name = "Custom Model",
   desc = "Выбор модели игрока из набора Figura",
   category = ModuleCategory.COSMETICS,
   autoEnabled = true,
   allowDisable = true
)
@Environment(EnvType.CLIENT)
public final class CustomModel extends Module {
   private static CustomModel instance;
   public static final List<String> MODELS = List.of(
      "Aria", "Mita", "Water_dragon", "Hazel", "Hymenopteran", "aoandon", "Repo", "Wheelchair", "mosasaur", "Sahur", "Miku", "aquatic", "mona", "Peter Griffin"
   );
   public final ModeSetting model = new ModeSetting(this, "Модель", MODELS.toArray(String[]::new))
      .onAction(this::reloadSelectedModel);
   public final BoolSetting applyToFriends = new BoolSetting(this, "На друзей", false)
      .onAction(this::reloadSelectedModel);
   private Object lastWorld;
   private boolean reloadNextTick;
   private final Set<UUID> appliedFriends = new HashSet<>();

   public CustomModel() {
      instance = this;
      CustomModelToggle.setEnabled(false);
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)var1 -> {
         if (this.reloadNextTick && var1.world != null && var1.player != null) {
            this.reloadNextTick = false;
            this.loadSelectedModel();
         }

         this.tickFriendModels(var1);
         if (var1.world != this.lastWorld) {
            this.lastWorld = var1.world;
            this.clearAppliedFriends();
            if (this.isEnabled() && var1.world != null) {
               CustomModelToggle.setEnabled(true);
               this.loadSelectedModel();
            } else if (!this.isEnabled()) {
               CustomModelToggle.setEnabled(false);
            }
         }
      });
   }

   public static CustomModel getInstance() {
      return instance;
   }

   public boolean isModelActive(PlayerEntity var1) {
      return false;
   }

   @Override
   protected void onEnable() {
      CustomModelToggle.setEnabled(true);
      this.loadSelectedModel();
   }

   @Override
   protected void onDisable() {
      CustomModelToggle.setEnabled(false);
      this.clearAppliedFriends();
   }

     private void tickFriendModels(MinecraftClient var1) {
        if (this.isEnabled() && this.applyToFriends.getValue() && var1.world != null && var1.player != null) {
           Object var2 = null;
           Object var3 = null;
          if (var3 != null) {
            UUID var4 = var1.player.getUuid();
            HashSet var5 = new HashSet();

            for (AbstractClientPlayerEntity var7 : var1.world.getPlayers()) {
               UUID var8 = var7.getUuid();
               if (!var8.equals(var4) && MoluchClient.get().friendManager().isFriend(var7.getName().getString())) {
                  var5.add(var8);
                  if (this.appliedFriends.add(var8)) {
                     this.applyModelTo(var8, var3);
                  }
               }
            }

            this.appliedFriends.removeIf(var2x -> {
               if (!var5.contains(var2x)) {
                  this.clearAppliedTo(var2x);
                  return true;
               } else {
                  return false;
               }
            });
         }
      } else {
         this.clearAppliedFriends();
      }
   }

   private void clearAppliedTo(UUID var1) {
   }

    private void applyModelTo(UUID var1, Object var2) {
    }

   public void clearAppliedFriends() {
      for (UUID var2 : this.appliedFriends) {
         this.clearAppliedTo(var2);
      }

      this.appliedFriends.clear();
   }

   public void selectModel(String var1) {
      if (MODELS.contains(var1)) {
         this.model.set(var1);
      }
   }

    private void reloadSelectedModel() {
       if (this.isEnabled() && mc.player != null) {
          this.clearAppliedFriends();
          this.reloadNextTick = true;
       }
    }

    private void loadSelectedModel() {
       if (this.isEnabled() && mc.player != null) {
          String var1 = this.model.getValue();
          this.extractModelIfNeeded(var1);
       }
    }

   private void extractModelIfNeeded(String var1) {
      Path var2 = FabricLoader.getInstance().getGameDir().resolve("models").resolve(var1);
      if (!Files.isDirectory(var2)) {
         FabricLoader.getInstance().getModContainer("kotlin-stlib").flatMap(var1x -> var1x.findPath("assets/minecraft/player_models/" + var1)).ifPresent(var2x -> {
            try {
               Files.walk(var2x).forEach(var2xx -> {
                  try {
                     Path var3 = var2.resolve(var2x.relativize(var2xx).toString());
                     if (Files.isDirectory(var2xx)) {
                        Files.createDirectories(var3);
                     } else {
                        Files.createDirectories(var3.getParent());
                        Files.copy(var2xx, var3, StandardCopyOption.REPLACE_EXISTING);
                     }
                  } catch (IOException var4x) {
                     throw new RuntimeException(var4x);
                  }
               });
            } catch (IOException var4) {
               throw new RuntimeException("Не удалось распаковать модель " + var1, var4);
            }
         });
      }
   }
}

