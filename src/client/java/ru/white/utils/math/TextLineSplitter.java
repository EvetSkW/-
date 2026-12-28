package ru.white.utils.math;

import ru.white.manager.event_impl.ChatMessageEntry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class TextLineSplitter {
   private TextLineSplitter() {
   }

   public static List<ChatMessageEntry> splitLongLines(List<ChatMessageEntry> var0) {
      if (var0 != null && !var0.isEmpty()) {
         ArrayList var1 = new ArrayList();

         for (int var2 = 0; var2 < var0.size(); var2++) {
            ChatMessageEntry var3 = (ChatMessageEntry)var0.get(var2);
            long var4 = var2 + 1 < var0.size() ? ((ChatMessageEntry)var0.get(var2 + 1)).timestampMs() : var3.timestampMs() + 4000L;
            long var6 = Math.max(1500L, var4 - var3.timestampMs());
            String var8 = var3.text().trim();
            String[] var9 = var8.split("\\s+");
            if (var9.length <= 4) {
               var1.add(var3);
            } else {
               int var10 = var9.length > 7 ? 3 : 2;
               ArrayList var11 = new ArrayList();
               StringBuilder var12 = new StringBuilder();
               int var13 = 0;

               for (String var17 : var9) {
                  if (var12.length() > 0) {
                     var12.append(" ");
                  }

                  var12.append(var17);
                  if (++var13 >= var10) {
                     var11.add(var12.toString());
                     var12.setLength(0);
                     var13 = 0;
                  }
               }

               if (var12.length() > 0) {
                  if (!var11.isEmpty() && var13 <= 1) {
                     var11.set(var11.size() - 1, (String)var11.get(var11.size() - 1) + " " + var12.toString());
                  } else {
                     var11.add(var12.toString());
                  }
               }

               int var20 = var11.size();
               long var21 = var6 / (long)var20;

               for (int var22 = 0; var22 < var20; var22++) {
                  long var18 = var3.timestampMs() + (long)var22 * var21;
                  var1.add(new ChatMessageEntry(var18, (String)var11.get(var22)));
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
