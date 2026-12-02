package com.example.spendwise.activities;

import android.app.Activity;
import android.content.Intent;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import com.example.spendwise.R;

final class NavigationHelper {
    static final int HOME = R.id.navHome;
    static final int TRANSACTIONS = R.id.navTransactions;
    static final int BUDGET = R.id.navBudget;
    static final int PROFILE = R.id.navProfile;

    private NavigationHelper() {}

    static void bind(Activity activity, int selectedItem) {
        bindItem(activity, R.id.navHome, R.id.navHomeIcon, R.id.navHomeLabel,
                selectedItem, DashboardActivity.class);
        bindItem(activity, R.id.navTransactions, R.id.navTransactionsIcon, R.id.navTransactionsLabel,
                selectedItem, TransactionHistoryActivity.class);
        bindItem(activity, R.id.navBudget, R.id.navBudgetIcon, R.id.navBudgetLabel,
                selectedItem, BudgetActivity.class);
        bindItem(activity, R.id.navProfile, R.id.navProfileIcon, R.id.navProfileLabel,
                selectedItem, ProfileActivity.class);
    }

    private static void bindItem(Activity activity, int itemId, int iconId, int labelId,
                                 int selectedItem, Class<?> destination) {
        LinearLayout item = activity.findViewById(itemId);
        ImageView icon = activity.findViewById(iconId);
        TextView label = activity.findViewById(labelId);
        int color = ContextCompat.getColor(activity,
                itemId == selectedItem ? R.color.sw_blue : R.color.sw_muted);
        icon.setColorFilter(color);
        label.setTextColor(color);
        if (itemId == selectedItem) {
            item.setSelected(true);
            item.setContentDescription(label.getText() + ", selected");
        }
        item.setOnClickListener(view -> {
            if (itemId == selectedItem) return;
            Intent intent = new Intent(activity, destination);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            activity.startActivity(intent);
        });
    }
}
