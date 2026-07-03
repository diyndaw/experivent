package com.example.experivent.ui.peserta;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.experivent.R;
import com.example.experivent.databinding.ActivityRatingUlasanBinding;
import com.example.experivent.model.Rating;
import com.example.experivent.util.Konstanta;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Transaction;

public class RatingUlasanActivity extends AppCompatActivity {

    private ActivityRatingUlasanBinding binding;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private String eventId, registrasiId;
    private int bintangDipilih = 0;

    private final String[] labelBintang = {
            "Tap bintang untuk memberi rating",
            "😞 Sangat Buruk",
            "😐 Kurang Memuaskan",
            "🙂 Cukup Baik",
            "😊 Bagus!",
            "🤩 Luar Biasa!"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityRatingUlasanBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        eventId = getIntent().getStringExtra(Konstanta.KEY_EVENT_ID);
        registrasiId = getIntent().getStringExtra(Konstanta.KEY_REGISTRASI_ID);

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null)
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        binding.toolbar.setNavigationOnClickListener(v -> finish());

        muatNamaEvent();
        setupBintang();

        binding.btnKirimRating.setOnClickListener(v -> kirimRating());
    }

    private void muatNamaEvent() {
        if (eventId == null) return;

        db.collection(Konstanta.COL_EVENTS)
                .document(eventId)
                .get()
                .addOnSuccessListener(doc -> {
                    String nama = doc.getString("namaEvent");
                    if (nama != null) {
                        binding.tvNamaEvent.setText(nama);
                    }
                });
    }

    private void setupBintang() {

        TextView[] stars = {
                binding.star1,
                binding.star2,
                binding.star3,
                binding.star4,
                binding.star5
        };

        for (int i = 0; i < stars.length; i++) {
            final int nilai = i + 1;

            stars[i].setOnClickListener(v -> {
                bintangDipilih = nilai;
                updateTampilanBintang(stars, nilai);
            });
        }
    }

    private void updateTampilanBintang(TextView[] stars, int nilai) {

        for (int i = 0; i < stars.length; i++) {
            if (i < nilai) {
                stars[i].setText("★");
                stars[i].setTextColor(getColor(R.color.star_aktif));
            } else {
                stars[i].setText("☆");
                stars[i].setTextColor(getColor(R.color.star_mati));
            }
        }

        binding.tvLabelBintang.setText(labelBintang[nilai]);
        binding.tvLabelBintang.setTextColor(getColor(R.color.text_primary));
    }

    private void kirimRating() {
        if (bintangDipilih == 0) {
            Toast.makeText(this, "Pilih rating bintang terlebih dahulu", Toast.LENGTH_SHORT).show();
            return;
        }
        if (mAuth.getCurrentUser() == null) return;

        String uid    = mAuth.getCurrentUser().getUid();
        String ulasan = binding.etUlasan.getText().toString().trim();

        binding.btnKirimRating.setEnabled(false);
        binding.btnKirimRating.setText("Mengirim...");

        db.collection(Konstanta.COL_USERS).document(uid).get()
                .addOnSuccessListener(userDoc -> {
                    String nama = userDoc.getString("nama");
                    Rating rating = new Rating(
                            eventId, uid,
                            nama != null ? nama : "Peserta",
                            bintangDipilih, ulasan
                    );

                    db.runTransaction((Transaction.Function<Void>) transaction -> {

                                // ── 1. SEMUA READ DULU ──
                                DocumentReference eventRef =
                                        db.collection(Konstanta.COL_EVENTS).document(eventId);
                                DocumentSnapshot eventSnap = transaction.get(eventRef);

                                // ── 2. BARU SEMUA WRITE ──

                                // Simpan rating baru
                                DocumentReference ratingRef =
                                        db.collection(Konstanta.COL_RATINGS).document();
                                rating.setRatingId(ratingRef.getId());
                                transaction.set(ratingRef, rating);

                                // Update rata-rata event
                                double rataLama = eventSnap.getDouble("ratingRataRata") != null
                                        ? eventSnap.getDouble("ratingRataRata") : 0;
                                long jmlLama = eventSnap.getLong("jumlahRating") != null
                                        ? eventSnap.getLong("jumlahRating") : 0;

                                long   jmlBaru  = jmlLama + 1;
                                double rataBaru = ((rataLama * jmlLama) + bintangDipilih) / jmlBaru;

                                transaction.update(eventRef,
                                        "jumlahRating", jmlBaru,
                                        "ratingRataRata", rataBaru);

                                // Tandai registrasi sudah rating
                                if (registrasiId != null) {
                                    DocumentReference regRef =
                                            db.collection(Konstanta.COL_REGISTRASI)
                                                    .document(registrasiId);
                                    transaction.update(regRef, "sudahRating", true);
                                }

                                return null;
                            })
                            .addOnSuccessListener(unused -> {
                                Toast.makeText(this,
                                        "Rating berhasil dikirim! Terima kasih 🙏",
                                        Toast.LENGTH_LONG).show();
                                finish();
                            })
                            .addOnFailureListener(err -> {
                                binding.btnKirimRating.setEnabled(true);
                                binding.btnKirimRating.setText("Kirim Rating");
                                Toast.makeText(this,
                                        "Gagal kirim rating: " + err.getMessage(),
                                        Toast.LENGTH_LONG).show();
                            });
                });
    }
}