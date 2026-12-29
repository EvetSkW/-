package ru.white.friend;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.EmptyBaseEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import ru.white.utils.ClientPaths;

@Environment(EnvType.CLIENT)
public class FriendManager {
   private static final Path FILE = ClientPaths.FRIENDS_FILE;
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private final Set<String> friends = new HashSet<>();

   public void init() {
      this.load();
      MoluchClient.eventHandler().subscribe(this);
   }

   @PriorityAnnotation
   public void onWorldLoad(EmptyBaseEvent var1) {
      this.load();
   }

   public boolean add(String var1) {
      var1 = this.normalize(var1);
      if (var1.isBlank()) {
         return false;
      } else {
         boolean var2 = this.friends.add(var1);
         if (var2) {
            this.save();
         }

         return var2;
      }
   }

   public boolean remove(String var1) {
      boolean var2 = this.friends.remove(this.normalize(var1));
      if (var2) {
         this.save();
      }

      return var2;
   }

   public boolean isFriend(String var1) {
      return var1 != null && this.friends.contains(this.normalize(var1));
   }

   private String normalize(String var1) {
      return var1 == null ? "" : var1.trim().toLowerCase(Locale.ROOT);
   }

   public Set<String> getFriends() {
      return Collections.unmodifiableSet(this.friends);
   }

   private void save() {
      JsonArray var1 = new JsonArray();
      this.friends.forEach(var1::add);

      try {
         Files.createDirectories(FILE.getParent());

         try (OutputStreamWriter var2 = new OutputStreamWriter(new FileOutputStream(FILE.toFile()), StandardCharsets.UTF_8)) {
            GSON.toJson(var1, var2);
         }
      } catch (Exception ignored) {
      }
   }

   private void load() {
      if (Files.exists(FILE)) {
         try (InputStreamReader var1 = new InputStreamReader(new FileInputStream(FILE.toFile()), StandardCharsets.UTF_8)) {
            JsonArray var2 = JsonParser.parseReader(var1).getAsJsonArray();
            this.friends.clear();
            var2.forEach(var1x -> this.friends.add(var1x.getAsString().toLowerCase()));
         } catch (Exception ignored) {
         }
      }
   }
}