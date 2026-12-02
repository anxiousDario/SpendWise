# SpendWise implementation plan
Firestore:
- users/{uid}: name, email, createdAt
- users/{uid}/transactions/{transactionId}: title, amountPaise, type, category, transactionDate, monthKey, createdAt, updatedAt
- users/{uid}/budgets/{YYYY-MM}: monthlyLimitPaise, month, year, updatedAt

Stages: Firebase setup; auth; transaction CRUD; transaction history; monthly budget;
dashboard calculations; security and two-account isolation tests; report and APK.

Store INR as integer paise. Do not add bank/UPI integrations, receipt scanning,
AI predictions, Cloud Functions or heavy chart libraries.
