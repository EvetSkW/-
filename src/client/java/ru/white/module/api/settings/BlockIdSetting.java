package ru.white.module.api.settings;

import ru.white.module.api.Module;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;

@Environment(EnvType.CLIENT)
public class BlockIdSetting extends Setting<List<String>> {
   public String input = "";
   private static List<String> ALL_IDS;
   private static String[] SEARCH_KEYS;
   private static final Map<String, String> DISPLAY = new HashMap<>();
   private static final Map<String, Integer> SWATCH = new HashMap<>();

   public BlockIdSetting(Module var1, String var2) {
      super(var1, var2, new ArrayList<>());
   }

   public List<String> getIds() {
      return this.getValue();
   }

   public boolean addId(String var1) {
      String var2 = normalize(var1);
      if (var2 != null && !this.getValue().contains(var2)) {
         this.getValue().add(var2);
         return true;
      } else {
         return false;
      }
   }

   public boolean addCurrentInput() {
      if (this.addId(this.input)) {
         this.input = "";
         return true;
      } else {
         return false;
      }
   }

   public void remove(String var1) {
      this.getValue().remove(var1);
   }

   public Set<Block> resolveBlocks() {
      HashSet var1 = new HashSet();

      for (String var3 : this.getValue()) {
         Identifier var4 = Identifier.tryParse(var3);
         if (var4 != null) {
            BuiltInRegistries.BLOCK.getOptional(var4).ifPresent(var1::add);
         }
      }

      return var1;
   }

   public static String normalize(String var0) {
      if (var0 == null) {
         return null;
      } else {
         String var1 = var0.trim().toLowerCase();
         if (var1.isEmpty()) {
            return null;
         } else {
            if (!var1.contains(":")) {
               var1 = "minecraft:" + var1;
            }

            Identifier var2 = Identifier.tryParse(var1);
            return var2 != null && BuiltInRegistries.BLOCK.containsKey(var2) ? var1 : null;
         }
      }
   }

   public static String shortName(String var0) {
      int var1 = var0.indexOf(58);
      return var1 >= 0 ? var0.substring(var1 + 1) : var0;
   }

   private static void buildCache() {
       ArrayList<String> var0 = new ArrayList<String>();

      try {
         for (Identifier var2 : BuiltInRegistries.BLOCK.keySet()) {
            var0.add(var2.toString());
         }
      } catch (Exception var9) {
      }

      var0.sort(String::compareTo);
      String[] var10 = new String[var0.size()];

      for (int var11 = 0; var11 < var0.size(); var11++) {
         String var3 = (String)var0.get(var11);

         String var4;
         try {
            var4 = computeDisplayName(var3);
         } catch (Exception var8) {
            var4 = shortName(var3);
         }

         int var5;
         try {
            var5 = computeSwatch(var3);
         } catch (Exception var7) {
            var5 = -11184811;
         }

         DISPLAY.put(var3, var4);
         SWATCH.put(var3, var5);
         var10[var11] = (shortName(var3) + " " + var4 + " " + var3).toLowerCase();
      }

      SEARCH_KEYS = var10;
      ALL_IDS = var0;
   }

   public static List<String> allIds() {
      if (ALL_IDS == null) {
         buildCache();
      }

      return ALL_IDS;
   }

   public static List<String> search(String var0) {
      if (ALL_IDS == null) {
         buildCache();
      }

      String var1 = var0 == null ? "" : var0.trim().toLowerCase();
      if (var1.isEmpty()) {
         return ALL_IDS;
      } else {
         ArrayList var2 = new ArrayList();

         for (int var3 = 0; var3 < ALL_IDS.size(); var3++) {
            if (SEARCH_KEYS[var3].contains(var1)) {
               var2.add(ALL_IDS.get(var3));
            }
         }

         return var2;
      }
   }

   public static String displayName(String var0) {
      return DISPLAY.computeIfAbsent(var0, BlockIdSetting::computeDisplayName);
   }

   public static int swatchColor(String var0) {
      return SWATCH.computeIfAbsent(var0, BlockIdSetting::computeSwatch);
   }

   private static String computeDisplayName(String var0) {
      Identifier var1 = Identifier.tryParse(var0);
      if (var1 != null) {
         Optional var2 = BuiltInRegistries.BLOCK.getOptional(var1);
         if (var2.isPresent()) {
            return ((Block)var2.get()).getName().getString();
         }
      }

      return shortName(var0);
   }

   private static int computeSwatch(String var0) {
      Identifier var1 = Identifier.tryParse(var0);
      if (var1 != null) {
         Optional var2 = BuiltInRegistries.BLOCK.getOptional(var1);
         if (var2.isPresent()) {
            int var3 = ((Block)var2.get()).defaultMapColor().col;
            if (var3 != 0) {
               return 0xFF000000 | var3 & 16777215;
            }
         }
      }

      return -11184811;
   }

   public BlockIdSetting setVisible(Supplier<Boolean> var1) {
      return (BlockIdSetting)super.setVisible(var1);
   }
}
