package com.example.spendwise.activities;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.example.spendwise.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class ProfileActivity extends AppCompatActivity {
    private FirebaseUser user;
    private TextView nameView;
    private TextView emailView;
    private TextView initialView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            goToLogin();
            return;
        }
        setContentView(R.layout.activity_profile);
        nameView = findViewById(R.id.profileName);
        emailView = findViewById(R.id.profileEmail);
        initialView = findViewById(R.id.profileInitial);
        emailView.setText(user.getEmail() == null ? "" : user.getEmail());
        String fallback = user.getEmail() == null ? "SpendWise"
                : user.getEmail().split("@")[0];
        renderName(fallback);
        findViewById(R.id.logoutButton).setOnClickListener(view -> confirmLogout());
        NavigationHelper.bind(this, NavigationHelper.PROFILE);
        loadProfile();
    }

    private void loadProfile() {
        FirebaseFirestore.getInstance().collection("users").document(user.getUid()).get()
                .addOnSuccessListener(document -> {
                    String name = document.getString("name");
                    if (name != null && !name.trim().isEmpty()) renderName(name.trim());
                }).addOnFailureListener(exception ->
                        Toast.makeText(this, "Profile details could not be loaded.",
                                Toast.LENGTH_LONG).show());
    }

    private void renderName(String name) {
        nameView.setText(name);
        initialView.setText(name.isEmpty() ? "S"
                : name.substring(0, 1).toUpperCase(java.util.Locale.ROOT));
    }

    private void confirmLogout() {
        new AlertDialog.Builder(this)
                .setTitle("Log out of SpendWise?")
                .setMessage("You can sign back in to see your saved activity.")
                .setNegativeButton("Stay", null)
                .setPositiveButton("Log out", (dialog, which) -> {
                    FirebaseAuth.getInstance().signOut();
                    ActivityNavigation.openLogin(this);
                })
                .show();
    }

    private void goToLogin() {
        ActivityNavigation.openLogin(this);
    }
}
