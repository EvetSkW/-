package ru.white.theme;

import ru.white.MoluchClient;
import ru.white.utils.math.ColorUtils;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import ru.white.utils.ClientPaths;

@Environment(EnvType.CLIENT)
public class ThemeManager {
   private static final Path THEME_DIR = ClientPaths.THEME_DIR;
   private static final Path ACTIVE_FILE = THEME_DIR.resolve(".active");
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static ThemeManager instance;
   public static final int MAX_THEMES = 9;
   private final List<Theme> themes = new ArrayList<>();
   private Theme active;

   public static ThemeManager get() {
      if (instance == null) {
         instance = new ThemeManager();
         instance.load();
      }

      return instance;
   }

   public List<Theme> getThemes() {
      return this.themes;
   }

   public Theme getActive() {
      if (this.active == null) {
         this.active = this.themes.isEmpty() ? new Theme("Default") : this.themes.get(0);
         if (this.themes.isEmpty()) {
            this.themes.add(this.active);
         }
      }

      return this.active;
   }

   public void setActive(Theme var1) {
      if (var1 != null) {
         this.active = var1;
         this.saveActiveName();
      }
   }

   public boolean canCreate() {
      return this.themes.stream().filter(var0 -> !var0.builtin).count() < 9L;
   }

   public Theme createTheme(String var1) {
      if (!this.canCreate()) {
         return this.getActive();
      } else {
         var1 = this.uniqueName(var1, null);
         Theme var2 = new Theme(var1);
         var2.setSlider(0, 0.9F);
         var2.setSlider(1, 4.0F);
         this.themes.add(var2);
         this.setActive(var2);
         this.saveTheme(var2);
         return var2;
      }
   }

   public void renameTheme(Theme var1, String var2) {
      if (var1 != null && !var1.builtin) {
         var2 = var2 == null ? "" : var2.trim();
         if (!var2.isEmpty() && !var2.equalsIgnoreCase(var1.name)) {
            try {
               Files.deleteIfExists(THEME_DIR.resolve(var1.name + ".json"));
            } catch (IOException var4) {
            }

            var1.name = this.uniqueName(var2, var1);
            this.saveTheme(var1);
            if (this.active == var1) {
               this.saveActiveName();
            }
         }
      }
   }

   public void deleteTheme(Theme var1) {
      if (var1 != null && !var1.builtin && this.themes.size() > 1) {
         this.themes.remove(var1);

         try {
            Files.deleteIfExists(THEME_DIR.resolve(var1.name + ".json"));
         } catch (IOException var3) {
         }

         if (this.active == var1) {
            this.active = this.themes.get(0);
            this.saveActiveName();
         }
      }
   }

   private static Theme builtin(String var0, int var1, int var2) {
      Theme var3 = new Theme(var0);
      var3.builtin = true;
      var3.colors[0] = var1;
      var3.colors[5] = var2;
      var3.colors[3] = Theme.rgb(255, 255, 255);
      var3.colors[4] = Theme.rgb(177, 177, 177);
      var3.colors[1] = Theme.rgb(15, 15, 15);
      var3.colors[2] = ColorUtils.getColor(255, 255, 255, 15);
      var3.colors[6] = ColorUtils.getColor(255, 255, 255, 15);
      var3.colors[7] = ColorUtils.getColor(255, 255, 255, 10);
      var3.setSlider(0, 0.9F);
      var3.setSlider(1, 4.0F);
      var3.setBool(0, true);
      var3.setBool(1, false);
      return var3;
   }

   public void load() {
      this.themes.clear();
      this.themes.add(builtin("Blue", Theme.rgb(139, 162, 255), Theme.rgb(139, 162, 255)));
      this.themes.add(builtin("Red", Theme.rgb(255, 139, 139), Theme.rgb(255, 139, 139)));
      this.themes.add(builtin("Violet", Theme.rgb(160, 139, 255), Theme.rgb(160, 139, 255)));
      this.themes.add(builtin("Toxis", Theme.rgb(151, 255, 139), Theme.rgb(185, 255, 139)));
      this.themes.add(builtin("White", Theme.rgb(223, 223, 223), Theme.rgb(223, 223, 223)));
      this.themes.add(builtin("Turquoise", Theme.rgb(96, 255, 198), Theme.rgb(96, 255, 198)));
      this.themes.add(builtin("Purple", Theme.rgb(216, 68, 234), Theme.rgb(216, 68, 234)));

      try {
         Files.createDirectories(THEME_DIR);

         try (DirectoryStream<Path> var1 = Files.newDirectoryStream(THEME_DIR, "*.json")) {
            for (Path var3 : var1) {
               Theme var4 = this.readTheme(var3);
               if (var4 != null && !this.nameExists(var4.name, null)) {
                  this.themes.add(var4);
               }
            }
         }
      } catch (IOException var7) {
         var7.printStackTrace();
      }

      String var8 = this.readActiveName();
      this.active = this.themes.stream().filter(var1x -> var1x.name.equals(var8)).findFirst().orElse(this.themes.get(0));
   }

   public void saveTheme(Theme var1) {
      if (var1 != null && !var1.builtin) {
         try {
            Files.createDirectories(THEME_DIR);
            JsonObject var2 = new JsonObject();
            var2.addProperty("name", var1.name);

            for (int var3 = 0; var3 < 8; var3++) {
               var2.addProperty(keyOf(var3), var1.colors[var3]);
            }

            for (int var10 = 0; var10 < var1.sliders.length; var10++) {
               var2.addProperty(sliderKeyOf(var10), var1.sliders[var10]);
            }

            for (int var11 = 0; var11 < var1.booleans.length; var11++) {
               var2.addProperty(boolKeyOf(var11), var1.booleans[var11]);
            }

            Path var12 = THEME_DIR.resolve(var1.name + ".json");

            try (OutputStreamWriter var4 = new OutputStreamWriter(new FileOutputStream(var12.toFile()), StandardCharsets.UTF_8)) {
               GSON.toJson(var2, var4);
            }
         } catch (IOException var9) {
            var9.printStackTrace();
         }
      }
   }

   public void saveActive() {
      this.saveTheme(this.getActive());
   }

   private Theme readTheme(Path var1) {
      try {
         Theme var13;
         try (InputStreamReader var2 = new InputStreamReader(new FileInputStream(var1.toFile()), StandardCharsets.UTF_8)) {
            JsonObject var3 = JsonParser.parseReader(var2).getAsJsonObject();
            String var4 = var3.has("name") ? var3.get("name").getAsString() : stripExt(var1.getFileName().toString());
            Theme var5 = new Theme(var4);

            for (int var6 = 0; var6 < 8; var6++) {
               String var7 = keyOf(var6);
               if (var3.has(var7)) {
                  var5.colors[var6] = var3.get(var7).getAsInt();
               }
            }

            for (int var11 = 0; var11 < var5.sliders.length; var11++) {
               String var14 = sliderKeyOf(var11);
               if (var3.has(var14)) {
                  var5.setSlider(var11, var3.get(var14).getAsFloat());
               }
            }

            for (int var12 = 0; var12 < var5.booleans.length; var12++) {
               String var15 = boolKeyOf(var12);
               if (var3.has(var15)) {
                  var5.setBool(var12, var3.get(var15).getAsBoolean());
               }
            }

            var13 = var5;
         }

         return var13;
      } catch (Exception var10) {
         var10.printStackTrace();
         return null;
      }
   }

   private void saveActiveName() {
      try {
         Files.createDirectories(THEME_DIR);
         Files.write(ACTIVE_FILE, this.getActive().name.getBytes(StandardCharsets.UTF_8));
      } catch (IOException var2) {
      }
   }

   private String readActiveName() {
      try {
         if (Files.exists(ACTIVE_FILE)) {
            return new String(Files.readAllBytes(ACTIVE_FILE), StandardCharsets.UTF_8).trim();
         }
      } catch (IOException var2) {
      }

      return null;
   }

   private String uniqueName(String var1, Theme var2) {
      if (var1 == null || var1.isBlank()) {
         var1 = "Theme";
      }

      var1 = var1.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
      if (var1.isEmpty()) {
         var1 = "Theme";
      }

      String var3 = var1;
      int var4 = 1;

      while (this.nameExists(var3, var2)) {
         var3 = var1 + " " + ++var4;
      }

      return var3;
   }

   private boolean nameExists(String var1, Theme var2) {
      return this.themes.stream().anyMatch(var2x -> var2x != var2 && var2x.name.equalsIgnoreCase(var1));
   }

   private static String keyOf(int var0) {
      return switch (var0) {
         case 0 -> "accent";
         case 1 -> "background";
         case 2 -> "outline";
         case 3 -> "text";
         case 4 -> "text2";
         case 5 -> "element";
         case 6 -> "separator";
         case 7 -> "lightbg";
         default -> "c" + var0;
      };
   }

   private static String sliderKeyOf(int var0) {
      return switch (var0) {
         case 0 -> "opacity";
         case 1 -> "blur";
         default -> "s" + var0;
      };
   }

   private static String boolKeyOf(int var0) {
      return switch (var0) {
         case 0 -> "shadow";
         case 1 -> "distortion";
         default -> "b" + var0;
      };
   }

   private static String stripExt(String var0) {
      int var1 = var0.lastIndexOf(46);
      return var1 > 0 ? var0.substring(0, var1) : var0;
   }
}
