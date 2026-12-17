package org.levimc.launcher.nltools;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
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

import java.io.File;
import java.util.UUID;

public class NLQuickUtilsActivity extends BaseActivity {

    private static final int CYAN = 0xFF06B6D4;
    private String mode;
    private String toolTitle;

    @Override
    protected boolean shouldSkipNavBar() {
        return true;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mode = getIntent().getStringExtra("nl_tool_mode");
        toolTitle = getIntent().getStringExtra("nl_tool_title");
        if (mode == null) mode = "uuid";
        if (toolTitle == null) toolTitle = "NL Utility";
        setContentView(buildRoot());
    }

    private View buildRoot() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF060913);

        // Header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(0xFF0B1120);
        header.setPadding(dp(14), dp(10), dp(14), dp(10));

        TextView back = new TextView(this);
        back.setText("←");
        back.setTextColor(Color.WHITE);
        back.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        back.setPadding(dp(6), dp(4), dp(14), dp(4));
        back.setOnClickListener(v -> finish());
        header.addView(back);

        TextView title = new TextView(this);
        title.setText(toolTitle);
        title.setTextColor(CYAN);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        header.addView(title);
        root.addView(header);

        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(16), dp(14), dp(16), dp(20));

        switch (mode) {
            case "color": buildColorTool(body); break;
            case "coords": buildCoordsTool(body); break;
            case "gradient": buildGradientTool(body); break;
            case "tellraw": buildTellrawTool(body); break;
            default: buildUuidTool(body); break;
        }

        scroll.addView(body);
        root.addView(scroll);
        return root;
    }

    private void buildUuidTool(LinearLayout body) {
        TextView out = makeCodeBox();
        Runnable gen = () -> out.setText(
                "Header UUID:\n" + UUID.randomUUID() +
                "\n\nModule UUID:\n" + UUID.randomUUID() +
                "\n\nExtra UUID #3:\n" + UUID.randomUUID() +
                "\n\nExtra UUID #4:\n" + UUID.randomUUID()
        );
        gen.run();
        body.addView(out);

        LinearLayout row = makeRow();
        row.addView(makeBtn("Generate New UUIDs", CYAN, 0xFF04131C, v -> gen.run()));
        row.addView(makeBtn("Copy All", 0xFF1E293B, Color.WHITE, v -> copy(out.getText().toString())));
        row.addView(makeBtn("Export .txt", 0xFF1E293B, Color.WHITE, v -> exportText("uuids", ".txt", out.getText().toString())));
        body.addView(row);
    }

    private void buildColorTool(LinearLayout body) {
        EditText input = makeInput("Type text with Minecraft codes (e.g. §b§lNL §dLauncher §aBedrock)");
        input.setText("§b§lNL §dLauncher §f- §aBedrock Studio");
        body.addView(input);

        TextView preview = makeCodeBox();
        preview.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        body.addView(preview);

        Runnable render = () -> preview.setText(renderMinecraftColors(input.getText().toString()));
        render.run();
        input.addTextChangedListener(simpleWatcher(render));

        String[][] codes = {
                {"§0", "Black"}, {"§1", "D.Blue"}, {"§2", "D.Green"}, {"§3", "D.Aqua"},
                {"§4", "D.Red"}, {"§5", "Purple"}, {"§6", "Gold"}, {"§7", "Gray"},
                {"§8", "D.Gray"}, {"§9", "Blue"}, {"§a", "Green"}, {"§b", "Aqua"},
                {"§c", "Red"}, {"§d", "Pink"}, {"§e", "Yellow"}, {"§f", "White"},
                {"§l", "Bold"}, {"§o", "Italic"}, {"§r", "Reset"}
        };
        LinearLayout palette = makeRow();
        for (int i = 0; i < 10; i++) {
            final String code = codes[i][0];
            palette.addView(makeSmallPill(code + " " + codes[i][1], v -> input.getText().insert(input.getSelectionStart(), code)));
        }
        body.addView(palette);
        LinearLayout palette2 = makeRow();
        for (int i = 10; i < codes.length; i++) {
            final String code = codes[i][0];
            palette2.addView(makeSmallPill(code + " " + codes[i][1], v -> input.getText().insert(input.getSelectionStart(), code)));
        }
        body.addView(palette2);

        LinearLayout actions = makeRow();
        actions.addView(makeBtn("Copy Formatted Code", CYAN, 0xFF04131C, v -> copy(input.getText().toString())));
        actions.addView(makeBtn("Export MOTD .txt", 0xFF1E293B, Color.WHITE, v -> exportText("motd", ".txt", input.getText().toString())));
        body.addView(actions);
    }

    private void buildCoordsTool(LinearLayout body) {
        LinearLayout inRow = makeRow();
        EditText ex = makeInput("X"); ex.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED); ex.setText("800");
        EditText ey = makeInput("Y"); ey.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED); ey.setText("64");
        EditText ez = makeInput("Z"); ez.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED); ez.setText("-400");
        inRow.addView(ex, new LinearLayout.LayoutParams(0, dp(44), 1f));
        inRow.addView(ey, new LinearLayout.LayoutParams(0, dp(44), 1f));
        inRow.addView(ez, new LinearLayout.LayoutParams(0, dp(44), 1f));
        body.addView(inRow);

        TextView out = makeCodeBox();
        body.addView(out);

        Runnable calc = () -> {
            try {
                int x = Integer.parseInt(ex.getText().toString().trim());
                int y = Integer.parseInt(ey.getText().toString().trim());
                int z = Integer.parseInt(ez.getText().toString().trim());
                out.setText(
                        "Overworld -> Nether Portal:\n  X: " + (x / 8) + "   Y: " + y + "   Z: " + (z / 8) +
                        "\n\nNether -> Overworld Portal:\n  X: " + (x * 8) + "   Y: " + y + "   Z: " + (z * 8) +
                        "\n\nChunk Coordinates:\n  Chunk X: " + Math.floorDiv(x, 16) + "   Chunk Z: " + Math.floorDiv(z, 16) +
                        "\n  Region: r." + Math.floorDiv(x, 512) + "." + Math.floorDiv(z, 512)
                );
            } catch (Exception e) {
                out.setText("Enter valid integer X, Y, Z coordinates.");
            }
        };
        calc.run();
        ex.addTextChangedListener(simpleWatcher(calc));
        ey.addTextChangedListener(simpleWatcher(calc));
        ez.addTextChangedListener(simpleWatcher(calc));

        body.addView(makeBtn("Copy Coordinates", CYAN, 0xFF04131C, v -> copy(out.getText().toString())));
    }

    private void buildGradientTool(LinearLayout body) {
        String[][] presets = {
                {"Sky Cyan -> Deep Ocean", "minecraft:light_blue_concrete → minecraft:cyan_concrete → minecraft:warped_planks → minecraft:prismarine → minecraft:dark_prismarine → minecraft:blue_concrete"},
                {"Stone -> Deepslate Fade", "minecraft:diorite → minecraft:andesite → minecraft:stone → minecraft:cobblestone → minecraft:tuff → minecraft:deepslate → minecraft:cobbled_deepslate → minecraft:blackstone"},
                {"Warm Sunset Build", "minecraft:yellow_concrete → minecraft:gold_block → minecraft:orange_concrete → minecraft:terracotta → minecraft:red_sandstone → minecraft:red_concrete → minecraft:crimson_planks"},
                {"Amethyst -> Neon Purple", "minecraft:white_concrete → minecraft:magenta_concrete → minecraft:amethyst_block → minecraft:purpur_block → minecraft:purple_concrete → minecraft:crying_obsidian → minecraft:obsidian"}
        };
        TextView out = makeCodeBox();
        out.setText(presets[0][0] + ":\n\n" + presets[0][1]);
        for (String[] p : presets) {
            body.addView(makeBtn(p[0], 0xFF1E293B, Color.WHITE, v -> out.setText(p[0] + ":\n\n" + p[1])));
        }
        body.addView(out);
        body.addView(makeBtn("Copy Block Palette", CYAN, 0xFF04131C, v -> copy(out.getText().toString())));
    }

    private void buildTellrawTool(LinearLayout body) {
        EditText target = makeInput("Target (@a, @p, @s)"); target.setText("@a");
        EditText msg = makeInput("Message text (supports § colors)"); msg.setText("§b[NL Launcher] §fWelcome to the world!");
        body.addView(target);
        body.addView(msg);

        TextView out = makeCodeBox();
        body.addView(out);

        Runnable build = () -> {
            try {
                JSONObject root = new JSONObject();
                JSONArray raw = new JSONArray();
                JSONObject item = new JSONObject();
                item.put("text", msg.getText().toString());
                raw.put(item);
                root.put("rawtext", raw);
                String t = target.getText().toString().trim();
                if (t.isEmpty()) t = "@a";
                out.setText("/tellraw " + t + " " + root.toString());
            } catch (Exception ignored) {}
        };
        build.run();
        target.addTextChangedListener(simpleWatcher(build));
        msg.addTextChangedListener(simpleWatcher(build));

        LinearLayout row = makeRow();
        row.addView(makeBtn("Copy /tellraw Command", CYAN, 0xFF04131C, v -> copy(out.getText().toString())));
        row.addView(makeBtn("Export .mcfunction", 0xFF1E293B, Color.WHITE, v -> exportText("tellraw", ".mcfunction", out.getText().toString().replaceFirst("^/", ""))));
        body.addView(row);
    }

    private SpannableStringBuilder renderMinecraftColors(String raw) {
        SpannableStringBuilder sb = new SpannableStringBuilder();
        int curColor = Color.WHITE;
        int curStyle = Typeface.NORMAL;
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if ((c == '§' || c == '&') && i + 1 < raw.length()) {
                char code = Character.toLowerCase(raw.charAt(++i));
                switch (code) {
                    case '0': curColor = 0xFF000000; break;
                    case '1': curColor = 0xFF0000AA; break;
                    case '2': curColor = 0xFF00AA00; break;
                    case '3': curColor = 0xFF00AAAA; break;
                    case '4': curColor = 0xFFAA0000; break;
                    case '5': curColor = 0xFFAA00AA; break;
                    case '6': curColor = 0xFFFFAA00; break;
                    case '7': curColor = 0xFFAAAAAA; break;
                    case '8': curColor = 0xFF555555; break;
                    case '9': curColor = 0xFF5555FF; break;
                    case 'a': curColor = 0xFF55FF55; break;
                    case 'b': curColor = 0xFF55FFFF; break;
                    case 'c': curColor = 0xFFFF5555; break;
                    case 'd': curColor = 0xFFFF55FF; break;
                    case 'e': curColor = 0xFFFFFF55; break;
                    case 'f': curColor = 0xFFFFFFFF; break;
                    case 'l': curStyle = Typeface.BOLD; break;
                    case 'o': curStyle = Typeface.ITALIC; break;
                    case 'r': curColor = Color.WHITE; curStyle = Typeface.NORMAL; break;
                }
            } else {
                int start = sb.length();
                sb.append(c);
                sb.setSpan(new ForegroundColorSpan(curColor), start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                if (curStyle != Typeface.NORMAL) {
                    sb.setSpan(new StyleSpan(curStyle), start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
            }
        }
        return sb;
    }

    private void copy(String text) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("NLTools", text));
        Toast.makeText(this, "Copied to clipboard!", Toast.LENGTH_SHORT).show();
    }

    private void exportText(String name, String ext, String content) {
        try {
            File f = NLToolsStorage.saveTextExport(this, "Utilities", name, ext, content, toolTitle);
            Toast.makeText(this, "Exported: " + f.getName(), Toast.LENGTH_LONG).show();
            NLToolsStorage.shareFile(this, f, "text/plain");
        } catch (Exception e) {
            Toast.makeText(this, "Export failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private EditText makeInput(String hint) {
        EditText et = new EditText(this);
        et.setHint(hint);
        et.setHintTextColor(0xFF64748B);
        et.setTextColor(Color.WHITE);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        et.setPadding(dp(12), dp(10), dp(12), dp(10));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF0F172A);
        bg.setCornerRadius(dp(10));
        bg.setStroke(dp(1), 0xFF334155);
        et.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        et.setLayoutParams(lp);
        return et;
    }

    private TextView makeCodeBox() {
        TextView tv = new TextView(this);
        tv.setTextColor(0xFFE2E8F0);
        tv.setTypeface(Typeface.MONOSPACE);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tv.setPadding(dp(14), dp(14), dp(14), dp(14));
        tv.setTextIsSelectable(true);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF0B1120);
        bg.setCornerRadius(dp(12));
        bg.setStroke(dp(1), 0xFF1E293B);
        tv.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        tv.setLayoutParams(lp);
        return tv;
    }

    private LinearLayout makeRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        row.setLayoutParams(lp);
        return row;
    }

    private MaterialButton makeBtn(String text, int bg, int fg, View.OnClickListener l) {
        MaterialButton b = new MaterialButton(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(fg);
        b.setBackgroundTintList(ColorStateList.valueOf(bg));
        b.setCornerRadius(dp(10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(42));
        lp.rightMargin = dp(8);
        lp.bottomMargin = dp(6);
        b.setLayoutParams(lp);
        b.setOnClickListener(l);
        return b;
    }

    private TextView makeSmallPill(String text, View.OnClickListener l) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(Color.WHITE);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        t.setPadding(dp(8), dp(5), dp(8), dp(5));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF1E293B);
        bg.setCornerRadius(dp(8));
        t.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = dp(5);
        t.setLayoutParams(lp);
        t.setOnClickListener(l);
        return t;
    }

    private TextWatcher simpleWatcher(Runnable r) {
        return new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { r.run(); }
        };
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
