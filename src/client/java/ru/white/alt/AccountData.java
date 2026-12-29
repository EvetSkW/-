package ru.white.alt;

import ru.white.MoluchClient;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class AccountData {
   public String name;
   public AccountData.MoluchClient type;
   public long created;
   public boolean favorite;

   public AccountData(String var1, AccountData.MoluchClient var2, long var3) {
      this.name = var1;
      this.type = var2;
      this.created = var3;
   }

   public AccountData(String var1) {
      this(var1, AccountData.MoluchClient.OFFLINE, System.currentTimeMillis());
   }

   public UUID offlineUuid() {
      return UUID.nameUUIDFromBytes(("OfflinePlayer:" + this.name).getBytes(StandardCharsets.UTF_8));
   }

   public String headUrl() {
      return "" + this.name + "/64.png";
   }

   @Environment(EnvType.CLIENT)
   public static enum MoluchClient {
      OFFLINE;
   }
}

