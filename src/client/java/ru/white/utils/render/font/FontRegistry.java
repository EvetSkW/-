package ru.white.utils.render.font;

import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class FontRegistry {
   private static final Map<String, String> FONT_REGISTRY = new LinkedHashMap<>();
   public static final FontHelper sf_bold = register("sf_bold", "sf_bold");
   public static final FontHelper sf_medium = register("sf_medium", "sf_medium");
   public static final FontHelper sf_regular = register("sf_regular", "sf_regular");
   public static final FontHelper gt_regular = register("gt_regular", "gt_regular");
   public static final FontHelper icon = register("nightix", "nightix");
   public static final FontHelper category = register("category", "category");
   public static final FontHelper gui = register("icongui", "icongui");
   public static final FontHelper nightix_2 = register("nightix_2", "nightix_2");

   private static FontHelper register(String var0, String var1) {
      FONT_REGISTRY.put(var0, var1);
      return new FontHelper(var0);
   }

   public static Map<String, String> getRegistry() {
      return FONT_REGISTRY;
   }

   private FontRegistry() {
   }
}
