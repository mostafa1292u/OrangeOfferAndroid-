package com.orangeoffer.mo.updates;

import android.content.Context;

import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.util.concurrent.TimeUnit;

public final class UpdateScheduler {
    private static final String UNIQUE_WORK_NAME = "orange_offer_github_update_check";

    private UpdateScheduler() {}

    /** Call once from MainActivity.onCreate(). */
    public static void schedule(Context context) {
        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();

        // Check immediately when the app is opened.
        OneTimeWorkRequest now = new OneTimeWorkRequest.Builder(
                GitHubUpdateWorker.class)
                .setConstraints(constraints)
                .build();
        WorkManager.getInstance(context).enqueue(now);

        // Then check periodically. Android may defer this for battery optimization.
        PeriodicWorkRequest periodic = new PeriodicWorkRequest.Builder(
                GitHubUpdateWorker.class, 15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build();

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                periodic);
    }
}
