package com.example.experivent.ui.peserta;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.experivent.adapter.TiketAdapter;
import com.example.experivent.databinding.ActivityTiketQrBinding;
import com.example.experivent.model.Registrasi;
import com.example.experivent.util.Konstanta;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class TiketQrFragment extends Fragment {

    // Pakai binding yang sama dengan activity — tidak perlu buat layout baru
    private ActivityTiketQrBinding binding;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private TiketAdapter adapter;
    private final List<Registrasi> listRegistrasi = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = ActivityTiketQrBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        db    = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        // Sembunyikan toolbar — sudah ada header di Dashboard
        if (binding.toolbar != null) binding.toolbar.setVisibility(View.GONE);

        adapter = new TiketAdapter(requireContext(), listRegistrasi);
        binding.rvTiket.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvTiket.setAdapter(adapter);

        muatTiket();
    }

    private void muatTiket() {
        if (binding == null || mAuth.getCurrentUser() == null) return;
        String uid = mAuth.getCurrentUser().getUid();

        db.collection(Konstanta.COL_REGISTRASI)
                .whereEqualTo("pesertaUid", uid)
                .orderBy("tanggalDaftar", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(snap -> {
                    if (binding == null) return;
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
    public void onResume() {
        super.onResume();
        muatTiket();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}