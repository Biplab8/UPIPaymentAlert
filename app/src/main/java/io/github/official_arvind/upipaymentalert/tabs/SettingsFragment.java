package io.github.official_arvind.upipaymentalert.tabs;
import io.github.official_arvind.upipaymentalert.R;

import android.Manifest;
import android.content.ComponentName;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import androidx.core.content.ContextCompat;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Bundle;
import android.provider.Settings;
import android.speech.tts.TextToSpeech;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.fragment.app.Fragment;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public class SettingsFragment extends Fragment {

    private TextToSpeech tts;
    private boolean ttsReady = false;
    private SharedPreferences prefs;
    private boolean isPermissionWizardActive = false;

    private TextView tvMerchantName, tvPermStatus, tvPreSoundVal, tvLanguageVal,
            tvVolumeVal, tvSpeedVal, tvMuteSub, tvForwardCount, tvForwardActive, tvForwardTypeVal;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_settings, container, false);
        prefs = requireContext().getSharedPreferences("upi_prefs", Context.MODE_PRIVATE);

        tvMerchantName = v.findViewById(R.id.tv_merchant_name);
        tvPermStatus = v.findViewById(R.id.tv_perm_status);
        tvPreSoundVal = v.findViewById(R.id.tv_pre_sound_val);
        tvLanguageVal = v.findViewById(R.id.tv_language_val);
        tvVolumeVal = v.findViewById(R.id.tv_volume_val);
        tvSpeedVal = v.findViewById(R.id.tv_speed_val);
        tvMuteSub = v.findViewById(R.id.tv_mute_sub);
        tvForwardCount = v.findViewById(R.id.tv_forward_count);
        tvForwardActive = v.findViewById(R.id.tv_forward_active);
        tvForwardTypeVal = v.findViewById(R.id.tv_forward_type_val);

        SwitchCompat switchMute = v.findViewById(R.id.switch_master_mute);
        SwitchCompat switchSender = v.findViewById(R.id.switch_sender_name);

        // Initialize TTS with saved language & speed
        tts = new TextToSpeech(requireContext(), status -> {
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true;
                applyTtsSettings();
            }
        });

        // Load saved values into UI
        loadSavedUI(switchMute, switchSender);

        // 1. Profile Name
        v.findViewById(R.id.row_profile).setOnClickListener(view -> {
            EditText input = new EditText(requireContext());
            input.setText(tvMerchantName.getText().toString());
            new AlertDialog.Builder(requireContext())
                    .setTitle("Merchant / User Name")
                    .setView(input)
                    .setPositiveButton("Save", (d, w) -> {
                        String name = input.getText().toString().trim();
                        if (!name.isEmpty()) {
                            prefs.edit().putString("merchant_name", name).apply();
                            tvMerchantName.setText(name);
                        }
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        // 2. Permissions -> Show all 4 permissions & tap any to grant
        v.findViewById(R.id.row_permissions).setOnClickListener(view -> showPermissionsDialog());

        // 3. Pre-Announcement Sound
        v.findViewById(R.id.row_pre_sound).setOnClickListener(view -> {
            String[] options = {"Off", "Beep", "Chime"};
            new AlertDialog.Builder(requireContext())
                    .setTitle("Pre-Announcement Sound")
                    .setItems(options, (d, which) -> {
                        prefs.edit().putString("pre_sound", options[which]).apply();
                        tvPreSoundVal.setText(options[which] + "  ›");
                    })
                    .show();
        });

        // 4. Announcement Language (English, Hindi, Bangla)
        v.findViewById(R.id.row_language).setOnClickListener(view -> {
            String[] langs = {"English", "Hindi", "Bangla"};
            new AlertDialog.Builder(requireContext())
                    .setTitle("Announcement Language")
                    .setItems(langs, (d, which) -> {
                        prefs.edit().putString("language", langs[which]).apply();
                        tvLanguageVal.setText(langs[which] + "  ›");
                        applyTtsSettings();
                    })
                    .show();
        });

        // 5. Volume Slider (Live percentage in title)
v.findViewById(R.id.row_volume).setOnClickListener(view -> {
    int currentVol = prefs.getInt("volume", 100);
    SeekBar seekBar = new SeekBar(requireContext());
    seekBar.setMax(100);
    seekBar.setProgress(currentVol);
    seekBar.setPadding(48, 32, 48, 16);

    AlertDialog dialog = new AlertDialog.Builder(requireContext())
            .setTitle("Announcement Volume (" + currentVol + "%)")
            .setView(seekBar)
            .setPositiveButton("Save", (d, w) -> {
                int vol = seekBar.getProgress();
                prefs.edit().putInt("volume", vol).apply();
                tvVolumeVal.setText(vol + "%  ›");
            })
            .setNegativeButton("Cancel", null)
            .create();

    seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
        @Override
        public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
            dialog.setTitle("Announcement Volume (" + progress + "%)");
        }
        @Override public void onStartTrackingTouch(SeekBar bar) {}
        @Override public void onStopTrackingTouch(SeekBar bar) {}
    });

    dialog.show();
});
        // 6. Speech Speed
        v.findViewById(R.id.row_speed).setOnClickListener(view -> {
            String[] labels = {"0.7x", "0.8x", "0.9x", "1.0x", "1.2x"};
            float[] values = {0.7f, 0.8f, 0.9f, 1.0f, 1.2f};
            new AlertDialog.Builder(requireContext())
                    .setTitle("Speech Speed")
                    .setItems(labels, (d, which) -> {
                        prefs.edit().putFloat("speech_speed", values[which]).apply();
                        tvSpeedVal.setText(labels[which] + "  ›");
                        applyTtsSettings();
                    })
                    .show();
        });

        // 7. Master Mute & Sender Name Toggles
        switchMute.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean("master_mute", isChecked).apply();
            tvMuteSub.setText(isChecked ? "Announcements are muted" : "Announcements are active");
        });

        switchSender.setOnCheckedChangeListener((buttonView, isChecked) ->
            prefs.edit().putBoolean("announce_sender", isChecked).apply()
        );

        // 8. Test Announcement (Speaks in selected language!)
        v.findViewById(R.id.row_test_announcement).setOnClickListener(view -> speakAmount("100", "Biplab"));

        // 9. System TTS Settings
        v.findViewById(R.id.row_system_tts).setOnClickListener(view -> {
            Intent intent = new Intent("com.android.settings.TTS_SETTINGS");
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        });

        // 10. Test Custom Amount
        v.findViewById(R.id.row_test_custom).setOnClickListener(view -> {
            EditText input = new EditText(requireContext());
            input.setInputType(InputType.TYPE_CLASS_NUMBER);
            input.setHint("Enter amount (e.g. 500)");
            new AlertDialog.Builder(requireContext())
                    .setTitle("Test Custom Amount")
                    .setView(input)
                    .setPositiveButton("Speak", (d, w) -> {
                        String amt = input.getText().toString().trim();
                        if (!amt.isEmpty()) speakAmount(amt, "Customer");
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        // 11a. SMS Forwarder: View & Remove Numbers
        v.findViewById(R.id.row_forward_number).setOnClickListener(view -> {
            Set<String> nums = new HashSet<>(prefs.getStringSet("forward_numbers", new HashSet<>()));
        if (nums.isEmpty()) {
            Toast.makeText(getContext(), "No forwarding numbers added yet", Toast.LENGTH_SHORT).show();
        return;
        }
            
        String[] numArray = nums.toArray(new String[0]);
        new AlertDialog.Builder(requireContext())
            .setTitle("Forwarding Numbers (Tap to remove)")
            .setItems(numArray, (d, which) -> {
                String selected = numArray[which];
                new AlertDialog.Builder(requireContext())
                        .setTitle("Remove Number?")
                        .setMessage("Remove " + selected + " from SMS forwarding?")
                        .setPositiveButton("Remove", (d2, w2) -> {
                            nums.remove(selected);
                            prefs.edit().putStringSet("forward_numbers", nums).apply();
                            updateForwarderUI();
                            Toast.makeText(getContext(), "Removed " + selected, Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
            })
            .setPositiveButton("Close", null)
            .show();
        });
        
        // 11b. SMS Forwarder: Add Another Number
        v.findViewById(R.id.row_add_number).setOnClickListener(view -> {
            EditText input = new EditText(requireContext());
            input.setInputType(InputType.TYPE_CLASS_PHONE);
            input.setHint("10-digit mobile number");
            new AlertDialog.Builder(requireContext())
                    .setTitle("Add Forwarding Number")
                    .setView(input)
                    .setPositiveButton("Add", (d, w) -> {
                        String num = input.getText().toString().trim();
                        if (!num.isEmpty()) {
                            Set<String> nums = new HashSet<>(prefs.getStringSet("forward_numbers", new HashSet<>()));
                            nums.add(num);
                            prefs.edit().putStringSet("forward_numbers", new HashSet<>(nums)).apply();
                            updateForwarderUI();
                            Toast.makeText(getContext(), "Added " + num, Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        // 12. SMS Forwarder: Forward Type
        v.findViewById(R.id.row_forward_type).setOnClickListener(view -> {
            String[] types = {"Credited", "Debited", "Both"};
            new AlertDialog.Builder(requireContext())
                    .setTitle("Forward Type")
                    .setItems(types, (d, which) -> {
                        prefs.edit().putString("forward_type", types[which]).apply();
                        tvForwardTypeVal.setText(types[which] + "  ›");
                    })
                    .show();
        });

        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        updatePermissionUI();
        if (isPermissionWizardActive) {
            showNextPermissionStep();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        updatePermissionUI();
        if (isPermissionWizardActive) {
            showNextPermissionStep();
        }
    }

    private void loadSavedUI(SwitchCompat switchMute, SwitchCompat switchSender) {
        tvMerchantName.setText(prefs.getString("merchant_name", "Bikram"));
        tvPreSoundVal.setText(prefs.getString("pre_sound", "Off") + "  ›");
        tvLanguageVal.setText(prefs.getString("language", "English") + "  ›");
        tvVolumeVal.setText(prefs.getInt("volume", 100) + "%  ›");
        tvSpeedVal.setText(prefs.getFloat("speech_speed", 0.9f) + "x  ›");
        tvForwardTypeVal.setText(prefs.getString("forward_type", "Credited") + "  ›");

        boolean isMuted = prefs.getBoolean("master_mute", false);
        switchMute.setChecked(isMuted);
        tvMuteSub.setText(isMuted ? "Announcements are muted" : "Announcements are active");
        switchSender.setChecked(prefs.getBoolean("announce_sender", true));

        updatePermissionUI();
        updateForwarderUI();
    }

    private boolean hasNotificationAccess() {
    Set<String> enabled = NotificationManagerCompat.getEnabledListenerPackages(requireContext());
    return enabled.contains(requireContext().getPackageName());
}

private boolean hasPostNotifications() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true;
    return ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS)
            == PackageManager.PERMISSION_GRANTED;
}

private boolean hasSmsPermission() {
    return ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECEIVE_SMS)
            == PackageManager.PERMISSION_GRANTED
            && ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.SEND_SMS)
            == PackageManager.PERMISSION_GRANTED;
}

private boolean hasBatteryExemption() {
    PowerManager pm = (PowerManager) requireContext().getSystemService(Context.POWER_SERVICE);
    return pm != null && pm.isIgnoringBatteryOptimizations(requireContext().getPackageName());
}

private void updatePermissionUI() {
    int granted = 0;
    if (hasNotificationAccess()) granted++;
    if (hasPostNotifications()) granted++;
    if (hasSmsPermission()) granted++;
    if (hasBatteryExemption()) granted++;

    tvPermStatus.setText(granted + " of 4 granted");
    tvPermStatus.setTextColor(requireContext().getColor(
            granted == 4 ? R.color.credit_green : R.color.debit_red
    ));
}

private void showPermissionsDialog() {
        isPermissionWizardActive = true;
        showNextPermissionStep();
    }

    private void showNextPermissionStep() {
        // Step 1: Allow Restricted Settings (only shown once if Notification & SMS aren't granted yet)
        if (!hasNotificationAccess() && !hasSmsPermission()
                && !prefs.getBoolean("restricted_done", false)) {
            new AlertDialog.Builder(requireContext())
                    .setTitle("Step 1 of 5: Allow Restricted Settings")
                    .setMessage("On Android 13+, sideloaded apps need this first:\n1. Tap ⋮ (top-right) or scroll to the bottom in App Info.\n2. Tap 'Allow restricted settings'.\n3. Press Back to continue.")
                    .setPositiveButton("Open App Info", (d, w) -> {
                        prefs.edit().putBoolean("restricted_done", true).apply();
                        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                        intent.setData(Uri.parse("package:" + requireContext().getPackageName()));
                        startActivity(intent);
                    })
                    .setNeutralButton("Already Done", (d, w) -> {
                        prefs.edit().putBoolean("restricted_done", true).apply();
                        showNextPermissionStep();
                    })
                    .setNegativeButton("Cancel", (d, w) -> isPermissionWizardActive = false)
                    .setCancelable(false)
                    .show();
            return;
        }

        // Step 2: Notification Access
        if (!hasNotificationAccess()) {
            new AlertDialog.Builder(requireContext())
                    .setTitle("Step 2 of 5: Notification Access")
                    .setMessage("Allow Notification Access so the app can read UPI payment alerts.")
                    .setPositiveButton("Allow", (d, w) ->
                            startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)))
                    .setNegativeButton("Cancel", (d, w) -> isPermissionWizardActive = false)
                    .setCancelable(false)
                    .show();
            return;
        }

        // Step 3: Post Notifications (Android 13+)
        if (!hasPostNotifications()) {
            new AlertDialog.Builder(requireContext())
                    .setTitle("Step 3 of 5: Post Notifications")
                    .setMessage("Allow notifications to keep the payment alert service running in the background.")
                    .setPositiveButton("Allow", (d, w) -> {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
                        }
                    })
                    .setNegativeButton("Cancel", (d, w) -> isPermissionWizardActive = false)
                    .setCancelable(false)
                    .show();
            return;
        }

        // Step 4: SMS Access
        if (!hasSmsPermission()) {
            new AlertDialog.Builder(requireContext())
                    .setTitle("Step 4 of 5: SMS Access")
                    .setMessage("Allow SMS access to read bank payment SMS and forward alerts.")
                    .setPositiveButton("Allow", (d, w) ->
                            requestPermissions(new String[]{
                                    Manifest.permission.RECEIVE_SMS,
                                    Manifest.permission.READ_SMS,
                                    Manifest.permission.SEND_SMS
                            }, 102))
                    .setNegativeButton("Cancel", (d, w) -> isPermissionWizardActive = false)
                    .setCancelable(false)
                    .show();
            return;
        }

        // Step 5: Battery Optimization
        if (!hasBatteryExemption()) {
            new AlertDialog.Builder(requireContext())
                    .setTitle("Step 5 of 5: Ignore Battery Optimization")
                    .setMessage("Prevent the system from killing the voice alert service in the background.")
                    .setPositiveButton("Allow", (d, w) -> {
                        Intent intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                        intent.setData(Uri.parse("package:" + requireContext().getPackageName()));
                        startActivity(intent);
                    })
                    .setNegativeButton("Cancel", (d, w) -> isPermissionWizardActive = false)
                    .setCancelable(false)
                    .show();
            return;
        }

        // All 4 core permissions granted!
        isPermissionWizardActive = false;
        new AlertDialog.Builder(requireContext())
                .setTitle("All Permissions Granted ✓")
                .setMessage("Everything is ready! On Mi/HyperOS phones, you can also enable Background Autostart for best reliability.")
                .setPositiveButton("Done", null)
                .setNeutralButton("Open Autostart", (d, w) -> openMiAutostart())
                .show();
    }

private void openMiAutostart() {
    try {
        Intent intent = new Intent();
        intent.setComponent(new ComponentName(
                "com.miui.securitycenter",
                "com.miui.permcenter.autostart.AutoStartManagementActivity"
        ));
        startActivity(intent);
    } catch (Exception e) {
        // Fallback to App Info page if direct shortcut is blocked
        Intent fallback = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        fallback.setData(Uri.parse("package:" + requireContext().getPackageName()));
        startActivity(fallback);
    }
}

    private void updateForwarderUI() {
        Set<String> nums = prefs.getStringSet("forward_numbers", new HashSet<>());
        int count = nums.size();
        tvForwardCount.setText(count + " forwarding numbers configured");
        tvForwardActive.setText(count + " Active  ›");
    }

    private void applyTtsSettings() {
        if (!ttsReady || tts == null) return;
        String lang = prefs.getString("language", "English");
        Locale locale;
        if ("Hindi".equals(lang)) {
            locale = new Locale("hi", "IN");
        } else if ("Bangla".equals(lang)) {
            locale = new Locale("bn", "IN");
        } else {
            locale = new Locale("en", "IN");
        }
        tts.setLanguage(locale);
        tts.setSpeechRate(prefs.getFloat("speech_speed", 0.9f));
    }

    private void speakAmount(String amount, String sender) {
        if (prefs.getBoolean("master_mute", false)) {
            Toast.makeText(getContext(), "Master Mute is ON", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!ttsReady || tts == null) {
            Toast.makeText(getContext(), "TTS engine not ready", Toast.LENGTH_SHORT).show();
            return;
        }

        // Play optional pre-announcement beep
        String preSound = prefs.getString("pre_sound", "Off");
        if (!"Off".equals(preSound)) {
            try {
                ToneGenerator tg = new ToneGenerator(AudioManager.STREAM_MUSIC, 80);
                tg.startTone("Beep".equals(preSound) ? ToneGenerator.TONE_PROP_BEEP : ToneGenerator.TONE_PROP_ACK, 200);
            } catch (Exception ignored) {}
        }

        applyTtsSettings();
        boolean readSender = prefs.getBoolean("announce_sender", true);
        String lang = prefs.getString("language", "English");
        String text;

        if ("Hindi".equals(lang)) {
            text = readSender ? sender + " से " + amount + " रुपये प्राप्त हुए" : amount + " रुपये प्राप्त हुए";
        } else if ("Bangla".equals(lang)) {
            text = readSender ? sender + " থেকে " + amount + " টাকা পাওয়া গেছে" : amount + " টাকা পাওয়া গেছে";
        } else {
            text = readSender ? "Received " + amount + " rupees from " + sender : "Received " + amount + " rupees";
        }

        Bundle params = new Bundle();
        params.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, prefs.getInt("volume", 100) / 100f);
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, "test_upi_tts");
    }

    @Override
    public void onDestroyView() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroyView();
    }
}
