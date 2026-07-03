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

public class EventPesertaAdapter extends RecyclerView.Adapter<EventPesertaAdapter.ViewHolder> {

    private final Context context;
    private final List<Event> listEvent;
    private double userLat = 0, userLng = 0;
    private OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(Event event);
    }

    public EventPesertaAdapter(Context context, List<Event> listEvent) {
        this.context   = context;
        this.listEvent = listEvent;
    }

    public void setUserLocation(double lat, double lng) {
        this.userLat = lat;
        this.userLng = lng;
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_event_peserta, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Event event = listEvent.get(position);

        holder.tvNamaEvent.setText(event.getNamaEvent());
        holder.tvTanggal.setText("📅 " + Helper.formatTanggalPendek(event.getTanggalMulai()));
        holder.tvLokasi.setText("📍 " + event.getLokasi());

        // Harga
        if (!event.isBerbayar()) {
            holder.tvHarga.setText("🎟 Gratis");
            holder.tvHarga.setTextColor(context.getColor(R.color.status_berlangsung));
        } else if (event.isEarlyBirdAktif()) {
            holder.tvHarga.setText("🎟 " + Helper.formatRupiah(event.getHargaEarlyBird()) + " (Early Bird)");
            holder.tvHarga.setTextColor(context.getColor(R.color.status_menunggu));
        } else {
            holder.tvHarga.setText("🎟 " + Helper.formatRupiah(event.getHargaTiket()));
            holder.tvHarga.setTextColor(context.getColor(R.color.status_disetujui));
        }

        // Jarak
        if (userLat != 0 && userLng != 0 && event.getLatitude() != 0) {
            double jarak = Helper.hitungJarak(userLat, userLng, event.getLatitude(), event.getLongitude());
            holder.tvJarak.setText(Helper.formatJarak(jarak));
            holder.tvJarak.setVisibility(View.VISIBLE);
        } else {
            holder.tvJarak.setVisibility(View.GONE);
        }

        // Rating
        if (event.getJumlahRating() > 0) {
            holder.tvRating.setText(String.format("⭐ %.1f", event.getRatingRataRata()));
        } else {
            holder.tvRating.setText("⭐ -");
        }

        // Status badge
        switch (event.getStatus()) {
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
                    .placeholder(R.color.primary_light).into(holder.imgBanner);
        } else {
            holder.imgBanner.setImageResource(R.color.primary_light);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onItemClick(event);
        });
    }

    @Override
    public int getItemCount() { return listEvent.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imgBanner;
        TextView tvStatus, tvNamaEvent, tvTanggal, tvLokasi, tvJarak, tvHarga, tvRating;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgBanner   = itemView.findViewById(R.id.imgBanner);
            tvStatus    = itemView.findViewById(R.id.tvStatus);
            tvNamaEvent = itemView.findViewById(R.id.tvNamaEvent);
            tvTanggal   = itemView.findViewById(R.id.tvTanggal);
            tvLokasi    = itemView.findViewById(R.id.tvLokasi);
            tvJarak     = itemView.findViewById(R.id.tvJarak);
            tvHarga     = itemView.findViewById(R.id.tvHarga);
            tvRating    = itemView.findViewById(R.id.tvRating);
        }
    }
}