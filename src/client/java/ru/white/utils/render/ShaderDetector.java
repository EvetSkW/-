package ru.white.utils.render;

import java.lang.reflect.Method;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;

@Environment(EnvType.CLIENT)
public final class ShaderDetector {
   private static boolean checked = false;
   private static boolean present = false;
   private static Object apiInstance;
   private static Method isShaderPackInUseMethod;

   private ShaderDetector() {
   }

   private static void init() {
      if (!checked) {
         checked = true;
         boolean var0 = FabricLoader.getInstance().isModLoaded("iris") || FabricLoader.getInstance().isModLoaded("oculus");
         if (var0) {
            String[] var1 = new String[]{"net.irisshaders.iris.api.v0.IrisApi", "net.coderbot.iris.api.v0.IrisApi"};

            for (String var5 : var1) {
               try {
                  Class var6 = Class.forName(var5);
                  Method var7 = var6.getMethod("getInstance");
                  apiInstance = var7.invoke(null);
                  isShaderPackInUseMethod = var6.getMethod("isShaderPackInUse");
                  present = true;
                  return;
               } catch (Throwable var8) {
               }
            }
         }
      }
   }

   public static boolean shadersActive() {
      init();
      if (!present) {
         return false;
      } else {
         try {
            Object var0 = isShaderPackInUseMethod.invoke(apiInstance);
            return var0 instanceof Boolean && (Boolean)var0;
         } catch (Throwable var1) {
            return false;
         }
      }
   }
}
