package com.example.experivent.adapter;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.experivent.R;
import com.example.experivent.model.Registrasi;
import com.example.experivent.ui.peserta.RatingUlasanActivity;
import com.example.experivent.util.Helper;
import com.example.experivent.util.Konstanta;
import com.google.android.material.button.MaterialButton;

import java.util.List;

public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {

    private final Context context;
    private final List<Registrasi> list;
    // Map eventId → statusEvent (untuk cek apakah berakhir)
    private final java.util.Map<String, String> statusEventMap;

    public HistoryAdapter(Context context, List<Registrasi> list,
                          java.util.Map<String, String> statusEventMap) {
        this.context        = context;
        this.list           = list;
        this.statusEventMap = statusEventMap;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_history, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Registrasi reg = list.get(position);

        holder.tvNamaEvent.setText(reg.getNamaEvent());
        holder.tvTanggal.setText("📅 Daftar: " + Helper.formatTanggalPendek(reg.getTanggalDaftar()));

        // Status registrasi
        String statusReg = reg.getStatus();
        switch (statusReg) {
            case Konstanta.STATUS_DISETUJUI:
                holder.tvStatusRegistrasi.setText("✓ Disetujui");
                holder.tvStatusRegistrasi.setBackgroundResource(R.drawable.bg_badge_berlangsung);
                holder.tvIkon.setText("✅");
                break;
            case Konstanta.STATUS_HADIR:
                holder.tvStatusRegistrasi.setText("✓ Hadir");
                holder.tvStatusRegistrasi.setBackgroundResource(R.drawable.bg_badge_berakhir);
                holder.tvIkon.setText("🎉");
                break;
            case Konstanta.STATUS_DITOLAK:
                holder.tvStatusRegistrasi.setText("✗ Ditolak");
                holder.tvStatusRegistrasi.setBackgroundResource(R.drawable.bg_badge_berakhir);
                holder.tvIkon.setText("❌");
                break;
            default:
                holder.tvStatusRegistrasi.setText("⏳ Menunggu");
                holder.tvStatusRegistrasi.setBackgroundResource(R.drawable.bg_badge_upcoming);
                holder.tvIkon.setText("⏳");
        }

        // Tombol rating: muncul jika event sudah berakhir, peserta hadir/disetujui, belum rating
        String statusEvent = statusEventMap.get(reg.getEventId());
        boolean eventBerakhir = Konstanta.EVENT_BERAKHIR.equals(statusEvent);
        boolean bisaRating = eventBerakhir
                && (Konstanta.STATUS_HADIR.equals(statusReg) || Konstanta.STATUS_DISETUJUI.equals(statusReg))
                && !reg.isSudahRating();

        holder.btnRating.setVisibility(bisaRating ? View.VISIBLE : View.GONE);
        holder.btnRating.setOnClickListener(v -> {
            Intent intent = new Intent(context, RatingUlasanActivity.class);
            intent.putExtra(Konstanta.KEY_EVENT_ID, reg.getEventId());
            intent.putExtra(Konstanta.KEY_REGISTRASI_ID, reg.getRegistrasiId());
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() { return list.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvIkon, tvNamaEvent, tvTanggal, tvStatusRegistrasi;
        MaterialButton btnRating;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvIkon              = itemView.findViewById(R.id.tvIkon);
            tvNamaEvent         = itemView.findViewById(R.id.tvNamaEvent);
            tvTanggal           = itemView.findViewById(R.id.tvTanggal);
            tvStatusRegistrasi  = itemView.findViewById(R.id.tvStatusRegistrasi);
            btnRating           = itemView.findViewById(R.id.btnRating);
        }
    }
}