package com.example.experivent.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.experivent.R;
import com.example.experivent.util.Helper;

import java.util.List;
import java.util.Map;

public class NotifikasiAdapter extends RecyclerView.Adapter<NotifikasiAdapter.ViewHolder> {

    public interface OnItemClickListener {
        void onItemClick(Map<String, Object> notif, String docId);
    }

    private final Context context;
    private final List<Map<String, Object>> list;
    private final List<String> docIds;
    private OnItemClickListener listener;

    public NotifikasiAdapter(Context context,
                             List<Map<String, Object>> list,
                             List<String> docIds) {
        this.context = context;
        this.list    = list;
        this.docIds  = docIds;
    }

    public void setOnItemClickListener(OnItemClickListener l) { this.listener = l; }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_notifikasi, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        Map<String, Object> notif = list.get(position);

        h.tvTitle.setText((String) notif.getOrDefault("title", ""));
        h.tvBody.setText((String) notif.getOrDefault("body", ""));

        Object ts = notif.get("createdAt");
        if (ts instanceof Long) {
            h.tvWaktu.setText(Helper.formatTanggalWaktu((Long) ts));
        } else if (ts instanceof com.google.firebase.Timestamp) {
            h.tvWaktu.setText(Helper.formatTanggalWaktu(
                    ((com.google.firebase.Timestamp) ts).toDate().getTime()));
        }

        Boolean dibaca = (Boolean) notif.get("dibaca");
        h.dotBelumDibaca.setVisibility(Boolean.TRUE.equals(dibaca) ? View.INVISIBLE : View.VISIBLE);

        // Background lebih terang jika belum dibaca
        h.itemView.setBackgroundColor(context.getColor(
                Boolean.TRUE.equals(dibaca) ? R.color.white : R.color.primary_light));

        h.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onItemClick(notif, docIds.get(position));
        });
    }

    @Override
    public int getItemCount() { return list.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        View dotBelumDibaca;
        TextView tvTitle, tvBody, tvWaktu;

        ViewHolder(@NonNull View v) {
            super(v);
            dotBelumDibaca = v.findViewById(R.id.dotBelumDibaca);
            tvTitle        = v.findViewById(R.id.tvTitle);
            tvBody         = v.findViewById(R.id.tvBody);
            tvWaktu        = v.findViewById(R.id.tvWaktu);
        }
    }
}