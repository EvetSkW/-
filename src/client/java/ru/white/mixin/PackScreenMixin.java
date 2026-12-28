package ru.white.mixin;

import java.io.File;
import java.nio.file.Path;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Button.Builder;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import ru.white.module.impl.utils.UnHookModule;

@Environment(EnvType.CLIENT)
@Mixin({PackSelectionScreen.class})
public abstract class PackScreenMixin {
   @Unique
   private static final Logger LOGGER = LoggerFactory.getLogger(PackScreenMixin.class);
   @Unique
   private static final Component OPEN_FOLDER = Component.translatable("pack.openFolder");
   @Unique
   private static final Component FOLDER_INFO = Component.translatable("pack.folderInfo");
   @Shadow
   private Path packDir;

   @Redirect(
      method = {"init"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/components/Button$Builder;build()Lnet/minecraft/client/gui/components/Button;"
      )
   )
   private Button redirectOpenFolderButton(Builder var1) {
      Component var2 = ((MessageAccessor)var1).getMessage();
      return var2.equals(OPEN_FOLDER) ? Button.builder(OPEN_FOLDER, var1x -> {
         File var2x;
         if (UnHookModule.unhooked && UnHookModule.resourcePackFolder != null) {
            var2x = UnHookModule.resourcePackFolder;
         } else {
            var2x = this.packDir.toFile();
         }

         if (!var2x.exists()) {
            var2x.mkdirs();
         }

         LOGGER.info("Opening folder: {}", var2x.getPath());
         com.mojang.blaze3d.Blaze3D.openPath(var2x.toPath());
      }).tooltip(Tooltip.create(FOLDER_INFO)).build() : var1.build();
   }
}
