package ru.white.mixin;

import java.io.File;
import java.nio.file.Path;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screen.pack.PackScreen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ButtonWidget.Builder;
import net.minecraft.text.Text;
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
@Mixin({PackScreen.class})
public abstract class PackScreenMixin {
   @Unique
   private static final Logger LOGGER = LoggerFactory.getLogger(PackScreenMixin.class);
   @Unique
   private static final Text OPEN_FOLDER = Text.translatable("pack.openFolder");
   @Unique
   private static final Text FOLDER_INFO = Text.translatable("pack.folderInfo");
   @Shadow
   private Path file;

   @Redirect(
      method = {"init"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/widget/ButtonWidget$Builder;build()Lnet/minecraft/client/gui/widget/ButtonWidget;"
      )
   )
   private ButtonWidget redirectOpenFolderButton(Builder var1) {
      Text var2 = ((MessageAccessor)var1).getMessage();
      return var2.equals(OPEN_FOLDER) ? ButtonWidget.builder(OPEN_FOLDER, var1x -> {
         File var2x;
         if (UnHookModule.unhooked && UnHookModule.resourcePackFolder != null) {
            var2x = UnHookModule.resourcePackFolder;
         } else {
            var2x = this.file.toFile();
         }

         if (!var2x.exists()) {
            var2x.mkdirs();
         }

         LOGGER.info("Opening folder: {}", var2x.getPath());
         Util.getOperatingSystem().open(var2x);
      }).tooltip(Tooltip.of(FOLDER_INFO)).build() : var1.build();
   }
}
