package org.levimc.launcher.nltools;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.button.MaterialButton;

import org.json.JSONArray;
import org.json.JSONObject;
import org.levimc.launcher.ui.activities.BaseActivity;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class NLModel3DActivity extends BaseActivity {

    private static final int REQ_IMPORT_GEO = 9901;
    private static final int CYAN = 0xFF06B6D4;

    private String mode = "viewer";
    private String toolTitle = "3D Model Studio";
    private NLModel3DView view3d;
    private TextView statsText;
    private JSONObject currentGeo;
    private int addedCubes = 0;

    @Override
    protected boolean shouldSkipNavBar() {
        return true;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mode = getIntent().getStringExtra("nl_tool_mode");
        toolTitle = getIntent().getStringExtra("nl_tool_title");
        if (mode == null) mode = "viewer";
        if (toolTitle == null) toolTitle = "NL 3D Model Studio";
        setContentView(buildRoot());
        loadPreset(mode.equals("block") ? "block" : "humanoid");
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

        bar.addView(btn("Import .geo.json", 0xFF1E293B, Color.WHITE, v -> importGeo()));
        bar.addView(btn("Add Cube", 0xFF1E293B, Color.WHITE, v -> addCustomCube()));
        bar.addView(btn("Wireframe", 0xFF1E293B, Color.WHITE, v -> view3d.toggleWireframe()));
        bar.addView(btn("Zoom +", 0xFF1E293B, Color.WHITE, v -> view3d.adjustZoom(1.25f)));
        bar.addView(btn("Zoom -", 0xFF1E293B, Color.WHITE, v -> view3d.adjustZoom(0.8f)));
        bar.addView(btn("Export .geo.json", CYAN, 0xFF04131C, v -> exportGeo()));
        root.addView(bar);

        LinearLayout main = new LinearLayout(this);
        main.setOrientation(LinearLayout.HORIZONTAL);
        main.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        view3d = new NLModel3DView(this);
        view3d.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        main.addView(view3d);

        LinearLayout side = new LinearLayout(this);
        side.setOrientation(LinearLayout.VERTICAL);
        side.setBackgroundColor(0xFF090F1E);
        side.setPadding(dp(12), dp(12), dp(12), dp(12));
        side.setLayoutParams(new LinearLayout.LayoutParams(dp(200), LinearLayout.LayoutParams.MATCH_PARENT));

        side.addView(sideBtn("Preset: Humanoid", v -> loadPreset("humanoid")));
        side.addView(sideBtn("Preset: Custom Block", v -> loadPreset("block")));
        side.addView(sideBtn("Preset: Trophy / Totem", v -> loadPreset("totem")));

        statsText = new TextView(this);
        statsText.setTextColor(0xFF94A3B8);
        statsText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        statsText.setPadding(dp(4), dp(12), dp(4), dp(4));
        side.addView(statsText);

        main.addView(side);
        root.addView(main);
        return root;
    }

    private void loadPreset(String type) {
        try {
            addedCubes = 0;
            JSONObject root = new JSONObject();
            root.put("format_version", "1.12.0");
            JSONArray geos = new JSONArray();
            JSONObject g = new JSONObject();
            JSONObject desc = new JSONObject();
            desc.put("identifier", "geometry.nl_" + type);
            desc.put("texture_width", 64);
            desc.put("texture_height", 64);
            g.put("description", desc);

            JSONArray bones = new JSONArray();
            JSONObject body = new JSONObject();
            body.put("name", "root");
            body.put("pivot", new JSONArray(new int[]{0, 0, 0}));
            JSONArray cubes = new JSONArray();

            if (type.equals("block")) {
                cubes.put(cubeJson(-8, 0, -8, 16, 16, 16));
            } else if (type.equals("totem")) {
                cubes.put(cubeJson(-4, 14, -4, 8, 8, 8));
                cubes.put(cubeJson(-4, 4, -2, 8, 10, 4));
                cubes.put(cubeJson(-8, 8, -2, 4, 6, 4));
                cubes.put(cubeJson(4, 8, -2, 4, 6, 4));
            } else {
                cubes.put(cubeJson(-4, 24, -4, 8, 8, 8));
                cubes.put(cubeJson(-4, 12, -2, 8, 12, 4));
                cubes.put(cubeJson(-8, 12, -2, 4, 12, 4));
                cubes.put(cubeJson(4, 12, -2, 4, 12, 4));
                cubes.put(cubeJson(-4, 0, -2, 4, 12, 4));
                cubes.put(cubeJson(0, 0, -2, 4, 12, 4));
            }
            body.put("cubes", cubes);
            bones.put(body);
            g.put("bones", bones);
            geos.put(g);
            root.put("minecraft:geometry", geos);
            applyGeometry(root);
        } catch (Exception ignored) {}
    }

    private void addCustomCube() {
        if (currentGeo == null) return;
        try {
            JSONArray geos = currentGeo.getJSONArray("minecraft:geometry");
            JSONArray bones = geos.getJSONObject(0).getJSONArray("bones");
            JSONObject b0 = bones.getJSONObject(0);
            JSONArray cubes = b0.optJSONArray("cubes");
            if (cubes == null) { cubes = new JSONArray(); b0.put("cubes", cubes); }
            cubes.put(cubeJson(-3 + (addedCubes * 2) % 8, 28 + addedCubes * 4, -3, 6, 4, 6));
            addedCubes++;
            applyGeometry(currentGeo);
        } catch (Exception e) {
            Toast.makeText(this, "Cannot add cube: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void applyGeometry(JSONObject geo) {
        currentGeo = geo;
        List<NLModel3DView.Cube> renderList = new ArrayList<>();
        int boneCount = 0;
        String id = "unknown";
        int[] palette = {0xFF06B6D4, 0xFF3B82F6, 0xFF8B5CF6, 0xFF10B981, 0xFFF59E0B};
        try {
            JSONArray geos = geo.optJSONArray("minecraft:geometry");
            if (geos != null && geos.length() > 0) {
                JSONObject g = geos.getJSONObject(0);
                JSONObject desc = g.optJSONObject("description");
                if (desc != null) id = desc.optString("identifier", id);
                JSONArray bones = g.optJSONArray("bones");
                if (bones != null) {
                    boneCount = bones.length();
                    for (int b = 0; b < bones.length(); b++) {
                        JSONArray cubes = bones.getJSONObject(b).optJSONArray("cubes");
                        if (cubes == null) continue;
                        for (int c = 0; c < cubes.length(); c++) {
                            JSONObject cj = cubes.getJSONObject(c);
                            JSONArray o = cj.getJSONArray("origin");
                            JSONArray s = cj.getJSONArray("size");
                            renderList.add(new NLModel3DView.Cube(
                                    (float) o.getDouble(0), (float) o.getDouble(1), (float) o.getDouble(2),
                                    (float) s.getDouble(0), (float) s.getDouble(1), (float) s.getDouble(2),
                                    palette[(b + c) % palette.length]
                            ));
                        }
                    }
                }
            }
            view3d.setCubes(renderList);
            statsText.setText("Model ID:\n" + id
                    + "\n\nFormat: " + geo.optString("format_version", "1.12.0")
                    + "\nBones: " + boneCount
                    + "\nCubes: " + renderList.size()
                    + "\n\nDrag anywhere on the 3D canvas to rotate.");
        } catch (Exception e) {
            statsText.setText("Invalid geometry JSON:\n" + e.getMessage());
        }
    }

    private JSONObject cubeJson(int ox, int oy, int oz, int sx, int sy, int sz) throws Exception {
        return new JSONObject()
                .put("origin", new JSONArray(new int[]{ox, oy, oz}))
                .put("size", new JSONArray(new int[]{sx, sy, sz}))
                .put("uv", new JSONArray(new int[]{0, 0}));
    }

    @SuppressWarnings("deprecation")
    private void importGeo() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        startActivityForResult(i, REQ_IMPORT_GEO);
    }

    @SuppressWarnings("deprecation")
    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_IMPORT_GEO && res == RESULT_OK && data != null && data.getData() != null) {
            try (InputStream is = getContentResolver().openInputStream(data.getData());
                 BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line).append("\n");
                applyGeometry(new JSONObject(sb.toString()));
            } catch (Exception e) {
                Toast.makeText(this, "Invalid .geo.json: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void exportGeo() {
        if (currentGeo == null) return;
        try {
            File out = NLToolsStorage.saveTextExport(this, "Models", "nl_model", ".geo.json", currentGeo.toString(2), toolTitle);
            Toast.makeText(this, "Exported: " + out.getName(), Toast.LENGTH_LONG).show();
            NLToolsStorage.shareFile(this, out, "application/json");
        } catch (Exception e) {
            Toast.makeText(this, "Export failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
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

    private MaterialButton sideBtn(String text, View.OnClickListener l) {
        MaterialButton b = new MaterialButton(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(ColorStateList.valueOf(0xFF1E293B));
        b.setCornerRadius(dp(8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(36));
        lp.bottomMargin = dp(6);
        b.setLayoutParams(lp);
        b.setOnClickListener(l);
        return b;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
