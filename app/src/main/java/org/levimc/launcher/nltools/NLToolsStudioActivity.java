package org.levimc.launcher.nltools;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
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
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class NLToolsStudioActivity extends AppCompatActivity {

    private static class ToolCard {
        final String id;
        final String title;
        final String desc;
        final String category;
        final String badge;
        final int accentColor;
        final Class<?> targetClass;

        ToolCard(String id, String title, String desc, String category, String badge, int accentColor, Class<?> targetClass) {
            this.id = id;
            this.title = title;
            this.desc = desc;
            this.category = category;
            this.badge = badge;
            this.accentColor = accentColor;
            this.targetClass = targetClass;
        }
    }

    private final List<ToolCard> allTools = new ArrayList<>();
    private final List<TextView> categoryChips = new ArrayList<>();
    private final String[] categories = new String[]{
            "All", "3D & Skins", "Textures & GUI", "Add-on Studio", "Pack Tools", "Utilities"
    };

    private String selectedCategory = "All";
    private String searchQuery = "";
    private GridLayout cardsGrid;
    private TextView countLabel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        populateTools();
        buildUi();
        renderCards(true);
    }

    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    private void populateTools() {
        // 3D & Skins
        allTools.add(new ToolCard("totem_maker", "3D Totem Creator", "Paint & spin live 3D Totem + Skin → Totem + .mcpack", "3D & Skins", "3D", 0xFFFACC15, NLPixelStudioActivity.class));
        allTools.add(new ToolCard("skin_to_totem", "Skin → 3D Totem", "Convert any Minecraft skin PNG into a 3D Totem pack", "3D & Skins", "ST", 0xFF06B6D4, NLPixelStudioActivity.class));
        allTools.add(new ToolCard("skin_editor", "3D Skin Studio", "Paint 64x64 skins with live rotatable 3D character", "3D & Skins", "SK", 0xFF38BDF8, NLPixelStudioActivity.class));
        allTools.add(new ToolCard("cape_editor", "3D Cape Editor", "Design Bedrock capes with live 3D cape preview", "3D & Skins", "CP", 0xFF8B5CF6, NLPixelStudioActivity.class));
        allTools.add(new ToolCard("model_3d", "3D Model Viewer", "Interactive .geo.json 3D viewer, cube builder & export", "3D & Skins", "GEO", 0xFF10B981, NLModel3DActivity.class));

        // Textures & GUI
        allTools.add(new ToolCard("heart_editor", "Heart Texture Editor", "Custom HUD hearts with live HUD bar preview & .mcpack", "Textures & GUI", "HP", 0xFFEF4444, NLPixelStudioActivity.class));
        allTools.add(new ToolCard("crosshair_editor", "Crosshair Editor", "Design crisp PvP crosshairs & export resource pack", "Textures & GUI", "CH", 0xFF22D3EE, NLPixelStudioActivity.class));
        allTools.add(new ToolCard("hotbar_editor", "Hotbar GUI Editor", "Customize Bedrock hotbar textures & pack export", "Textures & GUI", "HB", 0xFFF97316, NLPixelStudioActivity.class));
        allTools.add(new ToolCard("texture_maker", "3D Block Texture", "Paint 16x16 block textures with live 3D cube preview", "Textures & GUI", "TX", 0xFF3B82F6, NLPixelStudioActivity.class));

        // Add-on Studio
        allTools.add(new ToolCard("manifest_gen", "Manifest v2 Builder", "Generate valid Bedrock BP/RP manifest.json with UUIDs", "Add-on Studio", "MF", 0xFF06B6D4, NLAddonStudioActivity.class));
        allTools.add(new ToolCard("custom_item", "Custom Item Studio", "Create Bedrock custom item JSON + .mcpack", "Add-on Studio", "IT", 0xFFEC4899, NLAddonStudioActivity.class));
        allTools.add(new ToolCard("custom_block", "Custom Block Studio", "Create Bedrock custom block JSON + .mcpack", "Add-on Studio", "BL", 0xFF22C55E, NLAddonStudioActivity.class));
        allTools.add(new ToolCard("custom_entity", "Custom Entity Studio", "Generate Bedrock entity behavior JSON templates", "Add-on Studio", "EN", 0xFFA855F7, NLAddonStudioActivity.class));
        allTools.add(new ToolCard("recipe_loot", "Recipe & Loot Maker", "Build crafting recipes, loot tables & spawn rules", "Add-on Studio", "RC", 0xFFEAB308, NLAddonStudioActivity.class));
        allTools.add(new ToolCard("script_api", "Script API Studio", "Generate @minecraft/server JS scripts + validator", "Add-on Studio", "JS", 0xFF38BDF8, NLAddonStudioActivity.class));

        // Pack Tools
        allTools.add(new ToolCard("pack_inspector", "MCPACK Inspector", "Inspect files, textures & manifest inside any .mcpack", "Pack Tools", "IN", 0xFF06B6D4, NLPackToolsActivity.class));
        allTools.add(new ToolCard("pack_doctor", "Pack Doctor", "Scan & auto-repair broken Bedrock packs & manifests", "Pack Tools", "DR", 0xFF10B981, NLPackToolsActivity.class));
        allTools.add(new ToolCard("pack_extractor", "MCPACK → PNG Extract", "Extract all PNG textures out of any .mcpack file", "Pack Tools", "EX", 0xFFF97316, NLPackToolsActivity.class));
        allTools.add(new ToolCard("pack_merger", "Pack Merger", "Combine two .mcpack files into a single pack", "Pack Tools", "MG", 0xFF8B5CF6, NLPackToolsActivity.class));

        // Utilities
        allTools.add(new ToolCard("uuid_gen", "UUID Generator", "One-tap fresh v4 UUIDs for Bedrock add-ons", "Utilities", "ID", 0xFF06B6D4, NLQuickUtilsActivity.class));
        allTools.add(new ToolCard("color_motd", "Color & MOTD (§)", "Preview Minecraft § color codes & server MOTD", "Utilities", "§", 0xFFEC4899, NLQuickUtilsActivity.class));
        allTools.add(new ToolCard("coord_calc", "Nether Coord Calc", "Instant Overworld ↔ Nether portal coordinates", "Utilities", "XY", 0xFFEF4444, NLQuickUtilsActivity.class));
        allTools.add(new ToolCard("tellraw_gen", "Tellraw & Gradient", "Generate /tellraw JSON & block color gradients", "Utilities", "TR", 0xFF22C55E, NLQuickUtilsActivity.class));
    }

    private int dp(int v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private GradientDrawable box(int fill, int stroke, int radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fill);
        gd.setCornerRadius(dp(radiusDp));
        if (stroke != 0) gd.setStroke(dp(1), stroke);
        return gd;
    }

    private void animateTap(View v, Runnable endAction) {
        v.animate().scaleX(0.94f).scaleY(0.94f).setDuration(80).withEndAction(() ->
                v.animate().scaleX(1f).scaleY(1f).setDuration(140)
                        .setInterpolator(new OvershootInterpolator(1.5f))
                        .withEndAction(endAction).start()
        ).start();
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF060B14);
        root.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));

        // HEADER WITH NL LOGO + SEARCH
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(0xFF0B1322);
        header.setPadding(dp(14), dp(10), dp(14), dp(10));

        TextView backBtn = new TextView(this);
        backBtn.setText("←");
        backBtn.setTextSize(18f);
        backBtn.setTypeface(null, Typeface.BOLD);
        backBtn.setTextColor(0xFFFFFFFF);
        backBtn.setBackground(box(0xFF162033, 0xFF27364F, 10));
        backBtn.setPadding(dp(12), dp(5), dp(12), dp(7));
        backBtn.setOnClickListener(v -> animateTap(v, this::finish));
        header.addView(backBtn);

        // Real NL Logo from assets
        Bitmap logoBmp = null;
        try (InputStream is = getAssets().open("nl_logo_bgr.webp")) {
            logoBmp = BitmapFactory.decodeStream(is);
        } catch (Exception ignored) {}

        if (logoBmp != null) {
            ImageView logoIv = new ImageView(this);
            logoIv.setImageBitmap(logoBmp);
            logoIv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            LinearLayout.LayoutParams lLp = new LinearLayout.LayoutParams(dp(34), dp(34));
            lLp.setMarginStart(dp(10));
            logoIv.setLayoutParams(lLp);
            header.addView(logoIv);
        } else {
            TextView nlBadge = new TextView(this);
            nlBadge.setText("NL");
            nlBadge.setTextSize(13f);
            nlBadge.setTypeface(null, Typeface.BOLD);
            nlBadge.setTextColor(0xFF061018);
            nlBadge.setGravity(Gravity.CENTER);
            nlBadge.setBackground(box(0xFF06B6D4, 0xFF67E8F9, 10));
            LinearLayout.LayoutParams lLp = new LinearLayout.LayoutParams(dp(34), dp(34));
            lLp.setMarginStart(dp(10));
            nlBadge.setLayoutParams(lLp);
            header.addView(nlBadge);
        }

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tcLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tcLp.setMarginStart(dp(10));
        titleCol.setLayoutParams(tcLp);

        TextView hTitle = new TextView(this);
        hTitle.setText("NL TOOLS STUDIO");
        hTitle.setTextSize(16f);
        hTitle.setTypeface(null, Typeface.BOLD);
        hTitle.setTextColor(0xFF22D3EE);
        titleCol.addView(hTitle);

        countLabel = new TextView(this);
        countLabel.setText("Minecraft Bedrock Creator Suite • Offline");
        countLabel.setTextSize(11f);
        countLabel.setTextColor(0xFF94A3B8);
        titleCol.addView(countLabel);
        header.addView(titleCol);

        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
        header.addView(spacer);

        EditText searchBox = new EditText(this);
        searchBox.setHint("Search tools...");
        searchBox.setHintTextColor(0xFF64748B);
        searchBox.setTextColor(0xFFFFFFFF);
        searchBox.setTextSize(13f);
        searchBox.setSingleLine(true);
        searchBox.setBackground(box(0xFF131D30, 0xFF27364F, 12));
        searchBox.setPadding(dp(12), dp(7), dp(12), dp(7));
        searchBox.setLayoutParams(new LinearLayout.LayoutParams(dp(190), LinearLayout.LayoutParams.WRAP_CONTENT));
        searchBox.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) {}
            @Override
            public void afterTextChanged(Editable s) {
                searchQuery = s.toString().trim().toLowerCase(Locale.ROOT);
                renderCards(false);
            }
        });
        header.addView(searchBox);
        root.addView(header);

        // CATEGORY TABS ROW
        HorizontalScrollView catScroll = new HorizontalScrollView(this);
        catScroll.setHorizontalScrollBarEnabled(false);
        catScroll.setBackgroundColor(0xFF09101D);
        catScroll.setPadding(dp(12), dp(8), dp(12), dp(8));

        LinearLayout catRow = new LinearLayout(this);
        catRow.setOrientation(LinearLayout.HORIZONTAL);
        for (String cat : categories) {
            TextView chip = new TextView(this);
            chip.setText(cat);
            chip.setTextSize(12f);
            chip.setTypeface(null, Typeface.BOLD);
            chip.setPadding(dp(14), dp(7), dp(14), dp(7));
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            cp.setMarginEnd(dp(8));
            chip.setLayoutParams(cp);
            chip.setOnClickListener(v -> animateTap(v, () -> {
                selectedCategory = cat;
                updateCategoryChips();
                renderCards(true);
            }));
            categoryChips.add(chip);
            catRow.addView(chip);
        }
        catScroll.addView(catRow);
        root.addView(catScroll);
        updateCategoryChips();

        // TOOLS GRID
        ScrollView gridScroll = new ScrollView(this);
        gridScroll.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        cardsGrid = new GridLayout(this);
        int widthDp = (int) (getResources().getDisplayMetrics().widthPixels / getResources().getDisplayMetrics().density);
        int cols = widthDp >= 720 ? 3 : 2;
        cardsGrid.setColumnCount(cols);
        cardsGrid.setPadding(dp(10), dp(10), dp(10), dp(20));
        gridScroll.addView(cardsGrid);
        root.addView(gridScroll);

        setContentView(root);

        // Smooth activity entrance
        root.setAlpha(0f);
        root.animate().alpha(1f).setDuration(220).setInterpolator(new DecelerateInterpolator()).start();
    }

    private void updateCategoryChips() {
        for (TextView chip : categoryChips) {
            boolean active = chip.getText().toString().equals(selectedCategory);
            chip.setTextColor(active ? 0xFF061018 : 0xFFCBD5E1);
            chip.setBackground(box(active ? 0xFF06B6D4 : 0xFF162033, active ? 0xFF67E8F9 : 0xFF27364F, 18));
        }
    }

    private void renderCards(boolean animate) {
        cardsGrid.removeAllViews();
        int shown = 0;
        for (ToolCard tool : allTools) {
            if (!selectedCategory.equals("All") && !tool.category.equals(selectedCategory)) continue;
            if (!searchQuery.isEmpty()) {
                String hay = (tool.title + " " + tool.desc + " " + tool.category).toLowerCase(Locale.ROOT);
                if (!hay.contains(searchQuery)) continue;
            }

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setBackground(box(0xFF0E1728, 0xFF1E324D, 14));
            card.setPadding(dp(12), dp(12), dp(12), dp(12));

            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = 0;
            lp.height = GridLayout.LayoutParams.WRAP_CONTENT;
            lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            lp.setMargins(dp(6), dp(6), dp(6), dp(6));
            card.setLayoutParams(lp);

            // Colored Icon Badge
            TextView iconBadge = new TextView(this);
            iconBadge.setText(tool.badge);
            iconBadge.setTextSize(13f);
            iconBadge.setTypeface(null, Typeface.BOLD);
            iconBadge.setGravity(Gravity.CENTER);
            iconBadge.setTextColor(0xFF061018);
            iconBadge.setBackground(box(tool.accentColor, 0x66FFFFFF, 12));
            LinearLayout.LayoutParams ibLp = new LinearLayout.LayoutParams(dp(44), dp(44));
            ibLp.setMarginEnd(dp(12));
            iconBadge.setLayoutParams(ibLp);
            card.addView(iconBadge);

            // Text Info
            LinearLayout info = new LinearLayout(this);
            info.setOrientation(LinearLayout.VERTICAL);
            info.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView tName = new TextView(this);
            tName.setText(tool.title);
            tName.setTextSize(14f);
            tName.setTypeface(null, Typeface.BOLD);
            tName.setTextColor(0xFFFFFFFF);
            info.addView(tName);

            TextView tDesc = new TextView(this);
            tDesc.setText(tool.desc);
            tDesc.setTextSize(11f);
            tDesc.setTextColor(0xFF94A3B8);
            tDesc.setPadding(0, dp(3), 0, 0);
            info.addView(tDesc);

            card.addView(info);

            card.setOnClickListener(v -> animateTap(v, () -> {
                Intent intent = new Intent(this, tool.targetClass);
                intent.putExtra("tool_id", tool.id);
                intent.putExtra("mode", tool.id);
                intent.putExtra("tool_title", tool.title);
                startActivity(intent);
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            }));

            if (animate) {
                card.setAlpha(0f);
                card.setTranslationY(dp(18));
                card.animate()
                        .alpha(1f)
                        .translationY(0f)
                        .setStartDelay(Math.min(shown, 12) * 28L)
                        .setDuration(240)
                        .setInterpolator(new DecelerateInterpolator())
                        .start();
            }

            cardsGrid.addView(card);
            shown++;
        }
        countLabel.setText(shown + " Offline Bedrock Creator Tools • NotLexi");
    }
}
