package ru.white.utils.math;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class EncodingRepairer {
   private EncodingRepairer() {
   }

   public static String repair(String var0) {
      if (var0 != null && var0.matches(".*Р.{0,2}[РС].*")) {
         try {
            return new String(var0.getBytes(Charset.forName("windows-1251")), StandardCharsets.UTF_8);
         } catch (Exception var2) {
            return var0;
         }
      } else {
         return var0;
      }
   }
}
