package ru.white.utils.render;

import com.mojang.renderpearl.api.pipeline.ShaderType;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

@Environment(EnvType.CLIENT)
public final class ShaderSourceLoader {
   private static final byte[] KEY = "Nightix//shader-veil//2026".getBytes(StandardCharsets.UTF_8);
   private static final String NAMESPACE = "client";
   private static final String INCLUDE_DIR = "shaders/include/";

   private ShaderSourceLoader() {
   }

   public static String getSource(Identifier var0, ShaderType var1) {
      if (var0 != null && "client".equals(var0.getNamespace())) {
         String var2 = var1 == ShaderType.VERTEX ? "vsh" : "fsh";
         String var3 = var0.getPath() + "|" + var2;
         String var4 = ShaderSourceRegistry.SOURCES.get(var3);
         if (var4 == null) {
            return null;
         } else {
            String var5 = decrypt(var4);
            Identifier var6 = Identifier.fromNamespaceAndPath(var0.getNamespace(), "shaders/" + var0.getPath() + "." + var2);
            String var7 = resolveImports(var5, var6, new HashSet<>());
            return compatibility(dedupeVersion(var7));
         }
      } else {
         return null;
      }
   }

   private static String dedupeVersion(String var0) {
      StringBuilder var1 = new StringBuilder(var0.length());
      boolean var2 = false;

      for (String var6 : var0.split("\n", -1)) {
         if (var6.trim().startsWith("#version")) {
            if (var2) {
               continue;
            }

            var2 = true;
         }

         var1.append(var6).append('\n');
      }

      return var1.toString();
   }

   private static String compatibility(String source) {
      String normalized = source.replace("\r\n", "\n").replace('\r', '\n');
      normalized = normalized.replace("#version 150", "#version 330");
      normalized = normalized.replace("#version 410 core", "#version 330");
      normalized = normalized.replace("#moj_import", "#include");
      normalized = normalized.replace("gl_VertexID", "gl_VertexIndex");
      normalized = normalized.replace("gl_Position = vec4(ndcPos, -1.0, 1.0);", "gl_Position = vec4(ndcPos, 0.0, 1.0);");
      normalized = normalized.replace("sampler2D sampler", "sampler2D samplerValue");
      normalized = normalized.replace("texture(sampler,", "texture(samplerValue,");
      normalized = normalized.replace("vec4 chars[1024];", "vec4 chars[1020];");
      if (!normalized.contains("#version")) {
         normalized = "#version 330\n" + normalized;
      }
      if (!normalized.contains("#extension GL_ARB_separate_shader_objects")) {
         normalized = normalized.replace("#version 330", "#version 330\n#extension GL_ARB_separate_shader_objects : require");
      }
      StringBuilder result = new StringBuilder(normalized.length() + 256);
      int inputLocation = 0;
      int outputLocation = 0;
      for (String line : normalized.split("\n", -1)) {
         if (line.startsWith("in ") || line.startsWith("out ")) {
            boolean input = line.startsWith("in ");
            int location = input ? inputLocation : outputLocation;
            result.append("layout(location = ").append(location).append(") ").append(line).append('\n');
            int count = locationCount(line);
            if (input) {
               inputLocation += count;
            } else {
               outputLocation += count;
            }
         } else {
            result.append(line).append('\n');
         }
      }
      return result.toString();
   }

   private static int locationCount(String line) {
      int open = line.indexOf('[');
      int close = line.indexOf(']', open + 1);
      if (open >= 0 && close > open) {
         try {
            return Math.max(1, Integer.parseInt(line.substring(open + 1, close).trim()));
         } catch (NumberFormatException ignored) {
            return 1;
         }
      }
      return 1;
   }

   private static String decrypt(String var0) {
      byte[] var1 = Base64.getDecoder().decode(var0);
      byte[] var2 = new byte[var1.length];

      for (int var3 = 0; var3 < var1.length; var3++) {
         var2[var3] = (byte)(var1[var3] ^ KEY[var3 % KEY.length]);
      }

      return new String(var2, StandardCharsets.UTF_8);
   }

   private static String resolveImports(String var0, Identifier var1, Set<String> var2) {
      StringBuilder var3 = new StringBuilder(var0.length() + 256);

      for (String var7 : var0.split("\n", -1)) {
         String var8 = var7.trim();
         if (var8.startsWith("#moj_import")) {
            Identifier var9 = parseImport(var8, var1);
            if (var9 != null) {
               if (var2.add(var9.toString())) {
                  String var10 = readResource(var9);
                  if (var10 != null) {
                     var3.append(resolveImports(var10, var9, var2));
                     if (var3.length() > 0 && var3.charAt(var3.length() - 1) != '\n') {
                        var3.append('\n');
                     }
                  }
               }
               continue;
            }
         }

         var3.append(var7).append('\n');
      }

      return var3.toString();
   }

   private static Identifier parseImport(String var0, Identifier var1) {
      int var2 = var0.indexOf(60);
      int var3 = var0.indexOf(62);
      if (var2 >= 0 && var3 > var2) {
         String var10 = var0.substring(var2 + 1, var3).trim();
         Identifier var11 = Identifier.parse(var10);
         return Identifier.fromNamespaceAndPath(var11.getNamespace(), "shaders/include/" + var11.getPath());
      } else {
         int var4 = var0.indexOf(34);
         int var5 = var0.lastIndexOf(34);
         if (var4 >= 0 && var5 > var4) {
            String var6 = var0.substring(var4 + 1, var5).trim();
            String var7 = var1.getPath();
            int var8 = var7.lastIndexOf(47);
            String var9 = var8 >= 0 ? var7.substring(0, var8 + 1) : "";
            return Identifier.fromNamespaceAndPath(var1.getNamespace(), var9 + var6);
         } else {
            return null;
         }
      }
   }

   private static String readResource(Identifier var0) {
      try {
         Minecraft var1 = Minecraft.getInstance();
         if (var1 == null) {
            return null;
         } else {
            ResourceManager var2 = var1.getResourceManager();
            if (var2 == null) {
               return null;
            } else {
               Optional var3 = var2.getResource(var0);
               if (var3.isEmpty()) {
                  return null;
               } else {
                  String var5;
                  try (InputStream var4 = ((Resource)var3.get()).open()) {
                     var5 = new String(var4.readAllBytes(), StandardCharsets.UTF_8);
                  }

                  return var5;
               }
            }
         }
      } catch (Exception var9) {
         return null;
      }
   }
}
