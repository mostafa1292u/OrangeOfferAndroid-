
package com.orangeoffer.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class UpdateManager {

    private static final String API =
        "https://api.github.com/repos/mostafa1292u/OrangeOfferAndroid-/releases/latest";

    private static boolean checking = false;

    public static void check(Activity activity) {

        if (checking || activity.isFinishing()) return;

        checking = true;

        new Thread(() -> {

            try {
                HttpURLConnection c =
                    (HttpURLConnection) new URL(API).openConnection();

                c.setRequestMethod("GET");
                c.setConnectTimeout(15000);
                c.setReadTimeout(15000);
                c.setRequestProperty("Accept", "application/vnd.github+json");
                c.setRequestProperty("User-Agent", "OrangeOffer-Android");

                int status = c.getResponseCode();

                if (status != 200) {
                    c.disconnect();
                    throw new Exception("HTTP " + status);
                }

                InputStream input = c.getInputStream();
                StringBuilder result = new StringBuilder();
                byte[] buffer = new byte[4096];
                int count;

                while ((count = input.read(buffer)) != -1) {
                    result.append(new String(buffer, 0, count, "UTF-8"));
                }

                input.close();
                c.disconnect();

                JSONObject release = new JSONObject(result.toString());

                if (release.optBoolean("draft", false) ||
                    release.optBoolean("prerelease", false)) {
                    throw new Exception("لا يوجد إصدار مستقر.");
                }

                String tag = release.optString("tag_name", "");
                String body = release.optString("body", "");

                Matcher matcher = Pattern.compile(
                    "(?i)versionCode\\s*[:=]\\s*(\\d+)"
                ).matcher(body);

                if (!matcher.find()) {
                    throw new Exception("رقم إصدار التحديث غير موجود.");
                }

                int remoteVersion = Integer.parseInt(matcher.group(1));

                PackageInfo info = activity.getPackageManager()
                    .getPackageInfo(activity.getPackageName(), 0);

                int currentVersion;

                if (Build.VERSION.SDK_INT >= 28) {
                    currentVersion = (int) info.getLongVersionCode();
                } else {
                    currentVersion = info.versionCode;
                }

                if (remoteVersion <= currentVersion) {
                    return;
                }

                JSONArray assets = release.optJSONArray("assets");

                if (assets == null) {
                    throw new Exception("ملف التحديث غير موجود.");
                }

                String downloadUrl = "";

                for (int i = 0; i < assets.length(); i++) {
                    JSONObject asset = assets.getJSONObject(i);

                    if ("app-release.apk".equals(
                        asset.optString("name"))) {
                        downloadUrl = asset.optString("browser_download_url");
                        break;
                    }
                }

                if (downloadUrl.isEmpty()) {
                    throw new Exception("لم يتم العثور على APK.");
                }

                String finalUrl = downloadUrl;
                String finalTag = tag;

                activity.runOnUiThread(() -> showUpdateDialog(
                    activity, finalTag, finalUrl
                ));

            } catch (Exception e) {
                // فشل الفحص لا يمنع تشغيل التطبيق.
            } finally {
                checking = false;
            }

        }).start();
    }

    private static void showUpdateDialog(
        Activity activity,
        String version,
        String url
    ) {
        if (activity.isFinishing()) return;

        AlertDialog.Builder builder = new AlertDialog.Builder(activity)
            .setTitle("تحديث جديد متاح")
            .setMessage(
                "يتوفر إصدار أحدث من Orange Offer.\n\n" +
                "الإصدار: " + version +
                "\n\nهل تريد تنزيل التحديث الآن؟"
            )
            .setCancelable(false)
            .setPositiveButton("تحديث الآن", (dialog, which) ->
                download(activity, url)
            );

        AlertDialog dialog = builder.create();
        dialog.setCancelable(false);
        dialog.setCanceledOnTouchOutside(false);
        dialog.show();
    }

    private static void download(Activity activity, String url) {

        if (Build.VERSION.SDK_INT >= 26 &&
            !activity.getPackageManager().canRequestPackageInstalls()) {

            Intent settings = new Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:" + activity.getPackageName())
            );

            activity.startActivity(settings);

            Toast.makeText(
                activity,
                "اسمح بتثبيت التطبيقات لهذا التطبيق، ثم افتح التطبيق واضغط تحديث الآن.",
                Toast.LENGTH_LONG
            ).show();

            return;
        }

        ProgressDialog progress = new ProgressDialog(activity);
        progress.setTitle("تحديث Orange Offer");
        progress.setMessage("جاري تنزيل التحديث...");
        progress.setIndeterminate(true);
        progress.setCancelable(false);
        progress.show();

        new Thread(() -> {

            File apk = null;

            try {
                HttpURLConnection c =
                    (HttpURLConnection) new URL(url).openConnection();

                c.setRequestMethod("GET");
                c.setConnectTimeout(30000);
                c.setReadTimeout(60000);
                c.setInstanceFollowRedirects(true);
                c.setRequestProperty("User-Agent", "OrangeOffer-Android");

                if (c.getResponseCode() != 200) {
                    throw new Exception("فشل تنزيل ملف التحديث.");
                }

                File directory = new File(
                    activity.getExternalFilesDir(
                        Environment.DIRECTORY_DOWNLOADS
                    ),
                    "updates"
                );

                if (!directory.exists() && !directory.mkdirs()) {
                    throw new Exception("تعذر إنشاء مجلد التحديث.");
                }

                apk = new File(directory, "app-release.apk");

                InputStream input = c.getInputStream();
                FileOutputStream output = new FileOutputStream(apk);

                byte[] buffer = new byte[8192];
                int count;

                while ((count = input.read(buffer)) != -1) {
                    output.write(buffer, 0, count);
                }

                output.flush();
                output.close();
                input.close();
                c.disconnect();

                if (apk.length() == 0) {
                    throw new Exception("ملف التحديث فارغ.");
                }

                File finalApk = apk;

                activity.runOnUiThread(() -> {
                    progress.dismiss();
                    install(activity, finalApk);
                });

            } catch (Exception e) {

                if (apk != null) apk.delete();

                activity.runOnUiThread(() -> {
                    progress.dismiss();

                    Toast.makeText(
                        activity,
                        "فشل التحديث: " + e.getMessage(),
                        Toast.LENGTH_LONG
                    ).show();
                });
            }

        }).start();
    }

    private static void install(Activity activity, File apk) {

        try {
            Uri uri = FileProvider.getUriForFile(
                activity,
                activity.getPackageName() + ".fileprovider",
                apk
            );

            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(
                uri,
                "application/vnd.android.package-archive"
            );

            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

            activity.startActivity(intent);

        } catch (Exception e) {

            Toast.makeText(
                activity,
                "تعذر فتح مثبت التحديث: " + e.getMessage(),
                Toast.LENGTH_LONG
            ).show();
        }
    }
}
