package io.github.official_arvind.upipaymentalert;
import io.github.official_arvind.upipaymentalert.activities.AddTransactionActivity;
import io.github.official_arvind.upipaymentalert.tabs.HomeFragment;
import io.github.official_arvind.upipaymentalert.tabs.InsightsFragment;
import io.github.official_arvind.upipaymentalert.tabs.ReviewFragment;
import io.github.official_arvind.upipaymentalert.tabs.SettingsFragment;
import io.github.official_arvind.upipaymentalert.utils.AppUpdater;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

public class MainActivity extends AppCompatActivity {

    private TextView txtHome, txtInsights, txtReview, txtSettings;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        txtHome = findViewById(R.id.txt_nav_home);
        txtInsights = findViewById(R.id.txt_nav_insights);
        txtReview = findViewById(R.id.txt_nav_review);
        txtSettings = findViewById(R.id.txt_nav_settings);

        findViewById(R.id.nav_home).setOnClickListener(v -> loadTab(new HomeFragment(), txtHome));
        findViewById(R.id.nav_insights).setOnClickListener(v -> loadTab(new InsightsFragment(), txtInsights));
        findViewById(R.id.nav_review).setOnClickListener(v -> loadTab(new ReviewFragment(), txtReview));
        findViewById(R.id.nav_settings).setOnClickListener(v -> loadTab(new SettingsFragment(), txtSettings));

        findViewById(R.id.btn_add_transaction).setOnClickListener(v ->
            startActivity(new Intent(this, AddTransactionActivity.class))
        );

        if (savedInstanceState == null) {
            loadTab(new HomeFragment(), txtHome);
            AppUpdater.checkForUpdate(this);
        }
    }

    private void loadTab(Fragment fragment, TextView activeLabel) {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();

        int inactive = getColor(R.color.text_secondary);
        int active = getColor(R.color.text_primary);

        txtHome.setTextColor(inactive);
        txtInsights.setTextColor(inactive);
        txtReview.setTextColor(inactive);
        txtSettings.setTextColor(inactive);
        activeLabel.setTextColor(active);
    }
}
