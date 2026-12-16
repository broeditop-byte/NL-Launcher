package org.levimc.launcher.ui.activities;

import android.animation.ObjectAnimator;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;

import com.google.android.material.button.MaterialButton;

import org.levimc.launcher.R;
import org.levimc.launcher.util.ThemePalette;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;

public class NLOnboardingActivity extends BaseActivity {

    private static final String PREFS_NAME = "nl_launcher_gate";
    private static final String KEY_UNLOCKED = "nl_onboarding_unlocked";
    private static final int CODE_LEN = 15;
    private static final String EXPECTED_HASH = "5056060a7474d626f1b12c477db07059c67b72a91e14ba746cb83ce25a4dd607";

    private static final int CYAN = 0xFF06B6D4;
    private static final int ELECTRIC_BLUE = 0xFF3B82F6;
    private static final int SUCCESS_GREEN = 0xFF10B981;
    private static final int ERROR_RED = 0xFFF87171;

    private LinearLayout cardView;
    private LinearLayout boxesContainer;
    private TextView counterView;
    private TextView statusText;
    private ProgressBar loadingSpinner;
    private MaterialButton unlockBtn;
    private final EditText[] codeBoxes = new EditText[CODE_LEN];
    private boolean updatingBoxes = false;
    private boolean verifying = false;

    public static boolean isUnlocked(Context ctx) {
        SharedPreferences prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getBoolean(KEY_UNLOCKED, false);
    }

    @Override
    protected boolean shouldSkipNavBar() {
        return true;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isUnlocked(this)) {
            openMain();
            return;
        }

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (cardView != null) shakeView(cardView);
            }
        });

        setContentView(buildRootView());
        animateIn(cardView);
        cardView.post(() -> codeBoxes[0].requestFocus());
    }

    private View buildRootView() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF050814, 0xFF091224, 0xFF050814}
        ));

        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        wrapper.setGravity(Gravity.CENTER);
        wrapper.setPadding(dp(18), dp(18), dp(18), dp(18));

        cardView = new LinearLayout(this);
        cardView.setOrientation(LinearLayout.VERTICAL);
        cardView.setGravity(Gravity.CENTER_HORIZONTAL);
        cardView.setPadding(dp(24), dp(22), dp(24), dp(22));

        GradientDrawable cardBg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFF0F172A, 0xFF0B1120}
        );
        cardBg.setCornerRadius(dp(18));
        cardBg.setStroke(dp(1), ThemePalette.withAlpha(CYAN, 0.55f));
        cardView.setBackground(cardBg);

        int screenW = getResources().getDisplayMetrics().widthPixels - dp(28);
        int cardW = Math.min(screenW, dp(640));
        cardView.setLayoutParams(new LinearLayout.LayoutParams(cardW, LinearLayout.LayoutParams.WRAP_CONTENT));

        // Top branding header
        LinearLayout brandRow = new LinearLayout(this);
        brandRow.setOrientation(LinearLayout.HORIZONTAL);
        brandRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams brLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        brLp.bottomMargin = dp(8);
        brandRow.setLayoutParams(brLp);

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_nl_nav_logo);
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(dp(40), dp(40));
        logoLp.rightMargin = dp(10);
        logo.setLayoutParams(logoLp);
        brandRow.addView(logo);

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);

        TextView brandTitle = new TextView(this);
        brandTitle.setText("NL LAUNCHER");
        brandTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        brandTitle.setTypeface(Typeface.DEFAULT_BOLD);
        brandTitle.setLetterSpacing(0.08f);
        brandTitle.setTextColor(Color.WHITE);
        titleCol.addView(brandTitle);

        TextView brandSub = new TextView(this);
        brandSub.setText("BY NOTLEXI  •  ACCESS VERIFICATION");
        brandSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        brandSub.setLetterSpacing(0.1f);
        brandSub.setTextColor(CYAN);
        titleCol.addView(brandSub);

        brandRow.addView(titleCol);
        cardView.addView(brandRow);

        // Divider
        View div = new View(this);
        div.setBackgroundColor(0xFF1E293B);
        LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1));
        divLp.topMargin = dp(4);
        divLp.bottomMargin = dp(12);
        div.setLayoutParams(divLp);
        cardView.addView(div);

        // Label + live counter row
        LinearLayout labelRow = new LinearLayout(this);
        labelRow.setOrientation(LinearLayout.HORIZONTAL);
        labelRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lrLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lrLp.bottomMargin = dp(10);
        labelRow.setLayoutParams(lrLp);

        TextView prompt = new TextView(this);
        prompt.setText("Enter your 15-character access code");
        prompt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        prompt.setTextColor(0xFFCBD5E1);
        prompt.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        labelRow.addView(prompt);

        counterView = new TextView(this);
        counterView.setText("0 / 15");
        counterView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        counterView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        counterView.setTextColor(0xFF64748B);
        labelRow.addView(counterView);
        cardView.addView(labelRow);

        // 15 individual glowing slots (grouped 4-4-4-3)
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        hsv.setFillViewport(true);
        LinearLayout.LayoutParams hsvLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hsvLp.bottomMargin = dp(10);
        hsv.setLayoutParams(hsvLp);

        boxesContainer = new LinearLayout(this);
        boxesContainer.setOrientation(LinearLayout.HORIZONTAL);
        boxesContainer.setGravity(Gravity.CENTER);
        boxesContainer.setPadding(dp(2), dp(4), dp(2), dp(4));

        for (int i = 0; i < CODE_LEN; i++) {
            final int index = i;
            EditText box = new EditText(this);
            box.setSingleLine(true);
            box.setGravity(Gravity.CENTER);
            box.setTextColor(Color.WHITE);
            box.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            box.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            box.setInputType(InputType.TYPE_CLASS_TEXT
                    | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
                    | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            box.setPadding(0, 0, 0, 0);
            box.setBackground(makeBoxBg(false, false, false));

            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(32), dp(44));
            int rightGap = (i == 3 || i == 7 || i == 11) ? dp(10) : dp(3);
            if (i == CODE_LEN - 1) rightGap = 0;
            blp.setMargins(0, 0, rightGap, 0);
            box.setLayoutParams(blp);

            box.setOnFocusChangeListener((v, hasFocus) -> {
                updateBoxVisual(index, false, false);
                v.animate().scaleX(hasFocus ? 1.07f : 1f).scaleY(hasFocus ? 1.07f : 1f).setDuration(110).start();
            });
            box.setOnKeyListener((v, keyCode, event) -> {
                if (keyCode == KeyEvent.KEYCODE_DEL
                        && event.getAction() == KeyEvent.ACTION_DOWN
                        && box.getText().length() == 0
                        && index > 0) {
                    codeBoxes[index - 1].requestFocus();
                    codeBoxes[index - 1].setText("");
                    return true;
                }
                return false;
            });

            box.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
                @Override
                public void afterTextChanged(Editable s) {
                    if (updatingBoxes) return;
                    String clean = s.toString().replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
                    updatingBoxes = true;
                    try {
                        if (clean.length() > 1) {
                            int startIdx = (clean.length() >= CODE_LEN) ? 0 : index;
                            for (int k = 0; k < clean.length() && (startIdx + k) < CODE_LEN; k++) {
                                codeBoxes[startIdx + k].setText(String.valueOf(clean.charAt(k)));
                                codeBoxes[startIdx + k].setSelection(1);
                            }
                            int nextFocus = Math.min(startIdx + clean.length(), CODE_LEN - 1);
                            codeBoxes[nextFocus].requestFocus();
                        } else if (clean.length() == 1) {
                            if (!s.toString().equals(clean)) {
                                box.setText(clean);
                                box.setSelection(1);
                            }
                            if (index < CODE_LEN - 1) codeBoxes[index + 1].requestFocus();
                        } else {
                            if (s.length() > 0) box.setText("");
                        }
                    } finally {
                        updatingBoxes = false;
                    }
                    statusText.setVisibility(View.GONE);
                    refreshAllBoxes(false, false);
                }
            });

            codeBoxes[i] = box;
            boxesContainer.addView(box);
        }

        hsv.addView(boxesContainer);
        cardView.addView(hsv);

        // Status / validation feedback row
        LinearLayout statusRow = new LinearLayout(this);
        statusRow.setOrientation(LinearLayout.HORIZONTAL);
        statusRow.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        stLp.bottomMargin = dp(8);
        statusRow.setLayoutParams(stLp);

        loadingSpinner = new ProgressBar(this);
        loadingSpinner.setIndeterminateTintList(ColorStateList.valueOf(CYAN));
        loadingSpinner.setVisibility(View.GONE);
        LinearLayout.LayoutParams spLp = new LinearLayout.LayoutParams(dp(18), dp(18));
        spLp.rightMargin = dp(8);
        loadingSpinner.setLayoutParams(spLp);
        statusRow.addView(loadingSpinner);

        statusText = new TextView(this);
        statusText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        statusText.setTextColor(ERROR_RED);
        statusText.setVisibility(View.GONE);
        statusRow.addView(statusText);
        cardView.addView(statusRow);

        // Action buttons row
        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        actionRow.setGravity(Gravity.CENTER);
        actionRow.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        MaterialButton pasteBtn = new MaterialButton(this);
        pasteBtn.setText("Paste Code");
        pasteBtn.setAllCaps(false);
        pasteBtn.setTextColor(Color.WHITE);
        pasteBtn.setBackgroundTintList(ColorStateList.valueOf(0xFF1E293B));
        pasteBtn.setStrokeColor(ColorStateList.valueOf(ThemePalette.withAlpha(CYAN, 0.5f)));
        pasteBtn.setStrokeWidth(dp(1));
        pasteBtn.setCornerRadius(dp(12));
        LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(0, dp(44), 1f);
        pLp.rightMargin = dp(8);
        pasteBtn.setLayoutParams(pLp);
        pasteBtn.setOnClickListener(v -> pasteFromClipboard());
        actionRow.addView(pasteBtn);

        MaterialButton clearBtn = new MaterialButton(this);
        clearBtn.setText("Clear");
        clearBtn.setAllCaps(false);
        clearBtn.setTextColor(0xFFCBD5E1);
        clearBtn.setBackgroundTintList(ColorStateList.valueOf(0xFF111827));
        clearBtn.setStrokeColor(ColorStateList.valueOf(0xFF334155));
        clearBtn.setStrokeWidth(dp(1));
        clearBtn.setCornerRadius(dp(12));
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, dp(44), 0.7f);
        cLp.rightMargin = dp(8);
        clearBtn.setLayoutParams(cLp);
        clearBtn.setOnClickListener(v -> clearAllBoxes());
        actionRow.addView(clearBtn);

        unlockBtn = new MaterialButton(this);
        unlockBtn.setText("Verify & Unlock");
        unlockBtn.setAllCaps(false);
        unlockBtn.setTextColor(0xFF04131C);
        unlockBtn.setTypeface(Typeface.DEFAULT_BOLD);
        unlockBtn.setBackgroundTintList(ColorStateList.valueOf(CYAN));
        unlockBtn.setCornerRadius(dp(12));
        unlockBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(44), 1.4f));
        unlockBtn.setOnClickListener(v -> verifyAccessCode());
        actionRow.addView(unlockBtn);

        cardView.addView(actionRow);
        wrapper.addView(cardView);
        scroll.addView(wrapper, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        return scroll;
    }

    private void clearAllBoxes() {
        updatingBoxes = true;
        try {
            for (EditText box : codeBoxes) box.setText("");
        } finally {
            updatingBoxes = false;
        }
        statusText.setVisibility(View.GONE);
        refreshAllBoxes(false, false);
        codeBoxes[0].requestFocus();
    }

    private void pasteFromClipboard() {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm == null || !cm.hasPrimaryClip()) return;
        ClipData clip = cm.getPrimaryClip();
        if (clip == null || clip.getItemCount() == 0) return;
        CharSequence text = clip.getItemAt(0).coerceToText(this);
        if (text == null) return;
        String clean = text.toString().replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
        if (clean.isEmpty()) return;

        updatingBoxes = true;
        try {
            for (int i = 0; i < CODE_LEN; i++) {
                if (i < clean.length()) {
                    codeBoxes[i].setText(String.valueOf(clean.charAt(i)));
                    codeBoxes[i].setSelection(1);
                } else {
                    codeBoxes[i].setText("");
                }
            }
        } finally {
            updatingBoxes = false;
        }
        statusText.setVisibility(View.GONE);
        refreshAllBoxes(false, false);
    }

    private void verifyAccessCode() {
        if (verifying) return;
        StringBuilder sb = new StringBuilder(CODE_LEN);
        for (int i = 0; i < CODE_LEN; i++) {
            sb.append(codeBoxes[i].getText().toString().trim().toUpperCase(Locale.ROOT));
        }
        final String entered = sb.toString();
        if (entered.length() != CODE_LEN) {
            showError("Please enter all 15 characters (" + entered.length() + "/15).");
            return;
        }

        verifying = true;
        unlockBtn.setEnabled(false);
        loadingSpinner.setVisibility(View.VISIBLE);
        statusText.setTextColor(CYAN);
        statusText.setText("Verifying access code...");
        statusText.setVisibility(View.VISIBLE);

        cardView.postDelayed(() -> {
            verifying = false;
            loadingSpinner.setVisibility(View.GONE);
            unlockBtn.setEnabled(true);
            if (!sha256(entered).equals(EXPECTED_HASH)) {
                showError("Invalid access code. Please check and try again.");
                return;
            }
            refreshAllBoxes(false, true);
            statusText.setTextColor(SUCCESS_GREEN);
            statusText.setText("Access granted — Welcome to NL Launcher!");
            statusText.setVisibility(View.VISIBLE);
            getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit().putBoolean(KEY_UNLOCKED, true).apply();
            hideKeyboard();
            cardView.postDelayed(this::openMain, 380);
        }, 320);
    }

    private void showError(String msg) {
        statusText.setTextColor(ERROR_RED);
        statusText.setText(msg);
        statusText.setVisibility(View.VISIBLE);
        refreshAllBoxes(true, false);
        shakeView(boxesContainer);
    }

    private void openMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    private void updateBoxVisual(int i, boolean error, boolean success) {
        boolean filled = codeBoxes[i].getText().length() > 0;
        boolean focused = codeBoxes[i].isFocused();
        codeBoxes[i].setBackground(makeBoxBg(focused || filled, error, success));
    }

    private void refreshAllBoxes(boolean error, boolean success) {
        int count = 0;
        for (int i = 0; i < CODE_LEN; i++) {
            if (codeBoxes[i].getText().length() > 0) count++;
            updateBoxVisual(i, error, success);
        }
        counterView.setText(count + " / " + CODE_LEN);
        counterView.setTextColor(success ? SUCCESS_GREEN : (count == CODE_LEN ? CYAN : 0xFF64748B));
    }

    private GradientDrawable makeBoxBg(boolean active, boolean error, boolean success) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(0xFF030712);
        d.setCornerRadius(dp(8));
        int stroke = success ? SUCCESS_GREEN : (error ? ERROR_RED : (active ? CYAN : 0xFF334155));
        d.setStroke(dp(active || error || success ? 2 : 1), stroke);
        return d;
    }

    private void animateIn(View v) {
        v.setAlpha(0f);
        v.setTranslationY(dp(14));
        v.animate().alpha(1f).translationY(0f).setDuration(260)
                .setInterpolator(new DecelerateInterpolator()).start();
    }

    private void shakeView(View v) {
        ObjectAnimator.ofFloat(v, "translationX", 0f, -16f, 16f, -12f, 12f, -6f, 6f, 0f)
                .setDuration(340).start();
    }

    private void hideKeyboard() {
        View focus = getCurrentFocus();
        if (focus != null) {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(focus.getWindowToken(), 0);
        }
    }

    private static String sha256(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) hex.append(String.format("%02x", b));
            return hex.toString();
        } catch (Exception e) {
            return "";
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
