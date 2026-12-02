package com.example.spendwise.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.spendwise.R;
import com.example.spendwise.data.AppData;
import com.example.spendwise.data.BudgetData;
import com.example.spendwise.data.Transaction;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.Map;

public class BudgetActivity extends AppCompatActivity {
    private TextView monthlyBudgetAmount;
    private TextView spentAmountText;
    private TextView remainingAmountText;
    private TextView budgetStatusText;
    private TextView exceededWarning;
    private TextInputLayout budgetAmountLayout;
    private TextInputEditText budgetAmountInput;
    private MaterialButton saveBudgetButton;
    private LinearProgressIndicator budgetProgress;
    private long expensesThisMonth;
    private Long monthlyLimitPaise;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            goToLogin();
            return;
        }
        setContentView(R.layout.activity_budget);
        monthlyBudgetAmount = findViewById(R.id.monthlyBudgetAmount);
        spentAmountText = findViewById(R.id.spentAmountText);
        remainingAmountText = findViewById(R.id.remainingAmountText);
        budgetStatusText = findViewById(R.id.budgetStatusText);
        exceededWarning = findViewById(R.id.exceededWarning);
        budgetAmountLayout = findViewById(R.id.budgetAmountLayout);
        budgetAmountInput = findViewById(R.id.budgetAmountInput);
        saveBudgetButton = findViewById(R.id.saveBudgetButton);
        budgetProgress = findViewById(R.id.budgetProgress);
        budgetProgress.setMax(100);
        ((TextView) findViewById(R.id.budgetMonthText)).setText(AppData.currentMonthLabel());
        saveBudgetButton.setOnClickListener(view -> saveBudget());
        NavigationHelper.bind(this, NavigationHelper.BUDGET);
        loadBudgetAndSpending();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        loadBudgetAndSpending();
    }

    private void loadBudgetAndSpending() {
        String monthKey = AppData.currentMonthKey();
        AppData.transactions().whereEqualTo("monthKey", monthKey).get()
                .addOnSuccessListener(snapshot -> {
                    long total = 0L;
                    boolean invalidRecord = false;
                    for (com.google.firebase.firestore.DocumentSnapshot document : snapshot.getDocuments()) {
                        Transaction transaction = Transaction.fromDocument(document);
                        if (transaction == null) {
                            invalidRecord = true;
                        } else if ("expense".equals(transaction.type)) {
                            try {
                                total = Math.addExact(total, transaction.amountPaise);
                            } catch (ArithmeticException exception) {
                                showLoadError();
                                return;
                            }
                        }
                    }
                    expensesThisMonth = total;
                    if (invalidRecord) {
                        Toast.makeText(this, "Some incomplete transactions were excluded.",
                                Toast.LENGTH_LONG).show();
                    }
                    loadBudget(monthKey);
                }).addOnFailureListener(exception -> showLoadError());
    }

    private void loadBudget(String monthKey) {
        BudgetData.budgets().document(monthKey).get()
                .addOnSuccessListener(document -> {
                    Object amountValue = document.get("monthlyLimitPaise");
                    if (amountValue instanceof Number
                            && ((Number) amountValue).longValue() > 0) {
                        monthlyLimitPaise = ((Number) amountValue).longValue();
                        budgetAmountInput.setText(BigDecimal.valueOf(monthlyLimitPaise, 2).toPlainString());
                    } else {
                        monthlyLimitPaise = null;
                    }
                    renderBudget();
                }).addOnFailureListener(exception -> showLoadError());
    }

    private void renderBudget() {
        spentAmountText.setText(AppData.formatCurrency(expensesThisMonth));
        if (monthlyLimitPaise == null) {
            monthlyBudgetAmount.setText("Not set");
            remainingAmountText.setText("—");
            remainingAmountText.setTextColor(getColor(R.color.sw_muted));
            budgetProgress.setProgress(0);
            budgetStatusText.setText("Set a limit to keep your monthly spending in view.");
            exceededWarning.setVisibility(android.view.View.GONE);
            return;
        }
        long remaining = monthlyLimitPaise - expensesThisMonth;
        monthlyBudgetAmount.setText(AppData.formatCurrency(monthlyLimitPaise));
        remainingAmountText.setText(AppData.formatCurrency(remaining));
        boolean exceeded = remaining < 0;
        remainingAmountText.setTextColor(getColor(exceeded ? R.color.sw_coral : R.color.sw_green));
        budgetProgress.setIndicatorColor(getColor(exceeded ? R.color.sw_coral : R.color.sw_green));
        int progress = (int) Math.min(100.0,
                (double) expensesThisMonth * 100.0 / monthlyLimitPaise);
        budgetProgress.setProgress(progress);
        budgetStatusText.setText(exceeded
                ? "You have spent " + AppData.formatCurrency(-remaining) + " over your limit."
                : AppData.formatCurrency(expensesThisMonth) + " of "
                + AppData.formatCurrency(monthlyLimitPaise) + " used.");
        exceededWarning.setVisibility(exceeded ? android.view.View.VISIBLE : android.view.View.GONE);
        if (exceeded) exceededWarning.setText("You are "
                + AppData.formatCurrency(-remaining) + " over your monthly limit.");
    }

    private void saveBudget() {
        budgetAmountLayout.setError(null);
        Long amountPaise = AppData.parsePaise(value(budgetAmountInput));
        if (amountPaise == null) {
            budgetAmountLayout.setError("Enter a limit greater than zero with up to 2 decimals.");
            return;
        }
        saveBudgetButton.setEnabled(false);
        saveBudgetButton.setText("Saving...");
        YearMonth currentMonth = YearMonth.now();
        Map<String, Object> budget = new HashMap<>();
        budget.put("monthlyLimitPaise", amountPaise);
        budget.put("month", currentMonth.getMonthValue());
        budget.put("year", currentMonth.getYear());
        budget.put("updatedAt", FieldValue.serverTimestamp());
        BudgetData.budgets().document(AppData.currentMonthKey()).set(budget)
                .addOnSuccessListener(unused -> {
                    monthlyLimitPaise = amountPaise;
                    renderBudget();
                    saveBudgetButton.setEnabled(true);
                    saveBudgetButton.setText("Save budget");
                    Toast.makeText(this, "Monthly budget saved.", Toast.LENGTH_SHORT).show();
                }).addOnFailureListener(exception -> {
                    saveBudgetButton.setEnabled(true);
                    saveBudgetButton.setText("Save budget");
                    Toast.makeText(this, "Budget could not be saved. Check your connection and try again.",
                            Toast.LENGTH_LONG).show();
                });
    }

    private String value(TextInputEditText field) {
        return field.getText() == null ? "" : field.getText().toString();
    }

    private void showLoadError() {
        Toast.makeText(this, "Could not load budget data. Check your connection and try again.",
                Toast.LENGTH_LONG).show();
        budgetStatusText.setText("Budget data could not be loaded.");
    }

    private void goToLogin() {
        ActivityNavigation.openLogin(this);
    }
}
