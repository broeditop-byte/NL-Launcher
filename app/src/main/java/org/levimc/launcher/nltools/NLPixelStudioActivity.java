package org.levimc.launcher.nltools;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.button.MaterialButton;

import org.levimc.launcher.ui.activities.BaseActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class NLPixelStudioActivity extends BaseActivity {

    private static final int REQ_IMPORT_PNG = 9601;
    private static final int CYAN = 0xFF06B6D4;

    private String mode = "skin";
    private String toolTitle = "Pixel Studio";
    private boolean slimModel = false;
    private boolean showBackPreview = false;

    private NLPixelCanvasView canvasView;
    private ImageView previewImage;
    private TextView infoText;
    private View colorSwatch;

    private static final int[] PALETTE = {
            0xFF06B6D4, 0xFF3B82F6, 0xFF8B5CF6, 0xFFEC4899,
            0xFFEF4444, 0xFFF59E0B, 0xFF10B981, 0xFFFFFFFF,
            0xFF94A3B8, 0xFF334155, 0xFF000000, 0xFFFCD5B5,
            0xFF8D5524, 0xFF4ADE80, 0xFFFACC15, 0xFF1D4ED8
    };

    @Override
    protected boolean shouldSkipNavBar() {
        return true;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mode = getIntent().getStringExtra("nl_tool_mode");
        toolTitle = getIntent().getStringExtra("nl_tool_title");
        if (mode == null) mode = "skin";
        if (toolTitle == null) toolTitle = "NL Pixel Studio";

        setContentView(buildRoot());
        loadInitialTemplate();
    }

    private View buildRoot() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF060913);

        // Top Bar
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

        bar.addView(topAction("Import PNG", 0xFF1E293B, Color.WHITE, v -> openImagePicker()));
        bar.addView(topAction("Undo", 0xFF1E293B, Color.WHITE, v -> canvasView.undo()));
        bar.addView(topAction("Redo", 0xFF1E293B, Color.WHITE, v -> canvasView.redo()));
        bar.addView(topAction("Reset", 0xFF1E293B, Color.WHITE, v -> loadInitialTemplate()));
        bar.addView(topAction("Export PNG", 0xFF1E293B, Color.WHITE, v -> exportPng()));
        bar.addView(topAction("Export .mcpack", CYAN, 0xFF04131C, v -> exportMcpack()));

        root.addView(bar);

        // Main Workspace (Left: Tools+Palette, Center: Canvas, Right: Live Preview & Actions)
        LinearLayout work = new LinearLayout(this);
        work.setOrientation(LinearLayout.HORIZONTAL);
        work.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        // Left Tools Strip
        ScrollView leftScroll = new ScrollView(this);
        leftScroll.setBackgroundColor(0xFF090F1E);
        leftScroll.setLayoutParams(new LinearLayout.LayoutParams(dp(135), LinearLayout.LayoutParams.MATCH_PARENT));
        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        left.setPadding(dp(8), dp(8), dp(8), dp(8));

        colorSwatch = new View(this);
        GradientDrawable swBg = new GradientDrawable();
        swBg.setColor(CYAN);
        swBg.setCornerRadius(dp(8));
        swBg.setStroke(dp(1), Color.WHITE);
        colorSwatch.setBackground(swBg);
        LinearLayout.LayoutParams swLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(26));
        swLp.bottomMargin = dp(8);
        colorSwatch.setLayoutParams(swLp);
        left.addView(colorSwatch);

        left.addView(toolBtn("Pencil", v -> canvasView.setTool(NLPixelCanvasView.Tool.PENCIL)));
        left.addView(toolBtn("Eraser", v -> canvasView.setTool(NLPixelCanvasView.Tool.ERASER)));
        left.addView(toolBtn("Fill", v -> canvasView.setTool(NLPixelCanvasView.Tool.FILL)));
        left.addView(toolBtn("Picker", v -> canvasView.setTool(NLPixelCanvasView.Tool.EYEDROPPER)));
        left.addView(toolBtn("Pan", v -> canvasView.setTool(NLPixelCanvasView.Tool.PAN)));
        left.addView(toolBtn("Mirror X", v -> {
            canvasView.setMirrorX(!canvasView.isMirrorX());
            Toast.makeText(this, "Mirror X: " + (canvasView.isMirrorX() ? "ON" : "OFF"), Toast.LENGTH_SHORT).show();
        }));
        left.addView(toolBtn("Grid On/Off", v -> canvasView.setShowGrid(!canvasView.isShowGrid())));
        left.addView(toolBtn("Zoom +", v -> canvasView.setZoom(canvasView.getZoom() * 1.35f)));
        left.addView(toolBtn("Zoom -", v -> canvasView.setZoom(canvasView.getZoom() / 1.35f)));

        // Palette Grid (4 columns)
        for (int i = 0; i < PALETTE.length; i += 4) {
            LinearLayout pRow = new LinearLayout(this);
            pRow.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(24));
            pLp.topMargin = dp(4);
            pRow.setLayoutParams(pLp);
            for (int j = 0; j < 4; j++) {
                final int c = PALETTE[i + j];
                View cell = new View(this);
                GradientDrawable cbg = new GradientDrawable();
                cbg.setColor(c);
                cbg.setCornerRadius(dp(4));
                cbg.setStroke(1, 0xFF475569);
                cell.setBackground(cbg);
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
                if (j < 3) clp.rightMargin = dp(3);
                cell.setLayoutParams(clp);
                cell.setOnClickListener(v -> {
                    canvasView.setActiveColor(c);
                    updateSwatch(c);
                });
                pRow.addView(cell);
            }
            left.addView(pRow);
        }
        leftScroll.addView(left);
        work.addView(leftScroll);

        // Center Canvas
        canvasView = new NLPixelCanvasView(this);
        canvasView.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        canvasView.setListener(new NLPixelCanvasView.OnChangeListener() {
            @Override public void onBitmapChanged(Bitmap bmp) { updatePreview(bmp); }
            @Override public void onColorPicked(int color) { updateSwatch(color); }
        });
        work.addView(canvasView);

        // Right Preview & Mode Actions
        ScrollView rightScroll = new ScrollView(this);
        rightScroll.setBackgroundColor(0xFF090F1E);
        rightScroll.setLayoutParams(new LinearLayout.LayoutParams(dp(190), LinearLayout.LayoutParams.MATCH_PARENT));
        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.VERTICAL);
        right.setPadding(dp(10), dp(10), dp(10), dp(10));
        right.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView pvTitle = new TextView(this);
        pvTitle.setText("Live Preview");
        pvTitle.setTextColor(CYAN);
        pvTitle.setTypeface(Typeface.DEFAULT_BOLD);
        pvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        right.addView(pvTitle);

        previewImage = new ImageView(this);
        previewImage.setScaleType(ImageView.ScaleType.FIT_CENTER);
        previewImage.setBackgroundColor(0xFF050814);
        LinearLayout.LayoutParams pvLp = new LinearLayout.LayoutParams(dp(160), dp(160));
        pvLp.topMargin = dp(8);
        pvLp.bottomMargin = dp(8);
        previewImage.setLayoutParams(pvLp);
        right.addView(previewImage);

        infoText = new TextView(this);
        infoText.setTextColor(0xFF94A3B8);
        infoText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        infoText.setGravity(Gravity.CENTER);
        infoText.setPadding(dp(4), dp(4), dp(4), dp(10));
        right.addView(infoText);

        // Mode-specific real tools
        if (mode.equals("skin") || mode.equals("skin_3d")) {
            right.addView(toolBtn("Classic / Slim", v -> {
                slimModel = !slimModel;
                updatePreview(canvasView.getBitmap());
            }));
            right.addView(toolBtn("Front / Back", v -> {
                showBackPreview = !showBackPreview;
                updatePreview(canvasView.getBitmap());
            }));
            right.addView(toolBtn("Convert to Totem", v -> {
                Bitmap totem = skinToTotem(canvasView.getBitmap());
                mode = "totem";
                canvasView.setBitmap(totem);
                Toast.makeText(this, "Converted skin into 16x16 Totem!", Toast.LENGTH_SHORT).show();
            }));
        } else if (mode.equals("totem")) {
            right.addView(toolBtn("Import Skin -> Totem", v -> openImagePicker()));
        } else if (mode.equals("bg_remove")) {
            right.addView(toolBtn("Remove Background", v -> {
                canvasView.pushUndoState(canvasView.snapshot());
                canvasView.setBitmap(removeEdgeBackground(canvasView.getBitmap()));
            }));
        } else if (mode.equals("res_convert")) {
            right.addView(toolBtn("Scale 16x16", v -> scaleCanvas(16)));
            right.addView(toolBtn("Scale 32x32", v -> scaleCanvas(32)));
            right.addView(toolBtn("Scale 64x64", v -> scaleCanvas(64)));
        } else if (mode.equals("recolor")) {
            right.addView(toolBtn("Tint Cyan", v -> tintCanvas(0xFF06B6D4)));
            right.addView(toolBtn("Tint Gold", v -> tintCanvas(0xFFF59E0B)));
            right.addView(toolBtn("Tint Crimson", v -> tintCanvas(0xFFEF4444)));
        }

        rightScroll.addView(right);
        work.addView(rightScroll);
        root.addView(work);
        return root;
    }

    private void loadInitialTemplate() {
        Bitmap bmp;
        switch (mode) {
            case "skin":
            case "skin_3d":
                bmp = createDefaultSkin();
                break;
            case "totem":
                bmp = skinToTotem(createDefaultSkin());
                break;
            case "cape":
                bmp = createDefaultCape();
                break;
            case "crosshair":
                bmp = createDefaultCrosshair();
                break;
            case "heart":
                bmp = createDefaultHeart();
                break;
            case "hotbar":
                bmp = createDefaultHotbar();
                break;
            case "sky":
                bmp = createDefaultSky();
                break;
            case "server_icon":
                bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888);
                new Canvas(bmp).drawColor(0xFF0B1120);
                break;
            default:
                bmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888);
                break;
        }
        canvasView.setBitmap(bmp);
    }

    private Bitmap createDefaultSkin() {
        Bitmap b = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint p = new Paint();
        p.setColor(0xFFFCD5B5); c.drawRect(8, 8, 16, 16, p); // Head front
        p.setColor(0xFF1E293B); c.drawRect(8, 8, 16, 10, p); // Hair
        p.setColor(0xFF06B6D4); c.drawRect(9, 12, 11, 13, p); c.drawRect(13, 12, 15, 13, p); // Eyes
        p.setColor(0xFF06B6D4); c.drawRect(20, 20, 28, 32, p); // Cyan hoodie torso
        p.setColor(0xFF0F172A); c.drawRect(4, 20, 8, 32, p); // Right leg
        p.setColor(0xFF0F172A); c.drawRect(20, 52, 24, 64, p); // Left leg
        p.setColor(0xFF0284C7); c.drawRect(44, 20, 48, 32, p); // Right arm
        p.setColor(0xFF0284C7); c.drawRect(36, 52, 40, 64, p); // Left arm
        return b;
    }

    private Bitmap skinToTotem(Bitmap skin) {
        Bitmap out = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888);
        int s = Math.max(1, skin.getWidth() / 64);
        // Copy Head (8..16, 8..16) -> (4..12, 1..8)
        for (int y = 0; y < 7; y++) {
            for (int x = 0; x < 8; x++) {
                int c = skin.getPixel((8 + x) * s, (8 + y) * s);
                int hat = skin.getPixel((40 + x) * s, (8 + y) * s);
                if (Color.alpha(hat) > 128) c = hat;
                out.setPixel(4 + x, 1 + y, c);
            }
        }
        // Copy Torso (20..28, 20..32) -> (5..11, 8..13)
        for (int y = 0; y < 5; y++) {
            for (int x = 0; x < 6; x++) {
                out.setPixel(5 + x, 8 + y, skin.getPixel((21 + x) * s, (20 + y * 2) * s));
            }
        }
        // Arms out (totem pose)
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                out.setPixel(2 + x, 8 + y, skin.getPixel((44 + x) * s, (20 + y * 2) * s));
                out.setPixel(11 + x, 8 + y, skin.getPixel((44 + x) * s, (20 + y * 2) * s));
            }
        }
        // Feet
        for (int x = 0; x < 2; x++) {
            out.setPixel(5 + x, 13, skin.getPixel((4 + x) * s, 28 * s));
            out.setPixel(9 + x, 13, skin.getPixel((4 + x) * s, 28 * s));
        }
        return out;
    }

    private Bitmap createDefaultCape() {
        Bitmap b = Bitmap.createBitmap(64, 32, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint p = new Paint();
        p.setColor(0xFF0F172A); c.drawRect(0, 0, 22, 17, p);
        p.setColor(0xFF06B6D4); c.drawRect(3, 3, 9, 14, p);
        p.setColor(0xFF8B5CF6); c.drawRect(5, 5, 7, 12, p);
        return b;
    }

    private Bitmap createDefaultCrosshair() {
        Bitmap b = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888);
        for (int i = 4; i <= 11; i++) {
            b.setPixel(i, 7, CYAN);
            b.setPixel(7, i, CYAN);
        }
        b.setPixel(7, 7, Color.WHITE);
        return b;
    }

    private Bitmap createDefaultHeart() {
        Bitmap b = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888);
        int[] rows = {0b01100110, 0b11111111, 0b11111111, 0b11111111, 0b01111110, 0b00111100, 0b00011000};
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < 8; x++) {
                if (((rows[y] >> (7 - x)) & 1) == 1) {
                    b.setPixel(4 + x, 4 + y, 0xFFEF4444);
                }
            }
        }
        return b;
    }

    private Bitmap createDefaultHotbar() {
        Bitmap b = Bitmap.createBitmap(182, 22, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint p = new Paint();
        p.setColor(0xCC0F172A); c.drawRect(0, 0, 182, 22, p);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(CYAN);
        for (int i = 0; i < 9; i++) {
            c.drawRect(i * 20 + 1, 1, i * 20 + 21, 21, p);
        }
        return b;
    }

    private Bitmap createDefaultSky() {
        Bitmap b = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888);
        for (int y = 0; y < 64; y++) {
            int r = (int) (5 + y * 0.1f);
            int g = (int) (12 + y * 1.4f);
            int bl = (int) (35 + y * 2.5f);
            int c = Color.rgb(Math.min(255, r), Math.min(255, g), Math.min(255, bl));
            for (int x = 0; x < 64; x++) b.setPixel(x, y, c);
        }
        b.setPixel(12, 10, Color.WHITE); b.setPixel(45, 16, Color.WHITE); b.setPixel(28, 22, Color.WHITE);
        return b;
    }

    private Bitmap removeEdgeBackground(Bitmap src) {
        Bitmap out = src.copy(Bitmap.Config.ARGB_8888, true);
        int bg = out.getPixel(0, 0);
        for (int y = 0; y < out.getHeight(); y++) {
            for (int x = 0; x < out.getWidth(); x++) {
                int p = out.getPixel(x, y);
                int diff = Math.abs(Color.red(p) - Color.red(bg))
                        + Math.abs(Color.green(p) - Color.green(bg))
                        + Math.abs(Color.blue(p) - Color.blue(bg));
                if (diff < 45) out.setPixel(x, y, Color.TRANSPARENT);
            }
        }
        return out;
    }

    private void scaleCanvas(int size) {
        canvasView.pushUndoState(canvasView.snapshot());
        canvasView.setBitmap(Bitmap.createScaledBitmap(canvasView.getBitmap(), size, size, false));
    }

    private void tintCanvas(int tint) {
        canvasView.pushUndoState(canvasView.snapshot());
        Bitmap b = canvasView.getBitmap().copy(Bitmap.Config.ARGB_8888, true);
        for (int y = 0; y < b.getHeight(); y++) {
            for (int x = 0; x < b.getWidth(); x++) {
                int p = b.getPixel(x, y);
                if (Color.alpha(p) > 0) {
                    int r = (Color.red(p) + Color.red(tint)) / 2;
                    int g = (Color.green(p) + Color.green(tint)) / 2;
                    int bl = (Color.blue(p) + Color.blue(tint)) / 2;
                    b.setPixel(x, y, Color.argb(Color.alpha(p), r, g, bl));
                }
            }
        }
        canvasView.setBitmap(b);
    }

    private void updatePreview(Bitmap bmp) {
        if (bmp == null || previewImage == null) return;
        if (mode.equals("skin") || mode.equals("skin_3d")) {
            previewImage.setImageBitmap(renderAssembledSkin(bmp));
            boolean valid = (bmp.getWidth() == 64 && (bmp.getHeight() == 64 || bmp.getHeight() == 32))
                    || (bmp.getWidth() == 128 && bmp.getHeight() == 128);
            infoText.setText(bmp.getWidth() + "x" + bmp.getHeight() + " px\nModel: "
                    + (slimModel ? "Slim (Alex)" : "Classic (Steve)")
                    + "\nFormat: " + (valid ? "Valid Bedrock PNG" : "Non-standard size"));
        } else {
            Bitmap crisp = Bitmap.createScaledBitmap(bmp, 160,
                    Math.max(24, Math.round(160f * bmp.getHeight() / Math.max(1, bmp.getWidth()))), false);
            previewImage.setImageBitmap(crisp);
            infoText.setText(bmp.getWidth() + " x " + bmp.getHeight() + " px\nReady for Bedrock Export");
        }
    }

    private Bitmap renderAssembledSkin(Bitmap skin) {
        Bitmap out = Bitmap.createBitmap(128, 192, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        Paint p = new Paint();
        p.setFilterBitmap(false);
        int s = Math.max(1, skin.getWidth() / 64);
        int armW = slimModel ? 3 : 4;
        if (!showBackPreview) {
            c.drawBitmap(skin, new Rect(8*s, 8*s, 16*s, 16*s), new Rect(44, 10, 84, 50), p);
            c.drawBitmap(skin, new Rect(20*s, 20*s, 28*s, 32*s), new Rect(44, 50, 84, 110), p);
            c.drawBitmap(skin, new Rect(44*s, 20*s, (44+armW)*s, 32*s), new Rect(24, 50, 44, 110), p);
            c.drawBitmap(skin, new Rect(36*s, 52*s, (36+armW)*s, 64*s), new Rect(84, 50, 104, 110), p);
            c.drawBitmap(skin, new Rect(4*s, 20*s, 8*s, 32*s), new Rect(44, 110, 64, 170), p);
            c.drawBitmap(skin, new Rect(20*s, 52*s, 24*s, 64*s), new Rect(64, 110, 84, 170), p);
        } else {
            c.drawBitmap(skin, new Rect(24*s, 8*s, 32*s, 16*s), new Rect(44, 10, 84, 50), p);
            c.drawBitmap(skin, new Rect(32*s, 20*s, 40*s, 32*s), new Rect(44, 50, 84, 110), p);
            c.drawBitmap(skin, new Rect(52*s, 20*s, (52+armW)*s, 32*s), new Rect(24, 50, 44, 110), p);
            c.drawBitmap(skin, new Rect(44*s, 52*s, (44+armW)*s, 64*s), new Rect(84, 50, 104, 110), p);
            c.drawBitmap(skin, new Rect(12*s, 20*s, 16*s, 32*s), new Rect(44, 110, 64, 170), p);
            c.drawBitmap(skin, new Rect(28*s, 52*s, 32*s, 64*s), new Rect(64, 110, 84, 170), p);
        }
        return out;
    }

    @SuppressWarnings("deprecation")
    private void openImagePicker() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("image/png");
        startActivityForResult(i, REQ_IMPORT_PNG);
    }

    @SuppressWarnings("deprecation")
    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_IMPORT_PNG && res == RESULT_OK && data != null && data.getData() != null) {
            try (InputStream is = getContentResolver().openInputStream(data.getData())) {
                Bitmap bmp = BitmapFactory.decodeStream(is);
                if (bmp == null) {
                    Toast.makeText(this, "Could not decode PNG image.", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (mode.equals("totem") && bmp.getWidth() >= 64 && bmp.getHeight() >= 64) {
                    bmp = skinToTotem(bmp);
                    Toast.makeText(this, "Skin converted to Bedrock Totem!", Toast.LENGTH_SHORT).show();
                }
                canvasView.setBitmap(bmp);
            } catch (Exception e) {
                Toast.makeText(this, "Import failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void exportPng() {
        try {
            File dir = NLToolsStorage.getExportDir(this, "Images");
            File out = NLToolsStorage.uniqueFile(dir, "nl_" + mode, ".png");
            try (FileOutputStream fos = new FileOutputStream(out)) {
                canvasView.getBitmap().compress(Bitmap.CompressFormat.PNG, 100, fos);
            }
            NLToolsStorage.recordExport(this, out.getAbsolutePath(), out.getName(), toolTitle);
            Toast.makeText(this, "Exported PNG: " + out.getName(), Toast.LENGTH_LONG).show();
            NLToolsStorage.shareFile(this, out, "image/png");
        } catch (Exception e) {
            Toast.makeText(this, "PNG export failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void exportMcpack() {
        try {
            File out;
            Bitmap bmp = canvasView.getBitmap();
            if (mode.equals("skin") || mode.equals("skin_3d")) {
                out = NLPackBuilder.exportSkinMcpack(this, "NL_Custom_Skin", "NL_Skin", slimModel, bmp, toolTitle);
            } else {
                String entry = "textures/blocks/custom.png";
                if (mode.equals("totem")) entry = "textures/items/totem.png";
                else if (mode.equals("crosshair") || mode.equals("heart") || mode.equals("hotbar")) entry = "textures/gui/icons.png";
                else if (mode.equals("cape")) entry = "textures/entity/cape.png";
                else if (mode.equals("sky")) entry = "textures/environment/overworld_cubemap/cubemap_0.png";
                else if (mode.equals("painting")) entry = "textures/painting/kz.png";
                out = NLPackBuilder.exportSingleResourceMcpack(
                        this, "Packs", "NL_" + mode + "_Pack",
                        "Created in NL Tools Studio by NotLexi", entry, bmp, bmp, toolTitle);
            }
            Toast.makeText(this, "Exported .mcpack: " + out.getName(), Toast.LENGTH_LONG).show();
            NLToolsStorage.shareFile(this, out, "application/octet-stream");
        } catch (Exception e) {
            Toast.makeText(this, ".mcpack export failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void updateSwatch(int c) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(c);
        d.setCornerRadius(dp(8));
        d.setStroke(dp(1), Color.WHITE);
        colorSwatch.setBackground(d);
    }

    private MaterialButton topAction(String text, int bg, int fg, View.OnClickListener l) {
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

    private MaterialButton toolBtn(String text, View.OnClickListener l) {
        MaterialButton b = new MaterialButton(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(ColorStateList.valueOf(0xFF1E293B));
        b.setCornerRadius(dp(8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(34));
        lp.bottomMargin = dp(4);
        b.setLayoutParams(lp);
        b.setOnClickListener(l);
        return b;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
