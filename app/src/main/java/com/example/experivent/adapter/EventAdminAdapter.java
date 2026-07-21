package com.example.experivent.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.experivent.R;
import com.example.experivent.model.Event;
import com.example.experivent.util.Helper;
import com.example.experivent.util.Konstanta;

import java.util.List;

public class EventAdminAdapter extends RecyclerView.Adapter<EventAdminAdapter.VH> {

    public interface OnItemClickListener {
        void onItemClick(Event event);
    }

    private final Context context;
    private final List<Event> list;
    private OnItemClickListener listener;

    public EventAdminAdapter(Context context, List<Event> list) {
        this.context = context;
        this.list    = list;
    }

    public void setOnItemClickListener(OnItemClickListener l) { this.listener = l; }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context)
                .inflate(R.layout.item_event_admin, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Event e = list.get(position);
        h.tvNamaEvent.setText(e.getNamaEvent());
        h.tvPenyelenggara.setText("👤 " + e.getNamaPenyelenggara());
        h.tvTanggal.setText("📅 " + Helper.formatTanggalPendek(e.getTanggalMulai()));
        h.tvKategori.setText("🏷 " + e.getKategori());

        // Status badge
        String status = e.getStatusAdmin();
        if (status == null) status = Konstanta.EVENT_MENUNGGU_REVIEW;
        switch (status) {
            case Konstanta.EVENT_DISETUJUI_ADMIN:
                h.tvStatusAdmin.setText("Disetujui");
                h.tvStatusAdmin.setBackgroundResource(R.drawable.bg_badge_berlangsung);
                break;
            case Konstanta.EVENT_DITOLAK_ADMIN:
                h.tvStatusAdmin.setText("Ditolak");
                h.tvStatusAdmin.setBackgroundResource(R.drawable.bg_badge_berakhir);
                break;
            default:
                h.tvStatusAdmin.setText("Menunggu");
                h.tvStatusAdmin.setBackgroundResource(R.drawable.bg_badge_upcoming);
                break;
        }

        h.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onItemClick(e);
        });
    }

    @Override
    public int getItemCount() { return list.size(); }

    public void updateData(List<Event> newList) {
        list.clear();
        list.addAll(newList);
        notifyDataSetChanged();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvNamaEvent, tvPenyelenggara, tvTanggal, tvKategori, tvStatusAdmin;

        VH(@NonNull View v) {
            super(v);
            tvNamaEvent    = v.findViewById(R.id.tvNamaEvent);
            tvPenyelenggara = v.findViewById(R.id.tvPenyelenggara);
            tvTanggal      = v.findViewById(R.id.tvTanggal);
            tvKategori     = v.findViewById(R.id.tvKategori);
            tvStatusAdmin  = v.findViewById(R.id.tvStatusAdmin);
        }
    }
}