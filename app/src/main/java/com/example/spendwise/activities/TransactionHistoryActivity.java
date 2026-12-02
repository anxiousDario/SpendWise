package com.example.spendwise.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.spendwise.R;
import com.example.spendwise.data.AppData;
import com.example.spendwise.data.Transaction;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.Query;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TransactionHistoryActivity extends AppCompatActivity
        implements TransactionItemAdapter.Listener {
    private final List<Transaction> transactions = new ArrayList<>();
    private RecyclerView recyclerView;
    private TransactionItemAdapter adapter;
    private android.view.View loadingView;
    private android.widget.TextView emptyView;
    private TextInputEditText searchInput;
    private ChipGroup filterGroup;
    private boolean loadFailed;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            goToLogin();
            return;
        }
        setContentView(R.layout.activity_transaction_history);
        recyclerView = findViewById(R.id.transactionsRecycler);
        loadingView = findViewById(R.id.historyLoading);
        emptyView = findViewById(R.id.historyEmpty);
        searchInput = findViewById(R.id.searchInput);
        filterGroup = findViewById(R.id.filterGroup);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setHasFixedSize(true);
        adapter = new TransactionItemAdapter(this);
        recyclerView.setAdapter(adapter);
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilter();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        filterGroup.setOnCheckedStateChangeListener((group, checkedIds) -> applyFilter());
        findViewById(R.id.addHistoryTransaction).setOnClickListener(view ->
                startActivity(new Intent(this, AddTransactionActivity.class)));
        NavigationHelper.bind(this, NavigationHelper.TRANSACTIONS);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (FirebaseAuth.getInstance().getCurrentUser() != null && recyclerView != null) {
            loadTransactions();
        }
    }

    private void loadTransactions() {
        loadingView.setVisibility(android.view.View.VISIBLE);
        emptyView.setVisibility(android.view.View.GONE);
        recyclerView.setVisibility(android.view.View.GONE);
        loadFailed = false;
        AppData.transactions().orderBy("transactionDate", Query.Direction.DESCENDING)
                .get().addOnSuccessListener(snapshot -> {
                    transactions.clear();
                    boolean invalidRecord = false;
                    for (com.google.firebase.firestore.DocumentSnapshot document : snapshot.getDocuments()) {
                        Transaction transaction = Transaction.fromDocument(document);
                        if (transaction == null) {
                            invalidRecord = true;
                        } else {
                            transactions.add(transaction);
                        }
                    }
                    loadingView.setVisibility(android.view.View.GONE);
                    recyclerView.setVisibility(android.view.View.VISIBLE);
                    applyFilter();
                    if (invalidRecord) {
                        Snackbar.make(recyclerView, "Some incomplete transaction records were skipped.",
                                Snackbar.LENGTH_LONG).show();
                    }
                }).addOnFailureListener(exception -> {
                    loadFailed = true;
                    loadingView.setVisibility(android.view.View.GONE);
                    emptyView.setText("Couldn't load your transactions.\nCheck your connection and try again.");
                    emptyView.setVisibility(android.view.View.VISIBLE);
                    Snackbar.make(recyclerView, "Transactions could not be loaded.",
                            Snackbar.LENGTH_LONG).show();
                });
    }

    private void applyFilter() {
        if (adapter == null) return;
        String query = searchInput.getText() == null ? ""
                : searchInput.getText().toString().trim().toLowerCase(Locale.ROOT);
        int selectedFilter = filterGroup.getCheckedChipId();
        List<Transaction> filtered = new ArrayList<>();
        for (Transaction transaction : transactions) {
            boolean matchingType = selectedFilter == R.id.filterExpenses
                    ? "expense".equals(transaction.type)
                    : selectedFilter == R.id.filterIncome
                    ? "income".equals(transaction.type) : true;
            boolean matchingText = query.isEmpty()
                    || transaction.title.toLowerCase(Locale.ROOT).contains(query)
                    || transaction.category.toLowerCase(Locale.ROOT).contains(query);
            if (matchingType && matchingText) filtered.add(transaction);
        }
        adapter.submit(filtered);
        if (loadingView.getVisibility() == android.view.View.VISIBLE) return;
        if (filtered.isEmpty()) {
            emptyView.setText(loadFailed
                    ? "Couldn't load your transactions.\nCheck your connection and try again."
                    : transactions.isEmpty()
                    ? "No transactions yet.\nAdd your first one to start seeing patterns."
                    : "No matches. Try another search or filter.");
            emptyView.setVisibility(android.view.View.VISIBLE);
            recyclerView.setVisibility(android.view.View.GONE);
        } else {
            emptyView.setVisibility(android.view.View.GONE);
            recyclerView.setVisibility(android.view.View.VISIBLE);
        }
    }

    @Override
    public void onEdit(Transaction transaction) {
        Intent intent = new Intent(this, AddTransactionActivity.class);
        intent.putExtra("transactionId", transaction.id);
        startActivity(intent);
    }

    @Override
    public void onDelete(Transaction transaction) {
        new AlertDialog.Builder(this)
                .setTitle("Delete transaction?")
                .setMessage("This will permanently remove \"" + transaction.title + "\".")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) ->
                        AppData.transactions().document(transaction.id).delete()
                                .addOnSuccessListener(unused -> {
                                    Snackbar.make(recyclerView, "Transaction deleted.",
                                            Snackbar.LENGTH_SHORT).show();
                                    loadTransactions();
                                })
                                .addOnFailureListener(exception ->
                                        Snackbar.make(recyclerView,
                                                "Could not delete transaction. Try again.",
                                                Snackbar.LENGTH_LONG).show()))
                .show();
    }

    private void goToLogin() {
        ActivityNavigation.openLogin(this);
    }
}
