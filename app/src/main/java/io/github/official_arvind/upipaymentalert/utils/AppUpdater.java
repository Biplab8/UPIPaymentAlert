package io.github.official_arvind.upipaymentalert.utils;
import io.github.official_arvind.upipaymentalert.R;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.widget.ProgressBar;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class AppUpdater {

    private static final String GITHUB_USER = "Biplab8";
    private static final String GITHUB_REPO = "UPIPaymentAlert";

    public static void checkForUpdate(Activity activity) {
        new Thread(() -> {
            try {
                URL url = new URL("https://api.github.com/repos/" + GITHUB_USER + "/" + GITHUB_REPO + "/releases/latest");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setRequestProperty("Accept", "application/vnd.github.v3+json");
                conn.setRequestProperty("User-Agent", "UPIPaymentAlert");
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);

                if (conn.getResponseCode() != 200) return;

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                reader.close();

                JSONObject json = new JSONObject(sb.toString());
                String latestTag = json.optString("tag_name", "").replaceFirst("^v", "");
                String releaseNotes = json.optString("body", "A new version is available.");
                String apkUrl = "";

                JSONArray assets = json.optJSONArray("assets");
                if (assets != null) {
                    for (int i = 0; i < assets.length(); i++) {
                        JSONObject asset = assets.getJSONObject(i);
                        if (asset.optString("name", "").endsWith(".apk")) {
                            apkUrl = asset.optString("browser_download_url", "");
                            break;
                        }
                    }
                }

                PackageInfo pInfo = activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0);
                String currentVersion = pInfo.versionName != null ? pInfo.versionName.replaceFirst("^v", "") : "0";

                if (!latestTag.isEmpty() && !latestTag.equals(currentVersion) && !apkUrl.isEmpty()) {
                    String finalApkUrl = apkUrl;
                    activity.runOnUiThread(() -> {
                        if (activity.isFinishing()) return;

                        boolean canInstall = Build.VERSION.SDK_INT < Build.VERSION_CODES.O
                                || activity.getPackageManager().canRequestPackageInstalls();

                        String msg = canInstall
                                ? releaseNotes
                                : "Step 1: Allow 'Install unknown apps' first, then press Back and tap Update Now.\n\n" + releaseNotes;

                        AlertDialog updateDialog = new AlertDialog.Builder(activity)
                                .setTitle("Update Available (v" + latestTag + ")")
                                .setMessage(msg)
                                .setPositiveButton(canInstall ? "Update Now" : "Allow Install First", null)
                                .setNegativeButton("Later", null)
                                .create();

                        updateDialog.setOnShowListener(d -> {
                            updateDialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                                        && !activity.getPackageManager().canRequestPackageInstalls()) {
                                    Toast.makeText(activity, "Turn ON 'Allow from this source', then press Back", Toast.LENGTH_LONG).show();
                                    Intent intent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                            Uri.parse("package:" + activity.getPackageName()));
                                    activity.startActivity(intent);
                                    updateDialog.getButton(AlertDialog.BUTTON_POSITIVE).setText("Update Now");
                                } else {
                                    updateDialog.dismiss();
                                    downloadAndInstall(activity, finalApkUrl);
                                }
                            });
                        });

                        updateDialog.show();
                    });
                }
            } catch (Exception ignored) {}
        }).start();
    }

    private static void downloadAndInstall(Activity activity, String apkUrl) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                && !activity.getPackageManager().canRequestPackageInstalls()) {
            Toast.makeText(activity, "Allow 'Install unknown apps' for UPI Payment Alert, then tap Update again", Toast.LENGTH_LONG).show();
            Intent intent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + activity.getPackageName()));
            activity.startActivity(intent);
            return;
        }

        // Build simple progress dialog
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(60, 40, 60, 40);

        ProgressBar progressBar = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        TextView tvPercent = new TextView(activity);
        tvPercent.setText("Downloading... 0%");
        tvPercent.setPadding(0, 16, 0, 0);

        layout.addView(progressBar);
        layout.addView(tvPercent);

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle("Downloading Update")
                .setView(layout)
                .setCancelable(false)
                .create();
        dialog.show();

        new Thread(() -> {
            try {
                URL url = new URL(apkUrl);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setInstanceFollowRedirects(true);
                conn.setRequestProperty("User-Agent", "UPIPaymentAlert");
                conn.connect();

                int totalLength = conn.getContentLength();
                File apkFile = new File(activity.getCacheDir(), "update.apk");

                try (InputStream in = conn.getInputStream();
                     FileOutputStream out = new FileOutputStream(apkFile)) {
                    byte[] buffer = new byte[8192];
                    int bytesRead;
                    long totalRead = 0;

                    while ((bytesRead = in.read(buffer)) != -1) {
                        out.write(buffer, 0, bytesRead);
                        totalRead += bytesRead;
                        if (totalLength > 0) {
                            int percent = (int) ((totalRead * 100) / totalLength);
                            activity.runOnUiThread(() -> {
                                progressBar.setProgress(percent);
                                tvPercent.setText("Downloading... " + percent + "%");
                            });
                        }
                    }
                }

                activity.runOnUiThread(() -> {
                    dialog.dismiss();
                    installApk(activity, apkFile);
                });
            } catch (Exception e) {
                activity.runOnUiThread(() -> {
                    dialog.dismiss();
                    Toast.makeText(activity, "Download failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }

    private static void installApk(Activity activity, File apkFile) {
        Uri apkUri = FileProvider.getUriForFile(
                activity,
                activity.getPackageName() + ".fileprovider",
                apkFile
        );
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(apkUri, "application/vnd.android.package-archive");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        activity.startActivity(intent);
    }
}
