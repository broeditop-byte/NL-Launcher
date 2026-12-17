package org.levimc.launcher.nltools;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.button.MaterialButton;

import org.json.JSONArray;
import org.json.JSONObject;
import org.levimc.launcher.ui.activities.BaseActivity;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class NLPackToolsActivity extends BaseActivity {

    private static final int REQ_PICK_PACK_1 = 9801;
    private static final int REQ_PICK_PACK_2 = 9802;
    private static final int CYAN = 0xFF06B6D4;

    private String mode = "inspector";
    private String toolTitle = "Pack Inspector";
    private TextView reportView;
    private Uri pack1Uri;
    private Uri pack2Uri;

    @Override
    protected boolean shouldSkipNavBar() {
        return true;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mode = getIntent().getStringExtra("nl_tool_mode");
        toolTitle = getIntent().getStringExtra("nl_tool_title");
        if (mode == null) mode = "inspector";
        if (toolTitle == null) toolTitle = "NL Pack Tools";
        setContentView(buildRoot());
    }

    private View buildRoot() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF060913);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(0xFF0B1120);
        bar.setPadding(dp(12), dp(8), dp(12), dp(8));

        TextView back = new TextView(this);
        back.setText("←");
        back.setTextColor(Color.WHITE);
        back.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        back.setPadding(dp(6), dp(4), dp(12), dp(4));
        back.setOnClickListener(v -> finish());
        bar.addView(back);

        TextView title = new TextView(this);
        title.setText(toolTitle);
        title.setTextColor(CYAN);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        bar.addView(title);

        bar.addView(btn(mode.equals("merge") ? "Select Pack #1" : "Import .mcpack / .mcaddon", CYAN, 0xFF04131C, v -> pickPack(REQ_PICK_PACK_1)));
        if (mode.equals("merge")) {
            bar.addView(btn("Select Pack #2", 0xFF1E293B, Color.WHITE, v -> pickPack(REQ_PICK_PACK_2)));
            bar.addView(btn("Merge & Export", 0xFF10B981, 0xFF04131C, v -> mergePacks()));
        } else if (mode.equals("extract")) {
            bar.addView(btn("Extract All PNGs", 0xFF10B981, 0xFF04131C, v -> extractPngs()));
        } else if (mode.equals("doctor")) {
            bar.addView(btn("Repair & Re-export", 0xFF10B981, 0xFF04131C, v -> repairPack()));
        }
        root.addView(bar);

        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        scroll.setPadding(dp(16), dp(14), dp(16), dp(20));

        reportView = new TextView(this);
        reportView.setTextColor(0xFFE2E8F0);
        reportView.setTypeface(Typeface.MONOSPACE);
        reportView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        reportView.setTextIsSelectable(true);
        reportView.setPadding(dp(14), dp(14), dp(14), dp(14));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF0B1120);
        bg.setCornerRadius(dp(12));
        bg.setStroke(dp(1), 0xFF1E293B);
        reportView.setBackground(bg);
        reportView.setText("Tap Import above to select any .mcpack, .mcaddon, or .zip file from your phone.");
        scroll.addView(reportView);
        root.addView(scroll);
        return root;
    }

    @SuppressWarnings("deprecation")
    private void pickPack(int req) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        startActivityForResult(i, req);
    }

    @SuppressWarnings("deprecation")
    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null || data.getData() == null) return;
        if (req == REQ_PICK_PACK_1) {
            pack1Uri = data.getData();
            inspectUri(pack1Uri);
        } else if (req == REQ_PICK_PACK_2) {
            pack2Uri = data.getData();
            reportView.append("\n\n✓ Pack #2 selected and ready to merge!");
        }
    }

    private void inspectUri(Uri uri) {
        StringBuilder sb = new StringBuilder();
        int totalFiles = 0;
        int pngCount = 0;
        int jsonCount = 0;
        int invalidJson = 0;
        boolean hasManifest = false;

        try (InputStream is = getContentResolver().openInputStream(uri);
             ZipInputStream zis = new ZipInputStream(is)) {
            ZipEntry e;
            StringBuilder fileList = new StringBuilder();
            while ((e = zis.getNextEntry()) != null) {
                if (e.isDirectory()) continue;
                totalFiles++;
                String name = e.getName();
                byte[] bytes = readEntry(zis);
                if (name.endsWith(".png")) pngCount++;
                if (name.equals("manifest.json") || name.endsWith("/manifest.json")) {
                    hasManifest = true;
                    try {
                        JSONObject mf = new JSONObject(new String(bytes, StandardCharsets.UTF_8));
                        JSONObject h = mf.optJSONObject("header");
                        sb.append("=== MANIFEST REPORT ===\n");
                        if (h != null) {
                            sb.append("Name: ").append(h.optString("name")).append("\n");
                            sb.append("UUID: ").append(h.optString("uuid")).append("\n");
                            sb.append("Version: ").append(h.optJSONArray("version")).append("\n");
                        }
                        JSONArray mods = mf.optJSONArray("modules");
                        if (mods != null) sb.append("Modules: ").append(mods.length()).append("\n");
                    } catch (Exception ex) {
                        sb.append("✗ Broken manifest.json: ").append(ex.getMessage()).append("\n");
                        invalidJson++;
                    }
                } else if (name.endsWith(".json")) {
                    jsonCount++;
                    try {
                        new JSONObject(new String(bytes, StandardCharsets.UTF_8));
                    } catch (Exception ex) {
                        invalidJson++;
                        fileList.append("✗ Invalid JSON: ").append(name).append("\n");
                    }
                }
                if (totalFiles <= 80) {
                    fileList.append(" • ").append(name).append(" (").append(bytes.length).append(" B)\n");
                }
            }
            sb.append("\n=== PACK DOCTOR DIAGNOSTICS ===\n");
            sb.append("Manifest Present: ").append(hasManifest ? "YES ✓" : "MISSING ✗").append("\n");
            sb.append("Total Files: ").append(totalFiles).append(" (PNG: ").append(pngCount).append(", JSON: ").append(jsonCount).append(")\n");
            sb.append("Broken JSON Files: ").append(invalidJson).append("\n\n=== ARCHIVE CONTENTS ===\n").append(fileList);
            reportView.setText(sb.toString());
        } catch (Exception e) {
            reportView.setText("Failed to read archive: " + e.getMessage());
        }
    }

    private void extractPngs() {
        if (pack1Uri == null) {
            Toast.makeText(this, "Import a .mcpack first.", Toast.LENGTH_SHORT).show();
            return;
        }
        File outDir = NLToolsStorage.getExportDir(this, "Extracted_" + System.currentTimeMillis());
        int count = 0;
        try (InputStream is = getContentResolver().openInputStream(pack1Uri);
             ZipInputStream zis = new ZipInputStream(is)) {
            ZipEntry e;
            while ((e = zis.getNextEntry()) != null) {
                if (!e.isDirectory() && e.getName().toLowerCase().endsWith(".png")) {
                    File out = new File(outDir, e.getName().replaceAll("[^A-Za-z0-9._-]", "_"));
                    try (FileOutputStream fos = new FileOutputStream(out)) {
                        fos.write(readEntry(zis));
                    }
                    count++;
                }
            }
            reportView.setText("✓ Extracted " + count + " PNG files to:\n" + outDir.getAbsolutePath());
        } catch (Exception e) {
            Toast.makeText(this, "Extract failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void mergePacks() {
        if (pack1Uri == null || pack2Uri == null) {
            Toast.makeText(this, "Select both Pack #1 and Pack #2 first.", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            Map<String, byte[]> merged = new LinkedHashMap<>();
            readAllIntoMap(pack1Uri, merged);
            readAllIntoMap(pack2Uri, merged);
            merged.put("manifest.json", NLPackBuilder.createResourceManifest(
                    "NL Merged Pack", "Merged with NL Tools Studio", new int[]{1, 20, 0})
                    .getBytes(StandardCharsets.UTF_8));
            File out = NLPackBuilder.exportMapAsMcpack(this, "Merged", "NL_Merged_Pack", merged, toolTitle);
            reportView.setText("✓ Merged " + merged.size() + " files into:\n" + out.getAbsolutePath());
            NLToolsStorage.shareFile(this, out, "application/octet-stream");
        } catch (Exception e) {
            Toast.makeText(this, "Merge failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void repairPack() {
        if (pack1Uri == null) {
            Toast.makeText(this, "Import a .mcpack first.", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            Map<String, byte[]> files = new LinkedHashMap<>();
            readAllIntoMap(pack1Uri, files);
            if (!files.containsKey("manifest.json")) {
                files.put("manifest.json", NLPackBuilder.createResourceManifest(
                        "NL Repaired Pack", "Repaired by NL Pack Doctor", new int[]{1, 20, 0})
                        .getBytes(StandardCharsets.UTF_8));
            }
            File out = NLPackBuilder.exportMapAsMcpack(this, "Repaired", "NL_Repaired_Pack", files, toolTitle);
            reportView.setText("✓ Repaired & exported:\n" + out.getAbsolutePath());
            NLToolsStorage.shareFile(this, out, "application/octet-stream");
        } catch (Exception e) {
            Toast.makeText(this, "Repair failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void readAllIntoMap(Uri uri, Map<String, byte[]> map) throws Exception {
        try (InputStream is = getContentResolver().openInputStream(uri);
             ZipInputStream zis = new ZipInputStream(is)) {
            ZipEntry e;
            while ((e = zis.getNextEntry()) != null) {
                if (!e.isDirectory()) map.put(e.getName(), readEntry(zis));
            }
        }
    }

    private byte[] readEntry(ZipInputStream zis) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int len;
        while ((len = zis.read(buf)) > 0) bos.write(buf, 0, len);
        return bos.toByteArray();
    }

    private MaterialButton btn(String text, int bg, int fg, View.OnClickListener l) {
        MaterialButton b = new MaterialButton(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        b.setTextColor(fg);
        b.setBackgroundTintList(ColorStateList.valueOf(bg));
        b.setCornerRadius(dp(8));
        b.setPadding(dp(8), 0, dp(8), 0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(34));
        lp.leftMargin = dp(6);
        b.setLayoutParams(lp);
        b.setOnClickListener(l);
        return b;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
