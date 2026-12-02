package com.example.spendwise.activities;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.recyclerview.widget.DiffUtil;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.spendwise.R;
import com.example.spendwise.data.AppData;
import com.example.spendwise.data.Transaction;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

final class TransactionItemAdapter extends RecyclerView.Adapter<TransactionItemAdapter.Holder> {
    interface Listener {
        void onEdit(Transaction transaction);
        void onDelete(Transaction transaction);
    }

    private final Listener listener;
    private final List<Transaction> items = new ArrayList<>();

    TransactionItemAdapter(Listener listener) {
        this.listener = listener;
    }

    void submit(List<Transaction> transactions) {
        List<Transaction> nextItems = new ArrayList<>(transactions);
        DiffUtil.DiffResult diff = DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override
            public int getOldListSize() {
                return items.size();
            }

            @Override
            public int getNewListSize() {
                return nextItems.size();
            }

            @Override
            public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
                return items.get(oldItemPosition).id.equals(nextItems.get(newItemPosition).id);
            }

            @Override
            public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
                Transaction oldItem = items.get(oldItemPosition);
                Transaction newItem = nextItems.get(newItemPosition);
                return oldItem.title.equals(newItem.title)
                        && oldItem.amountPaise == newItem.amountPaise
                        && oldItem.type.equals(newItem.type)
                        && oldItem.category.equals(newItem.category)
                        && oldItem.transactionDate == newItem.transactionDate;
            }
        });
        items.clear();
        items.addAll(nextItems);
        diff.dispatchUpdatesTo(this);
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_transaction, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Transaction transaction = items.get(position);
        boolean income = "income".equals(transaction.type);
        holder.title.setText(transaction.title);
        holder.meta.setText(transaction.category + " · " + DateFormat
                .getDateInstance(DateFormat.MEDIUM, Locale.getDefault())
                .format(new Date(transaction.transactionDate)));
        holder.amount.setText((income ? "+ " : "− ") + AppData.formatCurrency(transaction.amountPaise));
        holder.amount.setTextColor(holder.itemView.getResources().getColor(
                income ? R.color.sw_green : R.color.sw_coral, holder.itemView.getContext().getTheme()));
        String category = transaction.category.trim();
        holder.categoryIcon.setText(category.isEmpty() ? "•" : category.substring(0, 1).toUpperCase(Locale.ROOT));
        holder.categoryIcon.setContentDescription(transaction.category + " category");
        holder.categoryIcon.setBackgroundResource(income
                ? R.drawable.bg_green_tint : R.drawable.bg_icon_tile);
        holder.categoryIcon.setTextColor(holder.itemView.getResources().getColor(
                income ? R.color.sw_green : R.color.sw_blue, holder.itemView.getContext().getTheme()));
        holder.edit.setOnClickListener(view -> listener.onEdit(transaction));
        holder.delete.setOnClickListener(view -> listener.onDelete(transaction));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView categoryIcon;
        final TextView title;
        final TextView meta;
        final TextView amount;
        final TextView edit;
        final TextView delete;

        Holder(@NonNull View itemView) {
            super(itemView);
            categoryIcon = itemView.findViewById(R.id.categoryIcon);
            title = itemView.findViewById(R.id.transactionTitle);
            meta = itemView.findViewById(R.id.transactionMeta);
            amount = itemView.findViewById(R.id.transactionAmount);
            edit = itemView.findViewById(R.id.editTransaction);
            delete = itemView.findViewById(R.id.deleteTransaction);
        }
    }
}
