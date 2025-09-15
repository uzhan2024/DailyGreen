package com.example.group12_tungtungtungsahur;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class ForgetPasswordActivity extends AppCompatActivity {

    private TextInputEditText etOldPwd, etNewPwd;
    private MaterialButton btnChangePwd;
    private ProgressBar progress;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forget_password);

        auth = FirebaseAuth.getInstance();
        etOldPwd = findViewById(R.id.etOldPwd);
        etNewPwd = findViewById(R.id.etNewPwd);
        btnChangePwd = findViewById(R.id.btnChangePwd);
        progress = findViewById(R.id.progress);

        btnChangePwd.setOnClickListener(v -> changePassword());
    }

    private void changePassword() {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "No user logged in", Toast.LENGTH_SHORT).show();
            return;
        }
        String email = user.getEmail();
        if (TextUtils.isEmpty(email)) {
            Toast.makeText(this, "User email not available. Please re-login.", Toast.LENGTH_LONG).show();
            return;
        }

        String oldPwd = text(etOldPwd);
        String newPwd = text(etNewPwd);

        if (oldPwd.length() < 6 || newPwd.length() < 6) {
            Toast.makeText(this, "Passwords must be 6+ characters", Toast.LENGTH_SHORT).show();
            return;
        }
        if (oldPwd.equals(newPwd)) {
            Toast.makeText(this, "New password must be different", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);

        AuthCredential cred = EmailAuthProvider.getCredential(email, oldPwd);
        user.reauthenticate(cred)
                .addOnSuccessListener(aVoid -> user.updatePassword(newPwd)
                        .addOnSuccessListener(v2 -> {
                            setLoading(false);
                            etOldPwd.setText("");
                            etNewPwd.setText("");
                            Toast.makeText(this, "Password updated!", Toast.LENGTH_SHORT).show();
                            finish();
                        })
                        .addOnFailureListener(e -> {
                            setLoading(false);
                            Toast.makeText(this, "Update failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        }))
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Toast.makeText(this, "Re-auth failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void setLoading(boolean b) {
        progress.setVisibility(b ? View.VISIBLE : View.GONE);
        btnChangePwd.setEnabled(!b);
        etOldPwd.setEnabled(!b);
        etNewPwd.setEnabled(!b);
    }

    private String text(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }
}
