package com.example.experivent.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.experivent.R;
import com.example.experivent.adapter.EventAdminAdapter;
import com.example.experivent.databinding.FragmentAdminBinding;
import com.example.experivent.model.Event;
import com.example.experivent.util.Konstanta;
import com.google.android.material.tabs.TabLayout;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class AdminFragment extends Fragment {

    private FragmentAdminBinding binding;
    private FirebaseFirestore db;
    private EventAdminAdapter adapter;
    private final List<Event> semuaEvent  = new ArrayList<>();
    private final List<Event> tampilEvent = new ArrayList<>();
    private String filterTab = Konstanta.EVENT_MENUNGGU_REVIEW;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAdminBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = FirebaseFirestore.getInstance();
        setupTab();
        setupRecyclerView();
        muatSemuaEvent();
        binding.swipeRefresh.setOnRefreshListener(this::muatSemuaEvent);
    }

    private void setupTab() {
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("Menunggu"));
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("Disetujui"));
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("Ditolak"));
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("Semua"));
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("📊 Laporan")); // ← tambah ini

        binding.tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) {
                switch (tab.getPosition()) {
                    case 0: filterTab = Konstanta.EVENT_MENUNGGU_REVIEW; break;
                    case 1: filterTab = Konstanta.EVENT_DISETUJUI_ADMIN; break;
                    case 2: filterTab = Konstanta.EVENT_DITOLAK_ADMIN;   break;
                    case 3: filterTab = "semua"; break;
                    case 4: // Laporan
                        tampilkanLaporan();
                        return;
                }
                sembunyikanLaporan();
                terapkanFilter();
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void tampilkanLaporan() {
        binding.swipeRefresh.setVisibility(View.GONE);
        binding.layoutEmpty.setVisibility(View.GONE);
        // Tampilkan LaporanAdminFragment di dalam container admin
        getChildFragmentManager()
                .beginTransaction()
                .replace(R.id.containerLaporan, new LaporanAdminFragment())
                .commit();
        binding.containerLaporan.setVisibility(View.VISIBLE);
    }

    private void sembunyikanLaporan() {
        binding.containerLaporan.setVisibility(View.GONE);
        binding.swipeRefresh.setVisibility(View.VISIBLE);
    }

    private void setupRecyclerView() {
        adapter = new EventAdminAdapter(requireContext(), tampilEvent);
        binding.rvEvent.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvEvent.setAdapter(adapter);
        adapter.setOnItemClickListener(event -> {
            Intent intent = new Intent(requireContext(), DetailEventAdminActivity.class);
            intent.putExtra(Konstanta.KEY_EVENT_ID, event.getEventId());
            startActivity(intent);
        });
    }

    private void muatSemuaEvent() {
        if (binding == null) return;
        binding.swipeRefresh.setRefreshing(true);
        db.collection(Konstanta.COL_EVENTS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(snap -> {
                    if (binding == null) return;
                    semuaEvent.clear();
                    int pending = 0, disetujui = 0, ditolak = 0;
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        Event e = doc.toObject(Event.class);
                        if (e != null) {
                            e.setEventId(doc.getId());
                            semuaEvent.add(e);
                            String s = e.getStatusAdmin();
                            if (Konstanta.EVENT_MENUNGGU_REVIEW.equals(s))  pending++;
                            else if (Konstanta.EVENT_DISETUJUI_ADMIN.equals(s)) disetujui++;
                            else if (Konstanta.EVENT_DITOLAK_ADMIN.equals(s))   ditolak++;
                            else pending++; // null dianggap menunggu
                        }
                    }
                    binding.tvJumlahPending.setText(String.valueOf(pending));
                    binding.tvJumlahDisetujui.setText(String.valueOf(disetujui));
                    binding.tvJumlahDitolak.setText(String.valueOf(ditolak));
                    terapkanFilter();
                    binding.swipeRefresh.setRefreshing(false);
                })
                .addOnFailureListener(e -> {
                    if (binding != null) binding.swipeRefresh.setRefreshing(false);
                });
    }

    private void terapkanFilter() {
        if (binding == null) return;
        tampilEvent.clear();
        for (Event e : semuaEvent) {
            String s = e.getStatusAdmin();
            if ("semua".equals(filterTab)) {
                tampilEvent.add(e);
            } else if (filterTab.equals(s)) {
                tampilEvent.add(e);
            } else if (s == null && Konstanta.EVENT_MENUNGGU_REVIEW.equals(filterTab)) {
                tampilEvent.add(e);
            }
        }
        adapter.notifyDataSetChanged();
        boolean kosong = tampilEvent.isEmpty();
        binding.layoutEmpty.setVisibility(kosong ? View.VISIBLE : View.GONE);
        binding.rvEvent.setVisibility(kosong ? View.GONE : View.VISIBLE);
    }

    @Override
    public void onResume() {
        super.onResume();
        muatSemuaEvent();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}