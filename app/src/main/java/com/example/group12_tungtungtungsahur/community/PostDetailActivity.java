package com.example.group12_tungtungtungsahur.community;

import android.os.Bundle;
import android.text.TextUtils;
import com.example.group12_tungtungtungsahur.R;
import android.text.format.DateUtils;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import android.content.Intent;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.FieldValue;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;

public class PostDetailActivity extends AppCompatActivity {

    // ---- UI ----
    private TextView tvTitle, tvMeta, tvContent, tvLikeCount, tvCommentCount;
    private ImageView imgDetail;
    private ImageButton btnLike;
    private EditText etComment;
    private RecyclerView rvComments;

    // ---- Data/Refs ----
    private String postId;
    private DocumentReference postRef;
    private DocumentReference myLikeRef;

    // ---- Firebase ----
    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    // ---- Adapters & listeners ----
    private CommentAdapter commentAdapter;
    private ListenerRegistration postReg;
    private ListenerRegistration commentReg;
    private ListenerRegistration likeReg;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_post_detail);

        // --- bind views ---
        tvTitle = findViewById(R.id.tvDetailTitle);
        tvMeta  = findViewById(R.id.tvDetailMeta);
        tvContent = findViewById(R.id.tvDetailContent);
        imgDetail = findViewById(R.id.imgDetail);
        btnLike = findViewById(R.id.btnLike);
        tvLikeCount = findViewById(R.id.tvLikeCount);
        tvCommentCount = findViewById(R.id.tvCommentCount);
        etComment = findViewById(R.id.etComment);
        rvComments = findViewById(R.id.rvComments);

        // --- read intent extras from list item ---
        String title = getIntent().getStringExtra("title");
        String author = getIntent().getStringExtra("author");
        long ts = getIntent().getLongExtra("timestamp", 0L);
        String content = getIntent().getStringExtra("content");
        String imageurl = getIntent().getStringExtra("imageurl");
        postId = getIntent().getStringExtra("postId");

        // --- basic render ---
        tvTitle.setText(TextUtils.isEmpty(title) ? "(no title)" : title);
        tvContent.setText(content == null ? "" : content);
        String timeStr = ts > 0
                ? new SimpleDateFormat("yyyy-MM-dd HH:mm").format(new Date(ts))
                : "unknown time";
        tvMeta.setText("by " + (TextUtils.isEmpty(author) ? "Unknown" : author) + " · " + timeStr);
        if (!TextUtils.isEmpty(imageurl)) {
            imgDetail.setVisibility(ImageView.VISIBLE);
            Glide.with(this).load(imageurl).into(imgDetail);
        } else {
            imgDetail.setVisibility(ImageView.GONE);
        }

        // --- refs ---
        postRef = db.collection("Post").document(postId);

        // --- comments list ---
        rvComments.setLayoutManager(new LinearLayoutManager(this));
        commentAdapter = new CommentAdapter();
        rvComments.setAdapter(commentAdapter);
        startListenComments();

        // --- like / send handlers with auth guard ---
        btnLike.setOnClickListener(v -> {
            FirebaseUser u = auth.getCurrentUser();
            if (u == null) { promptLogin(); return; }
            toggleLikeWithUser(u.getUid());
        });

        findViewById(R.id.btnSend).setOnClickListener(v -> {
            FirebaseUser u = auth.getCurrentUser();
            if (u == null) { promptLogin(); return; }
            String text = etComment.getText() == null ? "" : etComment.getText().toString().trim();
            if (text.isEmpty()) {
                Toast.makeText(this, "comment can't be null", Toast.LENGTH_SHORT).show();
                return;
            }
            sendCommentWithUser(u.getUid(), safeName(u), text);
            etComment.setText("");
        });

        // --- listen main post counts (like/comment) ---
        postReg = postRef.addSnapshotListener((snap, e) -> {
            if (e != null || snap == null || !snap.exists()) return;
            long likeCount = safeLong(snap.get("likeCount"));
            long commentCount = safeLong(snap.get("commentCount"));
            tvLikeCount.setText(likeCount + " likes");
            tvCommentCount.setText(commentCount + " comments");
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        attachLikeStateListener();
    }

    @Override
    protected void onStop() {
        super.onStop();

        if (likeReg != null) { likeReg.remove(); likeReg = null; }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (postReg != null) postReg.remove();
        if (commentReg != null) commentReg.remove();
        if (likeReg != null) likeReg.remove();
    }

    // ---------------- like & comment ----------------

    private void toggleLikeWithUser(String uid) {
        myLikeRef = postRef.collection("likes").document(uid);
        db.runTransaction(tr -> {
            DocumentSnapshot likeSnap = tr.get(myLikeRef);
            boolean liked = likeSnap.exists();
            if (liked) {
                tr.delete(myLikeRef);
                tr.update(postRef, "likeCount", FieldValue.increment(-1));
            } else {
                HashMap<String, Object> data = new HashMap<>();
                data.put("timestamp", FieldValue.serverTimestamp());
                tr.set(myLikeRef, data);
                tr.update(postRef, "likeCount", FieldValue.increment(1));
            }
            return null;
        }).addOnFailureListener(e ->
                Toast.makeText(this, "operation fail: " + e.getMessage(), Toast.LENGTH_SHORT).show()
        );
    }

    private void sendCommentWithUser(String uid, String displayName, String text) {
        HashMap<String, Object> data = new HashMap<>();
        data.put("author", displayName);
        data.put("authorId", uid);
        data.put("text", text);
        data.put("timestamp", FieldValue.serverTimestamp());

        postRef.collection("comment").add(data)
                .addOnSuccessListener(ref ->
                        postRef.update("commentCount", FieldValue.increment(1)))
                .addOnFailureListener(e ->
                        Toast.makeText(this, "send fail: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void attachLikeStateListener() {
        FirebaseUser u = auth.getCurrentUser();

        if (likeReg != null) { likeReg.remove(); likeReg = null; }
        if (u == null) {

            btnLike.setImageResource(R.drawable.ic_favorite_border_24);
            return;
        }
        myLikeRef = postRef.collection("likes").document(u.getUid());
        likeReg = myLikeRef.addSnapshotListener((snap, e) -> {
            boolean liked = snap != null && snap.exists();
            btnLike.setImageResource(liked ? R.drawable.ic_favorite_24 : R.drawable.ic_favorite_border_24);
        });
    }

    private void startListenComments() {
        CollectionReference ccol = postRef.collection("comment");
        commentReg = ccol.orderBy("timestamp", Query.Direction.ASCENDING)
                .addSnapshotListener((snap, e) -> {
                    if (e != null || snap == null) return;
                    List<Comment> list = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        Comment c = d.toObject(Comment.class);
                        if (c == null) continue;
                        c.setId(d.getId());
                        list.add(c);
                    }
                    commentAdapter.submit(list);
                });
    }

    // ---------------- helpers ----------------

    private long safeLong(Object v) {
        if (v instanceof Long) return (Long) v;
        if (v instanceof Integer) return ((Integer) v).longValue();
        if (v == null) return 0L;
        try { return Long.parseLong(String.valueOf(v)); } catch (Exception e) { return 0L; }
    }

    private String safeName(FirebaseUser u) {
        String n = (u == null) ? null : u.getDisplayName();
        if (!TextUtils.isEmpty(n)) return n;
        String mail = u != null ? u.getEmail() : null;
        if (!TextUtils.isEmpty(mail)) return mail;
        return "User";
    }

    private void promptLogin() {
        new AlertDialog.Builder(this)
                .setTitle("Login required")
                .setMessage("Please log in to like or comment.")
                .setPositiveButton("Log in", (d, w) ->
                        startActivity(new Intent(this, com.example.group12_tungtungtungsahur.MainActivity.class)))
                .setNegativeButton("Cancel", null)
                .show();
    }
}
