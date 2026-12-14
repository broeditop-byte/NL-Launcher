package org.levimc.launcher.ui.activities;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import com.google.android.material.button.MaterialButton;
import org.levimc.launcher.R;

public class AboutActivity extends BaseActivity {

    private static final String URL_YOUTUBE = "https://youtube.com/@notlexi-gamer";
    private static final String URL_TELEGRAM = "https://t.me/NotLexi_Gamer";
    private static final String URL_GITHUB = "https://github.com/broeditop-byte/NL-Launcher";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about);
        setActiveNavTab(R.id.nav_tab_about);
        setupLink(R.id.btn_nl_youtube, URL_YOUTUBE);
        setupLink(R.id.btn_nl_telegram, URL_TELEGRAM);
        setupLink(R.id.btn_nl_github, URL_GITHUB);
    }

    private void setupLink(int id, String url) {
        View v = findViewById(id);
        if (v instanceof MaterialButton) {
            ((MaterialButton) v).setIconTint((ColorStateList) null);
        }
        if (v != null) {
            v.setOnClickListener(view -> {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                } catch (Exception ignored) {}
            });
        }
    }
}
