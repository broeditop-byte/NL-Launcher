package org.levimc.launcher.ui.activities;

import android.accounts.AccountManager;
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
import android.util.Patterns;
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
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;

import com.google.android.material.button.MaterialButton;

import org.levimc.launcher.R;
import org.levimc.launcher.ui.widget.UiKit;
import org.levimc.launcher.util.ThemePalette;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;

public class NLOnboardingActivity extends BaseActivity {

    private static final String PREFS_NAME = "nl_launcher_gate";
    private static final String KEY_UNLOCKED = "nl_onboarding_unlocked";
    private static final String KEY_EMAIL = "nl_google_email";
    private static final int CODE_LEN = 15;
    private static final int REQ_PICK_GOOGLE = 9401;
    // SHA-256 of the exact 15-character access code
    private static final String EXPECTED_HASH = "5056060a7474d626f1b12c477db07059c67b72a91e14ba746cb83ce25a4dd607";

    private int accentColor = 0xFF06B6D4;
    private LinearLayout stepLoginCard;
    private LinearLayout stepCodeCard;
    private EditText emailInput;
    private TextView emailError;
    private LinearLayout boxesContainer;
    private TextView codeError;
    private final EditText[] codeBoxes = new EditText[CODE_LEN];
    private boolean updatingBoxes = false;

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

        accentColor = UiKit.accent(this);
        if (accentColor == 0) accentColor = 0xFF06B6D4;

        // Strictly block Back button so password gate cannot be bypassed
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (stepCodeCard != null && stepCodeCard.getVisibility() == View.VISIBLE) {
                    shakeView(stepCodeCard);
                }
            }
        });

        setContentView(buildRootView());
        animateIn(stepLoginCard);
    }

    private View buildRootView() {
        int bg = getColor(R.color.background);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{ThemePalette.mix(bg, accentColor, 0.16f), bg, bg}
        ));

        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        wrapper.setGravity(Gravity.CENTER);
        int pad = dp(20);
        wrapper.setPadding(pad, pad, pad, pad);

        stepLoginCard = buildLoginCard();
        stepCodeCard = buildCodeCard();
        stepCodeCard.setVisibility(View.GONE);

        wrapper.addView(stepLoginCard);
        wrapper.addView(stepCodeCard);
        scroll.addView(wrapper, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT,
                ScrollView.LayoutParams.WRAP_CONTENT
        ));
        return scroll;
    }

    private LinearLayout makeCard(int maxWidthDp) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        int p = dp(22);
        card.setPadding(p, dp(20), p, dp(20));

        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(0xFF0F172A);
        cardBg.setCornerRadius(dp(18));
        cardBg.setStroke(dp(1), ThemePalette.withAlpha(accentColor, 0.45f));
        card.setBackground(cardBg);

        int screenW = getResources().getDisplayMetrics().widthPixels - dp(32);
        int cardW = Math.min(screenW, dp(maxWidthDp));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(cardW, LinearLayout.LayoutParams.WRAP_CONTENT);
        card.setLayoutParams(lp);
        return card;
    }

    private ImageView makeLogo(int sizeDp) {
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_nl_nav_logo);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp));
        lp.bottomMargin = dp(8);
        logo.setLayoutParams(lp);
        return logo;
    }

    private LinearLayout buildLoginCard() {
        LinearLayout card = makeCard(460);
        card.addView(makeLogo(56));

        TextView title = new TextView(this);
        title.setText("Welcome to NL Launcher");
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.WHITE);
        title.setGravity(Gravity.CENTER);
        card.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Sign in with your Google email to personalize your launcher");
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        sub.setTextColor(0xFF94A3B8);
        sub.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        subLp.topMargin = dp(4);
        subLp.bottomMargin = dp(14);
        sub.setLayoutParams(subLp);
        card.addView(sub);

        MaterialButton pickBtn = new MaterialButton(this);
        pickBtn.setText("Pick Google Account from Device");
        pickBtn.setAllCaps(false);
        pickBtn.setTextColor(Color.WHITE);
        pickBtn.setBackgroundTintList(ColorStateList.valueOf(0xFF1E293B));
        pickBtn.setStrokeColor(ColorStateList.valueOf(ThemePalette.withAlpha(accentColor, 0.5f)));
        pickBtn.setStrokeWidth(dp(1));
        pickBtn.setCornerRadius(dp(12));
        LinearLayout.LayoutParams pickLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(44));
        pickLp.bottomMargin = dp(10);
        pickBtn.setLayoutParams(pickLp);
        pickBtn.setOnClickListener(v -> launchGoogleAccountPicker());
        card.addView(pickBtn);

        emailInput = new EditText(this);
        emailInput.setHint("Enter your Gmail (example@gmail.com)");
        emailInput.setHintTextColor(0xFF64748B);
        emailInput.setTextColor(Color.WHITE);
        emailInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        emailInput.setSingleLine(true);
        emailInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        emailInput.setPadding(dp(14), dp(11), dp(14), dp(11));
        emailInput.setBackground(makeInputBg(false));
        LinearLayout.LayoutParams inLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(46));
        inLp.bottomMargin = dp(6);
        emailInput.setLayoutParams(inLp);
        card.addView(emailInput);

        emailError = new TextView(this);
        emailError.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        emailError.setTextColor(0xFFF87171);
        emailError.setVisibility(View.GONE);
        LinearLayout.LayoutParams errLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        errLp.bottomMargin = dp(8);
        emailError.setLayoutParams(errLp);
        card.addView(emailError);

        MaterialButton continueBtn = new MaterialButton(this);
        continueBtn.setText("Continue with Google Email");
        continueBtn.setAllCaps(false);
        continueBtn.setTextColor(0xFF04131C);
        continueBtn.setTypeface(Typeface.DEFAULT_BOLD);
        continueBtn.setBackgroundTintList(ColorStateList.valueOf(accentColor));
        continueBtn.setCornerRadius(dp(12));
        LinearLayout.LayoutParams contLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(46));
        contLp.topMargin = dp(4);
        continueBtn.setLayoutParams(contLp);
        continueBtn.setOnClickListener(v -> handleEmailContinue());
        card.addView(continueBtn);

        TextView skipBtn = new TextView(this);
        skipBtn.setText("Skip for now");
        skipBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        skipBtn.setTextColor(0xFF94A3B8);
        skipBtn.setGravity(Gravity.CENTER);
        skipBtn.setPadding(dp(16), dp(10), dp(16), dp(4));
        skipBtn.setOnClickListener(v -> goToCodeStep());
        card.addView(skipBtn);

        return card;
    }

    private LinearLayout buildCodeCard() {
        LinearLayout card = makeCard(620);
        card.addView(makeLogo(50));

        TextView title = new TextView(this);
        title.setText("NL Access Verification");
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.WHITE);
        title.setGravity(Gravity.CENTER);
        card.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Enter or paste your 15-character NL Launcher access code to unlock");
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        sub.setTextColor(0xFF94A3B8);
        sub.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        subLp.topMargin = dp(4);
        subLp.bottomMargin = dp(14);
        sub.setLayoutParams(subLp);
        card.addView(sub);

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
        boxesContainer.setPadding(dp(4), dp(4), dp(4), dp(4));

        for (int i = 0; i < CODE_LEN; i++) {
            final int index = i;
            EditText box = new EditText(this);
            box.setSingleLine(true);
            box.setGravity(Gravity.CENTER);
            box.setTextColor(Color.WHITE);
            box.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            box.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            box.setInputType(InputType.TYPE_CLASS_TEXT
                    | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
                    | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            box.setPadding(0, 0, 0, 0);
            box.setBackground(makeBoxBg(false, false));

            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(31), dp(42));
            int rightGap = (i == 3 || i == 7 || i == 11) ? dp(10) : dp(3);
            if (i == CODE_LEN - 1) rightGap = 0;
            blp.setMargins(0, 0, rightGap, 0);
            box.setLayoutParams(blp);

            box.setOnFocusChangeListener((v, hasFocus) -> updateBoxVisual(index));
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
                            // Smart paste across boxes!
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
                            if (index < CODE_LEN - 1) {
                                codeBoxes[index + 1].requestFocus();
                            }
                        } else {
                            if (s.length() > 0) box.setText("");
                        }
                    } finally {
                        updatingBoxes = false;
                    }
                    codeError.setVisibility(View.GONE);
                    refreshAllBoxVisuals(false);
                }
            });

            codeBoxes[i] = box;
            boxesContainer.addView(box);
        }

        hsv.addView(boxesContainer);
        card.addView(hsv);

        codeError = new TextView(this);
        codeError.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        codeError.setTextColor(0xFFF87171);
        codeError.setGravity(Gravity.CENTER);
        codeError.setVisibility(View.GONE);
        LinearLayout.LayoutParams ceLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ceLp.bottomMargin = dp(8);
        codeError.setLayoutParams(ceLp);
        card.addView(codeError);

        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        actionRow.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rowLp.topMargin = dp(4);
        actionRow.setLayoutParams(rowLp);

        MaterialButton pasteBtn = new MaterialButton(this);
        pasteBtn.setText("Paste Code");
        pasteBtn.setAllCaps(false);
        pasteBtn.setTextColor(Color.WHITE);
        pasteBtn.setBackgroundTintList(ColorStateList.valueOf(0xFF1E293B));
        pasteBtn.setStrokeColor(ColorStateList.valueOf(ThemePalette.withAlpha(accentColor, 0.5f)));
        pasteBtn.setStrokeWidth(dp(1));
        pasteBtn.setCornerRadius(dp(12));
        LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(0, dp(44), 1f);
        pLp.rightMargin = dp(8);
        pasteBtn.setLayoutParams(pLp);
        pasteBtn.setOnClickListener(v -> pasteFromClipboard());
        actionRow.addView(pasteBtn);

        MaterialButton unlockBtn = new MaterialButton(this);
        unlockBtn.setText("Unlock NL Launcher");
        unlockBtn.setAllCaps(false);
        unlockBtn.setTextColor(0xFF04131C);
        unlockBtn.setTypeface(Typeface.DEFAULT_BOLD);
        unlockBtn.setBackgroundTintList(ColorStateList.valueOf(accentColor));
        unlockBtn.setCornerRadius(dp(12));
        LinearLayout.LayoutParams uLp = new LinearLayout.LayoutParams(0, dp(44), 1.4f);
        unlockBtn.setLayoutParams(uLp);
        unlockBtn.setOnClickListener(v -> verifyAccessCode());
        actionRow.addView(unlockBtn);

        card.addView(actionRow);
        return card;
    }

    @SuppressWarnings("deprecation")
    private void launchGoogleAccountPicker() {
        try {
            Intent intent = AccountManager.newChooseAccountIntent(
                    null, null, new String[]{"com.google"}, null, null, null, null);
            startActivityForResult(intent, REQ_PICK_GOOGLE);
        } catch (Exception e) {
            emailInput.requestFocus();
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_GOOGLE && resultCode == RESULT_OK && data != null) {
            String account = data.getStringExtra(AccountManager.KEY_ACCOUNT_NAME);
            if (account != null && !account.trim().isEmpty()) {
                emailInput.setText(account.trim());
                emailError.setVisibility(View.GONE);
            }
        }
    }

    private void handleEmailContinue() {
        String email = emailInput.getText().toString().trim().toLowerCase(Locale.ROOT);
        boolean validGoogle = Patterns.EMAIL_ADDRESS.matcher(email).matches()
                && (email.endsWith("@gmail.com") || email.endsWith("@googlemail.com"));
        if (!validGoogle) {
            emailError.setText("Please enter a valid Google email (@gmail.com)");
            emailError.setVisibility(View.VISIBLE);
            emailInput.setBackground(makeInputBg(true));
            shakeView(emailInput);
            return;
        }
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().putString(KEY_EMAIL, email).apply();
        goToCodeStep();
    }

    private void goToCodeStep() {
        hideKeyboard();
        stepLoginCard.animate().alpha(0f).setDuration(180).withEndAction(() -> {
            stepLoginCard.setVisibility(View.GONE);
            stepCodeCard.setVisibility(View.VISIBLE);
            animateIn(stepCodeCard);
            codeBoxes[0].requestFocus();
        }).start();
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
        codeError.setVisibility(View.GONE);
        refreshAllBoxVisuals(false);
    }

    private void verifyAccessCode() {
        StringBuilder sb = new StringBuilder(CODE_LEN);
        for (int i = 0; i < CODE_LEN; i++) {
            sb.append(codeBoxes[i].getText().toString().trim().toUpperCase(Locale.ROOT));
        }
        String entered = sb.toString();
        if (entered.length() != CODE_LEN || !sha256(entered).equals(EXPECTED_HASH)) {
            codeError.setText("Invalid access code. Please enter the exact 15-character code.");
            codeError.setVisibility(View.VISIBLE);
            refreshAllBoxVisuals(true);
            shakeView(boxesContainer);
            return;
        }

        // Save ONLY unlock state (never store the password itself)
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_UNLOCKED, true).apply();
        hideKeyboard();
        openMain();
    }

    private void openMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    private void updateBoxVisual(int i) {
        boolean filled = codeBoxes[i].getText().length() > 0;
        boolean focused = codeBoxes[i].isFocused();
        codeBoxes[i].setBackground(makeBoxBg(focused || filled, false));
    }

    private void refreshAllBoxVisuals(boolean errorState) {
        for (int i = 0; i < CODE_LEN; i++) {
            boolean active = codeBoxes[i].isFocused() || codeBoxes[i].getText().length() > 0;
            codeBoxes[i].setBackground(makeBoxBg(active, errorState));
        }
    }

    private GradientDrawable makeInputBg(boolean error) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(0xFF020617);
        d.setCornerRadius(dp(10));
        d.setStroke(dp(1), error ? 0xFFF87171 : ThemePalette.withAlpha(accentColor, 0.5f));
        return d;
    }

    private GradientDrawable makeBoxBg(boolean active, boolean error) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(0xFF020617);
        d.setCornerRadius(dp(8));
        int stroke = error ? 0xFFF87171 : (active ? accentColor : 0xFF334155);
        d.setStroke(dp(active || error ? 2 : 1), stroke);
        return d;
    }

    private void animateIn(View v) {
        v.setAlpha(0f);
        v.setTranslationY(dp(14));
        v.animate().alpha(1f).translationY(0f).setDuration(260)
                .setInterpolator(new DecelerateInterpolator()).start();
    }

    private void shakeView(View v) {
        ObjectAnimator anim = ObjectAnimator.ofFloat(v, "translationX",
                0f, -18f, 18f, -14f, 14f, -8f, 8f, 0f);
        anim.setDuration(360);
        anim.start();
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
