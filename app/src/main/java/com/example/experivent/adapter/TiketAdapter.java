package com.example.experivent.adapter;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.experivent.R;
import com.example.experivent.model.Registrasi;
import com.example.experivent.util.Konstanta;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.journeyapps.barcodescanner.BarcodeEncoder;

import java.util.List;

public class TiketAdapter extends RecyclerView.Adapter<TiketAdapter.ViewHolder> {

    private final Context context;
    private final List<Registrasi> listRegistrasi;

    public TiketAdapter(Context context, List<Registrasi> listRegistrasi) {
        this.context        = context;
        this.listRegistrasi = listRegistrasi;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_tiket, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Registrasi reg = listRegistrasi.get(position);

        holder.tvNamaEvent.setText(reg.getNamaEvent());
        holder.tvNamaPeserta.setText(reg.getNamaPeserta());
        holder.tvIdTiket.setText("ID: " + reg.getRegistrasiId());

        String status = reg.getStatus();

        // Reset semua visibility
        holder.imgQr.setVisibility(View.GONE);
        holder.tvTapQr.setVisibility(View.GONE);
        holder.layoutMenunggu.setVisibility(View.GONE);
        holder.layoutDitolak.setVisibility(View.GONE);

        switch (status) {
            case Konstanta.STATUS_DISETUJUI:
            case Konstanta.STATUS_HADIR:
                boolean sudahHadir = Konstanta.STATUS_HADIR.equals(status);
                holder.tvStatusTiket.setText(sudahHadir ? "✓ Sudah Hadir" : "✓ Tiket Aktif");
                holder.tvStatusTiket.setBackgroundResource(
                        sudahHadir ? R.drawable.bg_badge_berakhir : R.drawable.bg_badge_berlangsung);

                // Tampilkan QR
                holder.imgQr.setVisibility(View.VISIBLE);
                holder.tvTapQr.setVisibility(View.VISIBLE);
                Bitmap qrBitmap = generateQrBitmap(reg.getQrToken(), 400);
                if (qrBitmap != null) {
                    holder.imgQr.setImageBitmap(qrBitmap);
                    // Klik QR → buka dialog fullscreen
                    holder.imgQr.setOnClickListener(v ->
                            tampilkanQrBesar(reg.getNamaEvent(), reg.getNamaPeserta(), qrBitmap));
                }
                break;

            case Konstanta.STATUS_DITOLAK:
                holder.tvStatusTiket.setText("✗ Ditolak");
                holder.tvStatusTiket.setBackgroundResource(R.drawable.bg_badge_berakhir);
                holder.layoutDitolak.setVisibility(View.VISIBLE);
                break;

            default: // menunggu
                holder.tvStatusTiket.setText("⏳ Menunggu");
                holder.tvStatusTiket.setBackgroundResource(R.drawable.bg_badge_upcoming);
                holder.layoutMenunggu.setVisibility(View.VISIBLE);
                break;
        }
    }

    private Bitmap generateQrBitmap(String content, int size) {
        if (content == null || content.isEmpty()) return null;
        try {
            BarcodeEncoder encoder = new BarcodeEncoder();
            return encoder.encodeBitmap(content, BarcodeFormat.QR_CODE, size, size);
        } catch (WriterException e) {
            e.printStackTrace();
            return null;
        }
    }

    private void tampilkanQrBesar(String namaEvent, String namaPeserta, Bitmap bitmap) {
        Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_qr_besar);

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            dialog.getWindow().setGravity(Gravity.CENTER);
        }

        ((TextView) dialog.findViewById(R.id.tvNamaEventDialog)).setText(namaEvent);
        ((TextView) dialog.findViewById(R.id.tvNamaPesertaDialog)).setText(namaPeserta);
        ((ImageView) dialog.findViewById(R.id.imgQrBesar)).setImageBitmap(bitmap);

        dialog.findViewById(R.id.btnTutup).setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    @Override
    public int getItemCount() { return listRegistrasi.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvNamaEvent, tvTanggal, tvLokasi, tvStatusTiket,
                tvNamaPeserta, tvIdTiket, tvTapQr;
        ImageView imgQr;
        View layoutMenunggu, layoutDitolak;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNamaEvent    = itemView.findViewById(R.id.tvNamaEvent);
            tvTanggal      = itemView.findViewById(R.id.tvTanggal);
            tvLokasi       = itemView.findViewById(R.id.tvLokasi);
            tvStatusTiket  = itemView.findViewById(R.id.tvStatusTiket);
            tvNamaPeserta  = itemView.findViewById(R.id.tvNamaPeserta);
            tvIdTiket      = itemView.findViewById(R.id.tvIdTiket);
            tvTapQr        = itemView.findViewById(R.id.tvTapQr);
            imgQr          = itemView.findViewById(R.id.imgQr);
            layoutMenunggu = itemView.findViewById(R.id.layoutMenunggu);
            layoutDitolak  = itemView.findViewById(R.id.layoutDitolak);
        }
    }
}