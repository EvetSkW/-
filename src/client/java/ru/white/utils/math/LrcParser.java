package ru.white.utils.math;

import ru.white.manager.event_impl.ChatMessageEntry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class LrcParser {
   private static final Pattern LRC_PATTERN = Pattern.compile("\\[(\\d{2}):(\\d{2})\\.(\\d{2,3})\\](.*)");

   private LrcParser() {
   }

   public static List<ChatMessageEntry> parse(String var0) {
      if (var0 != null && !var0.isBlank()) {
         ArrayList var1 = new ArrayList();
         String[] var2 = var0.split("\\r?\\n");

         for (String var6 : var2) {
            String var7 = var6.trim();
            if (!var7.isEmpty()) {
               Matcher var8 = LRC_PATTERN.matcher(var7);
               if (var8.matches()) {
                  try {
                     long var9 = Long.parseLong(var8.group(1));
                     long var11 = Long.parseLong(var8.group(2));
                     String var13 = var8.group(3);
                     long var14 = Long.parseLong(var13);
                     if (var13.length() == 2) {
                        var14 *= 10L;
                     }

                     long var16 = var9 * 60000L + var11 * 1000L + var14;
                     String var18 = var8.group(4).trim();
                     if (!var18.isEmpty()) {
                        var1.add(new ChatMessageEntry(var16, var18));
                     }
                  } catch (NumberFormatException var19) {
                  }
               }
            }
         }

         Collections.sort(var1);
         return var1;
      } else {
         return Collections.emptyList();
      }
   }
}
