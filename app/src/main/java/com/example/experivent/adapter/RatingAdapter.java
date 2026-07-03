package com.example.experivent.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.experivent.R;
import com.example.experivent.model.Rating;

import java.util.List;

public class RatingAdapter extends RecyclerView.Adapter<RatingAdapter.ViewHolder> {

    private final Context context;
    private final List<Rating> list;

    public RatingAdapter(Context context, List<Rating> list) {
        this.context = context;
        this.list    = list;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_rating, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Rating r = list.get(position);
        holder.tvNamaPeserta.setText(r.getNamaPeserta());
        holder.tvBintang.setText("⭐".repeat(r.getBintang()));
        holder.tvUlasan.setText(r.getUlasan() != null && !r.getUlasan().isEmpty()
                ? r.getUlasan() : "(Tidak ada ulasan teks)");
    }

    @Override
    public int getItemCount() { return list.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvNamaPeserta, tvBintang, tvUlasan;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNamaPeserta = itemView.findViewById(R.id.tvNamaPeserta);
            tvBintang     = itemView.findViewById(R.id.tvBintang);
            tvUlasan      = itemView.findViewById(R.id.tvUlasan);
        }
    }
}