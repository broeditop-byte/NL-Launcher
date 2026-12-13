package org.levimc.launcher.util;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.LinkedHashMap;
import java.util.Map;

public final class NLOptimizer {
    private NLOptimizer() {}

    public static void optimizeBeforeLaunch(Context context) {
        if (context == null) return;
        try {
            // 1. Force External storage so imported Worlds, Resource Packs, Behavior Packs & Skins show up
            SharedPreferences mcPrefs = context.getSharedPreferences("com.mojang.minecraftpe_preferences", Context.MODE_PRIVATE);
            if (mcPrefs.getInt("storageType", -1) != 1) {
                mcPrefs.edit().putInt("storageType", 1).apply();
            }
        } catch (Throwable ignored) {}

        try {
            // 2. Ensure games/com.mojang folders exist & patch options.txt for smooth 60+ FPS
            File extRoot = context.getExternalFilesDir(null);
            if (extRoot != null) {
                ensureMojangFolders(new File(extRoot, "games/com.mojang"));
                scanAndTuneOptions(extRoot, 0);
            }
            File intRoot = context.getFilesDir();
            if (intRoot != null) {
                scanAndTuneOptions(intRoot, 0);
            }
        } catch (Throwable ignored) {}
    }

    private static void ensureMojangFolders(File mojangDir) {
        String[] dirs = {
            "minecraftWorlds",
            "resource_packs",
            "behavior_packs",
            "skin_packs",
            "minecraftpe"
        };
        for (String d : dirs) {
            File f = new File(mojangDir, d);
            if (!f.exists()) f.mkdirs();
        }
    }

    private static void scanAndTuneOptions(File dir, int depth) {
        if (dir == null || !dir.isDirectory() || depth > 6) return;
        File[] children = dir.listFiles();
        if (children == null) return;
        for (File child : children) {
            if (child.isDirectory()) {
                String n = child.getName();
                if (!n.equals("minecraftWorlds") && !n.equals("cache")) {
                    scanAndTuneOptions(child, depth + 1);
                }
            } else if ("options.txt".equals(child.getName())) {
                tuneOptionsFile(child);
            }
        }
    }

    private static void tuneOptionsFile(File file) {
        try {
            Map<String, String> kv = new LinkedHashMap<>();
            try (BufferedReader br = new BufferedReader(new FileReader(file))) {
                String line;
                while ((line = br.readLine()) != null) {
                    int idx = line.indexOf(':');
                    if (idx > 0) {
                        kv.put(line.substring(0, idx), line.substring(idx + 1));
                    }
                }
            }
            // Remove 30 FPS VSync lock & frame cap, keep Fancy ON for IriOptic Java shaders
            kv.put("gfx_vsync", "0");
            kv.put("gfx_max_framerate", "0");
            if (!kv.containsKey("gfx_fancygraphics")) {
                kv.put("gfx_fancygraphics", "1");
            }
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<String, String> e : kv.entrySet()) {
                sb.append(e.getKey()).append(':').append(e.getValue()).append('\n');
            }
            try (FileWriter fw = new FileWriter(file, false)) {
                fw.write(sb.toString());
            }
        } catch (Throwable ignored) {}
    }
}
