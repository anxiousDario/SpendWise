# SpendWise — Personal Expense & Budget Manager

Native Android personal-finance app built with Java, XML, Firebase Authentication,
and Cloud Firestore.

## Stack
- Android Studio, Java 17, XML
- Firebase Authentication (Email/Password)
- Cloud Firestore
- Material Components, RecyclerView dependency

## Setup
1. Open this folder in Android Studio and sync Gradle.
2. Create a Firebase project.
3. Register Android app package `com.example.spendwise`.
4. Enable Email/Password Authentication and create Firestore.
5. Download `google-services.json` into the `app/` folder.
6. Publish `firestore.rules` in Firebase Console.
7. Build and run.

The Firebase configuration file is intentionally not included in this ZIP and is ignored by Git.

## Features
- Email/password registration and sign-in with account-scoped Firestore profiles.
- Monthly dashboard totals based on the signed-in user's recorded transactions.
- Add, edit, search, filter, and delete income and expense entries.
- Monthly spending limits with progress and exceeded-budget feedback.
- Account profile and sign-out.

## Firestore data
- `users/{uid}`: `name`, `email`, `createdAt`
- `users/{uid}/transactions/{transactionId}`: `title`, `amountPaise`, `type`,
  `category`, `transactionDate`, `monthKey`, `createdAt`, `updatedAt`
- `users/{uid}/budgets/{YYYY-MM}`: `monthlyLimitPaise`, `month`, `year`, `updatedAt`

Amounts are stored as integer paise. Publish the included `firestore.rules` and
enable Email/Password in Firebase Authentication before running the app.
