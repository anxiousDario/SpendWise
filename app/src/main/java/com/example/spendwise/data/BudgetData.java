package com.example.spendwise.data;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;

public final class BudgetData {
    private BudgetData() {}

    public static CollectionReference budgets() {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) {
            throw new IllegalStateException("A signed-in user is required.");
        }
        return FirebaseFirestore.getInstance().collection("users").document(uid)
                .collection("budgets");
    }
}
