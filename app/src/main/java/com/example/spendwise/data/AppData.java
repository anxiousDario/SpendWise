package com.example.spendwise.data;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class AppData {
    private static final DateTimeFormatter MONTH_KEY_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM");
    private static final NumberFormat CURRENCY_FORMAT =
            NumberFormat.getCurrencyInstance(new Locale("en", "IN"));

    private AppData() {}

    public static CollectionReference transactions() {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) {
            throw new IllegalStateException("A signed-in user is required.");
        }
        return FirebaseFirestore.getInstance().collection("users").document(uid)
                .collection("transactions");
    }

    public static String currentMonthKey() {
        return YearMonth.now().format(MONTH_KEY_FORMAT);
    }

    public static String monthKey(long dateMillis) {
        return Instant.ofEpochMilli(dateMillis).atZone(ZoneId.systemDefault())
                .toLocalDate().format(MONTH_KEY_FORMAT);
    }

    public static String currentMonthLabel() {
        return YearMonth.now().format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()));
    }

    public static String formatCurrency(long amountPaise) {
        return CURRENCY_FORMAT.format(BigDecimal.valueOf(amountPaise, 2));
    }

    public static Long parsePaise(String amount) {
        if (amount == null || amount.trim().isEmpty()) return null;
        try {
            BigDecimal rupees = new BigDecimal(amount.trim());
            if (rupees.signum() <= 0 || rupees.scale() > 2) return null;
            return rupees.setScale(2, RoundingMode.UNNECESSARY)
                    .movePointRight(2).longValueExact();
        } catch (NumberFormatException | ArithmeticException exception) {
            return null;
        }
    }
}
