package org.levimc.launcher.nltools;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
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
import android.os.Environment;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class NLPixelStudioActivity extends AppCompatActivity {
    public static final String EXTRA_TOOL_ID = "tool_id";
    public static final String EXTRA_TOOL_TITLE = "tool_title";

    private static final int REQ_IMPORT_PNG = 401;
    private static final int REQ_SKIN_TO_TOTEM = 402;

    private String toolId = "totem_maker";
    private String toolTitle = "3D Totem Creator";

    private NLPixelCanvasView canvasView;
    private NLPreview3DView preview3DView;
    private TextView infoLabel;

    private View activeColorDot;
    private TextView activeColorHex;
    private GridLayout paletteGrid;

    private final List<Integer> paletteColors = new ArrayList<>();
    private final List<TextView> toolButtons = new ArrayList<>();
    private final List<TextView> brushButtons = new ArrayList<>();
    private TextView btnMirror, btnGrid, btnMode3D, btnMode2D, btnSpin;

    private int default3DMode = NLPreview3DView.MODE_2D;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String tId = getIntent().getStringExtra(EXTRA_TOOL_ID);
        if (tId == null) tId = getIntent().getStringExtra("mode");
        if (tId != null && !tId.isEmpty()) toolId = tId;

        String tTitle = getIntent().getStringExtra(EXTRA_TOOL_TITLE);
        if (tTitle != null && !tTitle.isEmpty()) toolTitle = tTitle;
        else toolTitle = formatTitle(toolId);

        initDefaultPalette();
        buildUi();
        loadInitialTemplate();
    }

    private void initDefaultPalette() {
        int[] defaults = new int[]{
                0xFF06B6D4, 0xFF3B82F6, 0xFF8B5CF6, 0xFFEC4899,
                0xFFEF4444, 0xFFF97316, 0xFFEAB308, 0xFF22C55E,
                0xFF10B981, 0xFFFFFFFF, 0xFF94A3B8, 0xFF334155,
                0xFF0F172A, 0xFFFDE68A, 0xFF92400E, 0xFF1D4ED8
        };
        for (int c : defaults) paletteColors.add(c);
    }

    private int dp(int v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private GradientDrawable pill(int fill, int stroke, int radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fill);
        gd.setCornerRadius(dp(radiusDp));
        if (stroke != 0) gd.setStroke(dp(1), stroke);
        return gd;
    }

    private void animateTap(View v) {
        v.animate().scaleX(0.92f).scaleY(0.92f).setDuration(75).withEndAction(() ->
                v.animate().scaleX(1f).scaleY(1f).setDuration(140).setInterpolator(new OvershootInterpolator(1.6f)).start()
        ).start();
    }

    private TextView makeTopBtn(String label, boolean accent, View.OnClickListener onClick) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(12f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(accent ? 0xFF061018 : 0xFFE2E8F0);
        tv.setBackground(pill(accent ? 0xFF06B6D4 : 0xFF162033, accent ? 0xFF67E8F9 : 0xFF27364F, 10));
        tv.setPadding(dp(11), dp(7), dp(11), dp(7));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMarginStart(dp(6));
        tv.setLayoutParams(lp);
        tv.setOnClickListener(v -> {
            animateTap(v);
            onClick.onClick(v);
        });
        return tv;
    }

    private TextView makeSideBtn(String label, View.OnClickListener onClick) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(12f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setTextColor(0xFFE2E8F0);
        tv.setBackground(pill(0xFF162033, 0xFF27364F, 9));
        tv.setPadding(dp(8), dp(8), dp(8), dp(8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(6);
        tv.setLayoutParams(lp);
        tv.setOnClickListener(v -> {
            animateTap(v);
            onClick.onClick(v);
        });
        return tv;
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF060B14);
        root.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));

        // TOP BAR
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setBackgroundColor(0xFF0B1322);
        topBar.setPadding(dp(10), dp(8), dp(10), dp(8));

        TextView backBtn = new TextView(this);
        backBtn.setText("←");
        backBtn.setTextSize(18f);
        backBtn.setTypeface(null, Typeface.BOLD);
        backBtn.setTextColor(0xFFFFFFFF);
        backBtn.setBackground(pill(0xFF162033, 0xFF27364F, 10));
        backBtn.setPadding(dp(11), dp(4), dp(11), dp(6));
        backBtn.setOnClickListener(v -> {
            animateTap(v);
            finish();
        });
        topBar.addView(backBtn);

        TextView titleView = new TextView(this);
        titleView.setText("  " + toolTitle);
        titleView.setTextSize(15f);
        titleView.setTypeface(null, Typeface.BOLD);
        titleView.setTextColor(0xFF22D3EE);
        titleView.setSingleLine(true);
        topBar.addView(titleView);

        HorizontalScrollView actionsScroll = new HorizontalScrollView(this);
        actionsScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout.LayoutParams asLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        asLp.setMarginStart(dp(8));
        actionsScroll.setLayoutParams(asLp);

        LinearLayout actionsRow = new LinearLayout(this);
        actionsRow.setOrientation(LinearLayout.HORIZONTAL);
        actionsRow.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);

        if (isTotemTool()) {
            actionsRow.addView(makeTopBtn("Skin → Totem", true, v -> pickImage(REQ_SKIN_TO_TOTEM)));
        }
        actionsRow.addView(makeTopBtn("Import PNG", false, v -> pickImage(REQ_IMPORT_PNG)));
        actionsRow.addView(makeTopBtn("Undo", false, v -> {
            if (!canvasView.undo()) Toast.makeText(this, "Nothing to undo", Toast.LENGTH_SHORT).show();
        }));
        actionsRow.addView(makeTopBtn("Redo", false, v -> {
            if (!canvasView.redo()) Toast.makeText(this, "Nothing to redo", Toast.LENGTH_SHORT).show();
        }));
        actionsRow.addView(makeTopBtn("Reset", false, v -> loadInitialTemplate()));
        actionsRow.addView(makeTopBtn("Export PNG", false, v -> exportPng()));
        actionsRow.addView(makeTopBtn("Export .mcpack", true, v -> exportMcpack()));

        actionsScroll.addView(actionsRow);
        topBar.addView(actionsScroll);
        root.addView(topBar);

        // MAIN WORKSPACE (3 COLUMNS)
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.HORIZONTAL);
        body.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        // LEFT TOOLBAR
        ScrollView leftScroll = new ScrollView(this);
        leftScroll.setBackgroundColor(0xFF0A111F);
        leftScroll.setLayoutParams(new LinearLayout.LayoutParams(dp(158), LinearLayout.LayoutParams.MATCH_PARENT));
        LinearLayout leftCol = new LinearLayout(this);
        leftCol.setOrientation(LinearLayout.VERTICAL);
        leftCol.setPadding(dp(8), dp(8), dp(8), dp(14));

        // Active Color Header Card (Replaces broken blank cyan button!)
        LinearLayout colorCard = new LinearLayout(this);
        colorCard.setOrientation(LinearLayout.HORIZONTAL);
        colorCard.setGravity(Gravity.CENTER_VERTICAL);
        colorCard.setBackground(pill(0xFF131D30, 0xFF06B6D4, 10));
        colorCard.setPadding(dp(8), dp(7), dp(8), dp(7));
        LinearLayout.LayoutParams ccLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ccLp.bottomMargin = dp(8);
        colorCard.setLayoutParams(ccLp);

        activeColorDot = new View(this);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(24), dp(24));
        dotLp.setMarginEnd(dp(8));
        activeColorDot.setLayoutParams(dotLp);
        colorCard.addView(activeColorDot);

        LinearLayout colorMeta = new LinearLayout(this);
        colorMeta.setOrientation(LinearLayout.VERTICAL);
        colorMeta.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView colorLbl = new TextView(this);
        colorLbl.setText("Active Color");
        colorLbl.setTextSize(10f);
        colorLbl.setTextColor(0xFF94A3B8);
        colorMeta.addView(colorLbl);

        activeColorHex = new TextView(this);
        activeColorHex.setText("#06B6D4");
        activeColorHex.setTextSize(12f);
        activeColorHex.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        activeColorHex.setTextColor(0xFFFFFFFF);
        colorMeta.addView(activeColorHex);
        colorCard.addView(colorMeta);

        colorCard.setOnClickListener(v -> {
            animateTap(v);
            showCustomColorPickerDialog();
        });
        leftCol.addView(colorCard);

        // Tools Section
        addSectionLabel(leftCol, "TOOLS");
        String[] toolNames = new String[]{"✎ Pencil", "⌫ Eraser", "▧ Fill", "◎ Picker", "✥ Pan"};
        for (int i = 0; i < toolNames.length; i++) {
            final int toolIdx = i;
            TextView tb = makeSideBtn(toolNames[i], v -> selectTool(toolIdx));
            toolButtons.add(tb);
            leftCol.addView(tb);
        }

        // Brush Size Row
        addSectionLabel(leftCol, "BRUSH SIZE");
        LinearLayout brushRow = new LinearLayout(this);
        brushRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams brLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        brLp.bottomMargin = dp(8);
        brushRow.setLayoutParams(brLp);
        for (int sz = 1; sz <= 3; sz++) {
            final int fSz = sz;
            TextView bb = new TextView(this);
            bb.setText(sz + "px");
            bb.setTextSize(11f);
            bb.setTypeface(null, Typeface.BOLD);
            bb.setGravity(Gravity.CENTER);
            bb.setPadding(0, dp(6), 0, dp(6));
            LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (sz > 1) bLp.setMarginStart(dp(4));
            bb.setLayoutParams(bLp);
            bb.setOnClickListener(v -> {
                animateTap(v);
                selectBrushSize(fSz);
            });
            brushButtons.add(bb);
            brushRow.addView(bb);
        }
        leftCol.addView(brushRow);

        // Options Section
        addSectionLabel(leftCol, "CANVAS");
        btnMirror = makeSideBtn("Mirror X: OFF", v -> {
            boolean next = !canvasView.isMirrorX();
            canvasView.setMirrorX(next);
            updateToggleStyle(btnMirror, "Mirror X: " + (next ? "ON" : "OFF"), next);
        });
        leftCol.addView(btnMirror);

        btnGrid = makeSideBtn("Grid: ON", v -> {
            boolean next = !canvasView.isShowGrid();
            canvasView.setShowGrid(next);
            updateToggleStyle(btnGrid, "Grid: " + (next ? "ON" : "OFF"), next);
        });
        leftCol.addView(btnGrid);

        LinearLayout zoomRow = new LinearLayout(this);
        zoomRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams zrLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        zrLp.bottomMargin = dp(8);
        zoomRow.setLayoutParams(zrLp);
        TextView zIn = makeSideBtn("Zoom +", v -> canvasView.zoomIn());
        zIn.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView zOut = makeSideBtn("Zoom -", v -> canvasView.zoomOut());
        LinearLayout.LayoutParams zoLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        zoLp.setMarginStart(dp(4));
        zOut.setLayoutParams(zoLp);
        zoomRow.addView(zIn);
        zoomRow.addView(zOut);
        leftCol.addView(zoomRow);

        // Palette Section + Custom Color Add Button
        addSectionLabel(leftCol, "COLORS");
        TextView customColorBtn = makeSideBtn("+ Custom Color", v -> showCustomColorPickerDialog());
        customColorBtn.setBackground(pill(0xFF0E2A3A, 0xFF06B6D4, 9));
        customColorBtn.setTextColor(0xFF67E8F9);
        leftCol.addView(customColorBtn);

        paletteGrid = new GridLayout(this);
        paletteGrid.setColumnCount(4);
        paletteGrid.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        leftCol.addView(paletteGrid);

        leftScroll.addView(leftCol);
        body.addView(leftScroll);

        // CENTER CANVAS
        canvasView = new NLPixelCanvasView(this);
        canvasView.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        canvasView.setListener(new NLPixelCanvasView.OnCanvasChangeListener() {
            @Override
            public void onBitmapChanged(Bitmap bitmap) {
                preview3DView.setSourceBitmap(bitmap);
                updateInfoLabel(bitmap);
            }
            @Override
            public void onColorPicked(int color) {
                selectColor(color);
                selectTool(NLPixelCanvasView.TOOL_PENCIL);
            }
        });
        body.addView(canvasView);

        // RIGHT LIVE 3D / 2D PREVIEW PANEL
        LinearLayout rightCol = new LinearLayout(this);
        rightCol.setOrientation(LinearLayout.VERTICAL);
        rightCol.setBackgroundColor(0xFF0A111F);
        rightCol.setPadding(dp(8), dp(8), dp(8), dp(8));
        rightCol.setLayoutParams(new LinearLayout.LayoutParams(dp(196), LinearLayout.LayoutParams.MATCH_PARENT));

        TextView pvTitle = new TextView(this);
        pvTitle.setText("Live 3D / 2D Preview");
        pvTitle.setTextSize(13f);
        pvTitle.setTypeface(null, Typeface.BOLD);
        pvTitle.setTextColor(0xFF22D3EE);
        pvTitle.setPadding(0, 0, 0, dp(6));
        rightCol.addView(pvTitle);

        // 3D | 2D | Spin Row
        LinearLayout modeRow = new LinearLayout(this);
        modeRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams mrLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mrLp.bottomMargin = dp(8);
        modeRow.setLayoutParams(mrLp);

        btnMode3D = new TextView(this);
        btnMode3D.setText("3D");
        btnMode3D.setTextSize(11f);
        btnMode3D.setTypeface(null, Typeface.BOLD);
        btnMode3D.setGravity(Gravity.CENTER);
        btnMode3D.setPadding(0, dp(6), 0, dp(6));
        btnMode3D.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        btnMode3D.setOnClickListener(v -> {
            animateTap(v);
            setPreviewMode(default3DMode == NLPreview3DView.MODE_2D ? NLPreview3DView.MODE_BLOCK_3D : default3DMode);
        });

        btnMode2D = new TextView(this);
        btnMode2D.setText("2D");
        btnMode2D.setTextSize(11f);
        btnMode2D.setTypeface(null, Typeface.BOLD);
        btnMode2D.setGravity(Gravity.CENTER);
        btnMode2D.setPadding(0, dp(6), 0, dp(6));
        LinearLayout.LayoutParams m2Lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        m2Lp.setMarginStart(dp(4));
        btnMode2D.setLayoutParams(m2Lp);
        btnMode2D.setOnClickListener(v -> {
            animateTap(v);
            setPreviewMode(isHudTool() ? NLPreview3DView.MODE_HUD_2D : NLPreview3DView.MODE_2D);
        });

        btnSpin = new TextView(this);
        btnSpin.setText("Spin");
        btnSpin.setTextSize(11f);
        btnSpin.setTypeface(null, Typeface.BOLD);
        btnSpin.setGravity(Gravity.CENTER);
        btnSpin.setPadding(0, dp(6), 0, dp(6));
        LinearLayout.LayoutParams spLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        spLp.setMarginStart(dp(4));
        btnSpin.setLayoutParams(spLp);
        btnSpin.setOnClickListener(v -> {
            animateTap(v);
            boolean next = !preview3DView.isAutoSpin();
            preview3DView.setAutoSpin(next);
            updateToggleStyle(btnSpin, "Spin", next);
        });

        modeRow.addView(btnMode3D);
        modeRow.addView(btnMode2D);
        modeRow.addView(btnSpin);
        rightCol.addView(modeRow);

        preview3DView = new NLPreview3DView(this);
        preview3DView.setBackground(pill(0xFF070C16, 0xFF1E3A5F, 12));
        LinearLayout.LayoutParams pvLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        pvLp.bottomMargin = dp(8);
        preview3DView.setLayoutParams(pvLp);
        rightCol.addView(preview3DView);

        infoLabel = new TextView(this);
        infoLabel.setText("Drag preview to rotate 3D");
        infoLabel.setTextSize(11f);
        infoLabel.setGravity(Gravity.CENTER);
        infoLabel.setTextColor(0xFF94A3B8);
        rightCol.addView(infoLabel);

        body.addView(rightCol);
        root.addView(body);

        setContentView(root);

        // Smooth entrance animation
        root.setAlpha(0f);
        root.animate().alpha(1f).setDuration(220).setInterpolator(new DecelerateInterpolator()).start();

        selectTool(NLPixelCanvasView.TOOL_PENCIL);
        selectBrushSize(1);
        updateToggleStyle(btnMirror, "Mirror X: OFF", false);
        updateToggleStyle(btnGrid, "Grid: ON", true);
        selectColor(0xFF06B6D4);
    }

    private void addSectionLabel(LinearLayout parent, String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(10f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(0xFF64748B);
        tv.setPadding(dp(2), dp(6), 0, dp(4));
        parent.addView(tv);
    }

    private void updateToggleStyle(TextView tv, String label, boolean active) {
        tv.setText(label);
        tv.setTextColor(active ? 0xFF061018 : 0xFFCBD5E1);
        tv.setBackground(pill(active ? 0xFF06B6D4 : 0xFF162033, active ? 0xFF67E8F9 : 0xFF27364F, 9));
    }

    private void selectTool(int toolIdx) {
        canvasView.setTool(toolIdx);
        for (int i = 0; i < toolButtons.size(); i++) {
            boolean active = (i == toolIdx);
            TextView tb = toolButtons.get(i);
            tb.setTextColor(active ? 0xFF061018 : 0xFFE2E8F0);
            tb.setBackground(pill(active ? 0xFF06B6D4 : 0xFF162033, active ? 0xFF67E8F9 : 0xFF27364F, 9));
        }
    }

    private void selectBrushSize(int size) {
        canvasView.setBrushSize(size);
        for (int i = 0; i < brushButtons.size(); i++) {
            boolean active = (i + 1 == size);
            TextView bb = brushButtons.get(i);
            bb.setTextColor(active ? 0xFF061018 : 0xFFCBD5E1);
            bb.setBackground(pill(active ? 0xFF06B6D4 : 0xFF162033, active ? 0xFF67E8F9 : 0xFF27364F, 8));
        }
    }

    private void selectColor(int color) {
        canvasView.setColor(color);
        activeColorDot.setBackground(pill(color, 0xFFFFFFFF, 12));
        activeColorHex.setText(String.format("#%06X", (0xFFFFFF & color)));
        rebuildPaletteGrid();
    }

    private void rebuildPaletteGrid() {
        paletteGrid.removeAllViews();
        int active = canvasView.getColor();
        int sw = dp(31);
        for (int c : paletteColors) {
            boolean isSelected = ((c & 0xFFFFFF) == (active & 0xFFFFFF));
            TextView swatch = new TextView(this);
            swatch.setGravity(Gravity.CENTER);
            swatch.setText(isSelected ? "✓" : "");
            swatch.setTextSize(13f);
            swatch.setTypeface(null, Typeface.BOLD);
            int lum = (Color.red(c) * 299 + Color.green(c) * 587 + Color.blue(c) * 114) / 1000;
            swatch.setTextColor(lum > 150 ? 0xFF000000 : 0xFFFFFFFF);

            GradientDrawable bg = new GradientDrawable();
            bg.setColor(c);
            bg.setCornerRadius(dp(7));
            bg.setStroke(dp(isSelected ? 2 : 1), isSelected ? 0xFFFFFFFF : 0x44FFFFFF);
            swatch.setBackground(bg);

            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = sw;
            lp.height = sw;
            lp.setMargins(dp(2), dp(2), dp(2), dp(2));
            swatch.setLayoutParams(lp);
            swatch.setOnClickListener(v -> {
                animateTap(v);
                selectColor(c);
                if (canvasView.getTool() == NLPixelCanvasView.TOOL_ERASER || canvasView.getTool() == NLPixelCanvasView.TOOL_PAN) {
                    selectTool(NLPixelCanvasView.TOOL_PENCIL);
                }
            });
            paletteGrid.addView(swatch);
        }
    }

    private void showCustomColorPickerDialog() {
        int cur = canvasView.getColor();
        final int[] rgb = new int[]{Color.red(cur), Color.green(cur), Color.blue(cur)};

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundColor(0xFF0D1526);
        box.setPadding(dp(18), dp(16), dp(18), dp(12));

        View previewBox = new View(this);
        previewBox.setBackground(pill(cur, 0xFFFFFFFF, 12));
        LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(52));
        pLp.bottomMargin = dp(12);
        previewBox.setLayoutParams(pLp);
        box.addView(previewBox);

        EditText hexEdit = new EditText(this);
        hexEdit.setText(String.format("#%06X", (0xFFFFFF & cur)));
        hexEdit.setTextColor(0xFFFFFFFF);
        hexEdit.setBackground(pill(0xFF162033, 0xFF334155, 8));
        hexEdit.setPadding(dp(10), dp(8), dp(10), dp(8));
        hexEdit.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        box.addView(hexEdit);

        String[] names = new String[]{"Red", "Green", "Blue"};
        int[] labelCols = new int[]{0xFFEF4444, 0xFF22C55E, 0xFF3B82F6};
        SeekBar[] bars = new SeekBar[3];
        TextView[] vals = new TextView[3];
        final boolean[] updating = new boolean[]{false};

        for (int i = 0; i < 3; i++) {
            final int idx = i;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(8), 0, 0);

            TextView lbl = new TextView(this);
            lbl.setText(names[i]);
            lbl.setTextColor(labelCols[i]);
            lbl.setTypeface(null, Typeface.BOLD);
            lbl.setWidth(dp(50));
            row.addView(lbl);

            SeekBar sb = new SeekBar(this);
            sb.setMax(255);
            sb.setProgress(rgb[i]);
            sb.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            bars[i] = sb;
            row.addView(sb);

            TextView vt = new TextView(this);
            vt.setText(String.valueOf(rgb[i]));
            vt.setTextColor(0xFFE2E8F0);
            vt.setWidth(dp(34));
            vt.setGravity(Gravity.END);
            vals[i] = vt;
            row.addView(vt);

            sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    rgb[idx] = progress;
                    vals[idx].setText(String.valueOf(progress));
                    int col = Color.rgb(rgb[0], rgb[1], rgb[2]);
                    previewBox.setBackground(pill(col, 0xFFFFFFFF, 12));
                    if (!updating[0]) {
                        updating[0] = true;
                        hexEdit.setText(String.format("#%06X", (0xFFFFFF & col)));
                        updating[0] = false;
                    }
                }
                @Override public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override public void onStopTrackingTouch(SeekBar seekBar) {}
            });
            box.addView(row);
        }

        hexEdit.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) {}
            @Override
            public void afterTextChanged(Editable s) {
                if (updating[0]) return;
                String raw = s.toString().trim();
                if (!raw.startsWith("#")) raw = "#" + raw;
                if (raw.length() == 7) {
                    try {
                        int parsed = Color.parseColor(raw);
                        updating[0] = true;
                        bars[0].setProgress(Color.red(parsed));
                        bars[1].setProgress(Color.green(parsed));
                        bars[2].setProgress(Color.blue(parsed));
                        previewBox.setBackground(pill(parsed, 0xFFFFFFFF, 12));
                        updating[0] = false;
                    } catch (Exception ignored) {}
                }
            }
        });

        new AlertDialog.Builder(this)
                .setTitle("Custom Color Picker")
                .setView(box)
                .setPositiveButton("Use & Add to Palette", (d, w) -> {
                    int chosen = Color.rgb(rgb[0], rgb[1], rgb[2]);
                    if (!paletteColors.contains(chosen)) {
                        paletteColors.add(chosen);
                    }
                    selectColor(chosen);
                })
                .setNeutralButton("Use Only", (d, w) -> {
                    selectColor(Color.rgb(rgb[0], rgb[1], rgb[2]));
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void setPreviewMode(int m) {
        preview3DView.setMode(m);
        boolean is3D = (m != NLPreview3DView.MODE_2D && m != NLPreview3DView.MODE_HUD_2D);
        updateToggleStyle(btnMode3D, "3D", is3D);
        updateToggleStyle(btnMode2D, "2D", !is3D);
        btnSpin.setVisibility(is3D ? View.VISIBLE : View.GONE);
        updateToggleStyle(btnSpin, "Spin", preview3DView.isAutoSpin());
        updateInfoLabel(canvasView.getBitmap());
    }

    private void updateInfoLabel(Bitmap bmp) {
        if (bmp == null) return;
        boolean is3D = (preview3DView.getMode() != NLPreview3DView.MODE_2D && preview3DView.getMode() != NLPreview3DView.MODE_HUD_2D);
        infoLabel.setText(bmp.getWidth() + " x " + bmp.getHeight() + " px\n" + (is3D ? "Drag to rotate 3D" : "Crisp 2D Preview"));
    }

    private boolean isTotemTool() {
        return toolId.contains("totem");
    }

    private boolean isSkinTool() {
        return toolId.contains("skin") && !toolId.contains("totem");
    }

    private boolean isCapeTool() {
        return toolId.contains("cape");
    }

    private boolean isHudTool() {
        return toolId.contains("heart") || toolId.contains("crosshair") || toolId.contains("hotbar");
    }

    private String formatTitle(String id) {
        if (id.contains("totem")) return "3D Totem Creator";
        if (id.contains("cape")) return "3D Cape Editor";
        if (id.contains("skin")) return "3D Skin Studio";
        if (id.contains("heart")) return "Heart Texture Editor";
        if (id.contains("crosshair")) return "Crosshair Editor";
        if (id.contains("hotbar")) return "Hotbar GUI Editor";
        return "Pixel & Texture Studio";
    }

    private void loadInitialTemplate() {
        Bitmap bmp;
        canvasView.setGuideRect(null);
        if (isTotemTool()) {
            bmp = createDefaultTotemBitmap();
            default3DMode = NLPreview3DView.MODE_TOTEM_3D;
        } else if (isCapeTool()) {
            bmp = createDefaultCapeBitmap();
            canvasView.setGuideRect(new Rect(1, 1, 22, 17));
            default3DMode = NLPreview3DView.MODE_CAPE_3D;
        } else if (isSkinTool()) {
            bmp = createDefaultSkinBitmap();
            default3DMode = NLPreview3DView.MODE_SKIN_3D;
        } else if (toolId.contains("heart")) {
            bmp = createDefaultHeartBitmap();
            default3DMode = NLPreview3DView.MODE_HUD_2D;
        } else if (toolId.contains("crosshair")) {
            bmp = createDefaultCrosshairBitmap();
            default3DMode = NLPreview3DView.MODE_2D;
        } else {
            bmp = createDefaultBlockBitmap();
            default3DMode = NLPreview3DView.MODE_BLOCK_3D;
        }
        canvasView.setBitmap(bmp);
        preview3DView.setSourceBitmap(bmp);
        setPreviewMode(default3DMode);
    }

    private Bitmap createDefaultTotemBitmap() {
        Bitmap b = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888);
        int g1 = 0xFFFACC15, g2 = 0xFFEAB308, g3 = 0xFFCA8A04, eye = 0xFF06B6D4, hi = 0xFFFEF08A;
        // Head
        for (int y = 2; y <= 6; y++) for (int x = 5; x <= 10; x++) b.setPixel(x, y, g1);
        for (int x = 5; x <= 10; x++) b.setPixel(x, 2, hi);
        b.setPixel(6, 4, eye); b.setPixel(9, 4, eye);
        b.setPixel(7, 5, g3); b.setPixel(8, 5, g3);
        // Wings/Arms
        for (int y = 7; y <= 9; y++) for (int x = 2; x <= 13; x++) b.setPixel(x, y, (x < 5 || x > 10) ? g2 : g1);
        // Torso
        for (int y = 10; y <= 12; y++) for (int x = 5; x <= 10; x++) b.setPixel(x, y, g2);
        b.setPixel(7, 10, eye); b.setPixel(8, 10, eye);
        // Base
        for (int y = 13; y <= 14; y++) for (int x = 6; x <= 9; x++) b.setPixel(x, y, g3);
        return b;
    }

    private Bitmap createDefaultCapeBitmap() {
        Bitmap b = Bitmap.createBitmap(64, 32, Bitmap.Config.ARGB_8888);
        // Front (1..10, 1..16) and Back (12..21, 1..16)
        for (int y = 1; y <= 16; y++) {
            for (int x = 1; x <= 10; x++) {
                boolean border = (x == 1 || x == 10 || y == 1 || y == 16);
                b.setPixel(x, y, border ? 0xFF06B6D4 : 0xFF0F172A);
            }
            for (int x = 12; x <= 21; x++) {
                b.setPixel(x, y, 0xFF1E293B);
            }
        }
        // Cyan diamond emblem in center of cape front
        int[] xs = {5, 6, 4, 5, 6, 7, 5, 6};
        int[] ys = {6, 6, 7, 7, 7, 7, 8, 8};
        for (int i = 0; i < xs.length; i++) b.setPixel(xs[i], ys[i], 0xFF22D3EE);
        return b;
    }

    private Bitmap createDefaultSkinBitmap() {
        Bitmap b = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint p = new Paint();
        p.setColor(0xFFF1C27D); c.drawRect(8, 8, 16, 16, p); // Head front
        p.setColor(0xFF1E293B); c.drawRect(8, 0, 16, 8, p); c.drawRect(24, 8, 32, 16, p); c.drawRect(0, 8, 8, 16, p); c.drawRect(16, 8, 24, 16, p);
        p.setColor(0xFF06B6D4); c.drawRect(9, 11, 11, 12, p); c.drawRect(13, 11, 15, 12, p); // Eyes
        p.setColor(0xFF06B6D4); c.drawRect(16, 20, 40, 32, p); // Body
        p.setColor(0xFF0F172A); c.drawRect(40, 20, 56, 32, p); c.drawRect(32, 52, 48, 64, p); // Arms
        p.setColor(0xFF1D4ED8); c.drawRect(0, 20, 16, 32, p); c.drawRect(16, 52, 32, 64, p); // Legs
        return b;
    }

    private Bitmap createDefaultHeartBitmap() {
        Bitmap b = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888);
        String[] rows = {
                "................",
                "................",
                "....XXX..XXX....",
                "...XXXXX.XXXX...",
                "..XXXXXXXXXXXX..",
                "..XXXXXXXXXXXX..",
                "..XXXXXXXXXXXX..",
                "...XXXXXXXXXX...",
                "....XXXXXXXX....",
                ".....XXXXXX.....",
                "......XXXX......",
                ".......XX.......",
                "................",
                "................",
                "................",
                "................"
        };
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                if (rows[y].charAt(x) == 'X') b.setPixel(x, y, 0xFFEF4444);
            }
        }
        b.setPixel(4, 4, 0xFFFFFFFF);
        b.setPixel(5, 4, 0xFFFFFFFF);
        return b;
    }

    private Bitmap createDefaultCrosshairBitmap() {
        Bitmap b = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888);
        for (int i = 3; i <= 12; i++) {
            b.setPixel(7, i, 0xFF06B6D4);
            b.setPixel(i, 7, 0xFF06B6D4);
        }
        b.setPixel(7, 7, 0xFFFFFFFF);
        return b;
    }

    private Bitmap createDefaultBlockBitmap() {
        Bitmap b = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                boolean edge = (x == 0 || y == 0 || x == 15 || y == 15);
                b.setPixel(x, y, edge ? 0xFF06B6D4 : ((x + y) % 2 == 0 ? 0xFF1E293B : 0xFF0F172A));
            }
        }
        return b;
    }

    private void pickImage(int reqCode) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("image/*");
        startActivityForResult(i, reqCode);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) return;
        try (InputStream is = getContentResolver().openInputStream(data.getData())) {
            Bitmap loaded = BitmapFactory.decodeStream(is);
            if (loaded == null) return;
            if (requestCode == REQ_SKIN_TO_TOTEM) {
                Bitmap totem = convertSkinToTotem(loaded);
                canvasView.setBitmap(totem);
                preview3DView.setSourceBitmap(totem);
                setPreviewMode(NLPreview3DView.MODE_TOTEM_3D);
                Toast.makeText(this, "Skin converted to 3D Totem!", Toast.LENGTH_SHORT).show();
            } else if (requestCode == REQ_IMPORT_PNG) {
                int tw = canvasView.getBitmap() != null ? canvasView.getBitmap().getWidth() : 16;
                int th = canvasView.getBitmap() != null ? canvasView.getBitmap().getHeight() : 16;
                Bitmap scaled = Bitmap.createScaledBitmap(loaded, tw, th, false);
                canvasView.setBitmap(scaled);
                preview3DView.setSourceBitmap(scaled);
                Toast.makeText(this, "PNG Imported!", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "Import error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private Bitmap convertSkinToTotem(Bitmap skin) {
        Bitmap s = Bitmap.createScaledBitmap(skin, 64, 64, false);
        Bitmap out = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        Paint p = new Paint();
        p.setFilterBitmap(false);
        // Head (8,8,8x8) -> (4,1,8x8)
        c.drawBitmap(s, new Rect(8, 8, 16, 16), new Rect(4, 1, 12, 9), p);
        // Body (20,20,8x12) -> (5,9,6x4)
        c.drawBitmap(s, new Rect(20, 20, 28, 32), new Rect(5, 9, 11, 13), p);
        // Arms -> (2,9,3x3) and (11,9,3x3)
        c.drawBitmap(s, new Rect(44, 20, 48, 32), new Rect(2, 9, 5, 12), p);
        c.drawBitmap(s, new Rect(36, 52, 40, 64), new Rect(11, 9, 14, 12), p);
        // Legs -> (5,13,3x2) and (8,13,3x2)
        c.drawBitmap(s, new Rect(4, 20, 8, 32), new Rect(5, 13, 8, 15), p);
        c.drawBitmap(s, new Rect(20, 52, 24, 64), new Rect(8, 13, 11, 15), p);
        return out;
    }

    private File getExportDir() {
        File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "NL_Launcher_Exports");
        if (!dir.exists() && !dir.mkdirs()) {
            dir = new File(getExternalFilesDir(null), "NL_Launcher_Exports");
            dir.mkdirs();
        }
        return dir;
    }

    private void exportPng() {
        Bitmap bmp = canvasView.getBitmap();
        if (bmp == null) return;
        try {
            File out = new File(getExportDir(), "nl_" + toolId + "_" + System.currentTimeMillis() + ".png");
            try (FileOutputStream fos = new FileOutputStream(out)) {
                bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
            }
            Toast.makeText(this, "Saved PNG: " + out.getName(), Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "Export failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void exportMcpack() {
        Bitmap bmp = canvasView.getBitmap();
        if (bmp == null) return;
        try {
            String packName = "NL_" + toolId + "_" + System.currentTimeMillis();
            File out = new File(getExportDir(), packName + ".mcpack");
            ByteArrayOutputStream pngBytes = new ByteArrayOutputStream();
            bmp.compress(Bitmap.CompressFormat.PNG, 100, pngBytes);

            String manifest = "{\n"
                    + "  \"format_version\": 2,\n"
                    + "  \"header\": {\n"
                    + "    \"name\": \"" + toolTitle + " (NL Launcher)\",\n"
                    + "    \"description\": \"Created with NL Tools Studio\",\n"
                    + "    \"uuid\": \"" + UUID.randomUUID() + "\",\n"
                    + "    \"version\": [1, 0, 0],\n"
                    + "    \"min_engine_version\": [1, 20, 0]\n"
                    + "  },\n"
                    + "  \"modules\": [{\n"
                    + "    \"type\": \"resources\",\n"
                    + "    \"uuid\": \"" + UUID.randomUUID() + "\",\n"
                    + "    \"version\": [1, 0, 0]\n"
                    + "  }]\n"
                    + "}";

            String texPath = "textures/items/totem.png";
            if (isCapeTool()) texPath = "textures/entity/cape.png";
            else if (isSkinTool()) texPath = "textures/entity/steve.png";
            else if (toolId.contains("heart")) texPath = "textures/ui/heart.png";
            else if (toolId.contains("crosshair")) texPath = "textures/ui/cross_hair.png";

            try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(out))) {
                zos.putNextEntry(new ZipEntry("manifest.json"));
                zos.write(manifest.getBytes(StandardCharsets.UTF_8));
                zos.closeEntry();

                zos.putNextEntry(new ZipEntry("pack_icon.png"));
                zos.write(pngBytes.toByteArray());
                zos.closeEntry();

                zos.putNextEntry(new ZipEntry(texPath));
                zos.write(pngBytes.toByteArray());
                zos.closeEntry();
            }
            Toast.makeText(this, "Saved .mcpack: " + out.getName(), Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "MCPACK failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}
