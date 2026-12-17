package org.levimc.launcher.nltools;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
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
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public class NLAddonStudioActivity extends BaseActivity {

    private static final int REQ_IMPORT_JSON = 9701;
    private static final int CYAN = 0xFF06B6D4;

    private String mode = "manifest";
    private String toolTitle = "Add-on Studio";

    private EditText idInput;
    private EditText nameInput;
    private EditText jsonEditor;
    private TextView validationBanner;

    @Override
    protected boolean shouldSkipNavBar() {
        return true;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mode = getIntent().getStringExtra("nl_tool_mode");
        toolTitle = getIntent().getStringExtra("nl_tool_title");
        if (mode == null) mode = "manifest";
        if (toolTitle == null) toolTitle = "NL Add-on Studio";

        setContentView(buildRoot());
        generateTemplate();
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

        bar.addView(actionBtn("Import .json", 0xFF1E293B, Color.WHITE, v -> importJson()));
        bar.addView(actionBtn("Format", 0xFF1E293B, Color.WHITE, v -> formatJson()));
        bar.addView(actionBtn("Regenerate", 0xFF1E293B, Color.WHITE, v -> generateTemplate()));
        bar.addView(actionBtn("Export .json", 0xFF1E293B, Color.WHITE, v -> exportJson()));
        bar.addView(actionBtn("Export .mcpack", CYAN, 0xFF04131C, v -> exportBehaviorMcpack()));
        root.addView(bar);

        // Quick form row (Identifier + Display Name)
        LinearLayout formRow = new LinearLayout(this);
        formRow.setOrientation(LinearLayout.HORIZONTAL);
        formRow.setBackgroundColor(0xFF090F1E);
        formRow.setPadding(dp(12), dp(8), dp(12), dp(8));

        idInput = makeField("Identifier (e.g. nl:plasma_sword)", "nl:custom_" + mode);
        nameInput = makeField("Display Name", "NL Custom " + mode.toUpperCase());
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, dp(38), 1f);
        lp1.rightMargin = dp(8);
        formRow.addView(idInput, lp1);
        formRow.addView(nameInput, new LinearLayout.LayoutParams(0, dp(38), 1f));
        root.addView(formRow);

        validationBanner = new TextView(this);
        validationBanner.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        validationBanner.setPadding(dp(14), dp(6), dp(14), dp(6));
        root.addView(validationBanner);

        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        scroll.setPadding(dp(12), dp(8), dp(12), dp(14));

        jsonEditor = new EditText(this);
        jsonEditor.setTextColor(0xFFE2E8F0);
        jsonEditor.setTypeface(Typeface.MONOSPACE);
        jsonEditor.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        jsonEditor.setGravity(Gravity.TOP | Gravity.START);
        jsonEditor.setMinLines(14);
        jsonEditor.setPadding(dp(14), dp(12), dp(14), dp(12));
        GradientDrawable jbg = new GradientDrawable();
        jbg.setColor(0xFF0B1120);
        jbg.setCornerRadius(dp(12));
        jbg.setStroke(dp(1), 0xFF1E293B);
        jsonEditor.setBackground(jbg);
        jsonEditor.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { validateJson(s.toString()); }
        });
        scroll.addView(jsonEditor);
        root.addView(scroll);

        return root;
    }

    private void generateTemplate() {
        String id = idInput.getText().toString().trim();
        if (id.isEmpty()) id = "nl:custom_entry";
        String disp = nameInput.getText().toString().trim();
        if (disp.isEmpty()) disp = "NL Custom";
        try {
            String out;
            switch (mode) {
                case "item":
                    out = buildItemJson(id, disp);
                    break;
                case "block":
                    out = buildBlockJson(id, disp);
                    break;
                case "entity":
                    out = buildEntityJson(id);
                    break;
                case "recipe":
                    out = buildRecipeJson(id);
                    break;
                case "loot":
                    out = buildLootJson(id);
                    break;
                case "spawn":
                    out = buildSpawnJson(id);
                    break;
                case "script":
                    out = buildScriptManifest(disp);
                    break;
                default:
                    out = buildBehaviorManifest(disp);
                    break;
            }
            jsonEditor.setText(out);
            validateJson(out);
        } catch (Exception e) {
            Toast.makeText(this, "Template error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private String buildBehaviorManifest(String name) throws Exception {
        JSONObject r = new JSONObject();
        r.put("format_version", 2);
        JSONObject h = new JSONObject();
        h.put("name", name);
        h.put("description", "Bedrock Behavior Pack created in NL Tools Studio");
        h.put("uuid", UUID.randomUUID().toString());
        h.put("version", new JSONArray(new int[]{1, 0, 0}));
        h.put("min_engine_version", new JSONArray(new int[]{1, 21, 0}));
        r.put("header", h);
        JSONArray m = new JSONArray();
        JSONObject mod = new JSONObject();
        mod.put("type", "data");
        mod.put("uuid", UUID.randomUUID().toString());
        mod.put("version", new JSONArray(new int[]{1, 0, 0}));
        m.put(mod);
        r.put("modules", m);
        return r.toString(2);
    }

    private String buildScriptManifest(String name) throws Exception {
        JSONObject r = new JSONObject();
        r.put("format_version", 2);
        JSONObject h = new JSONObject();
        h.put("name", name + " Script Pack");
        h.put("description", "Bedrock @minecraft/server Script API Pack");
        h.put("uuid", UUID.randomUUID().toString());
        h.put("version", new JSONArray(new int[]{1, 0, 0}));
        h.put("min_engine_version", new JSONArray(new int[]{1, 21, 0}));
        r.put("header", h);
        JSONArray m = new JSONArray();
        JSONObject mod = new JSONObject();
        mod.put("type", "script");
        mod.put("language", "javascript");
        mod.put("entry", "scripts/main.js");
        mod.put("uuid", UUID.randomUUID().toString());
        mod.put("version", new JSONArray(new int[]{1, 0, 0}));
        m.put(mod);
        r.put("modules", m);
        JSONArray deps = new JSONArray();
        JSONObject d = new JSONObject();
        d.put("module_name", "@minecraft/server");
        d.put("version", "1.14.0");
        deps.put(d);
        r.put("dependencies", deps);
        return r.toString(2);
    }

    private String buildItemJson(String id, String disp) throws Exception {
        JSONObject root = new JSONObject();
        root.put("format_version", "1.21.10");
        JSONObject item = new JSONObject();
        JSONObject desc = new JSONObject();
        desc.put("identifier", id);
        desc.put("menu_category", new JSONObject().put("category", "equipment"));
        item.put("description", desc);
        JSONObject comp = new JSONObject();
        comp.put("minecraft:max_stack_size", 1);
        comp.put("minecraft:display_name", new JSONObject().put("value", disp));
        comp.put("minecraft:icon", id.replace(":", "_"));
        comp.put("minecraft:damage", 7);
        item.put("components", comp);
        root.put("minecraft:item", item);
        return root.toString(2);
    }

    private String buildBlockJson(String id, String disp) throws Exception {
        JSONObject root = new JSONObject();
        root.put("format_version", "1.21.10");
        JSONObject block = new JSONObject();
        JSONObject desc = new JSONObject();
        desc.put("identifier", id);
        desc.put("menu_category", new JSONObject().put("category", "construction"));
        block.put("description", desc);
        JSONObject comp = new JSONObject();
        comp.put("minecraft:display_name", disp);
        comp.put("minecraft:destructible_by_mining", new JSONObject().put("seconds_to_destroy", 1.5));
        comp.put("minecraft:light_emission", 12);
        comp.put("minecraft:friction", 0.4);
        block.put("components", comp);
        root.put("minecraft:block", block);
        return root.toString(2);
    }

    private String buildEntityJson(String id) throws Exception {
        JSONObject root = new JSONObject();
        root.put("format_version", "1.21.0");
        JSONObject ent = new JSONObject();
        JSONObject desc = new JSONObject();
        desc.put("identifier", id);
        desc.put("is_spawnable", true);
        desc.put("is_summonable", true);
        ent.put("description", desc);
        JSONObject comp = new JSONObject();
        comp.put("minecraft:health", new JSONObject().put("value", 20).put("max", 20));
        comp.put("minecraft:movement", new JSONObject().put("value", 0.3));
        comp.put("minecraft:physics", new JSONObject());
        ent.put("components", comp);
        root.put("minecraft:entity", ent);
        return root.toString(2);
    }

    private String buildRecipeJson(String id) throws Exception {
        JSONObject root = new JSONObject();
        root.put("format_version", "1.20.10");
        JSONObject rec = new JSONObject();
        rec.put("description", new JSONObject().put("identifier", id + "_recipe"));
        rec.put("tags", new JSONArray(new String[]{"crafting_table"}));
        rec.put("pattern", new JSONArray(new String[]{" D ", " D ", " S "}));
        JSONObject key = new JSONObject();
        key.put("D", new JSONObject().put("item", "minecraft:diamond"));
        key.put("S", new JSONObject().put("item", "minecraft:stick"));
        rec.put("key", key);
        rec.put("result", new JSONObject().put("item", id).put("count", 1));
        root.put("minecraft:recipe_shaped", rec);
        return root.toString(2);
    }

    private String buildLootJson(String id) throws Exception {
        JSONObject root = new JSONObject();
        JSONArray pools = new JSONArray();
        JSONObject pool = new JSONObject();
        pool.put("rolls", 1);
        JSONArray entries = new JSONArray();
        entries.put(new JSONObject().put("type", "item").put("name", id).put("weight", 1));
        pool.put("entries", entries);
        pools.put(pool);
        root.put("pools", pools);
        return root.toString(2);
    }

    private String buildSpawnJson(String id) throws Exception {
        JSONObject root = new JSONObject();
        root.put("format_version", "1.8.0");
        JSONObject sr = new JSONObject();
        sr.put("description", new JSONObject().put("identifier", id).put("population_control", "animal"));
        JSONArray conds = new JSONArray();
        conds.put(new JSONObject().put("minecraft:spawns_on_surface", new JSONObject())
                .put("minecraft:weight", new JSONObject().put("default", 10)));
        sr.put("conditions", conds);
        root.put("minecraft:spawn_rules", sr);
        return root.toString(2);
    }

    private boolean validateJson(String text) {
        try {
            new JSONObject(text);
            validationBanner.setBackgroundColor(0xFF064E3B);
            validationBanner.setTextColor(0xFF6EE7B7);
            validationBanner.setText("✓ Valid Bedrock JSON structure");
            return true;
        } catch (Exception e) {
            validationBanner.setBackgroundColor(0xFF450A0A);
            validationBanner.setTextColor(0xFFFCA5A5);
            validationBanner.setText("✗ JSON Error: " + e.getMessage());
            return false;
        }
    }

    private void formatJson() {
        try {
            JSONObject obj = new JSONObject(jsonEditor.getText().toString());
            jsonEditor.setText(obj.toString(2));
        } catch (Exception e) {
            Toast.makeText(this, "Cannot format invalid JSON", Toast.LENGTH_SHORT).show();
        }
    }

    private void exportJson() {
        String txt = jsonEditor.getText().toString();
        if (!validateJson(txt)) {
            Toast.makeText(this, "Fix JSON errors before exporting.", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            File out = NLToolsStorage.saveTextExport(this, "Addons", "nl_" + mode, ".json", txt, toolTitle);
            Toast.makeText(this, "Exported: " + out.getName(), Toast.LENGTH_LONG).show();
            NLToolsStorage.shareFile(this, out, "application/json");
        } catch (Exception e) {
            Toast.makeText(this, "Export failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void exportBehaviorMcpack() {
        String txt = jsonEditor.getText().toString();
        if (!validateJson(txt)) {
            Toast.makeText(this, "Fix JSON errors before exporting.", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            String disp = nameInput.getText().toString().trim();
            if (disp.isEmpty()) disp = "NL_Addon";
            Map<String, byte[]> files = new LinkedHashMap<>();
            if (mode.equals("manifest") || mode.equals("script")) {
                files.put("manifest.json", txt.getBytes(StandardCharsets.UTF_8));
                if (mode.equals("script")) {
                    String js = "import { world } from '@minecraft/server';\nworld.afterEvents.playerSpawn.subscribe(e => {\n  e.player.sendMessage('§b[NL Launcher] Add-on active!');\n});\n";
                    files.put("scripts/main.js", js.getBytes(StandardCharsets.UTF_8));
                }
            } else {
                files.put("manifest.json", buildBehaviorManifest(disp).getBytes(StandardCharsets.UTF_8));
                String path = "items/custom_item.json";
                if (mode.equals("block")) path = "blocks/custom_block.json";
                else if (mode.equals("entity")) path = "entities/custom_entity.json";
                else if (mode.equals("recipe")) path = "recipes/custom_recipe.json";
                else if (mode.equals("loot")) path = "loot_tables/custom_loot.json";
                else if (mode.equals("spawn")) path = "spawn_rules/custom_spawn.json";
                files.put(path, txt.getBytes(StandardCharsets.UTF_8));
            }
            File out = NLPackBuilder.exportMapAsMcpack(this, "Addons", disp, files, toolTitle);
            Toast.makeText(this, "Exported .mcpack: " + out.getName(), Toast.LENGTH_LONG).show();
            NLToolsStorage.shareFile(this, out, "application/octet-stream");
        } catch (Exception e) {
            Toast.makeText(this, "Pack export failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    @SuppressWarnings("deprecation")
    private void importJson() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        startActivityForResult(i, REQ_IMPORT_JSON);
    }

    @SuppressWarnings("deprecation")
    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_IMPORT_JSON && res == RESULT_OK && data != null && data.getData() != null) {
            try (InputStream is = getContentResolver().openInputStream(data.getData());
                 BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line).append("\n");
                jsonEditor.setText(sb.toString());
            } catch (Exception e) {
                Toast.makeText(this, "Failed to read file: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }
    }

    private EditText makeField(String hint, String def) {
        EditText et = new EditText(this);
        et.setHint(hint);
        et.setText(def);
        et.setHintTextColor(0xFF64748B);
        et.setTextColor(Color.WHITE);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        et.setSingleLine(true);
        et.setPadding(dp(10), dp(6), dp(10), dp(6));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF0F172A);
        bg.setCornerRadius(dp(8));
        bg.setStroke(dp(1), 0xFF334155);
        et.setBackground(bg);
        return et;
    }

    private MaterialButton actionBtn(String text, int bg, int fg, View.OnClickListener l) {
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
