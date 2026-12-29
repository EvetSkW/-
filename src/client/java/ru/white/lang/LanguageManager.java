package ru.white.lang;

import ru.white.MoluchClient;
import ru.white.utils.DebugLog;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import ru.white.utils.ClientPaths;

@Environment(EnvType.CLIENT)
public final class LanguageManager {
   private static final Path LANG_FILE = ClientPaths.LANGUAGE_FILE;
   private static final Map<String, String> DICT = LocalizationDictionary.build();
   private static LanguageManager.MoluchClient current = readSavedLanguage();

   private LanguageManager() {
   }

   public static void init() {
      DebugLog.print("Lang: " + DICT.size() + " entries, " + tag());
   }

   public static LanguageManager.MoluchClient getLanguage() {
      return current;
   }

   public static boolean isEnglish() {
      return current == LanguageManager.MoluchClient.ENGLISH;
   }

   public static String tag() {
      return current == LanguageManager.MoluchClient.ENGLISH ? "EN" : "RU";
   }

   public static void setLanguage(LanguageManager.MoluchClient var0) {
      if (var0 != null && var0 != current) {
         current = var0;
         saveLanguage();
      }
   }

   public static void toggle() {
      setLanguage(
              current == LanguageManager.MoluchClient.ENGLISH
                      ? LanguageManager.MoluchClient.RUSSIAN
                      : LanguageManager.MoluchClient.ENGLISH
      );
   }

   public static void reloadDict() {
   }

   public static String tr(String var0) {
      if (var0 != null && current == LanguageManager.MoluchClient.ENGLISH) {
         String var1 = DICT.get(var0);
         return var1 != null ? var1 : var0;
      } else {
         return var0;
      }
   }

   public static String pick(String var0, String var1) {
      return current == LanguageManager.MoluchClient.ENGLISH ? var1 : var0;
   }

   private static LanguageManager.MoluchClient readSavedLanguage() {
      try {
         if (Files.exists(LANG_FILE)) {
            String var0 = Files.readString(LANG_FILE, StandardCharsets.UTF_8).trim();
            if (var0.equalsIgnoreCase("EN") || var0.equalsIgnoreCase("ENGLISH")) {
               return LanguageManager.MoluchClient.ENGLISH;
            }
         }
      } catch (Exception var1) {
      }

      return LanguageManager.MoluchClient.RUSSIAN;
   }

   private static void saveLanguage() {
      try {
         Files.createDirectories(LANG_FILE.getParent());
         Files.writeString(
                 LANG_FILE, current == LanguageManager.MoluchClient.ENGLISH ? "EN" : "RU", StandardCharsets.UTF_8
         );
      } catch (Exception var1) {
      }
   }

   @Environment(EnvType.CLIENT)
   public static enum MoluchClient {
      RUSSIAN,
      ENGLISH;
   }
}