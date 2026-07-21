package com.example.experivent.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.experivent.R;
import com.example.experivent.adapter.EventAdminAdapter;
import com.example.experivent.databinding.ActivityDashboardAdminBinding;
import com.example.experivent.model.Event;
import com.example.experivent.util.Konstanta;
import com.google.android.material.tabs.TabLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class DashboardAdminActivity extends AppCompatActivity {

    private ActivityDashboardAdminBinding binding;
    private FirebaseFirestore db;
    private EventAdminAdapter adapter;
    private final List<Event> semuaEvent  = new ArrayList<>();
    private final List<Event> tampilEvent = new ArrayList<>();
    private String filterTab = Konstanta.EVENT_MENUNGGU_REVIEW;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDashboardAdminBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db = FirebaseFirestore.getInstance();

        setSupportActionBar(binding.toolbar);
        // Tambah menu logout di toolbar
        binding.toolbar.inflateMenu(R.menu.menu_toolbar_penyelenggara);
        binding.toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_logout) {
                FirebaseAuth.getInstance().signOut();
                finish();
                return true;
            }
            return false;
        });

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

        binding.tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) {
                switch (tab.getPosition()) {
                    case 0: filterTab = Konstanta.EVENT_MENUNGGU_REVIEW;  break;
                    case 1: filterTab = Konstanta.EVENT_DISETUJUI_ADMIN;  break;
                    case 2: filterTab = Konstanta.EVENT_DITOLAK_ADMIN;    break;
                    case 3: filterTab = "semua"; break;
                }
                terapkanFilter();
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void setupRecyclerView() {
        adapter = new EventAdminAdapter(this, tampilEvent);
        binding.rvEvent.setLayoutManager(new LinearLayoutManager(this));
        binding.rvEvent.setAdapter(adapter);
        adapter.setOnItemClickListener(event -> {
            Intent intent = new Intent(this, DetailEventAdminActivity.class);
            intent.putExtra(Konstanta.KEY_EVENT_ID, event.getEventId());
            startActivity(intent);
        });
    }

    private void muatSemuaEvent() {
        binding.swipeRefresh.setRefreshing(true);
        db.collection(Konstanta.COL_EVENTS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(snap -> {
                    semuaEvent.clear();
                    int pending = 0, disetujui = 0, ditolak = 0;
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        Event e = doc.toObject(Event.class);
                        if (e != null) {
                            e.setEventId(doc.getId());
                            semuaEvent.add(e);
                            String s = e.getStatusAdmin();
                            if (Konstanta.EVENT_MENUNGGU_REVIEW.equals(s)) pending++;
                            else if (Konstanta.EVENT_DISETUJUI_ADMIN.equals(s)) disetujui++;
                            else if (Konstanta.EVENT_DITOLAK_ADMIN.equals(s)) ditolak++;
                        }
                    }
                    binding.tvJumlahPending.setText(String.valueOf(pending));
                    binding.tvJumlahDisetujui.setText(String.valueOf(disetujui));
                    binding.tvJumlahDitolak.setText(String.valueOf(ditolak));
                    terapkanFilter();
                    binding.swipeRefresh.setRefreshing(false);
                })
                .addOnFailureListener(e ->
                        binding.swipeRefresh.setRefreshing(false));
    }

    private void terapkanFilter() {
        tampilEvent.clear();
        for (Event e : semuaEvent) {
            if ("semua".equals(filterTab)) {
                tampilEvent.add(e);
            } else if (filterTab.equals(e.getStatusAdmin())) {
                tampilEvent.add(e);
            } else if (e.getStatusAdmin() == null
                    && Konstanta.EVENT_MENUNGGU_REVIEW.equals(filterTab)) {
                tampilEvent.add(e);
            }
        }
        adapter.notifyDataSetChanged();
        boolean kosong = tampilEvent.isEmpty();
        binding.layoutEmpty.setVisibility(kosong ? View.VISIBLE : View.GONE);
        binding.rvEvent.setVisibility(kosong ? View.GONE : View.VISIBLE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        muatSemuaEvent();
    }
}