package com.example.spendwise.activities;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.spendwise.R;
import com.example.spendwise.data.AppData;
import com.example.spendwise.data.Transaction;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import java.math.BigDecimal;
import java.text.DateFormat;
import java.util.Calendar;
import java.util.Date;

public class AddTransactionActivity extends AppCompatActivity {
    private static final String[] EXPENSE_CATEGORIES =
            {"Food", "Home", "Transport", "Shopping", "Health", "Bills", "Education", "Other"};
    private static final String[] INCOME_CATEGORIES =
            {"Salary", "Freelance", "Investment", "Gift", "Other"};

    private TextInputLayout amountLayout;
    private TextInputLayout titleLayout;
    private TextInputLayout categoryLayout;
    private TextInputLayout dateLayout;
    private TextInputEditText amountInput;
    private TextInputEditText titleInput;
    private TextInputEditText dateInput;
    private MaterialAutoCompleteTextView categoryInput;
    private MaterialButton saveButton;
    private MaterialButtonToggleGroup typeToggleGroup;
    private long transactionDate;
    private String transactionId;
    private boolean loadingExisting;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            goToLogin();
            return;
        }
        setContentView(R.layout.activity_add_transaction);
        amountLayout = findViewById(R.id.amountLayout);
        titleLayout = findViewById(R.id.titleLayout);
        categoryLayout = findViewById(R.id.categoryLayout);
        dateLayout = findViewById(R.id.dateLayout);
        amountInput = findViewById(R.id.amountInput);
        titleInput = findViewById(R.id.titleInput);
        dateInput = findViewById(R.id.dateInput);
        categoryInput = findViewById(R.id.categoryInput);
        saveButton = findViewById(R.id.saveTransactionButton);
        typeToggleGroup = findViewById(R.id.typeToggleGroup);

        Calendar calendar = Calendar.getInstance();
        transactionDate = startOfDay(calendar);
        updateDateLabel();
        typeToggleGroup.check(R.id.expenseTypeButton);
        updateCategories(EXPENSE_CATEGORIES, null);
        typeToggleGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked || loadingExisting) return;
            updateCategories(checkedId == R.id.incomeTypeButton
                    ? INCOME_CATEGORIES : EXPENSE_CATEGORIES, null);
        });
        dateInput.setOnClickListener(view -> openDatePicker());
        saveButton.setOnClickListener(view -> saveTransaction());
        NavigationHelper.bind(this, 0);

        transactionId = getIntent().getStringExtra("transactionId");
        if (transactionId != null) {
            saveButton.setText("Loading transaction...");
            saveButton.setEnabled(false);
            loadTransaction();
        }
    }

    private void loadTransaction() {
        AppData.transactions().document(transactionId).get().addOnSuccessListener(document -> {
            Transaction transaction = Transaction.fromDocument(document);
            if (transaction == null) {
                Toast.makeText(this, "This transaction could not be opened.", Toast.LENGTH_LONG).show();
                finish();
                return;
            }
            loadingExisting = true;
            amountInput.setText(BigDecimal.valueOf(transaction.amountPaise, 2).toPlainString());
            titleInput.setText(transaction.title);
            transactionDate = transaction.transactionDate;
            updateDateLabel();
            typeToggleGroup.check("income".equals(transaction.type)
                    ? R.id.incomeTypeButton : R.id.expenseTypeButton);
            String[] categories = "income".equals(transaction.type)
                    ? INCOME_CATEGORIES : EXPENSE_CATEGORIES;
            updateCategories(categories, transaction.category);
            loadingExisting = false;
            saveButton.setText("Save changes");
            saveButton.setEnabled(true);
            ((android.widget.TextView) findViewById(R.id.formHeading)).setText("Edit transaction");
        }).addOnFailureListener(exception -> {
            Toast.makeText(this, "Could not load transaction. Check your connection and try again.",
                    Toast.LENGTH_LONG).show();
            finish();
        });
    }

    private void updateCategories(String[] categories, String selected) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, categories);
        categoryInput.setAdapter(adapter);
        if (selected != null) {
            categoryInput.setText(selected, false);
        } else if (categories.length > 0) {
            categoryInput.setText(categories[0], false);
        }
    }

    private void openDatePicker() {
        Calendar selected = Calendar.getInstance();
        selected.setTimeInMillis(transactionDate);
        new DatePickerDialog(this, (picker, year, month, day) -> {
            Calendar calendar = Calendar.getInstance();
            calendar.set(year, month, day, 0, 0, 0);
            calendar.set(Calendar.MILLISECOND, 0);
            transactionDate = calendar.getTimeInMillis();
            updateDateLabel();
        }, selected.get(Calendar.YEAR), selected.get(Calendar.MONTH),
                selected.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void updateDateLabel() {
        dateInput.setText(DateFormat.getDateInstance(DateFormat.MEDIUM)
                .format(new Date(transactionDate)));
    }

    private long startOfDay(Calendar calendar) {
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTimeInMillis();
    }

    private void saveTransaction() {
        amountLayout.setError(null);
        titleLayout.setError(null);
        categoryLayout.setError(null);
        String title = value(titleInput).trim();
        String category = value(categoryInput).trim();
        Long amountPaise = AppData.parsePaise(value(amountInput));
        boolean valid = true;
        if (amountPaise == null) {
            amountLayout.setError("Enter an amount greater than zero with up to 2 decimals.");
            valid = false;
        }
        if (title.isEmpty()) {
            titleLayout.setError("Add a short description.");
            valid = false;
        }
        if (category.isEmpty()) {
            categoryLayout.setError("Choose a category.");
            valid = false;
        }
        if (!valid) return;

        String type = typeToggleGroup.getCheckedButtonId() == R.id.incomeTypeButton
                ? "income" : "expense";
        Transaction transaction = new Transaction(transactionId, title, amountPaise,
                type, category, transactionDate);
        setSaving(true);
        java.util.Map<String, Object> data = transaction.toFirestoreMap();
        if (transactionId == null) {
            data.put("createdAt", FieldValue.serverTimestamp());
            AppData.transactions().add(data)
                    .addOnSuccessListener(document -> finishSuccessfully("Transaction saved."))
                    .addOnFailureListener(exception -> showSaveError());
        } else {
            AppData.transactions().document(transactionId).update(data)
                    .addOnSuccessListener(unused -> finishSuccessfully("Changes saved."))
                    .addOnFailureListener(exception -> showSaveError());
        }
    }

    private String value(android.widget.TextView field) {
        return field.getText() == null ? "" : field.getText().toString();
    }

    private void setSaving(boolean saving) {
        saveButton.setEnabled(!saving);
        saveButton.setText(saving ? "Saving..." : transactionId == null
                ? "Save transaction" : "Save changes");
    }

    private void finishSuccessfully(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        finish();
    }

    private void showSaveError() {
        setSaving(false);
        Toast.makeText(this, "Could not save transaction. Check your connection and try again.",
                Toast.LENGTH_LONG).show();
    }

    private void goToLogin() {
        ActivityNavigation.openLogin(this);
    }
}
