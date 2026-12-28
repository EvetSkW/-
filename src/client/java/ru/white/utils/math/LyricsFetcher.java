package ru.white.utils.math;

import ru.white.manager.event_impl.ChatMessageEntry;
import ru.white.module.impl.render.KineticLyrics;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class LyricsFetcher {
   private static final String API_GET = "";
   private static final String API_SEARCH = "";
   private static final Map<String, List<ChatMessageEntry>> LYRICS_CACHE = new ConcurrentHashMap<>();
   private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(12L)).followRedirects(Redirect.NORMAL).build();

   private LyricsFetcher() {
   }

   public static CompletableFuture<List<ChatMessageEntry>> fetchLyricsAsync(String var0, String var1, boolean var2) {
      if (var0 != null && !var0.isBlank()) {
         String var3 = (var0.trim() + " - " + (var1 != null ? var1.trim() : "")).toLowerCase();
         if (LYRICS_CACHE.containsKey(var3)) {
            if (var2) {
               System.out.printf("[KineticLyrics] Взято из кэша: %s (%d строк)%n", var3, LYRICS_CACHE.get(var3).size());
            }

            return CompletableFuture.completedFuture(LYRICS_CACHE.get(var3));
         } else {
            return CompletableFuture.supplyAsync(() -> {
               List var4 = tryFetchGet(var0, var1, var2);
               if (!var4.isEmpty()) {
                  LYRICS_CACHE.put(var3, var4);
                  return var4;
               } else {
                  var4 = tryFetchSearch(var0, var1, var2);
                  if (!var4.isEmpty()) {
                     LYRICS_CACHE.put(var3, var4);
                     return var4;
                  } else {
                     return Collections.emptyList();
                  }
               }
            });
         }
      } else {
         return CompletableFuture.completedFuture(Collections.emptyList());
      }
   }

   private static List<ChatMessageEntry> tryFetchGet(String var0, String var1, boolean var2) {
      String var3 = cleanTrackName(var0);
      String var4 = var1 != null ? var1.trim() : "";
      String var5 = String.format(
         "?track_name=%s&artist_name=%s", URLEncoder.encode(var3, StandardCharsets.UTF_8), URLEncoder.encode(var4, StandardCharsets.UTF_8)
      );
      return executeRequest("" + var5, var2);
   }

   private static List<ChatMessageEntry> tryFetchSearch(String var0, String var1, boolean var2) {
      String var3 = cleanTrackName(var0);
      String var4 = var1 != null ? var1.trim() : "";
      String var5 = (var3 + " " + var4).trim();
      String var6 = "?q=" + URLEncoder.encode(var5, StandardCharsets.UTF_8);

      try {
         HttpRequest var7 = HttpRequest.newBuilder()
            .uri(URI.create("" + var6))
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
            .timeout(Duration.ofSeconds(14L))
            .GET()
            .build();
         HttpResponse var8 = HTTP_CLIENT.send(var7, BodyHandlers.ofString());
         if (var8.statusCode() == 200) {
            for (JsonElement var11 : JsonParser.parseString((String)var8.body()).getAsJsonArray()) {
               if (var11.isJsonObject()) {
                  JsonObject var12 = var11.getAsJsonObject();
                  if (var12.has("syncedLyrics") && !var12.get("syncedLyrics").isJsonNull()) {
                     String var13 = var12.get("syncedLyrics").getAsString();
                     List var14 = LrcParser.parse(var13);
                     if (!var14.isEmpty()) {
                        if (var2) {
                           System.out.println("[KineticLyrics] Найден текст через Search Fallback!");
                        }

                        return var14;
                     }
                  }
               }
            }
         }
      } catch (Exception var15) {
         if (var2) {
            System.err.println("[KineticLyrics/Debug] Search Fallback Exception: " + var15.getMessage());
         }
      }

      return Collections.emptyList();
   }

   private static List<ChatMessageEntry> executeRequest(String var0, boolean var1) {
      for (int var2 = 1; var2 <= 2; var2++) {
         try {
            HttpRequest var3 = HttpRequest.newBuilder()
               .uri(URI.create(var0))
               .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
               .timeout(Duration.ofSeconds(14L))
               .GET()
               .build();
            HttpResponse var4 = HTTP_CLIENT.send(var3, BodyHandlers.ofString());
            if (var4.statusCode() == 200) {
               JsonObject var5 = JsonParser.parseString((String)var4.body()).getAsJsonObject();
               if (var5.has("syncedLyrics") && !var5.get("syncedLyrics").isJsonNull()) {
                  String var6 = var5.get("syncedLyrics").getAsString();
                  return LrcParser.parse(var6);
               }
            }
         } catch (Exception var8) {
            if (var1) {
               System.err.printf("[KineticLyrics/Debug] Попытка %d не удалась: %s%n", var2, var8.getMessage());
            }

            if (var2 < 2) {
               try {
                  Thread.sleep(400L);
               } catch (InterruptedException var7) {
               }
            }
         }
      }

      return Collections.emptyList();
   }

   private static String cleanTrackName(String var0) {
      return var0 == null ? "" : var0.replaceAll("\\(.*?\\)", "").replaceAll("\\[.*?\\]", "").trim();
   }
}
