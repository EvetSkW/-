/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.api.EnvType
 *  net.fabricmc.api.Environment
 */
package ru.white.utils;

import ru.white.MoluchClient;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import ru.white.utils.NeuralNetwork;

@Environment(value=EnvType.CLIENT)
public class NeuroAimModel {
    public static final Path DIR = ClientPaths.NEURO_DIR;
    private static final Path CURRENT_FILE = DIR.resolve("current.txt");
    public static final int INPUTS = 14;
    public static final int HIDDEN = 20;
    public static final int OUTPUTS = 13;
    private static final int MAX_MEMORY = 60000;
    public static final float MAX_YAW_SPEED = 180.0f;
    public static final float MAX_PITCH_SPEED = 120.0f;
    public static final float MAX_PEAK_SPEED = 90.0f;
    public static final float MAX_YAW_SHAKE = 8.0f;
    public static final float MAX_PITCH_SHAKE = 5.0f;
    public static final float MAX_YAW_LEAD = 35.0f;
    public static final float MAX_PITCH_LEAD = 22.0f;
    public static final float MAX_YAW_ACCEL = 35.0f;
    public static final float MAX_PITCH_ACCEL = 22.0f;
    public final String name;
    public NeuralNetwork net;
    public int samples;
    public double loss = -1.0;
    private final List<double[]> memoryX = new ArrayList<double[]>();
    private final List<double[]> memoryY = new ArrayList<double[]>();
    private int replayIndex = -1;
    public static final int STROKE_SIZE = 3;
    private static final int MAX_STROKES = 50000;
    private final List<float[]> strokes = new ArrayList<float[]>();
    private int strokeIndex = -1;
    public static final int TRAJ_SIZE = 5;
    private static final int MAX_TRAJ = 60000;
    private final List<float[]> traj = new ArrayList<float[]>();
    private int trajIndex = -1;

    public NeuroAimModel(String var1) {
        this.name = var1;
        this.net = new NeuralNetwork(14, 20, 13);
    }

    public float[] predict(float var1, float var2) {
        ru.white.utils.NeuroAimModel.MoluchClient var3 = this.predictDetailed(var1, var2);
        return new float[]{var3.yawSpeed, var3.pitchSpeed};
    }

    public ru.white.utils.NeuroAimModel.MoluchClient predictDetailed(float var1, float var2) {
        double[] var3 = NeuroAimModel.defaultFeatures(var1, var2);
        return this.predictDetailed(var3);
    }

    public ru.white.utils.NeuroAimModel.MoluchClient predictDetailed(double[] var1) {
        ru.white.utils.NeuroAimModel.MoluchClient var2 = this.predictFromNetwork(var1);
        ru.white.utils.NeuroAimModel.MoluchClient var3 = this.predictFromMemory(var1);
        return var3 != null ? var3.withSpeed(var2.yawSpeed, var2.pitchSpeed) : var2;
    }

    private ru.white.utils.NeuroAimModel.MoluchClient predictFromNetwork(double[] var1) {
        double[] var2 = this.net.forward(var1);
        float var3 = (float)(var2[0] * 180.0);
        float var4 = (float)(var2[1] * 120.0);
        return var2.length < 13 ? new ru.white.utils.NeuroAimModel.MoluchClient(Math.max(var3, 12.0f), Math.max(var4, 10.0f), 0.5f, 0.5f, 0.5f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 1.0f, 0.0f, false) : new ru.white.utils.NeuroAimModel.MoluchClient(Math.max(var3, 12.0f), Math.max(var4, 10.0f), NeuroAimModel.clamp01((float)var2[2]), NeuroAimModel.clamp01((float)var2[3]), NeuroAimModel.clamp01((float)var2[4]), NeuroAimModel.unitToSigned((float)var2[5]) * 8.0f, NeuroAimModel.unitToSigned((float)var2[6]) * 5.0f, NeuroAimModel.unitToSigned((float)var2[7]) * 35.0f, NeuroAimModel.unitToSigned((float)var2[8]) * 22.0f, NeuroAimModel.unitToSigned((float)var2[9]) * 35.0f, NeuroAimModel.unitToSigned((float)var2[10]) * 22.0f, NeuroAimModel.clamp01((float)var2[11]), NeuroAimModel.clamp01((float)var2[12]), false);
    }

    public void remember(double[][] var1, double[][] var2) {
        for (int var3 = 0; var3 < var1.length && var3 < var2.length; ++var3) {
            if (var1[var3].length != 14 || var2[var3].length != 13) continue;
            if (this.memoryX.size() >= 60000) {
                this.memoryX.remove(0);
                this.memoryY.remove(0);
            }
            this.memoryX.add((double[])var1[var3].clone());
            this.memoryY.add((double[])var2[var3].clone());
        }
    }

    private ru.white.utils.NeuroAimModel.MoluchClient predictFromMemory(double[] var1) {
        if (!this.memoryX.isEmpty() && var1.length == 14) {
            double var2;
            if (this.replayIndex >= 0 && this.replayIndex < this.memoryX.size() && (var2 = NeuroAimModel.sampleDistance(var1, this.memoryX.get(this.replayIndex))) < 8.0) {
                return NeuroAimModel.predictionFromOutput(this.memoryY.get(this.replayIndex++));
            }
            double var9 = Double.MAX_VALUE;
            double[] var4 = null;
            int var5 = -1;
            for (int var6 = 0; var6 < this.memoryX.size(); ++var6) {
                double var7 = NeuroAimModel.sampleDistance(var1, this.memoryX.get(var6));
                if (!(var7 < var9)) continue;
                var9 = var7;
                var4 = this.memoryY.get(var6);
                var5 = var6;
            }
            this.replayIndex = var5 >= 0 ? var5 + 1 : -1;
            return var4 == null ? null : NeuroAimModel.predictionFromOutput(var4);
        }
        return null;
    }

    private static double sampleDistance(double[] var0, double[] var1) {
        double var2 = 0.0;
        for (int var4 = 0; var4 < 14; ++var4) {
            double var5 = switch (var4) {
                case 0, 1, 2, 3 -> 3.0;
                case 4, 5, 6, 7 -> 2.4;
                case 8, 9, 10 -> 1.8;
                default -> 1.0;
                case 12, 13 -> 1.5;
            };
            double var7 = var0[var4] - var1[var4];
            var2 += var7 * var7 * var5;
        }
        return var2;
    }

    private static ru.white.utils.NeuroAimModel.MoluchClient predictionFromOutput(double[] var0) {
        return new ru.white.utils.NeuroAimModel.MoluchClient(Math.max((float)var0[0] * 180.0f, 12.0f), Math.max((float)var0[1] * 120.0f, 10.0f), NeuroAimModel.clamp01((float)var0[2]), NeuroAimModel.clamp01((float)var0[3]), NeuroAimModel.clamp01((float)var0[4]), NeuroAimModel.unitToSigned((float)var0[5]) * 8.0f, NeuroAimModel.unitToSigned((float)var0[6]) * 5.0f, NeuroAimModel.unitToSigned((float)var0[7]) * 35.0f, NeuroAimModel.unitToSigned((float)var0[8]) * 22.0f, NeuroAimModel.unitToSigned((float)var0[9]) * 35.0f, NeuroAimModel.unitToSigned((float)var0[10]) * 22.0f, var0.length > 11 ? NeuroAimModel.clamp01((float)var0[11]) : 1.0f, var0.length > 12 ? NeuroAimModel.clamp01((float)var0[12]) : 0.0f, true);
    }

    public static double[] defaultFeatures(float var0, float var1) {
        return NeuroAimModel.features(var0, var1, 0.0f, 0.0f, 0.0f, 0.0f, 0.5f, 0.5f, 0.5f, 0.0f, 1.0f, 0.0f);
    }

    public static double[] features(float var0, float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, float var10, float var11) {
        return new double[]{Math.min((double)Math.abs(var0) / 180.0, 1.0), Math.min((double)Math.abs(var1) / 90.0, 1.0), NeuroAimModel.signedToUnit(var0, 180.0f), NeuroAimModel.signedToUnit(var1, 90.0f), NeuroAimModel.signedToUnit(var2, 35.0f), NeuroAimModel.signedToUnit(var3, 22.0f), NeuroAimModel.signedToUnit(var2 - var4, 35.0f), NeuroAimModel.signedToUnit(var3 - var5, 22.0f), NeuroAimModel.clamp01(var6), NeuroAimModel.clamp01(var7), NeuroAimModel.clamp01(var8), Math.min((double)Math.max(var9, 0.0f) / 8.0, 1.0), NeuroAimModel.clamp01(var10), NeuroAimModel.clamp01(var11)};
    }

    public void addStrokes(List<float[]> var1) {
        for (float[] var3 : var1) {
            if (var3.length != 3) continue;
            if (this.strokes.size() >= 50000) {
                this.strokes.remove(0);
            }
            this.strokes.add((float[])var3.clone());
        }
    }

    public int strokeCount() {
        return this.strokes.size();
    }

    public float[] nextJitter(float var1) {
        float[] var2;
        if (this.strokes.isEmpty()) {
            return new float[]{0.0f, 0.0f};
        }
        if (this.strokeIndex >= 0 && this.strokeIndex < this.strokes.size() && Math.abs((var2 = this.strokes.get(this.strokeIndex))[2] - var1) <= NeuroAimModel.speedTolerance(var1)) {
            ++this.strokeIndex;
            return new float[]{var2[0], var2[1]};
        }
        int var8 = 0;
        float var3 = Float.MAX_VALUE;
        int var4 = ThreadLocalRandom.current().nextInt(this.strokes.size());
        for (int var5 = 0; var5 < this.strokes.size(); ++var5) {
            int var6 = (var4 + var5) % this.strokes.size();
            float var7 = Math.abs(this.strokes.get(var6)[2] - var1);
            if (var7 < var3) {
                var3 = var7;
                var8 = var6;
            }
            if (!(var7 <= NeuroAimModel.speedTolerance(var1) * 0.25f)) continue;
            var8 = var6;
            break;
        }
        this.strokeIndex = var8 + 1;
        float[] var9 = this.strokes.get(var8);
        return new float[]{var9[0], var9[1]};
    }

    private static float speedTolerance(float var0) {
        return Math.max(3.0f, var0 * 0.6f);
    }

    public void addTrajectory(List<float[]> var1) {
        for (float[] var3 : var1) {
            if (var3.length != 5) continue;
            if (this.traj.size() >= 60000) {
                this.traj.remove(0);
            }
            this.traj.add((float[])var3.clone());
        }
    }

    public int trajCount() {
        return this.traj.size();
    }

    public void resetReplay() {
        this.replayIndex = -1;
        this.strokeIndex = -1;
        this.trajIndex = -1;
    }

    public float[] nextMove(float var1, float var2, float var3) {
        float[] var4;
        if (this.traj.isEmpty()) {
            return null;
        }
        if (this.trajIndex >= 0 && this.trajIndex < this.traj.size() && (var4 = this.traj.get(this.trajIndex))[4] >= 0.0f && NeuroAimModel.trajDistance(var4, var1, var2, var3) <= NeuroAimModel.followTolerance(var1, var2)) {
            ++this.trajIndex;
            return NeuroAimModel.scaledMove(var4, var1, var2);
        }
        int var9 = -1;
        float var5 = Float.MAX_VALUE;
        for (int var6 = 0; var6 < this.traj.size(); ++var6) {
            float[] var7 = this.traj.get(var6);
            if (var7[4] < 0.0f) continue;
            float var8 = NeuroAimModel.trajDistance(var7, var1, var2, var3);
            if (var8 < var5) {
                var5 = var8;
                var9 = var6;
            }
            if (!(var8 <= NeuroAimModel.followTolerance(var1, var2) * 0.2f)) continue;
            var9 = var6;
            break;
        }
        if (var9 >= 0 && !(var5 > NeuroAimModel.followTolerance(var1, var2) * 4.0f)) {
            this.trajIndex = var9 + 1;
            return NeuroAimModel.scaledMove(this.traj.get(var9), var1, var2);
        }
        this.trajIndex = -1;
        return null;
    }

    private static float[] scaledMove(float[] var0, float var1, float var2) {
        float var3 = (float)Math.hypot(var0[0], var0[1]);
        float var4 = (float)Math.hypot(var1, var2);
        float var5 = var3 < 1.0f ? 1.0f : NeuroAimModel.clamp(var4 / var3, 0.5f, 2.0f);
        return new float[]{var0[2] * var5, var0[3] * var5};
    }

    private static float trajDistance(float[] var0, float var1, float var2, float var3) {
        float var4 = var0[0] - var1;
        float var5 = var0[1] - var2;
        float var6 = (Math.min(var0[4], 40.0f) - Math.min(var3, 40.0f)) * 1.2f;
        return var4 * var4 + var5 * var5 + var6 * var6;
    }

    private static float followTolerance(float var0, float var1) {
        float var2 = (float)Math.hypot(var0, var1);
        float var3 = 6.0f + var2 * 0.35f;
        return var3 * var3;
    }

    public void ensureModernShape() {
        if (this.net.in != 14 || this.net.out != 13) {
            this.net = new NeuralNetwork(14, 20, 13);
            this.samples = 0;
            this.loss = -1.0;
            this.memoryX.clear();
            this.memoryY.clear();
        }
    }

    public static double signedToUnit(float var0, float var1) {
        return var1 <= 0.0f ? 0.5 : (double)((NeuroAimModel.clamp(var0 / var1, -1.0f, 1.0f) + 1.0f) * 0.5f);
    }

    private static float unitToSigned(float var0) {
        return NeuroAimModel.clamp01(var0) * 2.0f - 1.0f;
    }

    private static float clamp01(float var0) {
        return NeuroAimModel.clamp(var0, 0.0f, 1.0f);
    }

    private static float clamp(float var0, float var1, float var2) {
        return var0 < var1 ? var1 : Math.min(var0, var2);
    }

    public void save() {
        try {
            Files.createDirectories(DIR, new FileAttribute[0]);
            String var1 = this.samples + " " + this.loss + "\n" + this.net.serialize() + this.serializeMemory() + this.serializeStrokes() + this.serializeTrajectory();
            Files.writeString(this.file(), (CharSequence)var1, StandardCharsets.UTF_8, new OpenOption[0]);
        }
        catch (Exception exception) {
            // empty catch block
        }
    }

    private String serializeStrokes() {
        StringBuilder var1 = new StringBuilder();
        var1.append("STROKES ").append(this.strokes.size()).append('\n');
        for (float[] var3 : this.strokes) {
            var1.append(var3[0]).append(' ').append(var3[1]).append(' ').append(var3[2]).append('\n');
        }
        return var1.toString();
    }

    private String serializeTrajectory() {
        StringBuilder var1 = new StringBuilder();
        var1.append("TRAJ ").append(this.traj.size()).append('\n');
        for (float[] var3 : this.traj) {
            var1.append(var3[0]).append(' ').append(var3[1]).append(' ').append(var3[2]).append(' ').append(var3[3]).append(' ').append(var3[4]).append('\n');
        }
        return var1.toString();
    }

    private String serializeMemory() {
        StringBuilder var1 = new StringBuilder();
        var1.append("MEMORY ").append(this.memoryX.size()).append('\n');
        for (int var2 = 0; var2 < this.memoryX.size(); ++var2) {
            for (double var6 : this.memoryX.get(var2)) {
                var1.append(var6).append(' ');
            }
            var1.append("| ");
            for (double var11 : this.memoryY.get(var2)) {
                var1.append(var11).append(' ');
            }
            var1.append('\n');
        }
        return var1.toString();
    }

    public Path file() {
        return DIR.resolve(this.name + ".neuro");
    }

    public static void saveCurrentName(String var0) {
        try {
            Files.createDirectories(DIR, new FileAttribute[0]);
            if (var0 != null && !var0.isBlank()) {
                Files.writeString(CURRENT_FILE, (CharSequence)var0, StandardCharsets.UTF_8, new OpenOption[0]);
            } else {
                Files.deleteIfExists(CURRENT_FILE);
            }
        }
        catch (Exception exception) {
            // empty catch block
        }
    }

    public static String loadCurrentName() {
        try {
            if (!Files.exists(CURRENT_FILE, new LinkOption[0])) {
                return null;
            }
            String var0 = Files.readString(CURRENT_FILE, StandardCharsets.UTF_8).trim();
            return var0.isEmpty() ? null : var0;
        }
        catch (Exception var1) {
            return null;
        }
    }

    public static NeuroAimModel load(String var0) {
        try {
            Path var1 = DIR.resolve(var0 + ".neuro");
            if (!Files.exists(var1, new LinkOption[0])) {
                return null;
            }
            String var2 = Files.readString(var1, StandardCharsets.UTF_8);
            int var3 = var2.indexOf(10);
            String var4 = var2.substring(0, var3).trim();
            String[] var5 = var4.split("\\s+");
            NeuroAimModel var6 = new NeuroAimModel(var0);
            var6.samples = Integer.parseInt(var5[0]);
            var6.loss = Double.parseDouble(var5[1]);
            var6.net = NeuralNetwork.deserialize(var2.substring(var3 + 1));
            var6.loadMemory(var2.substring(var3 + 1));
            var6.loadStrokes(var2.substring(var3 + 1));
            var6.loadTrajectory(var2.substring(var3 + 1));
            return var6;
        }
        catch (Exception var7) {
            return null;
        }
    }

    private void loadMemory(String var1) {
        String[] var2 = var1.split("\n");
        int var3 = -1;
        for (int var4 = 0; var4 < var2.length; ++var4) {
            if (!var2[var4].startsWith("MEMORY ")) continue;
            var3 = var4 + 1;
            break;
        }
        if (var3 >= 0) {
            this.memoryX.clear();
            this.memoryY.clear();
            for (int var9 = var3; var9 < var2.length && this.memoryX.size() < 60000; ++var9) {
                String var5 = var2[var9].trim();
                if (var5.isEmpty()) continue;
                if (var5.startsWith("STROKES ")) break;
                int var6 = var5.indexOf(124);
                if (var6 < 0) continue;
                double[] var7 = NeuroAimModel.parseVector(var5.substring(0, var6), 14);
                double[] var8 = NeuroAimModel.parseVector(var5.substring(var6 + 1), 13);
                if (var7 == null || var8 == null) continue;
                this.memoryX.add(var7);
                this.memoryY.add(var8);
            }
        }
    }

    private void loadStrokes(String var1) {
        String[] var2 = var1.split("\n");
        int var3 = -1;
        for (int var4 = 0; var4 < var2.length; ++var4) {
            if (!var2[var4].startsWith("STROKES ")) continue;
            var3 = var4 + 1;
            break;
        }
        if (var3 >= 0) {
            this.strokes.clear();
            for (int var9 = var3; var9 < var2.length && this.strokes.size() < 50000; ++var9) {
                String var5 = var2[var9].trim();
                if (var5.isEmpty()) continue;
                if (var5.startsWith("TRAJ ")) break;
                String[] var6 = var5.split("\\s+");
                if (var6.length < 3) continue;
                try {
                    this.strokes.add(new float[]{Float.parseFloat(var6[0]), Float.parseFloat(var6[1]), Float.parseFloat(var6[2])});
                    continue;
                }
                catch (Exception exception) {
                    // empty catch block
                }
            }
        }
    }

    private void loadTrajectory(String var1) {
        String[] var2 = var1.split("\n");
        int var3 = -1;
        for (int var4 = 0; var4 < var2.length; ++var4) {
            if (!var2[var4].startsWith("TRAJ ")) continue;
            var3 = var4 + 1;
            break;
        }
        if (var3 >= 0) {
            this.traj.clear();
            for (int var9 = var3; var9 < var2.length && this.traj.size() < 60000; ++var9) {
                String[] var6;
                String var5 = var2[var9].trim();
                if (var5.isEmpty() || (var6 = var5.split("\\s+")).length < 5) continue;
                try {
                    this.traj.add(new float[]{Float.parseFloat(var6[0]), Float.parseFloat(var6[1]), Float.parseFloat(var6[2]), Float.parseFloat(var6[3]), Float.parseFloat(var6[4])});
                    continue;
                }
                catch (Exception exception) {
                    // empty catch block
                }
            }
        }
    }

    private static double[] parseVector(String var0, int var1) {
        String[] var2 = var0.trim().split("\\s+");
        if (var2.length < var1) {
            return null;
        }
        double[] var3 = new double[var1];
        try {
            for (int var4 = 0; var4 < var1; ++var4) {
                var3[var4] = Double.parseDouble(var2[var4]);
            }
            return var3;
        }
        catch (Exception var5) {
            return null;
        }
    }

    @Environment(value=EnvType.CLIENT)
    public static class MoluchClient {
        public final float yawSpeed;
        public final float pitchSpeed;
        public final float hitX;
        public final float hitY;
        public final float hitZ;
        public final float yawShake;
        public final float pitchShake;
        public final float yawLead;
        public final float pitchLead;
        public final float yawAccel;
        public final float pitchAccel;
        public final float smoothness;
        public final float peak;
        public final boolean remembered;

        public MoluchClient(float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, float var10, float var11) {
            this(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11, 1.0f, 0.0f, false);
        }

        public MoluchClient(float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, float var10, float var11, float var12, float var13, boolean var14) {
            this.yawSpeed = var1;
            this.pitchSpeed = var2;
            this.hitX = var3;
            this.hitY = var4;
            this.hitZ = var5;
            this.yawShake = var6;
            this.pitchShake = var7;
            this.yawLead = var8;
            this.pitchLead = var9;
            this.yawAccel = var10;
            this.pitchAccel = var11;
            this.smoothness = var12;
            this.peak = var13;
            this.remembered = var14;
        }

        public ru.white.utils.NeuroAimModel.MoluchClient withSpeed(float var1, float var2) {
            return new ru.white.utils.NeuroAimModel.MoluchClient(var1, var2, this.hitX, this.hitY, this.hitZ, this.yawShake, this.pitchShake, this.yawLead, this.pitchLead, this.yawAccel, this.pitchAccel, this.smoothness, this.peak, this.remembered);
        }
    }
}
