package com.example.experivent.ui.peserta;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.experivent.adapter.TiketAdapter;
import com.example.experivent.databinding.ActivityTiketQrBinding;
import com.example.experivent.model.Registrasi;
import com.example.experivent.util.Konstanta;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class TiketQrActivity extends AppCompatActivity {

    private ActivityTiketQrBinding binding;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private TiketAdapter adapter;
    private final List<Registrasi> listRegistrasi = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityTiketQrBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db    = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        adapter = new TiketAdapter(this, listRegistrasi);
        binding.rvTiket.setLayoutManager(new LinearLayoutManager(this));
        binding.rvTiket.setAdapter(adapter);

        muatTiket();
    }

    private void muatTiket() {
        if (mAuth.getCurrentUser() == null) return;
        String uid = mAuth.getCurrentUser().getUid();

        db.collection(Konstanta.COL_REGISTRASI)
                .whereEqualTo("pesertaUid", uid)
                // Tampilkan semua status kecuali berakhir — termasuk menunggu agar user bisa cek status
                .orderBy("tanggalDaftar", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(snap -> {
                    listRegistrasi.clear();
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        Registrasi r = doc.toObject(Registrasi.class);
                        if (r != null) {
                            r.setRegistrasiId(doc.getId());
                            listRegistrasi.add(r);
                        }
                    }
                    adapter.notifyDataSetChanged();
                    boolean kosong = listRegistrasi.isEmpty();
                    binding.layoutEmpty.setVisibility(kosong ? View.VISIBLE : View.GONE);
                    binding.rvTiket.setVisibility(kosong ? View.GONE : View.VISIBLE);
                });
    }

    @Override
    protected void onResume() { super.onResume(); muatTiket(); }
}