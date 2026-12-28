package ru.white.module.impl.render;

import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.impl.ModeSetting;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.resources.Identifier;

@ModuleInfoAnnotation(
   name = "Custom Pet",
   desc = "Локальный питомец-компаньон",
   category = ModuleCategory.RENDER
)
@Environment(EnvType.CLIENT)
public final class CustomPetModule extends TaksaModule {
   public final ModeSetting pet = new ModeSetting(this, "Питомец", "Такса", "Лягушка", "Робот", "Сова");
   public final ModeSetting attackStyle = new ModeSetting(this, "Поведение в атаке", "Прыжок", "Орбита", "Вжатие")
      .setVisible(() -> this.attackMode.getValue());

   @Override
   protected boolean hugsTarget() {
      return this.attackStyle.is("Вжатие");
   }

   @Override
   protected boolean orbitsTarget() {
      return this.attackStyle.is("Орбита");
   }

   @Override
   protected boolean pouncesTarget() {
      return this.attackStyle.is("Прыжок");
   }

   @Override
   protected Identifier getPetTexture() {
      String var1 = this.pet.getValue();

      return switch (var1) {
         case "Лягушка" -> Identifier.fromNamespaceAndPath("client", "textures/custom_pet/frog.png");
         case "Робот" -> Identifier.fromNamespaceAndPath("client", "textures/custom_pet/robot.png");
         case "Сова" -> Identifier.fromNamespaceAndPath("client", "textures/custom_pet/owl.png");
         default -> Identifier.fromNamespaceAndPath("client", "textures/taksa.png");
      };
   }

   @Override
   protected String getPetType() {
      return this.pet.getValue();
   }

   @Override
   protected double getTeleportDistance() {
      return 100.0;
   }
}
