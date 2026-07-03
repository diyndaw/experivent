package com.example.experivent.ui.peserta;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.bumptech.glide.Glide;
import com.example.experivent.R;
import com.example.experivent.adapter.RatingAdapter;
import com.example.experivent.databinding.ActivityDetailEventPesertaBinding;
import com.example.experivent.model.Event;
import com.example.experivent.model.Rating;
import com.example.experivent.util.Helper;
import com.example.experivent.util.Konstanta;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class DetailEventPesertaActivity extends AppCompatActivity {

    private ActivityDetailEventPesertaBinding binding;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private Event event;
    private String eventId;
    private boolean sudahDaftar = false;
    private double userLat = 0, userLng = 0;

    // Countdown timer
    private Handler countdownHandler;
    private Runnable countdownRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDetailEventPesertaBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db      = FirebaseFirestore.getInstance();
        mAuth   = FirebaseAuth.getInstance();
        eventId = getIntent().getStringExtra(Konstanta.KEY_EVENT_ID);

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        countdownHandler = new Handler(Looper.getMainLooper());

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
                    cekSudahDaftar();
                    muatRating();
                    startCountdown();
                })
                .addOnFailureListener(e -> finish());
    }

    private void tampilkanEvent() {
        if (getSupportActionBar() != null) getSupportActionBar().setTitle(event.getNamaEvent());
        binding.tvNamaEvent.setText(event.getNamaEvent());
        binding.tvDeskripsi.setText(event.getDeskripsi());
        binding.tvTanggal.setText(Helper.formatTanggal(event.getTanggalMulai())
                + " – " + Helper.formatTanggalPendek(event.getTanggalSelesai()));
        binding.tvJam.setText(event.getJamMulai() + " – " + event.getJamSelesai() + " WIB");
        binding.tvLokasi.setText(event.getLokasi());
        binding.tvKuota.setText((event.getKuota() - event.getTerdaftar())
                + " sisa dari " + event.getKuota() + " kuota");

        // Progress bar kuota
        binding.progressKuota.setMax(event.getKuota());
        binding.progressKuota.setProgress(event.getTerdaftar());

        // Harga
        if (!event.isBerbayar()) {
            binding.tvHarga.setText("Gratis");
            binding.tvHarga.setTextColor(getColor(R.color.status_berlangsung));
        } else if (event.isEarlyBirdAktif()) {
            binding.tvHarga.setText(Helper.formatRupiah(event.getHargaEarlyBird()));
            binding.tvLabelEarlyBird.setVisibility(View.VISIBLE);
        } else {
            binding.tvHarga.setText(Helper.formatRupiah(event.getHargaTiket()));
        }

        // Status badge
        switch (event.getStatus()) {
            case Konstanta.EVENT_BERLANGSUNG:
                binding.tvStatus.setText("● Berlangsung");
                binding.tvStatus.setBackgroundResource(R.drawable.bg_badge_berlangsung);
                break;
            case Konstanta.EVENT_BERAKHIR:
                binding.tvStatus.setText("Berakhir");
                binding.tvStatus.setBackgroundResource(R.drawable.bg_badge_berakhir);
                break;
            default:
                binding.tvStatus.setText("Upcoming");
                binding.tvStatus.setBackgroundResource(R.drawable.bg_badge_upcoming);
        }

        // Banner
        if (event.getBannerUrl() != null && !event.getBannerUrl().isEmpty()) {
            Glide.with(this).load(event.getBannerUrl())
                    .placeholder(R.color.primary_light).into(binding.imgBanner);
        }

        // Jarak
        if (userLat != 0 && event.getLatitude() != 0) {
            double jarak = Helper.hitungJarak(userLat, userLng,
                    event.getLatitude(), event.getLongitude());
            binding.tvJarak.setText(Helper.formatJarak(jarak));
            binding.tvJarak.setVisibility(View.VISIBLE);
        }

        // Tombol Maps
        binding.btnMaps.setOnClickListener(v -> {
            Uri uri = Uri.parse("geo:" + event.getLatitude() + "," + event.getLongitude()
                    + "?q=" + Uri.encode(event.getLokasi()));
            Intent mapIntent = new Intent(Intent.ACTION_VIEW, uri);
            mapIntent.setPackage("com.google.android.apps.maps");
            if (mapIntent.resolveActivity(getPackageManager()) != null) {
                startActivity(mapIntent);
            } else {
                startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://maps.google.com/?q=" + Uri.encode(event.getLokasi()))));
            }
        });

        binding.btnDaftar.setOnClickListener(v -> klikDaftar());
        updateTombolDaftar();
    }

    // ── Countdown Timer ───────────────────────────────────────────
    private void startCountdown() {
        if (event == null) return;

        String statusEvent = event.getStatus();

        if (Konstanta.EVENT_BERAKHIR.equals(statusEvent)) {
            // Event sudah selesai
            binding.layoutCountdown.setVisibility(View.GONE);
            return;
        }

        binding.layoutCountdown.setVisibility(View.VISIBLE);

        // Hitung target waktu
        long targetMs = gabungTanggalJam(
                Konstanta.EVENT_BERLANGSUNG.equals(statusEvent)
                        ? event.getTanggalSelesai() : event.getTanggalMulai(),
                Konstanta.EVENT_BERLANGSUNG.equals(statusEvent)
                        ? event.getJamSelesai() : event.getJamMulai()
        );

        String labelCountdown = Konstanta.EVENT_BERLANGSUNG.equals(statusEvent)
                ? "Berakhir dalam" : "Dimulai dalam";
        binding.tvLabelCountdown.setText(labelCountdown);

        countdownRunnable = new Runnable() {
            @Override
            public void run() {
                long sisaMs = targetMs - System.currentTimeMillis();
                if (sisaMs <= 0) {
                    binding.tvCountdown.setText("00 : 00 : 00 : 00");
                    countdownHandler.removeCallbacks(this);
                    return;
                }

                long hari  = TimeUnit.MILLISECONDS.toDays(sisaMs);
                long jam   = TimeUnit.MILLISECONDS.toHours(sisaMs) % 24;
                long menit = TimeUnit.MILLISECONDS.toMinutes(sisaMs) % 60;
                long detik = TimeUnit.MILLISECONDS.toSeconds(sisaMs) % 60;

                binding.tvCountdown.setText(
                        String.format("%02d : %02d : %02d : %02d", hari, jam, menit, detik));
                binding.tvCountdownLabel.setText(
                        String.format("%s     %s      %s      %s", "Hari", "Jam", "Menit", "Detik"));

                countdownHandler.postDelayed(this, 1000);
            }
        };
        countdownHandler.post(countdownRunnable);
    }

    private long gabungTanggalJam(long tanggalMs, String jam) {
        if (jam == null || jam.isEmpty()) return tanggalMs;
        try {
            String[] parts = jam.split(":");
            int hour = Integer.parseInt(parts[0]);
            int min  = Integer.parseInt(parts[1]);
            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(tanggalMs);
            cal.set(Calendar.HOUR_OF_DAY, hour);
            cal.set(Calendar.MINUTE, min);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);
            return cal.getTimeInMillis();
        } catch (Exception e) {
            return tanggalMs;
        }
    }

    private void updateTombolDaftar() {
        if (event == null) return;
        if (Konstanta.EVENT_BERAKHIR.equals(event.getStatus())) {
            binding.btnDaftar.setText("Event Sudah Berakhir");
            binding.btnDaftar.setEnabled(false);
        } else if (!event.isSisaKuota()) {
            binding.btnDaftar.setText("Kuota Penuh");
            binding.btnDaftar.setEnabled(false);
        } else if (sudahDaftar) {
            binding.btnDaftar.setText("Sudah Terdaftar ✓");
            binding.btnDaftar.setEnabled(false);
        } else {
            binding.btnDaftar.setText("Daftar Sekarang");
            binding.btnDaftar.setEnabled(true);
        }
    }

    private void cekSudahDaftar() {
        if (mAuth.getCurrentUser() == null) return;
        db.collection(Konstanta.COL_REGISTRASI)
                .whereEqualTo("eventId", eventId)
                .whereEqualTo("pesertaUid", mAuth.getCurrentUser().getUid())
                .get()
                .addOnSuccessListener(snap -> {
                    sudahDaftar = !snap.isEmpty();
                    updateTombolDaftar();
                });
    }

    private void klikDaftar() {
        if (event == null) return;
        Intent intent = new Intent(this, DaftarEventActivity.class);
        intent.putExtra(Konstanta.KEY_EVENT_ID, eventId);
        startActivity(intent);
    }

    private void muatRating() {
        List<Rating> listRating = new ArrayList<>();
        RatingAdapter ratingAdapter = new RatingAdapter(this, listRating);
        binding.rvRating.setLayoutManager(new LinearLayoutManager(this));
        binding.rvRating.setAdapter(ratingAdapter);

        db.collection(Konstanta.COL_RATINGS)
                .whereEqualTo("eventId", eventId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(10)
                .get()
                .addOnSuccessListener(snap -> {
                    listRating.clear();
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        Rating r = doc.toObject(Rating.class);
                        if (r != null) listRating.add(r);
                    }
                    ratingAdapter.notifyDataSetChanged();

                    if (listRating.isEmpty()) {
                        binding.tvBelumAdaRating.setVisibility(View.VISIBLE);
                        binding.tvRatingAngka.setText("-");
                    } else {
                        binding.tvBelumAdaRating.setVisibility(View.GONE);
                        binding.tvRatingAngka.setText(String.format("⭐ %.1f (%d ulasan)",
                                event.getRatingRataRata(), event.getJumlahRating()));
                    }
                });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (eventId != null) cekSudahDaftar();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Hentikan countdown agar tidak memory leak
        if (countdownHandler != null && countdownRunnable != null) {
            countdownHandler.removeCallbacks(countdownRunnable);
        }
    }
}