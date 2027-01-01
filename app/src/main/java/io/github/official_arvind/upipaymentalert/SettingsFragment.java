package io.github.official_arvind.upipaymentalert;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;
import androidx.fragment.app.Fragment;

public class SettingsFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_settings, container, false);

        SwitchCompat switchMute = v.findViewById(R.id.switch_master_mute);
        TextView tvMuteSub = v.findViewById(R.id.tv_mute_sub);

        switchMute.setOnCheckedChangeListener((buttonView, isChecked) -> {
            tvMuteSub.setText(isChecked ? "Announcements are muted" : "Announcements are active");
            // Save to SharedPreferences used by your NotificationListener
        });

        // Open Android System TTS Settings
        v.findViewById(R.id.row_system_tts).setOnClickListener(view -> {
            Intent intent = new Intent("com.android.settings.TTS_SETTINGS");
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        });

        // Trigger your existing TTS announcement test
        v.findViewById(R.id.row_test_announcement).setOnClickListener(view ->
            Toast.makeText(getContext(), "Testing announcement...", Toast.LENGTH_SHORT).show()
        );

        return v;
    }
}
