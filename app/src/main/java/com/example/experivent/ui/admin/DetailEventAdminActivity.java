package com.example.experivent.ui.admin;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.experivent.databinding.ActivityDetailEventAdminBinding;
import com.example.experivent.model.Event;
import com.example.experivent.util.Helper;
import com.example.experivent.util.Konstanta;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class DetailEventAdminActivity extends AppCompatActivity {

    private ActivityDetailEventAdminBinding binding;
    private FirebaseFirestore db;
    private Event event;
    private String eventId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDetailEventAdminBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db      = FirebaseFirestore.getInstance();
        eventId = getIntent().getStringExtra(Konstanta.KEY_EVENT_ID);

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        muatEvent();
    }

    private void muatEvent() {
        if (eventId == null) { finish(); return; }
        db.collection(Konstanta.COL_EVENTS).document(eventId).get()
                .addOnSuccessListener(doc -> {
                    event = doc.toObject(Event.class);
                    if (event == null) { finish(); return; }
                    event.setEventId(doc.getId());
                    tampilkanEvent();
                })
                .addOnFailureListener(e -> finish());
    }

    private void tampilkanEvent() {
        if (getSupportActionBar() != null)
            getSupportActionBar().setTitle(event.getNamaEvent());

        binding.tvNamaEvent.setText(event.getNamaEvent());
        binding.tvPenyelenggara.setText("👤 " + event.getNamaPenyelenggara());
        binding.tvKategori.setText("🏷 " + event.getKategori());
        binding.tvTanggal.setText("📅 "
                + Helper.formatTanggalPendek(event.getTanggalMulai())
                + " – " + Helper.formatTanggalPendek(event.getTanggalSelesai()));
        binding.tvLokasi.setText("📍 " + event.getLokasi());
        binding.tvHarga.setText(event.isBerbayar()
                ? "💰 " + Helper.formatRupiah(event.getHargaTiket())
                : "🎟 Gratis");
        binding.tvDeskripsi.setText(event.getDeskripsi());

        if (event.getBannerUrl() != null && !event.getBannerUrl().isEmpty())
            Glide.with(this).load(event.getBannerUrl()).into(binding.imgBanner);

        // Tampilkan status saat ini
        String statusAdmin = event.getStatusAdmin();
        if (statusAdmin == null) statusAdmin = Konstanta.EVENT_MENUNGGU_REVIEW;

        String labelStatus;
        switch (statusAdmin) {
            case Konstanta.EVENT_DISETUJUI_ADMIN:
                labelStatus = "Status: Sudah Disetujui ✓";
                break;
            case Konstanta.EVENT_DITOLAK_ADMIN:
                labelStatus = "Status: Ditolak";
                break;
            default:
                labelStatus = "Status: Menunggu Review";
        }
        binding.tvStatusSaatIni.setText(labelStatus);

        // Tampilkan catatan lama kalau ada
        if (event.getCatatanAdmin() != null && !event.getCatatanAdmin().isEmpty()) {
            binding.cardCatatan.setVisibility(View.VISIBLE);
            binding.tvCatatanAdmin.setText(event.getCatatanAdmin());
        }

        // Sembunyikan tombol kalau sudah disetujui
        if (Konstanta.EVENT_DISETUJUI_ADMIN.equals(statusAdmin)) {
            binding.layoutTombol.setVisibility(View.GONE);
        } else {
            binding.layoutTombol.setVisibility(View.VISIBLE);
            // Kalau ditolak, tampilkan field catatan langsung
            if (Konstanta.EVENT_DITOLAK_ADMIN.equals(statusAdmin)) {
                binding.tilCatatan.setVisibility(View.VISIBLE);
            }
        }

        binding.btnSetujui.setOnClickListener(v -> konfirmasiSetujui());
        binding.btnTolak.setOnClickListener(v -> {
            binding.tilCatatan.setVisibility(View.VISIBLE);
            binding.btnTolak.setText("Kirim Penolakan");
            binding.btnTolak.setOnClickListener(v2 -> prosesTolak());
        });
    }

    private void konfirmasiSetujui() {
        new AlertDialog.Builder(this)
                .setTitle("Setujui Event")
                .setMessage("Setujui event \"" + event.getNamaEvent()
                        + "\"? Event akan langsung tampil ke peserta.")
                .setPositiveButton("Setujui", (d, w) -> prosesSetujui())
                .setNegativeButton("Batal", null)
                .show();
    }

    private void prosesSetujui() {
        Map<String, Object> update = new HashMap<>();
        update.put("statusAdmin",  Konstanta.EVENT_DISETUJUI_ADMIN);
        update.put("catatanAdmin", "");

        db.collection(Konstanta.COL_EVENTS).document(eventId)
                .update(update)
                .addOnSuccessListener(unused -> {
                    // Kirim notifikasi ke penyelenggara
                    Helper.notifEventDisetujuiAdmin(
                            db,
                            event.getPenyelenggaraUid(),
                            event.getNamaEvent(),
                            eventId);
                    Toast.makeText(this, "Event disetujui ✓", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Gagal: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show());
    }

    private void prosesTolak() {
        String catatan = binding.etCatatan.getText().toString().trim();
        if (TextUtils.isEmpty(catatan)) {
            binding.etCatatan.setError("Wajib isi catatan penolakan");
            return;
        }

        Map<String, Object> update = new HashMap<>();
        update.put("statusAdmin",  Konstanta.EVENT_DITOLAK_ADMIN);
        update.put("catatanAdmin", catatan);

        db.collection(Konstanta.COL_EVENTS).document(eventId)
                .update(update)
                .addOnSuccessListener(unused -> {
                    Helper.notifEventDitolakAdmin(
                            db,
                            event.getPenyelenggaraUid(),
                            event.getNamaEvent(),
                            eventId,
                            catatan);
                    Toast.makeText(this, "Event ditolak", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Gagal: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show());
    }
}