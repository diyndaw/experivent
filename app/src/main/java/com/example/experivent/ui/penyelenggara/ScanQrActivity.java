package com.example.experivent.ui.penyelenggara;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.experivent.databinding.ActivityScanQrBinding;
import com.example.experivent.util.Helper;
import com.example.experivent.util.Konstanta;
import com.example.experivent.util.NotifikasiHelper;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.journeyapps.barcodescanner.BarcodeCallback;
import com.journeyapps.barcodescanner.BarcodeResult;

import java.util.HashMap;
import java.util.Map;

public class ScanQrActivity extends AppCompatActivity {

    private static final int REQ_KAMERA = 100;

    private ActivityScanQrBinding binding;
    private FirebaseFirestore db;
    private String eventId;
    private boolean sudahProses = false;

    private String penyelenggaraUid;
    private String namaEventScan;
    private long tanggalSelesaiScan;
    private String jamSelesaiScan;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityScanQrBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db      = FirebaseFirestore.getInstance();
        eventId = getIntent().getStringExtra(Konstanta.KEY_EVENT_ID);

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        muatEventInfo();

        binding.btnScanLagi.setOnClickListener(v -> {
            binding.layoutHasil.setVisibility(View.GONE);
            sudahProses = false;
            mulaiScan();
        });

        // Cek permission kamera
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            mulaiScan();
        } else {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CAMERA}, REQ_KAMERA);
        }
    }

    private void muatEventInfo() {
        if (eventId == null) return;
        db.collection(Konstanta.COL_EVENTS).document(eventId).get()
                .addOnSuccessListener(doc -> {
                    penyelenggaraUid  = doc.getString("penyelenggaraUid");
                    namaEventScan     = doc.getString("namaEvent");
                    Long ts           = doc.getLong("tanggalSelesai");
                    tanggalSelesaiScan = ts != null ? ts : 0;
                    jamSelesaiScan    = doc.getString("jamSelesai");
                });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_KAMERA) {
            if (grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                mulaiScan();
            } else {
                Toast.makeText(this,
                        "Izin kamera diperlukan untuk scan QR",
                        Toast.LENGTH_LONG).show();
                finish();
            }
        }
    }

    private void mulaiScan() {
        sudahProses = false;
        binding.barcodeView.decodeContinuous(new BarcodeCallback() {
            @Override
            public void barcodeResult(BarcodeResult result) {
                if (sudahProses || result.getText() == null) return;
                sudahProses = true;
                binding.barcodeView.pause();
                prosesQrToken(result.getText());
            }
        });
    }

    private void prosesQrToken(String token) {
        db.collection(Konstanta.COL_REGISTRASI)
                .whereEqualTo("eventId", eventId)
                .whereEqualTo("qrToken", token)
                .get()
                .addOnSuccessListener(snap -> {
                    if (snap.isEmpty()) {
                        tampilHasil("❌", "QR Tidak Valid",
                                "Tiket ini tidak terdaftar untuk event ini");
                        return;
                    }

                    QueryDocumentSnapshot doc =
                            (QueryDocumentSnapshot) snap.getDocuments().get(0);
                    String status      = doc.getString("status");
                    Boolean sudahScan  = doc.getBoolean("sudahDiScan");
                    String namaPeserta = doc.getString("namaPeserta");

                    if (Boolean.TRUE.equals(sudahScan)) {
                        tampilHasil("⚠️", namaPeserta != null ? namaPeserta : "Peserta",
                                "Tiket ini sudah digunakan sebelumnya");
                        return;
                    }

                    if (!Konstanta.STATUS_DISETUJUI.equals(status)
                            && !Konstanta.STATUS_HADIR.equals(status)) {
                        tampilHasil("⛔", namaPeserta != null ? namaPeserta : "Peserta",
                                "Status pendaftaran belum disetujui");
                        return;
                    }

                    Map<String, Object> update = new HashMap<>();
                    update.put("status",      Konstanta.STATUS_HADIR);
                    update.put("sudahDiScan", true);

                    doc.getReference().update(update)
                            .addOnSuccessListener(unused -> {
                                tampilHasil("✅", namaPeserta != null ? namaPeserta : "Peserta",
                                        "Kehadiran berhasil dicatat!");

                                // Notif ke penyelenggara (sudah ada)
                                Helper.simpanNotifikasi(db, penyelenggaraUid,
                                        "Peserta Hadir 🎉",
                                        "Yeay! " + (namaPeserta != null ? namaPeserta : "Peserta")
                                                + " baru saja check-in di \""
                                                + (namaEventScan != null ? namaEventScan : "event") + "\"",
                                        "peserta_hadir",
                                        eventId);

                                // Schedule notif rating ke peserta setelah event selesai
                                String pesertaUid = doc.getString("pesertaUid");
                                if (pesertaUid != null && tanggalSelesaiScan > 0) {
                                    NotifikasiHelper.jadwalkanNotifRating(
                                            ScanQrActivity.this,
                                            pesertaUid,
                                            namaPeserta,
                                            eventId,
                                            namaEventScan,
                                            tanggalSelesaiScan,
                                            jamSelesaiScan);
                                }
                            })
                            .addOnFailureListener(err ->
                                    tampilHasil("❌", "Gagal", "Error: " + err.getMessage()));
                })
                .addOnFailureListener(err ->
                        tampilHasil("❌", "Error", err.getMessage()));
    }

    private void tampilHasil(String emoji, String nama, String info) {
        runOnUiThread(() -> {
            binding.tvEmojiHasil.setText(emoji);
            binding.tvNamaPeserta.setText(nama);
            binding.tvInfoScan.setText(info);
            binding.layoutHasil.setVisibility(View.VISIBLE);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        binding.barcodeView.resume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        binding.barcodeView.pause();
    }
}