package com.example.spendwise.activities;

import android.app.Activity;
import android.content.Intent;

final class ActivityNavigation {
    private ActivityNavigation() {}

    static void openDashboard(Activity activity) {
        openAndClearStack(activity, DashboardActivity.class);
    }

    static void openLogin(Activity activity) {
        openAndClearStack(activity, LoginActivity.class);
    }

    private static void openAndClearStack(Activity activity, Class<?> destination) {
        Intent intent = new Intent(activity, destination);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activity.startActivity(intent);
    }
}
