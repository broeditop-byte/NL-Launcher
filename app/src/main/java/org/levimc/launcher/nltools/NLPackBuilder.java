package org.levimc.launcher.nltools;

import android.content.Context;
import android.graphics.Bitmap;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public final class NLPackBuilder {
    private NLPackBuilder() {}

    public static byte[] toPngBytes(Bitmap bmp) {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        bmp.compress(Bitmap.CompressFormat.PNG, 100, bos);
        return bos.toByteArray();
    }

    public static String createResourceManifest(String name, String desc, int[] minEngine) throws Exception {
        JSONObject root = new JSONObject();
        root.put("format_version", 2);

        JSONObject header = new JSONObject();
        header.put("name", name);
        header.put("description", desc);
        header.put("uuid", UUID.randomUUID().toString());
        header.put("version", new JSONArray(new int[]{1, 0, 0}));
        header.put("min_engine_version", new JSONArray(minEngine));
        root.put("header", header);

        JSONArray modules = new JSONArray();
        JSONObject mod = new JSONObject();
        mod.put("type", "resources");
        mod.put("uuid", UUID.randomUUID().toString());
        mod.put("version", new JSONArray(new int[]{1, 0, 0}));
        modules.put(mod);
        root.put("modules", modules);

        return root.toString(2);
    }

    public static String createSkinPackManifest(String name) throws Exception {
        JSONObject root = new JSONObject();
        root.put("format_version", 2);

        JSONObject header = new JSONObject();
        header.put("name", name);
        header.put("uuid", UUID.randomUUID().toString());
        header.put("version", new JSONArray(new int[]{1, 0, 0}));
        root.put("header", header);

        JSONArray modules = new JSONArray();
        JSONObject mod = new JSONObject();
        mod.put("type", "skin_pack");
        mod.put("uuid", UUID.randomUUID().toString());
        mod.put("version", new JSONArray(new int[]{1, 0, 0}));
        modules.put(mod);
        root.put("modules", modules);
        return root.toString(2);
    }

    public static File exportSingleResourceMcpack(
            Context ctx, String subFolder, String packName, String desc,
            String entryPath, Bitmap texture, Bitmap packIcon, String toolTitle
    ) throws Exception {
        File dir = NLToolsStorage.getExportDir(ctx, subFolder);
        File out = NLToolsStorage.uniqueFile(dir, packName, ".mcpack");
        String manifest = createResourceManifest(packName, desc, new int[]{1, 20, 0});

        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(out))) {
            zos.putNextEntry(new ZipEntry("manifest.json"));
            zos.write(manifest.getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();

            zos.putNextEntry(new ZipEntry(entryPath));
            zos.write(toPngBytes(texture));
            zos.closeEntry();

            if (packIcon != null) {
                Bitmap icon = Bitmap.createScaledBitmap(packIcon, 128, 128, false);
                zos.putNextEntry(new ZipEntry("pack_icon.png"));
                zos.write(toPngBytes(icon));
                zos.closeEntry();
            }
        }
        NLToolsStorage.recordExport(ctx, out.getAbsolutePath(), out.getName(), toolTitle);
        return out;
    }

    public static File exportSkinMcpack(
            Context ctx, String packName, String skinName, boolean slim, Bitmap skinBmp, String toolTitle
    ) throws Exception {
        File dir = NLToolsStorage.getExportDir(ctx, "Skins");
        File out = NLToolsStorage.uniqueFile(dir, packName, ".mcpack");
        String safePack = packName.replaceAll("[^A-Za-z0-9_]", "");
        if (safePack.isEmpty()) safePack = "NLSkinPack";

        JSONObject skinsJson = new JSONObject();
        skinsJson.put("serialize_name", safePack);
        skinsJson.put("localization_name", safePack);
        JSONArray skinsArr = new JSONArray();
        JSONObject sk = new JSONObject();
        sk.put("localization_name", skinName);
        sk.put("geometry", slim ? "geometry.humanoid.customSlim" : "geometry.humanoid.custom");
        sk.put("texture", "skin.png");
        sk.put("type", "free");
        skinsArr.put(sk);
        skinsJson.put("skins", skinsArr);

        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(out))) {
            zos.putNextEntry(new ZipEntry("manifest.json"));
            zos.write(createSkinPackManifest(packName).getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();

            zos.putNextEntry(new ZipEntry("skins.json"));
            zos.write(skinsJson.toString(2).getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();

            zos.putNextEntry(new ZipEntry("skin.png"));
            zos.write(toPngBytes(skinBmp));
            zos.closeEntry();

            zos.putNextEntry(new ZipEntry("texts/en_US.lang"));
            String lang = "skinpack." + safePack + "=" + packName + "\n"
                    + "skin." + safePack + "." + skinName + "=" + skinName + "\n";
            zos.write(lang.getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
        }
        NLToolsStorage.recordExport(ctx, out.getAbsolutePath(), out.getName(), toolTitle);
        return out;
    }

    public static File exportMapAsMcpack(
            Context ctx, String subFolder, String packName, Map<String, byte[]> files, String toolTitle
    ) throws Exception {
        File dir = NLToolsStorage.getExportDir(ctx, subFolder);
        File out = NLToolsStorage.uniqueFile(dir, packName, ".mcpack");
        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(out))) {
            for (Map.Entry<String, byte[]> e : files.entrySet()) {
                zos.putNextEntry(new ZipEntry(e.getKey()));
                zos.write(e.getValue());
                zos.closeEntry();
            }
        }
        NLToolsStorage.recordExport(ctx, out.getAbsolutePath(), out.getName(), toolTitle);
        return out;
    }
}
