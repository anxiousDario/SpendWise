package com.example.spendwise.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import androidx.appcompat.app.AppCompatActivity;
import com.example.spendwise.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;

public class LoginActivity extends AppCompatActivity {
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() != null) {
            openDashboard();
            return;
        }
        setContentView(R.layout.activity_login);

        TextInputLayout emailLayout = findViewById(R.id.emailLayout);
        TextInputLayout passwordLayout = findViewById(R.id.passwordLayout);
        TextInputEditText email = findViewById(R.id.emailInput);
        TextInputEditText password = findViewById(R.id.passwordInput);
        MaterialButton login = findViewById(R.id.loginButton);
        MaterialButton register = findViewById(R.id.registerButton);

        login.setOnClickListener(view -> {
            emailLayout.setError(null);
            passwordLayout.setError(null);
            String emailValue = value(email).trim();
            String passwordValue = value(password);
            if (!Patterns.EMAIL_ADDRESS.matcher(emailValue).matches()) {
                emailLayout.setError("Enter a valid email address.");
                return;
            }
            if (passwordValue.isEmpty()) {
                passwordLayout.setError("Enter your password.");
                return;
            }
            setLoading(login, true, "Signing in...");
            auth.signInWithEmailAndPassword(emailValue, passwordValue).addOnCompleteListener(task -> {
                setLoading(login, false, "Log in");
                if (task.isSuccessful()) {
                    openDashboard();
                } else {
                    passwordLayout.setError("We couldn't sign you in. Check your details and try again.");
                }
            });
        });
        register.setOnClickListener(view ->
                startActivity(new Intent(this, RegisterActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (auth != null && auth.getCurrentUser() != null && !isFinishing()) {
            openDashboard();
        }
    }

    private String value(TextInputEditText field) {
        return field.getText() == null ? "" : field.getText().toString();
    }

    private void setLoading(MaterialButton button, boolean loading, String label) {
        button.setEnabled(!loading);
        button.setText(label);
    }

    private void openDashboard() {
        ActivityNavigation.openDashboard(this);
    }
}
