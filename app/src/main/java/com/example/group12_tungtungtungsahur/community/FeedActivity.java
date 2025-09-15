package com.example.group12_tungtungtungsahur.community;

import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.example.group12_tungtungtungsahur.R;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import javax.net.ssl.HttpsURLConnection;

public class FeedActivity extends AppCompatActivity {

    private RecyclerView rv;
    private SwipeRefreshLayout swipe;
    private FloatingActionButton fab;
    private MaterialToolbar toolbar;
    private TextView tvTotalPosts, tvTotalLikes;
    private PostAdapter adapter;

    private FirebaseFirestore db;
    private CollectionReference postCol;
    private ListenerRegistration reg;
    private ListenerRegistration statsReg;

    // profile image selector
    private final ActivityResultLauncher<String> avatarPicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) uploadAvatarToImgBB(uri);
            });

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_feed);

        db = FirebaseFirestore.getInstance();
        postCol = db.collection("Post");

        toolbar = findViewById(R.id.topAppBar);
        rv = findViewById(R.id.rvFeed);
        swipe = findViewById(R.id.swipeRefresh);
        fab = findViewById(R.id.fabNewPost);
        tvTotalPosts = findViewById(R.id.tvTotalPosts);
        tvTotalLikes = findViewById(R.id.tvTotalLikes);

        //open BottomSheet
        toolbar.setNavigationOnClickListener(v -> showProfileSheet());
        setToolbarAvatar(null);
        loadUserProfileAndBind();

        adapter = new PostAdapter(this);
        rv.setAdapter(adapter);
        rv.setHasFixedSize(true);
        swipe.setOnRefreshListener(this::loadOnce);

        fab.setOnClickListener(v ->
                startActivity(new Intent(this, NewPostActivity.class)));

        startRealtime();
        startMyStatsListener();
    }


    private void startRealtime() {
        Query q = postCol.orderBy("timestamp", Query.Direction.DESCENDING).limit(100);
        reg = q.addSnapshotListener((snap, e) -> {
            swipe.setRefreshing(false);
            if (e != null || snap == null) return;
            List<Post> list = new ArrayList<>();
            for (DocumentSnapshot doc : snap.getDocuments()) {
                Post p = doc.toObject(Post.class);
                if (p == null) continue;
                p.setId(doc.getId());
                list.add(p);
            }
            adapter.submitList(list);
        });
    }


    private void loadOnce() {
        postCol.orderBy("timestamp", Query.Direction.DESCENDING).limit(100)
                .get()
                .addOnSuccessListener(snap -> {
                    List<Post> list = new ArrayList<>();
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        Post p = doc.toObject(Post.class);
                        if (p == null) continue;
                        p.setId(doc.getId());
                        list.add(p);
                    }
                    adapter.submitList(list);
                    swipe.setRefreshing(false);
                })
                .addOnFailureListener(e -> swipe.setRefreshing(false));
    }


    private void loadUserProfileAndBind() {
        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
        if (u == null) {
            setToolbarAvatar(null);
            return;
        }
        DocumentReference me = db.collection("users").document(u.getUid());
        me.addSnapshotListener((snap, e) -> {
            if (snap == null || !snap.exists()) return;
            String avatar = snap.getString("avatarUrl");
            setToolbarAvatar(avatar);
        });
    }

    private void setToolbarAvatar(@Nullable String url) {
        if (url == null || url.isEmpty()) {
            toolbar.setNavigationIcon(R.drawable.ic_person_24);
            return;
        }

        int size = (int) (48 * getResources().getDisplayMetrics().density); // 48dp

        Glide.with(this)
                .asDrawable()
                .load(url)
                .circleCrop()
                .into(new CustomTarget<Drawable>(size, size) {
                    @Override
                    public void onResourceReady(Drawable resource, Transition<? super Drawable> transition) {
                        toolbar.setNavigationIcon(resource);
                    }
                    @Override
                    public void onLoadCleared(@Nullable Drawable placeholder) {}
                });
    }


    private void startMyStatsListener() {
        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
        if (u == null) {
            if (tvTotalPosts != null) tvTotalPosts.setText("0");
            if (tvTotalLikes != null) tvTotalLikes.setText("0");
            if (statsReg != null) { statsReg.remove(); statsReg = null; }
            return;
        }

        Query mine = postCol.whereEqualTo("authorID", u.getUid());

        if (statsReg != null) { statsReg.remove(); statsReg = null; }

        statsReg = mine.addSnapshotListener((snap, e) -> {
            if (e != null || snap == null) return;


            int count = snap.size();
            if (tvTotalPosts != null) tvTotalPosts.setText(String.valueOf(count));


            long totalLikes = 0L;
            for (DocumentSnapshot d : snap.getDocuments()) {
                Long lc = d.getLong("likeCount");
                if (lc != null) totalLikes += lc;
            }
            if (tvTotalLikes != null) tvTotalLikes.setText(String.valueOf(totalLikes));
        });
    }


    private void showProfileSheet() {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View sheet = getLayoutInflater().inflate(R.layout.sheet_profile_menu, null, false);
        dialog.setContentView(sheet);

        ImageView img = sheet.findViewById(R.id.imgAvatarLarge);
        TextView tvName = sheet.findViewById(R.id.tvDisplayName);
        TextView tvEmail = sheet.findViewById(R.id.tvEmail);

        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
        if (u != null) {
            tvName.setText(u.getDisplayName() == null ? "User" : u.getDisplayName());
            tvEmail.setText(u.getEmail());
            db.collection("users").document(u.getUid()).get()
                    .addOnSuccessListener(d -> {
                        String url = d.getString("avatarUrl");
                        Glide.with(this).load(url)
                                .circleCrop()
                                .placeholder(R.drawable.ic_person_24)
                                .into(img);
                    });
        }

        sheet.findViewById(R.id.btnChangeAvatar).setOnClickListener(v -> {
            dialog.dismiss();
            pickAvatarImage();
        });


        sheet.findViewById(R.id.btnGotoA).setOnClickListener(v -> {
            dialog.dismiss();
            startActivity(new Intent(this, com.example.group12_tungtungtungsahur.habit.HabitsActivity.class));
        });
        sheet.findViewById(R.id.btnGotoB).setOnClickListener(v -> {
            dialog.dismiss();
            startActivity(new Intent(this, com.example.group12_tungtungtungsahur.ui.challenge.ChallengesListActivity.class));
        });
        sheet.findViewById(R.id.btnGotoC).setOnClickListener(v -> {
            dialog.dismiss();
            startActivity(new Intent(this, FeedActivity.class));
        });
        sheet.findViewById(R.id.btnGotoD).setOnClickListener(v -> {
            dialog.dismiss();
            startActivity(new Intent(this, com.example.group12_tungtungtungsahur.MainActivity.class));
        });
        sheet.findViewById(R.id.btnLogout).setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            startActivity(new Intent(this, com.example.group12_tungtungtungsahur.MainActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK));
            finish();
        });

        dialog.show();
    }

    private void pickAvatarImage() { avatarPicker.launch("image/*"); }


    private void uploadAvatarToImgBB(Uri uri) {
        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
        if (u == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            return;
        }

        new Thread(() -> {
            try {
                byte[] bytes = readAllBytes(uri);
                if (bytes.length > 1024 * 1024) {
                    bytes = downscaleJpeg(uri, 85);
                }
                String base64 = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP);
                String url = uploadToImgBB(base64);

                runOnUiThread(() -> {
                    if (url == null || url.isEmpty()) {
                        Toast.makeText(this, "Upload failed", Toast.LENGTH_LONG).show();
                    } else {
                        db.collection("users").document(u.getUid())
                                .update("avatarUrl", url)
                                .addOnSuccessListener(v -> {
                                    setToolbarAvatar(url);
                                    Toast.makeText(this, "Avatar updated", Toast.LENGTH_SHORT).show();
                                })
                                .addOnFailureListener(e ->
                                        Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show());
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() ->
                        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    @Nullable
    private String uploadToImgBB(String base64) throws Exception {
        String apiKey = "867e88720dc3009d0c75aa561c4f28df";
        URL url = new URL("https://api.imgbb.com/1/upload?key=" + apiKey);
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
            return (data != null) ? data.optString("url", null) : null;
        } else {
            throw new RuntimeException("ImgBB HTTP " + code + ": " + resp);
        }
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
            android.graphics.Bitmap bmp = android.graphics.BitmapFactory.decodeStream(is);
            if (bmp == null) throw new IllegalStateException("can't show image");
            bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, quality, bos);
            return bos.toByteArray();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (reg != null) reg.remove();
        if (statsReg != null) statsReg.remove();
    }
}
