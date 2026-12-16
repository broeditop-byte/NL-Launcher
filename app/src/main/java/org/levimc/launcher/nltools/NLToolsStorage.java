package org.levimc.launcher.nltools;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Environment;

import androidx.core.content.FileProvider;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class NLToolsStorage {
    private static final String PREFS = "nl_tools_studio_prefs";
    private static final String KEY_FAVS = "fav_tools";
    private static final String KEY_RECENT = "recent_tools";
    private static final String KEY_EXPORTS = "export_history";

    private NLToolsStorage() {}

    public static File getExportDir(Context ctx, String subFolder) {
        File base = ctx.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
        if (base == null) base = ctx.getFilesDir();
        File dir = new File(new File(base, "NL_Tools_Studio"), subFolder);
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    public static File uniqueFile(File dir, String baseName, String ext) {
        String safe = baseName.replaceAll("[^A-Za-z0-9._-]", "_");
        if (safe.isEmpty()) safe = "nl_export";
        File f = new File(dir, safe + ext);
        int i = 1;
        while (f.exists()) {
            f = new File(dir, safe + "_" + i + ext);
            i++;
        }
        return f;
    }

    public static File saveTextExport(Context ctx, String subFolder, String baseName, String ext, String content, String toolTitle) throws IOException {
        File out = uniqueFile(getExportDir(ctx, subFolder), baseName, ext);
        try (FileOutputStream fos = new FileOutputStream(out)) {
            fos.write(content.getBytes(StandardCharsets.UTF_8));
        }
        recordExport(ctx, out.getAbsolutePath(), out.getName(), toolTitle);
        return out;
    }

    public static void recordExport(Context ctx, String path, String fileName, String toolTitle) {
        try {
            SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            JSONArray arr = new JSONArray(p.getString(KEY_EXPORTS, "[]"));
            JSONArray next = new JSONArray();
            JSONObject item = new JSONObject();
            item.put("name", fileName);
            item.put("path", path);
            item.put("tool", toolTitle);
            item.put("time", new SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(new Date()));
            next.put(item);
            for (int i = 0; i < arr.length() && next.length() < 40; i++) next.put(arr.get(i));
            p.edit().putString(KEY_EXPORTS, next.toString()).apply();
        } catch (Exception ignored) {}
    }

    public static List<JSONObject> getExportHistory(Context ctx) {
        List<JSONObject> list = new ArrayList<>();
        try {
            SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            JSONArray arr = new JSONArray(p.getString(KEY_EXPORTS, "[]"));
            for (int i = 0; i < arr.length(); i++) list.add(arr.getJSONObject(i));
        } catch (Exception ignored) {}
        return list;
    }

    public static void shareFile(Context ctx, File file, String mimeType) {
        try {
            Uri uri = FileProvider.getUriForFile(ctx, ctx.getPackageName() + ".fileprovider", file);
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType(mimeType);
            i.putExtra(Intent.EXTRA_STREAM, uri);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            ctx.startActivity(Intent.createChooser(i, "Share " + file.getName()));
        } catch (Exception ignored) {}
    }

    public static Set<String> getFavorites(Context ctx) {
        return new HashSet<>(ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getStringSet(KEY_FAVS, new HashSet<>()));
    }

    public static boolean toggleFavorite(Context ctx, String toolId) {
        Set<String> favs = getFavorites(ctx);
        boolean added;
        if (favs.contains(toolId)) {
            favs.remove(toolId);
            added = false;
        } else {
            favs.add(toolId);
            added = true;
        }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putStringSet(KEY_FAVS, favs).apply();
        return added;
    }

    public static void markRecent(Context ctx, String toolId) {
        try {
            SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            JSONArray arr = new JSONArray(p.getString(KEY_RECENT, "[]"));
            JSONArray next = new JSONArray();
            next.put(toolId);
            for (int i = 0; i < arr.length() && next.length() < 12; i++) {
                String id = arr.getString(i);
                if (!id.equals(toolId)) next.put(id);
            }
            p.edit().putString(KEY_RECENT, next.toString()).apply();
        } catch (Exception ignored) {}
    }

    public static List<String> getRecent(Context ctx) {
        List<String> out = new ArrayList<>();
        try {
            SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            JSONArray arr = new JSONArray(p.getString(KEY_RECENT, "[]"));
            for (int i = 0; i < arr.length(); i++) out.add(arr.getString(i));
        } catch (Exception ignored) {}
        return out;
    }
}
