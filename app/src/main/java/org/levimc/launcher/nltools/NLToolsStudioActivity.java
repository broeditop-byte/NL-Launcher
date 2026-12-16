package org.levimc.launcher.nltools;

import android.app.AlertDialog;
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
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.button.MaterialButton;

import org.json.JSONObject;
import org.levimc.launcher.R;
import org.levimc.launcher.ui.activities.BaseActivity;
import org.levimc.launcher.util.ThemePalette;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class NLToolsStudioActivity extends BaseActivity {

    private static final int CYAN = 0xFF06B6D4;
    private String selectedCategory = NLToolRegistry.CAT_ALL;
    private String searchQuery = "";
    private LinearLayout categoryBar;
    private LinearLayout gridContainer;
    private TextView countLabel;

    @Override
    protected boolean shouldSkipNavBar() {
        return true;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(buildRoot());
        renderCategories();
        renderTools();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (gridContainer != null) renderTools();
    }

    private View buildRoot() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF060913);

        // Top Studio Header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(0xFF0B1120);
        header.setPadding(dp(14), dp(10), dp(14), dp(10));

        TextView back = new TextView(this);
        back.setText("←");
        back.setTextColor(Color.WHITE);
        back.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        back.setPadding(dp(6), dp(4), dp(12), dp(4));
        back.setOnClickListener(v -> finish());
        header.addView(back);

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_nl_tools);
        LinearLayout.LayoutParams icLp = new LinearLayout.LayoutParams(dp(24), dp(24));
        icLp.rightMargin = dp(8);
        icon.setLayoutParams(icLp);
        header.addView(icon);

        LinearLayout titleBox = new LinearLayout(this);
        titleBox.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(this);
        title.setText("NL TOOLS");
        title.setTextColor(CYAN);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        titleBox.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Minecraft Bedrock Creator Studio  •  Offline-First");
        sub.setTextColor(0xFF94A3B8);
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        titleBox.addView(sub);
        header.addView(titleBox);

        // Search input in header (great for landscape)
        EditText search = new EditText(this);
        search.setHint("Search tools...");
        search.setHintTextColor(0xFF64748B);
        search.setTextColor(Color.WHITE);
        search.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        search.setSingleLine(true);
        search.setPadding(dp(12), dp(6), dp(12), dp(6));
        GradientDrawable sbg = new GradientDrawable();
        sbg.setColor(0xFF060913);
        sbg.setCornerRadius(dp(10));
        sbg.setStroke(dp(1), 0xFF1E293B);
        search.setBackground(sbg);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(0, dp(36), 1f);
        sLp.leftMargin = dp(16);
        sLp.rightMargin = dp(10);
        search.setLayoutParams(sLp);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                searchQuery = s.toString().trim().toLowerCase(Locale.ROOT);
                renderTools();
            }
        });
        header.addView(search);

        MaterialButton historyBtn = new MaterialButton(this);
        historyBtn.setText("Exports");
        historyBtn.setAllCaps(false);
        historyBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        historyBtn.setTextColor(Color.WHITE);
        historyBtn.setBackgroundTintList(ColorStateList.valueOf(0xFF1E293B));
        historyBtn.setStrokeColor(ColorStateList.valueOf(ThemePalette.withAlpha(CYAN, 0.5f)));
        historyBtn.setStrokeWidth(dp(1));
        historyBtn.setCornerRadius(dp(10));
        historyBtn.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(36)));
        historyBtn.setOnClickListener(v -> showExportHistoryDialog());
        header.addView(historyBtn);

        root.addView(header);

        // Category strip
        HorizontalScrollView catScroll = new HorizontalScrollView(this);
        catScroll.setHorizontalScrollBarEnabled(false);
        catScroll.setBackgroundColor(0xFF090F1E);
        catScroll.setPadding(dp(12), dp(8), dp(12), dp(8));
        categoryBar = new LinearLayout(this);
        categoryBar.setOrientation(LinearLayout.HORIZONTAL);
        catScroll.addView(categoryBar);
        root.addView(catScroll);

        countLabel = new TextView(this);
        countLabel.setTextColor(0xFF64748B);
        countLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        countLabel.setPadding(dp(16), dp(8), dp(16), dp(4));
        root.addView(countLabel);

        // Tools grid scroll
        ScrollView bodyScroll = new ScrollView(this);
        bodyScroll.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        gridContainer = new LinearLayout(this);
        gridContainer.setOrientation(LinearLayout.VERTICAL);
        gridContainer.setPadding(dp(12), dp(4), dp(12), dp(16));
        bodyScroll.addView(gridContainer);
        root.addView(bodyScroll);

        return root;
    }

    private void renderCategories() {
        categoryBar.removeAllViews();
        for (String cat : NLToolRegistry.CATEGORIES) {
            boolean active = cat.equals(selectedCategory);
            TextView chip = new TextView(this);
            chip.setText(cat);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            chip.setTypeface(active ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            chip.setTextColor(active ? 0xFF04131C : 0xFFCBD5E1);
            chip.setPadding(dp(12), dp(6), dp(12), dp(6));
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(10));
            bg.setColor(active ? CYAN : 0xFF111827);
            if (!active) bg.setStroke(dp(1), 0xFF1E293B);
            chip.setBackground(bg);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(6);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(v -> {
                selectedCategory = cat;
                renderCategories();
                renderTools();
            });
            categoryBar.addView(chip);
        }
    }

    private void renderTools() {
        gridContainer.removeAllViews();
        List<NLToolRegistry.ToolItem> all = NLToolRegistry.getAllTools();
        Set<String> favs = NLToolsStorage.getFavorites(this);
        List<String> recent = NLToolsStorage.getRecent(this);

        List<NLToolRegistry.ToolItem> filtered = new ArrayList<>();
        if (selectedCategory.equals(NLToolRegistry.CAT_RECENT)) {
            for (String rid : recent) {
                for (NLToolRegistry.ToolItem t : all) {
                    if (t.id.equals(rid) && matchesSearch(t)) filtered.add(t);
                }
            }
        } else {
            for (NLToolRegistry.ToolItem t : all) {
                if (!matchesSearch(t)) continue;
                if (selectedCategory.equals(NLToolRegistry.CAT_ALL)
                        || (selectedCategory.equals(NLToolRegistry.CAT_FAVS) && favs.contains(t.id))
                        || t.category.equals(selectedCategory)) {
                    filtered.add(t);
                }
            }
        }

        countLabel.setText(filtered.size() + " offline creator tool" + (filtered.size() == 1 ? "" : "s") + " in " + selectedCategory);

        if (filtered.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("No tools in this filter yet. Try switching category or clearing search.");
            empty.setTextColor(0xFF64748B);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(20), dp(40), dp(20), dp(20));
            gridContainer.addView(empty);
            return;
        }

        int cols = 2;
        for (int i = 0; i < filtered.size(); i += cols) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = dp(8);
            row.setLayoutParams(rlp);

            for (int c = 0; c < cols; c++) {
                if (i + c < filtered.size()) {
                    View card = makeToolCard(filtered.get(i + c), favs.contains(filtered.get(i + c).id));
                    LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
                    if (c == 0) clp.rightMargin = dp(8);
                    card.setLayoutParams(clp);
                    row.addView(card);
                } else {
                    View spacer = new View(this);
                    spacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
                    row.addView(spacer);
                }
            }
            gridContainer.addView(row);
        }
    }

    private boolean matchesSearch(NLToolRegistry.ToolItem t) {
        if (searchQuery.isEmpty()) return true;
        return t.title.toLowerCase(Locale.ROOT).contains(searchQuery)
                || t.subtitle.toLowerCase(Locale.ROOT).contains(searchQuery)
                || t.category.toLowerCase(Locale.ROOT).contains(searchQuery);
    }

    private View makeToolCard(NLToolRegistry.ToolItem tool, boolean isFav) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(12), dp(12), dp(12), dp(12));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF0F172A);
        bg.setCornerRadius(dp(12));
        bg.setStroke(dp(1), 0xFF1E293B);
        card.setBackground(bg);

        // Custom vector-style badge
        TextView badge = new TextView(this);
        badge.setText(tool.badge);
        badge.setGravity(Gravity.CENTER);
        badge.setTextColor(tool.accentColor);
        badge.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        GradientDrawable bbg = new GradientDrawable();
        bbg.setColor(ThemePalette.withAlpha(tool.accentColor, 0.16f));
        bbg.setCornerRadius(dp(10));
        bbg.setStroke(dp(1), ThemePalette.withAlpha(tool.accentColor, 0.45f));
        badge.setBackground(bbg);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(dp(40), dp(40));
        bLp.rightMargin = dp(10);
        badge.setLayoutParams(bLp);
        card.addView(badge);

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView tTitle = new TextView(this);
        tTitle.setText(tool.title);
        tTitle.setTextColor(Color.WHITE);
        tTitle.setTypeface(Typeface.DEFAULT_BOLD);
        tTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        tTitle.setSingleLine(true);
        info.addView(tTitle);

        TextView tSub = new TextView(this);
        tSub.setText(tool.subtitle);
        tSub.setTextColor(0xFF94A3B8);
        tSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        tSub.setMaxLines(2);
        info.addView(tSub);
        card.addView(info);

        TextView star = new TextView(this);
        star.setText(isFav ? "★" : "☆");
        star.setTextColor(isFav ? 0xFFF59E0B : 0xFF64748B);
        star.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        star.setPadding(dp(8), dp(4), dp(8), dp(4));
        star.setOnClickListener(v -> {
            NLToolsStorage.toggleFavorite(this, tool.id);
            renderTools();
        });
        card.addView(star);

        TextView open = new TextView(this);
        open.setText("Open");
        open.setTextColor(0xFF04131C);
        open.setTypeface(Typeface.DEFAULT_BOLD);
        open.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        open.setPadding(dp(10), dp(6), dp(10), dp(6));
        GradientDrawable obg = new GradientDrawable();
        obg.setColor(CYAN);
        obg.setCornerRadius(dp(8));
        open.setBackground(obg);
        open.setOnClickListener(v -> tool.launch(this));
        card.addView(open);

        card.setOnClickListener(v -> tool.launch(this));
        return card;
    }

    private void showExportHistoryDialog() {
        List<JSONObject> items = NLToolsStorage.getExportHistory(this);
        if (items.isEmpty()) {
            Toast.makeText(this, "No exported files yet.", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] labels = new String[items.size()];
        for (int i = 0; i < items.size(); i++) {
            JSONObject o = items.get(i);
            labels[i] = o.optString("name") + "  (" + o.optString("tool") + " • " + o.optString("time") + ")";
        }
        new AlertDialog.Builder(this)
                .setTitle("Export History (" + items.size() + ")")
                .setItems(labels, (d, which) -> {
                    File f = new File(items.get(which).optString("path"));
                    if (f.exists()) {
                        NLToolsStorage.shareFile(this, f, "*/*");
                    } else {
                        Toast.makeText(this, "File no longer exists on storage.", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
