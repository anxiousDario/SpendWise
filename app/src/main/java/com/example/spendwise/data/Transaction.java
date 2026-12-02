package com.example.spendwise.data;

import com.google.firebase.firestore.DocumentSnapshot;
import java.util.HashMap;
import java.util.Map;

public final class Transaction {
    public final String id;
    public final String title;
    public final long amountPaise;
    public final String type;
    public final String category;
    public final long transactionDate;

    public Transaction(String id, String title, long amountPaise, String type,
                       String category, long transactionDate) {
        this.id = id;
        this.title = title;
        this.amountPaise = amountPaise;
        this.type = type;
        this.category = category;
        this.transactionDate = transactionDate;
    }

    public static Transaction fromDocument(DocumentSnapshot document) {
        Object amountValue = document.get("amountPaise");
        Object dateValue = document.get("transactionDate");
        String title = document.getString("title");
        String type = document.getString("type");
        String category = document.getString("category");
        if (!(amountValue instanceof Number) || !(dateValue instanceof Number)
                || title == null || category == null
                || (!"income".equals(type) && !"expense".equals(type))) {
            return null;
        }
        long amount = ((Number) amountValue).longValue();
        long date = ((Number) dateValue).longValue();
        if (amount <= 0) return null;
        return new Transaction(document.getId(), title, amount, type, category, date);
    }

    public Map<String, Object> toFirestoreMap() {
        Map<String, Object> data = new HashMap<>();
        data.put("title", title);
        data.put("amountPaise", amountPaise);
        data.put("type", type);
        data.put("category", category);
        data.put("transactionDate", transactionDate);
        data.put("monthKey", AppData.monthKey(transactionDate));
        data.put("updatedAt", System.currentTimeMillis());
        return data;
    }
}
