package com.example.experivent.ui.peserta;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.experivent.adapter.HistoryAdapter;
import com.example.experivent.databinding.ActivityHistoryEventBinding;
import com.example.experivent.model.Event;
import com.example.experivent.model.Registrasi;
import com.example.experivent.util.Konstanta;
import com.google.android.material.tabs.TabLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HistoryEventFragment extends Fragment {

    private ActivityHistoryEventBinding binding;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private HistoryAdapter adapter;

    private final List<Registrasi> semuaRegistrasi  = new ArrayList<>();
    private final List<Registrasi> tampilRegistrasi = new ArrayList<>();
    private final Map<String, String> statusEventMap = new HashMap<>();
    private String filterAktif = "semua";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = ActivityHistoryEventBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        db    = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        // Sembunyikan toolbar
        if (binding.toolbar != null) binding.toolbar.setVisibility(View.GONE);

        adapter = new HistoryAdapter(requireContext(), tampilRegistrasi, statusEventMap);
        binding.rvHistory.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvHistory.setAdapter(adapter);

        setupTab();
        muatHistory();
    }

    private void setupTab() {
        binding.tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                switch (tab.getPosition()) {
                    case 1: filterAktif = Konstanta.EVENT_UPCOMING;    break;
                    case 2: filterAktif = Konstanta.EVENT_BERLANGSUNG; break;
                    case 3: filterAktif = Konstanta.EVENT_BERAKHIR;    break;
                    default: filterAktif = "semua";
                }
                terapkanFilter();
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void muatHistory() {
        if (binding == null || mAuth.getCurrentUser() == null) return;
        String uid = mAuth.getCurrentUser().getUid();

        db.collection(Konstanta.COL_REGISTRASI)
                .whereEqualTo("pesertaUid", uid)
                .orderBy("tanggalDaftar", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(snap -> {
                    if (binding == null) return;
                    semuaRegistrasi.clear();
                    List<String> eventIds = new ArrayList<>();

                    for (com.google.firebase.firestore.DocumentSnapshot doc : snap.getDocuments()) {
                        Registrasi r = doc.toObject(Registrasi.class);
                        if (r != null) {
                            r.setRegistrasiId(doc.getId());
                            semuaRegistrasi.add(r);
                            if (!eventIds.contains(r.getEventId())) eventIds.add(r.getEventId());
                        }
                    }
                    muatStatusEvent(eventIds);
                });
    }

    private void muatStatusEvent(List<String> eventIds) {
        if (eventIds.isEmpty()) { terapkanFilter(); return; }

        int total = eventIds.size();
        int[] loaded = {0};
        int batches = (int) Math.ceil(total / 10.0);

        for (int i = 0; i < total; i += 10) {
            List<String> batch = eventIds.subList(i, Math.min(i + 10, total));
            db.collection(Konstanta.COL_EVENTS)
                    .whereIn("__name__", batch)
                    .get()
                    .addOnSuccessListener(snap -> {
                        if (binding == null) return;
                        for (com.google.firebase.firestore.DocumentSnapshot doc
                                : snap.getDocuments()) {
                            Event e = doc.toObject(Event.class);
                            if (e != null) statusEventMap.put(doc.getId(), e.getStatus());
                        }
                        loaded[0]++;
                        if (loaded[0] >= batches) terapkanFilter();
                    });
        }
    }

    private void terapkanFilter() {
        if (binding == null) return;
        tampilRegistrasi.clear();
        for (Registrasi r : semuaRegistrasi) {
            if ("semua".equals(filterAktif)) {
                tampilRegistrasi.add(r);
            } else {
                String statusEvent = statusEventMap.get(r.getEventId());
                if (filterAktif.equals(statusEvent)) tampilRegistrasi.add(r);
            }
        }
        adapter.notifyDataSetChanged();
        boolean kosong = tampilRegistrasi.isEmpty();
        binding.layoutEmpty.setVisibility(kosong ? View.VISIBLE : View.GONE);
        binding.rvHistory.setVisibility(kosong ? View.GONE : View.VISIBLE);
    }

    @Override
    public void onResume() {
        super.onResume();
        muatHistory();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}