package com.example.spendwise.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.example.spendwise.R;
import com.example.spendwise.data.AppData;
import com.example.spendwise.data.BudgetData;
import com.example.spendwise.data.Transaction;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class DashboardActivity extends AppCompatActivity {
    private TextView greetingText;
    private TextView balanceText;
    private TextView incomeText;
    private TextView expenseText;
    private TextView budgetSummaryText;
    private TextView recentEmpty;
    private LinearLayout recentContainer;
    private LinearProgressIndicator budgetProgress;
    private long expensesThisMonth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            goToLogin();
            return;
        }
        setContentView(R.layout.activity_dashboard);
        greetingText = findViewById(R.id.greetingText);
        balanceText = findViewById(R.id.balanceText);
        incomeText = findViewById(R.id.incomeText);
        expenseText = findViewById(R.id.expenseText);
        budgetSummaryText = findViewById(R.id.budgetSummaryText);
        recentEmpty = findViewById(R.id.recentEmpty);
        recentContainer = findViewById(R.id.recentContainer);
        budgetProgress = findViewById(R.id.budgetProgress);
        budgetProgress.setMax(100);

        findViewById(R.id.addTransactionButton).setOnClickListener(view ->
                startActivity(new Intent(this, AddTransactionActivity.class)));
        findViewById(R.id.historyButton).setOnClickListener(view ->
                startActivity(new Intent(this, TransactionHistoryActivity.class)));
        findViewById(R.id.budgetButton).setOnClickListener(view ->
                startActivity(new Intent(this, BudgetActivity.class)));
        NavigationHelper.bind(this, NavigationHelper.HOME);
        loadGreeting();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (recentContainer != null && FirebaseAuth.getInstance().getCurrentUser() != null) {
            loadMonthlyOverview();
            loadBudgetOverview();
        }
    }

    private void loadGreeting() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        String fallback = user == null || user.getEmail() == null
                ? "there" : user.getEmail().split("@")[0];
        setGreeting(fallback);
        if (user == null) return;
        FirebaseFirestore.getInstance().collection("users").document(user.getUid()).get()
                .addOnSuccessListener(document -> {
                    String name = document.getString("name");
                    if (name != null && !name.trim().isEmpty()) setGreeting(name.trim());
                });
    }

    private void setGreeting(String name) {
        int hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
        String greeting = hour < 12 ? "Good morning" : hour < 17 ? "Good afternoon" : "Good evening";
        greetingText.setText(greeting + ", " + name);
    }

    private void loadMonthlyOverview() {
        recentEmpty.setVisibility(View.GONE);
        recentContainer.removeAllViews();
        budgetSummaryText.setText("Loading budget...");
        AppData.transactions().whereEqualTo("monthKey", AppData.currentMonthKey()).get()
                .addOnSuccessListener(snapshot -> {
                    long income = 0L;
                    long expenses = 0L;
                    boolean invalidRecord = false;
                    List<Transaction> monthlyTransactions = new ArrayList<>();
                    for (com.google.firebase.firestore.DocumentSnapshot document : snapshot.getDocuments()) {
                        Transaction transaction = Transaction.fromDocument(document);
                        if (transaction == null) {
                            invalidRecord = true;
                            continue;
                        }
                        try {
                            if ("income".equals(transaction.type)) {
                                income = Math.addExact(income, transaction.amountPaise);
                            } else {
                                expenses = Math.addExact(expenses, transaction.amountPaise);
                            }
                        } catch (ArithmeticException exception) {
                            showOverviewError();
                            return;
                        }
                        monthlyTransactions.add(transaction);
                    }
                    expensesThisMonth = expenses;
                    balanceText.setText(AppData.formatCurrency(income - expenses));
                    incomeText.setText(AppData.formatCurrency(income));
                    expenseText.setText(AppData.formatCurrency(expenses));
                    Collections.sort(monthlyTransactions,
                            Comparator.comparingLong((Transaction item) -> item.transactionDate).reversed());
                    int count = Math.min(monthlyTransactions.size(), 3);
                    for (int index = 0; index < count; index++) {
                        addRecentTransaction(monthlyTransactions.get(index));
                    }
                    recentEmpty.setVisibility(count == 0 ? View.VISIBLE : View.GONE);
                    loadBudgetOverview();
                    if (invalidRecord) {
                        Snackbar.make(recentContainer, "Some incomplete transaction records were skipped.",
                                Snackbar.LENGTH_LONG).show();
                    }
                }).addOnFailureListener(exception -> {
                    recentEmpty.setText("Your monthly overview couldn't be loaded.\nCheck your connection and try again.");
                    recentEmpty.setVisibility(View.VISIBLE);
                    budgetSummaryText.setText("Budget spending couldn't be loaded.");
                    showOverviewError();
                });
    }

    private void addRecentTransaction(Transaction transaction) {
        View row = getLayoutInflater().inflate(R.layout.item_transaction, recentContainer, false);
        TextView icon = row.findViewById(R.id.categoryIcon);
        TextView title = row.findViewById(R.id.transactionTitle);
        TextView meta = row.findViewById(R.id.transactionMeta);
        TextView amount = row.findViewById(R.id.transactionAmount);
        TextView edit = row.findViewById(R.id.editTransaction);
        TextView delete = row.findViewById(R.id.deleteTransaction);
        edit.setVisibility(View.GONE);
        delete.setVisibility(View.GONE);
        ((View) edit.getParent()).setVisibility(View.GONE);
        title.setText(transaction.title);
        meta.setText(transaction.category + " · " + android.text.format.DateFormat
                .getMediumDateFormat(this).format(new java.util.Date(transaction.transactionDate)));
        String category = transaction.category.trim();
        icon.setText(category.isEmpty() ? "•"
                : category.substring(0, 1).toUpperCase(Locale.ROOT));
        icon.setContentDescription(transaction.category + " category");
        boolean isIncome = "income".equals(transaction.type);
        icon.setBackgroundResource(isIncome ? R.drawable.bg_green_tint : R.drawable.bg_icon_tile);
        icon.setTextColor(getColor(isIncome ? R.color.sw_green : R.color.sw_blue));
        amount.setText((isIncome ? "+ " : "− ") + AppData.formatCurrency(transaction.amountPaise));
        amount.setTextColor(getColor(isIncome ? R.color.sw_green : R.color.sw_coral));
        recentContainer.addView(row);
    }

    private void loadBudgetOverview() {
        budgetProgress.setVisibility(View.GONE);
        budgetSummaryText.setText("Loading budget...");
        BudgetData.budgets().document(AppData.currentMonthKey()).get()
                .addOnSuccessListener(document -> {
                    Object amountValue = document.get("monthlyLimitPaise");
                    if (!(amountValue instanceof Number)
                            || ((Number) amountValue).longValue() <= 0) {
                        budgetSummaryText.setText("Set a monthly budget to track your spending.");
                        return;
                    }
                    long limit = ((Number) amountValue).longValue();
                    budgetProgress.setVisibility(View.VISIBLE);
                    budgetProgress.setIndicatorColor(getColor(expensesThisMonth > limit
                            ? R.color.sw_coral : R.color.sw_blue));
                    int progress = (int) Math.min(100.0, (double) expensesThisMonth * 100.0 / limit);
                    budgetProgress.setProgress(progress);
                    long remaining = Math.max(0L, limit - expensesThisMonth);
                    budgetSummaryText.setText(AppData.formatCurrency(expensesThisMonth) + " of "
                            + AppData.formatCurrency(limit) + " spent · "
                            + AppData.formatCurrency(remaining) + " left");
                    if (expensesThisMonth > limit) {
                        budgetSummaryText.setText(AppData.formatCurrency(expensesThisMonth - limit)
                                + " over your monthly limit");
                    }
                }).addOnFailureListener(exception -> {
                    budgetSummaryText.setText("Budget data couldn't be loaded.");
                    showOverviewError();
                });
    }

    private void showOverviewError() {
        Snackbar.make(findViewById(android.R.id.content),
                "Some financial data could not be loaded. Check your connection.",
                Snackbar.LENGTH_LONG).show();
    }

    private void goToLogin() {
        ActivityNavigation.openLogin(this);
    }
}
