package ru.white.alt;

import ru.white.MoluchClient;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.session.Session;
import ru.white.mixin.MinecraftClientAccessor;
import ru.white.utils.ClientPaths;

@Environment(EnvType.CLIENT)
public class AltManager {
   private static final Path FILE = ClientPaths.ALTS_FILE;
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static AltManager instance;
   private final List<AccountData> accounts = new ArrayList<>();
   private String activeName = null;
   private boolean booted = false;
   private static final String[] SYLLABLES = new String[]{
      "an",
      "ar",
      "as",
      "at",
      "en",
      "er",
      "es",
      "et",
      "in",
      "ir",
      "is",
      "it",
      "on",
      "or",
      "os",
      "ot",
      "un",
      "ur",
      "us",
      "ut",
      "al",
      "el",
      "il",
      "ol",
      "ul",
      "ac",
      "ec",
      "ic",
      "oc",
      "uc",
      "ab",
      "eb",
      "ib",
      "ob",
      "ub",
      "ad",
      "ed",
      "id",
      "od",
      "ud",
      "ag",
      "eg",
      "ig",
      "og",
      "ug",
      "ak",
      "ek",
      "ik",
      "ok",
      "uk",
      "am",
      "em",
      "im",
      "om",
      "um",
      "ap",
      "ep",
      "ip",
      "op",
      "up",
      "ax",
      "ex",
      "ix",
      "ox",
      "ux",
      "az",
      "ez",
      "iz",
      "oz",
      "uz",
      "bra",
      "bro",
      "bru",
      "cra",
      "cro",
      "cru",
      "dra",
      "dro",
      "dru",
      "fra",
      "fre",
      "fri",
      "gra",
      "gro",
      "gru",
      "kra",
      "kro",
      "kru",
      "pra",
      "pro",
      "pru",
      "stra",
      "stro",
      "stru",
      "tra",
      "tro",
      "tru"
   };
   private static final String[] ENDINGS = new String[]{
      "x",
      "z",
      "s",
      "r",
      "n",
      "m",
      "k",
      "t",
      "p",
      "l",
      "ar",
      "er",
      "or",
      "ir",
      "ur",
      "ax",
      "ex",
      "ix",
      "ox",
      "ux",
      "az",
      "ez",
      "iz",
      "oz",
      "uz",
      "as",
      "es",
      "is",
      "os",
      "us",
      "an",
      "en",
      "in",
      "on",
      "un",
      "ak",
      "ek",
      "ik",
      "ok",
      "uk",
      "ash",
      "esh",
      "ish",
      "osh",
      "ush",
      "ath",
      "eth",
      "ith",
      "oth",
      "uth"
   };
   private static final String[] NUMBERS = new String[]{
      "0",
      "1",
      "2",
      "3",
      "4",
      "5",
      "6",
      "7",
      "8",
      "9",
      "00",
      "11",
      "22",
      "33",
      "44",
      "55",
      "66",
      "77",
      "88",
      "99",
      "01",
      "10",
      "12",
      "21",
      "23",
      "32",
      "34",
      "43",
      "45",
      "54",
      "56",
      "65",
      "67",
      "76",
      "78",
      "87",
      "89",
      "98",
      "90",
      "09"
   };
   private static final String[] SPECIAL = new String[]{"_", "__", "_x", "x_"};
   private static final String[] PREFIXES = new String[]{
      "xX", "Xx", "xx", "XX", "_", "-", "~", "`", "xX_", "Xx_", "_xX", "_Xx", "XxX", "xXx", "XXx", "xxX", "c", "k", "q", "w", "y", "z", "v", "b", "n", "m"
   };
   private static final Random RANDOM = new Random();

   public static AltManager get() {
      if (instance == null) {
         instance = new AltManager();
         instance.load();
      }

      return instance;
   }

   public List<AccountData> getAccounts() {
      return this.accounts;
   }

   public boolean exists(String var1) {
      return this.accounts.stream().anyMatch(var1x -> var1x.name.equalsIgnoreCase(var1));
   }

   public AccountData add(String var1) {
      var1 = var1 == null ? "" : var1.trim();
      if (!var1.isEmpty() && !this.exists(var1)) {
         AccountData var2 = new AccountData(var1);
         this.accounts.add(var2);
         this.save();
         return var2;
      } else {
         return null;
      }
   }

   public String randomName() {
      return this.randomName("");
   }

   public String randomName(String var1) {
      var1 = var1 == null ? "" : var1.trim();
      if (!var1.isEmpty()) {
         String var2 = this.cleanName(var1);
         if (!var2.isEmpty()) {
            for (int var3 = 0; var3 < 30; var3++) {
               String var4 = this.generateWithBase(var2);
               if (var4.length() >= 3 && var4.length() <= 16 && !this.exists(var4)) {
                  return var4;
               }
            }
         }
      }

      for (int var6 = 0; var6 < 100; var6++) {
         String var7 = this.generateComplexName();
         if (var7.length() >= 3 && var7.length() <= 16 && !this.exists(var7)) {
            return var7;
         }
      }

      return this.generateRandomFallback();
   }

   private String generateComplexName() {
      int var1 = RANDOM.nextInt(12);
      switch (var1) {
         case 0:
            String var18 = SYLLABLES[RANDOM.nextInt(SYLLABLES.length)];
            String var28 = SYLLABLES[RANDOM.nextInt(SYLLABLES.length)];
            String var38 = ENDINGS[RANDOM.nextInt(ENDINGS.length)];
            String var44 = RANDOM.nextBoolean() ? NUMBERS[RANDOM.nextInt(NUMBERS.length)] : "";
            return this.capitalize(this.removeDuplicates(var18 + var28 + var38)) + var44;
         case 1:
            String var17 = SYLLABLES[RANDOM.nextInt(SYLLABLES.length)];
            String var27 = ENDINGS[RANDOM.nextInt(ENDINGS.length)];
            String var37 = NUMBERS[RANDOM.nextInt(NUMBERS.length)];
            return this.capitalize(this.removeDuplicates(var17 + var27)) + var37;
         case 2:
            String var16 = PREFIXES[RANDOM.nextInt(PREFIXES.length)];
            String var26 = SYLLABLES[RANDOM.nextInt(SYLLABLES.length)];
            String var36 = SYLLABLES[RANDOM.nextInt(SYLLABLES.length)];
            String var43 = ENDINGS[RANDOM.nextInt(ENDINGS.length)];
            String var47 = this.removeDuplicates(var26 + var36 + var43);
            return var16 + this.capitalize(var47) + (RANDOM.nextBoolean() ? NUMBERS[RANDOM.nextInt(NUMBERS.length)] : "");
         case 3:
            String var15 = SYLLABLES[RANDOM.nextInt(SYLLABLES.length)];
            String var25 = SPECIAL[RANDOM.nextInt(SPECIAL.length)];
            String var35 = SYLLABLES[RANDOM.nextInt(SYLLABLES.length)];
            return this.capitalize(var15) + var25 + this.capitalize(var35);
         case 4:
            String var14 = SYLLABLES[RANDOM.nextInt(SYLLABLES.length)];
            String var24 = ENDINGS[RANDOM.nextInt(ENDINGS.length)];
            String var34 = RANDOM.nextBoolean() ? NUMBERS[RANDOM.nextInt(NUMBERS.length)] : "";
            return this.capitalize(this.removeDuplicates(var14 + var24)) + var34;
         case 5:
            String var13 = PREFIXES[RANDOM.nextInt(PREFIXES.length)];
            String var23 = SYLLABLES[RANDOM.nextInt(SYLLABLES.length)];
            String var33 = SYLLABLES[RANDOM.nextInt(SYLLABLES.length)];
            String var42 = ENDINGS[RANDOM.nextInt(ENDINGS.length)];
            String var46 = this.removeDuplicates(var23 + var33 + var42);
            return var13 + this.capitalize(var46);
         case 6:
            String var12 = SYLLABLES[RANDOM.nextInt(SYLLABLES.length)];
            String var22 = SYLLABLES[RANDOM.nextInt(SYLLABLES.length)];
            String var32 = ENDINGS[RANDOM.nextInt(ENDINGS.length)];
            String var41 = this.removeDuplicates(var12 + var22 + var32);
            return var41.toUpperCase() + NUMBERS[RANDOM.nextInt(NUMBERS.length)];
         case 7:
            String var11 = SYLLABLES[RANDOM.nextInt(SYLLABLES.length)];
            String var21 = NUMBERS[RANDOM.nextInt(NUMBERS.length)];
            String var31 = SYLLABLES[RANDOM.nextInt(SYLLABLES.length)];
            return this.capitalize(var11) + var21 + this.capitalize(var31);
         case 8:
            String var10 = SYLLABLES[RANDOM.nextInt(SYLLABLES.length)];
            String var20 = SYLLABLES[RANDOM.nextInt(SYLLABLES.length)];
            String var30 = ENDINGS[RANDOM.nextInt(ENDINGS.length)];
            String var40 = this.removeDuplicates(var10 + var20 + var30);
            return "xX_" + this.capitalize(var40) + "_Xx" + (RANDOM.nextBoolean() ? NUMBERS[RANDOM.nextInt(NUMBERS.length)] : "");
         case 9:
            String var9 = SYLLABLES[RANDOM.nextInt(SYLLABLES.length)];
            String var19 = SYLLABLES[RANDOM.nextInt(SYLLABLES.length)];
            String var29 = ENDINGS[RANDOM.nextInt(ENDINGS.length)];
            String var39 = this.removeDuplicates(var9 + var19 + var29);
            StringBuilder var45 = new StringBuilder();

            for (int var7 = 0; var7 < var39.length(); var7++) {
               char var8 = var39.charAt(var7);
               if (var7 % 2 == 0) {
                  var45.append(Character.toUpperCase(var8));
               } else {
                  var45.append(Character.toLowerCase(var8));
               }
            }

            return var45.toString() + (RANDOM.nextBoolean() ? NUMBERS[RANDOM.nextInt(NUMBERS.length)] : "");
         case 10:
         default:
            String var2 = SYLLABLES[RANDOM.nextInt(SYLLABLES.length)];
            String var3 = SYLLABLES[RANDOM.nextInt(SYLLABLES.length)];
            String var4 = ENDINGS[RANDOM.nextInt(ENDINGS.length)];
            String var5 = SPECIAL[RANDOM.nextInt(SPECIAL.length)];
            String var6 = this.removeDuplicates(var2 + var3 + var4);
            return this.capitalize(var6) + var5 + NUMBERS[RANDOM.nextInt(NUMBERS.length)];
      }
   }

   private String generateWithBase(String var1) {
      String var2 = this.cleanName(var1);
      if (var2.isEmpty()) {
         return this.generateComplexName();
      } else {
         int var3 = RANDOM.nextInt(6);
         switch (var3) {
            case 0:
               return this.capitalize(var2) + NUMBERS[RANDOM.nextInt(NUMBERS.length)] + ENDINGS[RANDOM.nextInt(ENDINGS.length)];
            case 1:
               return this.capitalize(var2) + "_" + NUMBERS[RANDOM.nextInt(NUMBERS.length)];
            case 2:
               return PREFIXES[RANDOM.nextInt(PREFIXES.length)] + this.capitalize(var2) + ENDINGS[RANDOM.nextInt(ENDINGS.length)];
            case 3:
               return this.capitalize(var2) + SPECIAL[RANDOM.nextInt(SPECIAL.length)] + SYLLABLES[RANDOM.nextInt(SYLLABLES.length)];
            case 4:
               return this.capitalize(var2) + ENDINGS[RANDOM.nextInt(ENDINGS.length)] + NUMBERS[RANDOM.nextInt(NUMBERS.length)];
            case 5:
            default:
               return this.capitalize(var2) + SYLLABLES[RANDOM.nextInt(SYLLABLES.length)] + NUMBERS[RANDOM.nextInt(NUMBERS.length)];
         }
      }
   }

   private String removeDuplicates(String var1) {
      if (var1.length() < 2) {
         return var1;
      } else {
         StringBuilder var2 = new StringBuilder();
         char var3 = var1.charAt(0);
         var2.append(var3);

         for (int var4 = 1; var4 < var1.length(); var4++) {
            char var5 = var1.charAt(var4);
            if (var5 != var3) {
               var2.append(var5);
               var3 = var5;
            }
         }

         return var2.toString();
      }
   }

   private String capitalize(String var1) {
      return var1 != null && !var1.isEmpty() ? var1.substring(0, 1).toUpperCase() + var1.substring(1).toLowerCase() : var1;
   }

   private String cleanName(String var1) {
      StringBuilder var2 = new StringBuilder();

      for (char var6 : var1.toCharArray()) {
         if (Character.isLetterOrDigit(var6) || var6 == '_' || var6 == '-' || var6 == '.') {
            var2.append(var6);
         }
      }

      if (var2.length() > 14) {
         var2.setLength(14);
      }

      return var2.toString();
   }

   private String generateRandomFallback() {
      String var1 = "abcdefghijklmnopqrstuvwxyz0123456789";
      StringBuilder var2 = new StringBuilder();
      int var3 = 5 + RANDOM.nextInt(8);

      for (int var4 = 0; var4 < var3; var4++) {
         var2.append(var1.charAt(RANDOM.nextInt(var1.length())));
      }

      return var2.toString();
   }

   public void remove(AccountData var1) {
      if (this.accounts.remove(var1)) {
         this.save();
      }
   }

   public void toggleFavorite(AccountData var1) {
      if (var1 != null) {
         var1.favorite = !var1.favorite;
         this.save();
      }
   }

   public List<AccountData> getSorted() {
      ArrayList var1 = new ArrayList();

      for (AccountData var3 : this.accounts) {
         if (var3.favorite) {
            var1.add(var3);
         }
      }

      for (AccountData var5 : this.accounts) {
         if (!var5.favorite) {
            var1.add(var5);
         }
      }

      return var1;
   }

   public void login(AccountData var1) {
      if (var1 != null) {
         this.applySession(var1);
         this.activeName = var1.name;
         this.save();
      }
   }

   private void applySession(AccountData var1) {
      MinecraftClient var2 = MinecraftClient.getInstance();
      if (var2 != null) {
         Session var3 = new Session(var1.name, var1.offlineUuid(), "0", Optional.empty(), Optional.empty());
         ((MinecraftClientAccessor)var2).setSession(var3);
      }
   }

   public void bootstrap() {
      if (!this.booted) {
         MinecraftClient var1 = MinecraftClient.getInstance();
         if (var1 != null && var1.getSession() != null) {
            this.booted = true;
            if (this.activeName != null) {
               for (AccountData var3 : this.accounts) {
                  if (var3.name.equalsIgnoreCase(this.activeName)) {
                     this.applySession(var3);
                     return;
                  }
               }
            }
         }
      }
   }

   public String currentName() {
      return MinecraftClient.getInstance().getSession().getUsername();
   }

   public void save() {
      JsonObject var1 = new JsonObject();
      JsonArray var2 = new JsonArray();

      for (AccountData var4 : this.accounts) {
         JsonObject var5 = new JsonObject();
         var5.addProperty("name", var4.name);
         var5.addProperty("type", var4.type.name());
         var5.addProperty("created", var4.created);
         var5.addProperty("favorite", var4.favorite);
         var2.add(var5);
      }

      var1.add("accounts", var2);
      if (this.activeName != null) {
         var1.addProperty("active", this.activeName);
      }

      try {
         Files.createDirectories(FILE.getParent());

         try (OutputStreamWriter var9 = new OutputStreamWriter(new FileOutputStream(FILE.toFile()), StandardCharsets.UTF_8)) {
            GSON.toJson(var1, var9);
         }
      } catch (Exception ignored) {
      }
   }

   public void load() {
      this.accounts.clear();
      if (Files.exists(FILE)) {
         try {
            try (InputStreamReader var1 = new InputStreamReader(new FileInputStream(FILE.toFile()), StandardCharsets.UTF_8)) {
               JsonObject var2 = JsonParser.parseReader(var1).getAsJsonObject();
               if (var2.has("active")) {
                  this.activeName = var2.get("active").getAsString();
               }

               if (var2.has("accounts")) {
                  for (JsonElement var4 : var2.getAsJsonArray("accounts")) {
                     JsonObject var5 = var4.getAsJsonObject();
                     String var6 = var5.has("name") ? var5.get("name").getAsString() : null;
                     if (var6 != null && !var6.isBlank()) {
                        AccountData.MoluchClient var7 = AccountData.MoluchClient.OFFLINE;
                        if (var5.has("type")) {
                           try {
                              var7 = AccountData.MoluchClient.valueOf(var5.get("type").getAsString());
                           } catch (IllegalArgumentException var12) {
                           }
                        }

                        long var8 = var5.has("created") ? var5.get("created").getAsLong() : System.currentTimeMillis();
                        AccountData var10 = new AccountData(var6, var7, var8);
                        if (var5.has("favorite")) {
                           var10.favorite = var5.get("favorite").getAsBoolean();
                        }

                        this.accounts.add(var10);
                     }
                  }

                  return;
               }
            }
         } catch (Exception var14) {
            var14.printStackTrace();
         }
      }
   }
}

