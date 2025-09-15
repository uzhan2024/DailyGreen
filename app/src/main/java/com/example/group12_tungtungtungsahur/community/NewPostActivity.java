package com.example.group12_tungtungtungsahur.community;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import com.example.group12_tungtungtungsahur.R;
import android.content.Intent;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Base64;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import javax.net.ssl.HttpsURLConnection;


public class NewPostActivity extends AppCompatActivity {

    private TextInputEditText etTitle, etContent;
    private ImageView imgPreview;
    private MaterialButton btnPick, btnRemove, btnPost;
    private ProgressBar progress;

    @Nullable private Uri pickedImageUri;

    // read Configuration from BuildConfig
    private static final String IMGBB_UPLOAD_URL = "https://api.imgbb.com/1/upload";

    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_new_post);

        // back to feed activity
        MaterialToolbar toolbar = findViewById(R.id.topAppBar);
        if (toolbar != null) toolbar.setNavigationOnClickListener(v -> finish());

        etTitle   = findViewById(R.id.etTitle);
        etContent = findViewById(R.id.etContent);
        imgPreview= findViewById(R.id.imgPreview);
        btnPick   = findViewById(R.id.btnPickImage);
        btnRemove = findViewById(R.id.btnRemoveImage);
        btnPost   = findViewById(R.id.btnPost);
        progress  = findViewById(R.id.progress);

        btnPick.setOnClickListener(v -> pickImage());
        btnRemove.setOnClickListener(v -> clearImage());
        btnPost.setOnClickListener(v -> onPost());
    }

    // upload image
    private final ActivityResultLauncher<String> imagePicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    pickedImageUri = uri;
                    Glide.with(this).load(uri).into(imgPreview);
                }
            });

    private void pickImage() {
        try { imagePicker.launch("image/*"); }
        catch (ActivityNotFoundException e) {
            Toast.makeText(this, "No gallery app found", Toast.LENGTH_SHORT).show();
        }
    }

    private void clearImage() {
        pickedImageUri = null;
        imgPreview.setImageResource(R.drawable.ic_image_24);
    }

    // click to post
    private void onPost() {
        // need login
        FirebaseUser u = auth.getCurrentUser();
        if (u == null) {
            promptLogin();
            return;
        }

        String title = text(etTitle);
        String content = text(etContent);
        if (title.isEmpty() || content.isEmpty()) {
            Toast.makeText(this, "title and content can't be null", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);

        if (pickedImageUri == null) {
            writePostToFirestore(u, title, content, null);
            return;
        }

        // if have image upload -> send to ImgBB first，then write to database
        new Thread(() -> {
            try {
                byte[] bytes = readAllBytes(pickedImageUri);
                if (bytes.length > (2 * 1024 * 1024)) {
                    bytes = downscaleJpeg(pickedImageUri, 85);
                }
                String base64 = Base64.encodeToString(bytes, Base64.NO_WRAP);
                String imageUrl = uploadToImgBB(base64);

                runOnUiThread(() -> {
                    if (TextUtils.isEmpty(imageUrl)) {
                        setLoading(false);
                        Toast.makeText(this, "uplpad fail don't get the image URL", Toast.LENGTH_LONG).show();
                    } else {
                        writePostToFirestore(u, title, content, imageUrl);
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    setLoading(false);
                    Toast.makeText(this, "upload abnormal：" + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }

    private void setLoading(boolean loading) {
        if (progress != null) progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnPost.setEnabled(!loading);
        btnPick.setEnabled(!loading);
        btnRemove.setEnabled(!loading);
    }

    private void promptLogin() {
        new AlertDialog.Builder(this)
                .setTitle("Login required")
                .setMessage("Please log in to create a post.")
                .setPositiveButton("Log in",
                        (d,w) -> startActivity(new Intent(this, com.example.group12_tungtungtungsahur.MainActivity.class)))
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ===== ImgBB upload =====
    @Nullable
    private String uploadToImgBB(String base64) throws Exception {
        String apiKey = "867e88720dc3009d0c75aa561c4f28df";  // ImgBB API key
        if (TextUtils.isEmpty(apiKey) || apiKey.startsWith("PUT_")) {
            throw new IllegalStateException("please set IMGBB_API_KEY in BuildConfig ");
        }

        URL url = new URL(IMGBB_UPLOAD_URL + "?key=" + apiKey);
        HttpsURLConnection conn = (HttpsURLConnection) url.openConnection();
        conn.setConnectTimeout(20000);
        conn.setReadTimeout(60000);
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");

        String body = "image=" + URLEncoder.encode(base64, "UTF-8");
        try (OutputStream os = conn.getOutputStream()) {
            os.write(body.getBytes(StandardCharsets.UTF_8));
        }

        int code = conn.getResponseCode();
        InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
        String resp = streamToString(is);

        if (code >= 200 && code < 300) {
            JSONObject j = new JSONObject(resp);
            JSONObject data = j.optJSONObject("data");
            // ImgBB turn back：url / display_url / thumb
            return (data != null) ? data.optString("url", null) : null;
        } else {
            throw new RuntimeException("ImgBB HTTP " + code + ": " + resp);
        }
    }

    // ===== write Firestore =====
    private void writePostToFirestore(FirebaseUser u, String title, String content, @Nullable String imageUrl) {
        Map<String, Object> data = new HashMap<>();
        data.put("authorID", u.getUid());
        data.put("authorname", safeName(u));
        data.put("title", title);
        data.put("content", content);
        data.put("imageurl", imageUrl);
        data.put("timestamp", FieldValue.serverTimestamp());
        data.put("likeCount", 0L);
        data.put("commentCount", 0L);

        db.collection("Post")
                .add(data)
                .addOnSuccessListener(ref -> {
                    setLoading(false);
                    Toast.makeText(this, "Posted", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Toast.makeText(this, "write fail: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    // ===== tool =====
    private String text(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }

    private String safeName(FirebaseUser u) {
        if (u == null) return "User";
        if (!TextUtils.isEmpty(u.getDisplayName())) return u.getDisplayName();
        if (!TextUtils.isEmpty(u.getEmail())) return u.getEmail();
        return "User";
    }

    private byte[] readAllBytes(Uri uri) throws Exception {
        try (InputStream is = getContentResolver().openInputStream(uri);
             ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
            return bos.toByteArray();
        }
    }

    private String streamToString(InputStream is) throws Exception {
        if (is == null) return "";
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = is.read(buf)) != -1) bos.write(buf, 0, n);
        return bos.toString("UTF-8");
    }

    private byte[] downscaleJpeg(Uri uri, int quality) throws Exception {
        try (InputStream is = getContentResolver().openInputStream(uri);
             ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            android.graphics.Bitmap bmp = BitmapFactory.decodeStream(is);
            if (bmp == null) throw new IllegalStateException("无法解码图片");
            bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, quality, bos);
            return bos.toByteArray();
        }
    }
}
