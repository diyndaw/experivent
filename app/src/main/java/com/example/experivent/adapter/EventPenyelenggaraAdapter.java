package com.example.experivent.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.experivent.R;
import com.example.experivent.model.Event;
import com.example.experivent.util.Helper;
import com.example.experivent.util.Konstanta;

import java.util.List;

public class EventPenyelenggaraAdapter extends RecyclerView.Adapter<EventPenyelenggaraAdapter.ViewHolder> {

    private final Context context;
    private final List<Event> listEvent;
    private OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(Event event);
    }

    public EventPenyelenggaraAdapter(Context context, List<Event> listEvent) {
        this.context = context;
        this.listEvent = listEvent;
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_event_penyelenggara, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Event event = listEvent.get(position);

        holder.tvNamaEvent.setText(event.getNamaEvent());
        holder.tvTanggal.setText("📅 " + Helper.formatTanggalPendek(event.getTanggalMulai()));
        holder.tvLokasi.setText("📍 " + event.getLokasi());
        holder.tvJumlahPeserta.setText(event.getTerdaftar() + "/" + event.getKuota() + " peserta");

        // Rating
        if (event.getJumlahRating() > 0) {
            holder.tvRating.setText(String.format("⭐ %.1f (%d)", event.getRatingRataRata(), event.getJumlahRating()));
        } else {
            holder.tvRating.setText("⭐ -");
        }

        // Status badge
        String status = event.getStatus();
        switch (status) {
            case Konstanta.EVENT_BERLANGSUNG:
                holder.tvStatus.setText("● Berlangsung");
                holder.tvStatus.setBackgroundResource(R.drawable.bg_badge_berlangsung);
                break;
            case Konstanta.EVENT_BERAKHIR:
                holder.tvStatus.setText("Berakhir");
                holder.tvStatus.setBackgroundResource(R.drawable.bg_badge_berakhir);
                break;
            default:
                holder.tvStatus.setText("Upcoming");
                holder.tvStatus.setBackgroundResource(R.drawable.bg_badge_upcoming);
        }

        // Banner
        if (event.getBannerUrl() != null && !event.getBannerUrl().isEmpty()) {
            Glide.with(context).load(event.getBannerUrl())
                    .placeholder(R.color.primary_light)
                    .into(holder.imgBanner);
        } else {
            holder.imgBanner.setImageResource(R.color.primary_light);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onItemClick(event);
        });

        // Badge status admin
        String statusAdmin = event.getStatusAdmin();
        if (statusAdmin == null || statusAdmin.isEmpty()) {
            // Event baru belum di-review — tampilkan badge kuning
            holder.tvStatusAdmin.setVisibility(View.VISIBLE);
            holder.tvStatusAdmin.setText("⏳ Menunggu Review Admin");
            holder.tvStatusAdmin.setBackgroundResource(R.drawable.bg_badge_upcoming);
        } else {
            switch (statusAdmin) {
                case Konstanta.EVENT_DISETUJUI_ADMIN:
                    holder.tvStatusAdmin.setVisibility(View.VISIBLE);
                    holder.tvStatusAdmin.setText("✓ Disetujui Admin");
                    holder.tvStatusAdmin.setBackgroundResource(R.drawable.bg_badge_berlangsung);
                    break;
                case Konstanta.EVENT_DITOLAK_ADMIN:
                    holder.tvStatusAdmin.setVisibility(View.VISIBLE);
                    holder.tvStatusAdmin.setText("✗ Ditolak Admin — Tap untuk lihat alasan");
                    holder.tvStatusAdmin.setBackgroundResource(R.drawable.bg_badge_berakhir);
                    break;
                case Konstanta.EVENT_MENUNGGU_REVIEW:
                    holder.tvStatusAdmin.setVisibility(View.VISIBLE);
                    holder.tvStatusAdmin.setText("⏳ Menunggu Review Admin");
                    holder.tvStatusAdmin.setBackgroundResource(R.drawable.bg_badge_upcoming);
                    break;
                default:
                    holder.tvStatusAdmin.setVisibility(View.GONE);
            }
        }
    }

    @Override
    public int getItemCount() { return listEvent.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imgBanner;
        TextView tvStatus, tvNamaEvent, tvTanggal, tvLokasi, tvJumlahPeserta, tvRating, tvStatusAdmin;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgBanner       = itemView.findViewById(R.id.imgBanner);
            tvStatus        = itemView.findViewById(R.id.tvStatus);
            tvNamaEvent     = itemView.findViewById(R.id.tvNamaEvent);
            tvTanggal       = itemView.findViewById(R.id.tvTanggal);
            tvLokasi        = itemView.findViewById(R.id.tvLokasi);
            tvJumlahPeserta = itemView.findViewById(R.id.tvJumlahPeserta);
            tvRating        = itemView.findViewById(R.id.tvRating);
            tvStatusAdmin   = itemView.findViewById(R.id.tvStatusAdmin);
        }
    }
}