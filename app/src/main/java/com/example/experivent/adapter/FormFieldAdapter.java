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
import com.example.experivent.model.FormField;

import java.util.List;

/**
 * Adapter untuk daftar field di form builder (sisi penyelenggara).
 */
public class FormFieldAdapter extends RecyclerView.Adapter<FormFieldAdapter.VH> {

    public interface Listener {
        void onEdit(int position);
        void onHapus(int position);
        void onNaikUrutan(int position);
        void onTurunUrutan(int position);
    }

    private final Context  context;
    private final List<FormField> list;
    private final Listener listener;

    public FormFieldAdapter(Context context, List<FormField> list, Listener listener) {
        this.context  = context;
        this.list     = list;
        this.listener = listener;
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context)
                .inflate(R.layout.item_form_field_builder, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        FormField f = list.get(pos);

        h.tvLabel.setText(f.getLabel() + (f.isWajib() ? " *" : ""));
        h.tvTipe.setText(f.getTipeLabel());

        // Tampilkan opsi jika ada
        if ((FormField.TIPE_DROPDOWN.equals(f.getTipe())
                || FormField.TIPE_CHECKBOX.equals(f.getTipe()))
                && f.getOpsi() != null && !f.getOpsi().isEmpty()) {
            h.tvOpsi.setVisibility(View.VISIBLE);
            h.tvOpsi.setText("Opsi: " + String.join(", ", f.getOpsi()));
        } else {
            h.tvOpsi.setVisibility(View.GONE);
        }

        h.btnEdit.setOnClickListener(v -> listener.onEdit(h.getAdapterPosition()));
        h.btnHapus.setOnClickListener(v -> listener.onHapus(h.getAdapterPosition()));
        h.btnNaik.setOnClickListener(v -> listener.onNaikUrutan(h.getAdapterPosition()));
        h.btnTurun.setOnClickListener(v -> listener.onTurunUrutan(h.getAdapterPosition()));

        // Sembunyikan tombol naik/turun di ujung
        h.btnNaik.setVisibility(pos == 0 ? View.INVISIBLE : View.VISIBLE);
        h.btnTurun.setVisibility(pos == list.size() - 1 ? View.INVISIBLE : View.VISIBLE);
    }

    @Override public int getItemCount() { return list.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView    tvLabel, tvTipe, tvOpsi;
        ImageButton btnEdit, btnHapus, btnNaik, btnTurun;

        VH(@NonNull View v) {
            super(v);
            tvLabel  = v.findViewById(R.id.tvFieldLabel);
            tvTipe   = v.findViewById(R.id.tvFieldTipe);
            tvOpsi   = v.findViewById(R.id.tvFieldOpsi);
            btnEdit  = v.findViewById(R.id.btnEditField);
            btnHapus = v.findViewById(R.id.btnHapusField);
            btnNaik  = v.findViewById(R.id.btnNaikField);
            btnTurun = v.findViewById(R.id.btnTurunField);
        }
    }
}