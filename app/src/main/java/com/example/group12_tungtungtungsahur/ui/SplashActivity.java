package com.example.group12_tungtungtungsahur.ui;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import androidx.appcompat.app.AppCompatActivity;
import com.airbnb.lottie.LottieAnimationView;
import com.example.group12_tungtungtungsahur.LoginActivity;
import com.example.group12_tungtungtungsahur.MainActivity;
import com.example.group12_tungtungtungsahur.R;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;

public class SplashActivity extends AppCompatActivity {
    private static final String TAG = "SplashActivity";
    FirebaseApp app = FirebaseApp.getInstance(); // 默认 App
    FirebaseOptions o = app.getOptions();


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        Log.d("FB", "projectId=" + o.getProjectId()
                + ", appId=" + o.getApplicationId()
                + ", apiKey=" + o.getApiKey()
                + ", databaseUrl=" + o.getDatabaseUrl());

        FirebaseFirestore.getInstance()
                .collection("Test")
                .add(new HashMap<String, Object>() {{
                    put("time", System.currentTimeMillis());
                }})
                .addOnSuccessListener(ref -> Log.d("FB", "✅ Firestore write OK: " + ref.getId()))
                .addOnFailureListener(e -> Log.e("FB", "❌ Firestore error: " + e.getMessage()));


        // find the animation view (must match id in activity_splash.xml)
        LottieAnimationView lottie = findViewById(R.id.splash_animation);

        if (lottie == null) {
            // helpful debug message — resource id not found or view not present in layout
            Log.e(TAG, "splash_animation view NOT found. Check activity_splash.xml and raw resource name.");
            // proceed to MainActivity to avoid blocking the app during demo
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        // play and navigate after animation
        lottie.playAnimation();
        lottie.postDelayed(() -> {
            startActivity(new Intent(SplashActivity.this, LoginActivity.class));
            finish();
        }, 3000);
    }
}
