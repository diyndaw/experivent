package com.example.experivent.ui.peserta;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.content.Intent;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.experivent.R;
import com.example.experivent.adapter.EventPesertaAdapter;
import com.example.experivent.databinding.ActivityDashboardPesertaBinding;
import com.example.experivent.model.Event;
import com.example.experivent.util.Helper;
import com.example.experivent.util.Konstanta;
import com.example.experivent.util.NotifikasiHelper;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class DashboardPesertaActivity extends AppCompatActivity {

    private ActivityDashboardPesertaBinding binding;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private EventPesertaAdapter adapter;
    private FusedLocationProviderClient locationClient;

    private final List<Event> semuaEvent  = new ArrayList<>();
    private final List<Event> tampilEvent = new ArrayList<>();

    private double userLat = 0, userLng = 0;
    private String filterAktif    = "semua";
    private String filterKategori = "semua";
    private String keyword        = "";
    private boolean isFragmentMode = false;

    private static final int REQ_LOCATION = 101;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDashboardPesertaBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db             = FirebaseFirestore.getInstance();
        mAuth          = FirebaseAuth.getInstance();
        locationClient = LocationServices.getFusedLocationProviderClient(this);

        setupRecyclerView();
        setupSearch();
        setupChipFilter();
        setupKategoriFilter();
        setupBottomNav();
        muatNamaPengguna();
        mintaIzinLokasi();
        muatEvent();

        binding.swipeRefresh.setOnRefreshListener(this::muatEvent);
        binding.imgProfil.setOnClickListener(v ->
                binding.bottomNav.setSelectedItemId(R.id.nav_profil));
    }

    // ── Bottom Nav — semua pakai Fragment, tidak ada startActivity ──
    private void setupBottomNav() {
        binding.bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_beranda) {
                tampilkanBeranda();
            } else if (id == R.id.nav_tiket) {
                tampilkanFragment(new TiketQrFragment());
            } else if (id == R.id.nav_history) {
                tampilkanFragment(new HistoryEventFragment());
            } else if (id == R.id.nav_notifikasi) {
                tampilkanFragment(new NotifikasiPesertaFragment());
            } else if (id == R.id.nav_profil) {
                tampilkanFragment(new ProfilPesertaFragment());
            }
            return true;
        });
        binding.bottomNav.setSelectedItemId(R.id.nav_beranda);
    }

    private void tampilkanFragment(Fragment fragment) {
        isFragmentMode = true;
        binding.layoutBeranda.setVisibility(View.GONE);
        binding.fragmentContainer.setVisibility(View.VISIBLE);
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }

    private void tampilkanBeranda() {
        isFragmentMode = false;
        binding.fragmentContainer.setVisibility(View.GONE);
        binding.layoutBeranda.setVisibility(View.VISIBLE);
    }

    @Override
    public void onBackPressed() {
        if (isFragmentMode) {
            // Back dari fragment → selalu kembali ke beranda
            binding.bottomNav.setSelectedItemId(R.id.nav_beranda);
        } else {
            super.onBackPressed();
        }
    }

    // ── Konten Beranda ────────────────────────────────────────────
    private void setupRecyclerView() {
        adapter = new EventPesertaAdapter(this, tampilEvent);
        binding.rvEvent.setLayoutManager(new LinearLayoutManager(this));
        binding.rvEvent.setAdapter(adapter);
        adapter.setOnItemClickListener(event -> {
            Intent intent = new Intent(this, DetailEventPesertaActivity.class);
            intent.putExtra(Konstanta.KEY_EVENT_ID, event.getEventId());
            startActivity(intent);
        });
    }

    private void setupSearch() {
        binding.etCari.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) {}
            @Override
            public void afterTextChanged(Editable s) {
                keyword = s.toString().trim().toLowerCase();
                terapkanFilter();
            }
        });
    }

    private void setupChipFilter() {
        binding.chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if      (id == R.id.chipSemua)           filterAktif = "semua";
            else if (id == R.id.chipTerdekat)        filterAktif = "terdekat";
            else if (id == R.id.chipGratis)          filterAktif = "gratis";
            else if (id == R.id.chipBerbayar)        filterAktif = "berbayar";
            else if (id == R.id.chipTerdekatTanggal) filterAktif = "tanggal";
            terapkanFilter();
        });
    }

    private void setupKategoriFilter() {
        com.google.android.material.chip.ChipGroup cgKategori = binding.chipGroupKategori;
        binding.chipKategoriSemua.setOnClickListener(v -> {
            filterKategori = "semua";
            terapkanFilter();
        });
        for (String kat : Konstanta.KATEGORI_LIST) {
            com.google.android.material.chip.Chip chip =
                    new com.google.android.material.chip.Chip(this);
            chip.setText(kat);
            chip.setCheckable(true);
            chip.setClickable(true);
            chip.setOnClickListener(v -> {
                filterKategori = kat;
                binding.chipKategoriSemua.setChecked(false);
                terapkanFilter();
            });
            cgKategori.addView(chip);
        }
        binding.chipKategoriSemua.setChecked(true);
    }

    private void muatNamaPengguna() {
        if (mAuth.getCurrentUser() == null) return;
        db.collection(Konstanta.COL_USERS)
                .document(mAuth.getCurrentUser().getUid()).get()
                .addOnSuccessListener(doc -> {
                    String nama = doc.getString("nama");
                    if (nama != null) binding.tvHalo.setText("Halo, " + nama + "! 👋");
                });
    }

    private void mintaIzinLokasi() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, REQ_LOCATION);
        } else {
            ambilLokasi();
        }
    }

    private void ambilLokasi() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) return;
        locationClient.getLastLocation().addOnSuccessListener(loc -> {
            if (loc != null) {
                userLat = loc.getLatitude();
                userLng = loc.getLongitude();
                adapter.setUserLocation(userLat, userLng);
                adapter.notifyDataSetChanged();
            }
        });
    }

    @Override
    public void onRequestPermissionsResult(int req, @NonNull String[] perms,
                                           @NonNull int[] results) {
        super.onRequestPermissionsResult(req, perms, results);
        if (req == REQ_LOCATION && results.length > 0
                && results[0] == PackageManager.PERMISSION_GRANTED) ambilLokasi();
    }

    private void muatEvent() {
        binding.swipeRefresh.setRefreshing(true);
        semuaEvent.clear();
        db.collection(Konstanta.COL_EVENTS)
                .whereEqualTo("statusAdmin", Konstanta.EVENT_DISETUJUI_ADMIN)
                .orderBy("tanggalMulai", Query.Direction.ASCENDING)
                .get()
                .addOnSuccessListener(snap -> {
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        Event e = doc.toObject(Event.class);
                        if (e != null) { e.setEventId(doc.getId()); semuaEvent.add(e); }
                    }
                    terapkanFilter();
                    binding.swipeRefresh.setRefreshing(false);
                })

                .addOnFailureListener(err -> {
                    binding.swipeRefresh.setRefreshing(false);
                    Toast.makeText(this, "Gagal memuat event", Toast.LENGTH_SHORT).show();
                });
    }

    private void terapkanFilter() {
        tampilEvent.clear();
        for (Event e : semuaEvent) {
            if (Konstanta.EVENT_BERAKHIR.equals(e.getStatus())) continue;
            if (!keyword.isEmpty()) {
                boolean cocok = e.getNamaEvent().toLowerCase().contains(keyword)
                        || (e.getLokasi() != null && e.getLokasi().toLowerCase().contains(keyword))
                        || (e.getKategori() != null && e.getKategori().toLowerCase().contains(keyword));
                if (!cocok) continue;
            }
            if ("gratis".equals(filterAktif)   && e.isBerbayar())  continue;
            if ("berbayar".equals(filterAktif) && !e.isBerbayar()) continue;
            if (!"semua".equals(filterKategori)) {
                if (e.getKategori() == null || !e.getKategori().equals(filterKategori)) continue;
            }
            tampilEvent.add(e);
        }
        if ("terdekat".equals(filterAktif) && userLat != 0) {
            tampilEvent.sort((a, b) -> Double.compare(
                    Helper.hitungJarak(userLat, userLng, a.getLatitude(), a.getLongitude()),
                    Helper.hitungJarak(userLat, userLng, b.getLatitude(), b.getLongitude())));
        } else if ("tanggal".equals(filterAktif)) {
            tampilEvent.sort((a, b) -> Long.compare(a.getTanggalMulai(), b.getTanggalMulai()));
        } else {
            tampilEvent.sort((a, b) -> {
                int oa = urutan(a.getStatus()), ob = urutan(b.getStatus());
                return oa != ob ? Integer.compare(oa, ob)
                        : Long.compare(a.getTanggalMulai(), b.getTanggalMulai());
            });
        }
        adapter.notifyDataSetChanged();
        boolean kosong = tampilEvent.isEmpty();
        binding.layoutEmpty.setVisibility(kosong ? View.VISIBLE : View.GONE);
        binding.rvEvent.setVisibility(kosong ? View.GONE : View.VISIBLE);
        binding.swipeRefresh.setVisibility(kosong ? View.GONE : View.VISIBLE);
    }

    private int urutan(String s) {
        if (Konstanta.EVENT_BERLANGSUNG.equals(s)) return 0;
        if (Konstanta.EVENT_UPCOMING.equals(s))    return 1;
        return 2;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!isFragmentMode) muatEvent();
        NotifikasiHelper.jadwalkanReminderH1(this);
    }
}