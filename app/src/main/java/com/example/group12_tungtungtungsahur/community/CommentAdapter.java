package com.example.group12_tungtungtungsahur.community;

import android.text.TextUtils;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import com.example.group12_tungtungtungsahur.R;
import com.bumptech.glide.Glide;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class CommentAdapter extends RecyclerView.Adapter<CommentAdapter.VH> {

    public interface OnItemClickListener {
        void onItemClick(Comment c, int position);
        void onItemLongClick(Comment c, int position);
    }

    private final List<Comment> data = new ArrayList<>();
    private OnItemClickListener listener;

    public void setOnItemClickListener(OnItemClickListener l) { this.listener = l; }


    public void submit(List<Comment> list) {
        data.clear();
        if (list != null) data.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_comment, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        Comment c = data.get(pos);

        // writer
        String author = c.getAuthor();
        h.tvAuthor.setText(TextUtils.isEmpty(author) ? "User" : author);

        // text
        String text = c.getText();
        h.tvText.setText(TextUtils.isEmpty(text) ? "" : text);

        // time
        long ts = (c.getTimestamp() != null)
                ? c.getTimestamp().toDate().getTime()
                : System.currentTimeMillis();
        CharSequence rel = DateUtils.getRelativeTimeSpanString(
                ts, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS);
        h.tvTime.setText(rel);

        // profile image
        String avatarUrl = null;

        if (!TextUtils.isEmpty(avatarUrl)) {
            Glide.with(h.imgAvatar.getContext())
                    .load(avatarUrl)
                    .placeholder(R.drawable.ic_person_24)
                    .error(R.drawable.ic_person_24)
                    .into(h.imgAvatar);
        } else {
            h.imgAvatar.setImageResource(R.drawable.ic_person_24);
        }


        h.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onItemClick(c, h.getBindingAdapterPosition());
        });
        h.itemView.setOnLongClickListener(v -> {
            if (listener != null) listener.onItemLongClick(c, h.getBindingAdapterPosition());
            return true;
        });
    }

    @Override
    public int getItemCount() { return data.size(); }

    static class VH extends RecyclerView.ViewHolder {
        ImageView imgAvatar;
        TextView tvAuthor, tvText, tvTime;

        VH(@NonNull View v) {
            super(v);
            imgAvatar = v.findViewById(R.id.imgAvatar);
            tvAuthor   = v.findViewById(R.id.tvAuthor);
            tvText     = v.findViewById(R.id.tvText);
            tvTime     = v.findViewById(R.id.tvTime);
        }
    }
}
