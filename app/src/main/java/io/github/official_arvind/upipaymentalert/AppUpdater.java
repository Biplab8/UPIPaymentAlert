package io.github.official_arvind.upipaymentalert;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class AppUpdater {

    // Change these two to your GitHub username and repository name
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
                String downloadUrl = json.optString("html_url", "");

                // Prefer direct .apk asset link if attached to the release
                JSONArray assets = json.optJSONArray("assets");
                if (assets != null) {
                    for (int i = 0; i < assets.length(); i++) {
                        JSONObject asset = assets.getJSONObject(i);
                        String name = asset.optString("name", "");
                        if (name.endsWith(".apk")) {
                            downloadUrl = asset.optString("browser_download_url", downloadUrl);
                            break;
                        }
                    }
                }

                PackageInfo pInfo = activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0);
                String currentVersion = pInfo.versionName != null ? pInfo.versionName.replaceFirst("^v", "") : "0";

                if (!latestTag.isEmpty() && !latestTag.equals(currentVersion) && !downloadUrl.isEmpty()) {
                    String finalUrl = downloadUrl;
                    activity.runOnUiThread(() -> {
                        if (activity.isFinishing()) return;
                        new AlertDialog.Builder(activity)
                                .setTitle("Update Available (v" + latestTag + ")")
                                .setMessage(releaseNotes)
                                .setPositiveButton("Download", (d, w) -> {
                                    Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(finalUrl));
                                    activity.startActivity(intent);
                                })
                                .setNegativeButton("Later", null)
                                .show();
                    });
                }
            } catch (Exception ignored) {}
        }).start();
    }
}
