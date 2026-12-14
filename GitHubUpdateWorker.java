package com.orangeoffer.mo.updates;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Checks the latest public GitHub Release and notifies once per new release.
 * It does NOT silently install APKs; Android requires user confirmation.
 */
public class GitHubUpdateWorker extends Worker {
    private static final String OWNER = "mostafa1292u";
    private static final String REPO = "OrangeOfferAndroid";
    private static final String API_URL =
            "https://api.github.com/repos/" + OWNER + "/" + REPO + "/releases/latest";
    private static final String CHANNEL_ID = "orange_offer_updates";
    private static final String PREFS = "orange_update_state";
    private static final String KEY_LAST_NOTIFIED = "last_notified_tag";

    public GitHubUpdateWorker(@NonNull Context context,
                              @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(API_URL);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(12000);
            connection.setReadTimeout(12000);
            connection.setRequestProperty("Accept", "application/vnd.github+json");
            connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28");
            connection.setRequestProperty("User-Agent", "OrangeOfferAndroid-Updater");

            int status = connection.getResponseCode();
            if (status == 404) {
                // No published release yet, or repository is private/not found.
                return Result.success();
            }
            if (status != HttpURLConnection.HTTP_OK) {
                return Result.retry();
            }

            String body = readAll(connection.getInputStream());
            JSONObject release = new JSONObject(body);

            String tag = release.optString("tag_name", "").trim();
            String releaseUrl = release.optString("html_url", "").trim();
            String releaseName = release.optString("name", tag).trim();

            if (tag.isEmpty() || releaseUrl.isEmpty()) {
                return Result.success();
            }

            String currentVersion = BuildConfig.VERSION_NAME;
            if (compareVersions(normalize(tag), normalize(currentVersion)) <= 0) {
                return Result.success();
            }

            SharedPreferences prefs = getApplicationContext()
                    .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            String lastNotified = prefs.getString(KEY_LAST_NOTIFIED, "");

            if (!tag.equals(lastNotified)) {
                showNotification(tag, releaseName, releaseUrl);
                prefs.edit().putString(KEY_LAST_NOTIFIED, tag).apply();
            }

            return Result.success();
        } catch (Exception e) {
            return Result.retry();
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private String readAll(InputStream input) throws Exception {
        StringBuilder result = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(input, "UTF-8"))) {
            String line;
            while ((line = reader.readLine()) != null) result.append(line);
        }
        return result.toString();
    }

    private String normalize(String value) {
        return value.toLowerCase().startsWith("v") ? value.substring(1) : value;
    }

    // Numeric comparison: 1.10.0 is newer than 1.9.0.
    private int compareVersions(String first, String second) {
        String[] a = first.split("[.-]");
        String[] b = second.split("[.-]");
        int length = Math.max(a.length, b.length);
        for (int i = 0; i < length; i++) {
            int x = i < a.length ? numericPart(a[i]) : 0;
            int y = i < b.length ? numericPart(b[i]) : 0;
            if (x != y) return Integer.compare(x, y);
        }
        return 0;
    }

    private int numericPart(String value) {
        String digits = value.replaceAll("[^0-9].*$", "");
        if (digits.isEmpty()) return 0;
        try { return Integer.parseInt(digits); }
        catch (NumberFormatException ignored) { return 0; }
    }

    private void showNotification(String tag, String releaseName, String releaseUrl) {
        Context context = getApplicationContext();
        NotificationManager manager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "تحديثات Orange Offer",
                    NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription("تنبيهات توفر إصدارات جديدة من التطبيق");
            manager.createNotificationChannel(channel);
        }

        Intent openRelease = new Intent(Intent.ACTION_VIEW, Uri.parse(releaseUrl));
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, 4101, openRelease,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String title = releaseName.isEmpty() ? "إصدار جديد " + tag : releaseName;
        NotificationCompat.Builder notification =
                new NotificationCompat.Builder(context, CHANNEL_ID)
                        .setSmallIcon(android.R.drawable.stat_sys_download_done)
                        .setContentTitle("تحديث جديد متاح")
                        .setContentText("الإصدار " + tag + " متاح. اضغط لعرض التحديث.")
                        .setStyle(new NotificationCompat.BigTextStyle()
                                .bigText(title + " — الإصدار " + tag +
                                        ". افتح صفحة الإصدار لتنزيل ملف APK وتثبيته."))
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setAutoCancel(true)
                        .setContentIntent(pendingIntent);

        // Android 13+ requires POST_NOTIFICATIONS runtime permission.
        if (Build.VERSION.SDK_INT < 33 ||
                androidx.core.content.ContextCompat.checkSelfPermission(
                        context, android.Manifest.permission.POST_NOTIFICATIONS)
                        == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            NotificationManagerCompat.from(context).notify(4101, notification.build());
        }
    }
}
