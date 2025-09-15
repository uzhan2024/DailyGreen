package com.example.group12_tungtungtungsahur;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.util.Patterns;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;

import java.util.List;

public class ResetPasswordActivity extends AppCompatActivity {

    private static final String TAG = "RESET";

    private TextInputEditText etEmail;
    private MaterialButton btnSend;
    private ProgressBar progress;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reset_password);

        // print firebase project info
        try {
            FirebaseOptions opt = FirebaseApp.getInstance().getOptions();
            Log.d("RESETCHK", "projectId=" + opt.getProjectId()
                    + "  appId=" + opt.getApplicationId());
        } catch (Exception e) {
            Log.w("RESETCHK", "Cannot read Firebase options", e);
        }

        auth = FirebaseAuth.getInstance();
        etEmail = findViewById(R.id.etEmail);
        btnSend = findViewById(R.id.btnSend);
        progress = findViewById(R.id.progress);

        btnSend.setOnClickListener(v -> send());
    }

    private void send() {
        String email = etEmail.getText() == null ? "" : etEmail.getText().toString().trim();

        if (TextUtils.isEmpty(email) || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Please enter a valid email", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);

        // search email login way
        auth.fetchSignInMethodsForEmail(email)
                .addOnSuccessListener(result -> {
                    List<String> methods = result.getSignInMethods();
                    Log.d(TAG, "fetchSignInMethodsForEmail(" + email + ") -> " + methods);

                    if (methods == null || methods.isEmpty()) {
                        // if this email no register account
                        setLoading(false);
                        Toast.makeText(this, "No account found for this email.", Toast.LENGTH_LONG).show();
                        return;
                    }


                    boolean hasPassword = methods.contains("password");

                    if (!hasPassword) {
                        //when using login with google account
                        setLoading(false);
                        Toast.makeText(
                                this,
                                "This account uses a provider (e.g. Google) and has no password. Please sign in with that provider or set a password first.",
                                Toast.LENGTH_LONG
                        ).show();
                        return;
                    }

                    // send reset messsage
                    auth.sendPasswordResetEmail(email)
                            .addOnSuccessListener(v -> {
                                setLoading(false);
                                Log.d(TAG, "Accepted by Firebase for: " + email);
                                Toast.makeText(
                                        this,
                                        "If an account exists, a reset email has been sent.",
                                        Toast.LENGTH_LONG
                                ).show();
                                finish();
                            })
                            .addOnFailureListener(e -> {
                                setLoading(false);
                                Log.e(TAG, "sendPasswordResetEmail failed", e);
                                Toast.makeText(
                                        this,
                                        "Failed: " + e.getClass().getSimpleName() + " - " + e.getMessage(),
                                        Toast.LENGTH_LONG
                                ).show();
                            });
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Log.e(TAG, "fetchSignInMethodsForEmail failed", e);
                    Toast.makeText(
                            this,
                            "Lookup failed: " + e.getClass().getSimpleName() + " - " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    private void setLoading(boolean b) {
        progress.setVisibility(b ? View.VISIBLE : View.GONE);
        btnSend.setEnabled(!b);
        etEmail.setEnabled(!b);
    }
}
