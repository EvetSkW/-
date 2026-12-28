package ru.white.rpc;

import java.io.Serializable;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class LinkEntry implements Serializable {
   private final String url;
   private final String label;

   public String getLabel() {
      return this.label;
   }

   public String getUrl() {
      return this.url;
   }

   public static LinkEntry create(String var0, String var1) {
      var0 = var0.substring(0, Math.min(var0.length(), 31));
      return new LinkEntry(var0, var1);
   }

   protected LinkEntry(String var1, String var2) {
      this.label = var1;
      this.url = var2;
   }
}
