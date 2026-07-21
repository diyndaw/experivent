package com.example.experivent.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.experivent.R;
import com.example.experivent.model.MetodePembayaran;

import java.util.List;

public class MetodePembayaranAdapter
        extends RecyclerView.Adapter<MetodePembayaranAdapter.VH> {

    public interface OnHapusListener {
        void onHapus(int position);
    }

    private final Context context;
    private final List<MetodePembayaran> list;
    private OnHapusListener hapusListener;
    private final boolean showHapus;

    // showHapus = true untuk form tambah event, false untuk tampilan peserta
    public MetodePembayaranAdapter(Context context, List<MetodePembayaran> list,
                                   boolean showHapus) {
        this.context   = context;
        this.list      = list;
        this.showHapus = showHapus;
    }

    public void setOnHapusListener(OnHapusListener l) { hapusListener = l; }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context)
                .inflate(R.layout.item_metode_pembayaran, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        MetodePembayaran m = list.get(position);
        h.tvPlatform.setText(m.getPlatform());
        h.tvNomorAkun.setText(m.getNomorAkun());
        h.tvAtasNama.setText("a.n. " + m.getAtasNama());
        h.btnHapus.setVisibility(showHapus ? View.VISIBLE : View.GONE);
        h.btnHapus.setOnClickListener(v -> {
            if (hapusListener != null) hapusListener.onHapus(position);
        });
    }

    @Override
    public int getItemCount() { return list.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvPlatform, tvNomorAkun, tvAtasNama;
        ImageButton btnHapus;

        VH(@NonNull View v) {
            super(v);
            tvPlatform  = v.findViewById(R.id.tvPlatform);
            tvNomorAkun = v.findViewById(R.id.tvNomorAkun);
            tvAtasNama  = v.findViewById(R.id.tvAtasNama);
            btnHapus    = v.findViewById(R.id.btnHapusMetode);
        }
    }
}