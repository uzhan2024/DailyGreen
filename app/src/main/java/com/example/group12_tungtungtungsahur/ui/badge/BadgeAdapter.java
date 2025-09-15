package com.example.group12_tungtungtungsahur.ui.badge;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.example.group12_tungtungtungsahur.Badge;
import com.example.group12_tungtungtungsahur.R;
import java.util.ArrayList;
import java.util.List;

public class BadgeAdapter extends RecyclerView.Adapter<BadgeAdapter.VH> {
    public interface OnViewDetailsClick { void onViewDetails(Badge badge); }
    
    private final List<Badge> data = new ArrayList<>();
    private final OnViewDetailsClick onViewDetailsClick;

    public BadgeAdapter(OnViewDetailsClick onViewDetailsClick) {
        this.onViewDetailsClick = onViewDetailsClick;
    }

    public void submit(List<Badge> list) {
        data.clear();
        if (list != null) data.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_badge, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        Badge b = data.get(pos);
        h.name.setText(b.getName());
        h.description.setText(b.getDescription());
        
        // Load badge image using Glide
        if (b.getImageUrl() != null && !b.getImageUrl().isEmpty()) {
            Glide.with(h.itemView.getContext())
                    .load(b.getImageUrl())
                    .placeholder(R.drawable.ic_launcher_foreground)
                    .error(R.drawable.ic_launcher_foreground)
                    .into(h.image);
        } else {
            h.image.setImageResource(R.drawable.ic_launcher_foreground);
        }
        
        // Set up View Details button click handler
        h.viewDetails.setOnClickListener(v -> {
            if (onViewDetailsClick != null) {
                onViewDetailsClick.onViewDetails(b);
            }
        });
    }

    @Override public int getItemCount() { return data.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final ImageView image;
        final TextView name;
        final TextView description;
        final com.google.android.material.button.MaterialButton viewDetails;

        VH(@NonNull View v) {
            super(v);
            image = v.findViewById(R.id.ivBadge);
            name = v.findViewById(R.id.tvBadgeName);
            description = v.findViewById(R.id.tvBadgeDesc);
            viewDetails = v.findViewById(R.id.btnViewDetails);
        }
    }
}
