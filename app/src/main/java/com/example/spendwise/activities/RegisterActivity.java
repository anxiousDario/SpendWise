package com.example.spendwise.activities;

import android.os.Bundle;
import android.util.Patterns;
import androidx.appcompat.app.AppCompatActivity;
import com.example.spendwise.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {
    private FirebaseAuth auth;
    private MaterialButton createButton;
    private TextInputLayout nameLayout;
    private TextInputLayout emailLayout;
    private TextInputLayout passwordLayout;
    private TextInputEditText nameInput;
    private TextInputEditText emailInput;
    private TextInputEditText passwordInput;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        auth = FirebaseAuth.getInstance();
        nameLayout = findViewById(R.id.nameLayout);
        emailLayout = findViewById(R.id.emailLayout);
        passwordLayout = findViewById(R.id.passwordLayout);
        nameInput = findViewById(R.id.nameInput);
        emailInput = findViewById(R.id.emailInput);
        passwordInput = findViewById(R.id.passwordInput);
        createButton = findViewById(R.id.createAccountButton);

        findViewById(R.id.backToLogin).setOnClickListener(view -> finish());
        createButton.setOnClickListener(view -> createAccount());
    }

    private void createAccount() {
        nameLayout.setError(null);
        emailLayout.setError(null);
        passwordLayout.setError(null);
        String name = value(nameInput).trim();
        String email = value(emailInput).trim();
        String password = value(passwordInput);
        boolean valid = true;
        if (name.isEmpty()) {
            nameLayout.setError("Enter your name.");
            valid = false;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailLayout.setError("Enter a valid email address.");
            valid = false;
        }
        if (password.length() < 6) {
            passwordLayout.setError("Use at least 6 characters.");
            valid = false;
        }
        if (!valid) return;

        setLoading(true, "Creating account...");
        auth.createUserWithEmailAndPassword(email, password).addOnCompleteListener(task -> {
            if (!task.isSuccessful() || auth.getCurrentUser() == null) {
                setLoading(false, "Create account");
                passwordLayout.setError("Account creation failed. Check your details and try again.");
                return;
            }
            String uid = auth.getCurrentUser().getUid();
            Map<String, Object> profile = new HashMap<>();
            profile.put("name", name);
            profile.put("email", email);
            profile.put("createdAt", System.currentTimeMillis());
            FirebaseFirestore.getInstance().collection("users").document(uid)
                    .set(profile).addOnCompleteListener(profileTask -> {
                        if (profileTask.isSuccessful()) {
                            ActivityNavigation.openDashboard(this);
                        } else {
                            setLoading(false, "Retry profile setup");
                            createButton.setOnClickListener(view -> saveProfile(uid, name, email));
                            nameLayout.setError("Your account was created, but profile setup did not finish. Tap Retry profile setup.");
                        }
                    });
        });
    }

    private void saveProfile(String uid, String name, String email) {
        setLoading(true, "Saving profile...");
        Map<String, Object> profile = new HashMap<>();
        profile.put("name", name);
        profile.put("email", email);
        profile.put("createdAt", System.currentTimeMillis());
        FirebaseFirestore.getInstance().collection("users").document(uid)
                .set(profile).addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        ActivityNavigation.openDashboard(this);
                    } else {
                        setLoading(false, "Retry profile setup");
                        nameLayout.setError("Profile could not be saved. Check your connection and retry.");
                    }
                });
    }

    private String value(TextInputEditText field) {
        return field.getText() == null ? "" : field.getText().toString();
    }

    private void setLoading(boolean loading, String label) {
        createButton.setEnabled(!loading);
        createButton.setText(label);
    }
}
