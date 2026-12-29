package ru.white.utils.math;

import ru.white.MoluchClient;

import dev.redstones.mediaplayerinfo.IMediaSession;
import dev.redstones.mediaplayerinfo.MediaInfo;
import dev.redstones.mediaplayerinfo.MediaPlayerInfo;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(value=EnvType.CLIENT)
public final class MediaHub {
    private static final Object NATIVE_LOCK = new Object();
    private static volatile ru.white.utils.math.MediaHub.MoluchClient current;
    private static ScheduledExecutorService scheduler;
    private static String lastArtworkKey;
    private static byte[] lastArtwork;

    private MediaHub() {
    }

    public static synchronized void ensure() {
        if (scheduler == null || scheduler.isShutdown()) {
            scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
                Thread thread = new Thread(runnable, "white-media-hub");
                thread.setDaemon(true);
                return thread;
            });
            scheduler.scheduleAtFixedRate(MediaHub::poll, 0L, 200L, TimeUnit.MILLISECONDS);
        }
    }

    public static ru.white.utils.math.MediaHub.MoluchClient current() {
        MediaHub.ensure();
        return current;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static List<IMediaSession> sessions() {
        Object object = NATIVE_LOCK;
        synchronized (object) {
            try {
                List<IMediaSession> list = MediaPlayerInfo.Instance.getMediaSessions();
                return list != null ? list : List.of();
            }
            catch (Throwable throwable) {
                return List.of();
            }
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static void runAction(IMediaSession iMediaSession, Consumer<IMediaSession> consumer) {
        if (iMediaSession == null) {
            return;
        }
        Object object = NATIVE_LOCK;
        synchronized (object) {
            try {
                consumer.accept(iMediaSession);
            }
            catch (Throwable throwable) {
                // empty catch block
            }
        }
    }

    private static void poll() {
        try {
            IMediaSession iMediaSession = null;
            for (IMediaSession object2 : MediaHub.sessions()) {
                if (iMediaSession != null && (!object2.getMedia().getPlaying() || iMediaSession.getMedia().getPlaying())) continue;
                iMediaSession = object2;
            }
            if (iMediaSession == null) {
                current = null;
                return;
            }
            MediaInfo mediaInfo = iMediaSession.getMedia();
            String string = mediaInfo.getTitle();
            if (string == null || string.isBlank()) {
                current = null;
                return;
            }
            String string2 = mediaInfo.getArtist() != null ? mediaInfo.getArtist() : "";
            long l = mediaInfo.getPosition();
            long l2 = mediaInfo.getDuration();
            boolean bl = l2 > 0L && l2 < 10000L;
            long l3 = bl ? l * 1000L : l;
            long l4 = bl ? l2 * 1000L : l2;
            String string3 = (string + " - " + string2).toLowerCase();
            if (!string3.equals(lastArtworkKey)) {
                lastArtworkKey = string3;
                lastArtwork = mediaInfo.getArtworkPng() != null ? mediaInfo.getArtworkPng() : new byte[]{};
            }
            current = new ru.white.utils.math.MediaHub.MoluchClient(iMediaSession, iMediaSession.getOwner(), string, string2, lastArtwork, Math.max(0L, l), Math.max(0L, l2), Math.max(0L, l3), Math.max(0L, l4), mediaInfo.getPlaying(), System.currentTimeMillis());
        }
        catch (Throwable throwable) {
            current = null;
        }
    }

    static {
        lastArtworkKey = "";
        lastArtwork = new byte[0];
    }

    @Environment(value=EnvType.CLIENT)
    public record MoluchClient(IMediaSession session, String owner, String title, String artist, byte[] artworkPng, long positionRaw, long durationRaw, long positionMs, long durationMs, boolean playing, long updatedAt) {
        public boolean hasTrack() {
            return this.title != null && !this.title.isBlank();}
    }
}


