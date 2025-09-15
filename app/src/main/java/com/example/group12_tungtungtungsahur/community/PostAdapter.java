package com.example.group12_tungtungtungsahur.community;

import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.group12_tungtungtungsahur.R;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class PostAdapter extends RecyclerView.Adapter<PostAdapter.VH> {

    private final Context ctx;
    private final List<Post> data = new ArrayList<>();
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    public PostAdapter(Context ctx) {
        this.ctx = ctx;
    }

    public void submitList(List<Post> list) {
        data.clear();
        if (list != null) data.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_post, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Post p = data.get(position);


        h.tvAuthor.setText(TextUtils.isEmpty(p.getAuthorname()) ? "Unknown" : p.getAuthorname());


        long ts = (p.getTimestamp() != null)
                ? p.getTimestamp().toDate().getTime()
                : System.currentTimeMillis();
        CharSequence rel = DateUtils.getRelativeTimeSpanString(
                ts, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS);
        h.tvTimestamp.setText(rel);


        h.tvTitle.setText(TextUtils.isEmpty(p.getTitle()) ? "(无标题)" : p.getTitle());


        String desc = p.getContent(); // 如果字段名是 description，这里改成 p.getDescription()
        if (TextUtils.isEmpty(desc)) {
            h.tvDescription.setVisibility(View.GONE);
        } else {
            h.tvDescription.setVisibility(View.VISIBLE);
            h.tvDescription.setText(desc);
        }


        h.tvLikeCount.setText(String.valueOf(p.getLikeCount()));
        h.tvCommentCount.setText(String.valueOf(p.getCommentCount()));


        h.imgAvatar.setImageResource(R.drawable.ic_person_24);

        final String authorId = p.getAuthorID();

        h.imgAvatar.setTag(authorId);

        if (!TextUtils.isEmpty(authorId)) {
            db.collection("users")
                    .document(authorId)
                    .get()
                    .addOnSuccessListener(doc -> {

                        Object tag = h.imgAvatar.getTag();
                        if (tag == null || !authorId.equals(tag.toString())) return;

                        String avatarUrl = doc.getString("avatarUrl");
                        if (!TextUtils.isEmpty(avatarUrl)) {
                            Glide.with(h.imgAvatar.getContext())
                                    .load(avatarUrl)
                                    .circleCrop()
                                    .placeholder(R.drawable.ic_person_24)
                                    .error(R.drawable.ic_person_24)
                                    .into(h.imgAvatar);
                        } else {
                            h.imgAvatar.setImageResource(R.drawable.ic_person_24);
                        }
                    })
                    .addOnFailureListener(e -> {

                        h.imgAvatar.setImageResource(R.drawable.ic_person_24);
                    });
        } else {
            h.imgAvatar.setImageResource(R.drawable.ic_person_24);
        }


        h.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(ctx, PostDetailActivity.class);
            intent.putExtra("postId", p.getId());
            intent.putExtra("title", p.getTitle());
            intent.putExtra("author", p.getAuthorname());
            intent.putExtra("timestamp", ts);
            intent.putExtra("content", p.getContent());
            intent.putExtra("imageurl", p.getImageurl());
            ctx.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        ImageView imgAvatar;
        TextView tvAuthor, tvTimestamp, tvTitle, tvDescription;
        TextView tvLikeCount, tvCommentCount;

        VH(@NonNull View itemView) {
            super(itemView);
            imgAvatar      = itemView.findViewById(R.id.imgAvatar);
            tvAuthor       = itemView.findViewById(R.id.tvAuthor);
            tvTimestamp    = itemView.findViewById(R.id.tvTimestamp);
            tvTitle        = itemView.findViewById(R.id.tvTitle);
            tvDescription  = itemView.findViewById(R.id.tvDescription);
            tvLikeCount    = itemView.findViewById(R.id.tvLikeCount);
            tvCommentCount = itemView.findViewById(R.id.tvCommentCount);
        }
    }
}
