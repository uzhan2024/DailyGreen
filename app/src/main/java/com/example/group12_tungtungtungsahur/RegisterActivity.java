package com.example.group12_tungtungtungsahur;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    private TextInputEditText etName, etEmail, etPassword;
    private MaterialButton btnRegister, btnGoLogin;
    private ProgressBar progress;
    private FirebaseAuth auth;
    private FirebaseFirestore db;

    @Override protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        auth = FirebaseAuth.getInstance();
        db   = FirebaseFirestore.getInstance();

        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnRegister = findViewById(R.id.btnRegister);
        btnGoLogin  = findViewById(R.id.btnGoLogin);
        progress = findViewById(R.id.progress);

        btnRegister.setOnClickListener(v -> doRegister());
        btnGoLogin.setOnClickListener(v -> {
            // back to login
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });
    }

    private void doRegister() {
        String name = text(etName), email = text(etEmail), pwd = text(etPassword);
        if (TextUtils.isEmpty(name) || TextUtils.isEmpty(email) || TextUtils.isEmpty(pwd)) {
            toast("All fields required");
            return;
        }
        if (pwd.length() < 6) {
            toast("Password must be 6+ chars");
            return;
        }

        setLoading(true);
        auth.createUserWithEmailAndPassword(email, pwd)
                .addOnSuccessListener(r -> {
                    // 1) set diaplay name
                    auth.getCurrentUser().updateProfile(
                            new UserProfileChangeRequest.Builder().setDisplayName(name).build()
                    ).addOnCompleteListener(t -> {
                        // 2) write to Firestore: users/{uid}
                        String uid = auth.getCurrentUser().getUid();
                        Map<String, Object> profile = new HashMap<>();
                        profile.put("uid", uid);
                        profile.put("displayName", name);
                        profile.put("email", email);
                        profile.put("createdAt", FieldValue.serverTimestamp());
                        profile.put("avatarUrl", null);
                        profile.put("bio", "");

                        db.collection("users").document(uid).set(profile)
                                .addOnSuccessListener(x -> {
                                    setLoading(false);
                                    toast("Account created!");
                                    //go to Feed after sign up
                                    Intent i = new Intent(this, MainActivity.class);
                                    i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
                                    startActivity(i);
                                    finish();
                                })
                                .addOnFailureListener(e2 -> {
                                    setLoading(false);
                                    toast("Profile save failed: " + e2.getMessage());
                                });
                    });
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    String msg = e.getMessage();
                    if (e instanceof FirebaseAuthException) {
                        msg = ((FirebaseAuthException) e).getErrorCode() + " : " + msg;
                    }
                    toast("Register failed: " + msg);
                });
    }

    private void setLoading(boolean b) {
        progress.setVisibility(b ? View.VISIBLE : View.GONE);
        btnRegister.setEnabled(!b);
        btnGoLogin.setEnabled(!b);
        etName.setEnabled(!b);
        etEmail.setEnabled(!b);
        etPassword.setEnabled(!b);
    }

    private String text(TextInputEditText et){
        return et.getText() == null ? "" : et.getText().toString().trim();
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show();
    }
}
