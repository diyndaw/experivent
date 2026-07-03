package com.example.experivent.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.experivent.R;
import com.example.experivent.model.Registrasi;
import com.example.experivent.util.Konstanta;
import com.google.android.material.button.MaterialButton;

import java.util.List;

public class PesertaEventAdapter extends RecyclerView.Adapter<PesertaEventAdapter.ViewHolder> {

    public interface OnApprovalListener {
        void onSetujui(Registrasi reg, int position);
        void onTolak(Registrasi reg, int position);
        void onLihatBukti(Registrasi reg);
    }

    private final Context context;
    private final List<Registrasi> list;
    private OnApprovalListener listener;

    public PesertaEventAdapter(Context context, List<Registrasi> list) {
        this.context = context;
        this.list    = list;
    }

    public void setOnApprovalListener(OnApprovalListener l) { this.listener = l; }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_peserta_event, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        Registrasi r = list.get(position);

        // Inisial
        String inisial = r.getNamaPeserta() != null && !r.getNamaPeserta().isEmpty()
                ? String.valueOf(r.getNamaPeserta().charAt(0)).toUpperCase() : "?";
        h.tvInisial.setText(inisial);

        h.tvNamaPeserta.setText(r.getNamaPeserta());
        h.tvEmail.setText(r.getEmailPeserta());
        h.tvAsal.setText(r.getAsalInstansi());

        // Status badge
        switch (r.getStatus()) {
            case Konstanta.STATUS_DISETUJUI:
                h.tvStatus.setText("✓ Disetujui");
                h.tvStatus.setBackgroundResource(R.drawable.bg_badge_berlangsung);
                h.layoutApprove.setVisibility(View.GONE);
                break;
            case Konstanta.STATUS_HADIR:
                h.tvStatus.setText("✓ Hadir");
                h.tvStatus.setBackgroundResource(R.drawable.bg_badge_berakhir);
                h.layoutApprove.setVisibility(View.GONE);
                break;
            case Konstanta.STATUS_DITOLAK:
                h.tvStatus.setText("✗ Ditolak");
                h.tvStatus.setBackgroundResource(R.drawable.bg_badge_berakhir);
                h.layoutApprove.setVisibility(View.GONE);
                break;
            default: // menunggu
                h.tvStatus.setText("⏳ Menunggu");
                h.tvStatus.setBackgroundResource(R.drawable.bg_badge_upcoming);
                // Tampilkan tombol approve hanya jika berbayar
                h.layoutApprove.setVisibility(r.isBerbayar() ? View.VISIBLE : View.GONE);
                break;
        }

        h.btnSetujui.setOnClickListener(v -> { if (listener != null) listener.onSetujui(r, position); });
        h.btnTolak.setOnClickListener(v -> { if (listener != null) listener.onTolak(r, position); });

        // Klik item → lihat bukti bayar
        h.itemView.setOnClickListener(v -> {
            if (listener != null && r.isBerbayar() && r.getBuktiBayarUrl() != null)
                listener.onLihatBukti(r);
        });
    }

    @Override
    public int getItemCount() { return list.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvInisial, tvNamaPeserta, tvEmail, tvAsal, tvStatus;
        View layoutApprove;
        MaterialButton btnSetujui, btnTolak;

        ViewHolder(@NonNull View v) {
            super(v);
            tvInisial     = v.findViewById(R.id.tvInisial);
            tvNamaPeserta = v.findViewById(R.id.tvNamaPeserta);
            tvEmail       = v.findViewById(R.id.tvEmail);
            tvAsal        = v.findViewById(R.id.tvAsal);
            tvStatus      = v.findViewById(R.id.tvStatus);
            layoutApprove = v.findViewById(R.id.layoutApprove);
            btnSetujui    = v.findViewById(R.id.btnSetujui);
            btnTolak      = v.findViewById(R.id.btnTolak);
        }
    }
}