package com.example.experivent.ui.penyelenggara;

import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.experivent.R;
import com.example.experivent.adapter.EventPenyelenggaraAdapter;
import com.example.experivent.databinding.ActivityDashboardPenyelenggaraBinding;
import com.example.experivent.model.Event;
import com.example.experivent.ui.admin.AdminFragment;
import com.example.experivent.ui.admin.DashboardAdminActivity;
import com.example.experivent.ui.auth.AuthActivity;
import com.example.experivent.ui.auth.LoginActivity;
import com.example.experivent.util.Konstanta;
import com.google.android.material.tabs.TabLayout;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class DashboardPenyelenggaraActivity extends AppCompatActivity {

    private ActivityDashboardPenyelenggaraBinding binding;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private EventPenyelenggaraAdapter adapter;
    private final List<Event> semuaEvent  = new ArrayList<>();
    private final List<Event> tampilEvent = new ArrayList<>();
    private String filterAktif    = "semua";
    private boolean isFragmentMode = false;
    private boolean isAdmin        = false; // ← tambah field ini

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDashboardPenyelenggaraBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        db    = FirebaseFirestore.getInstance();

        setSupportActionBar(binding.toolbar);

        setupRecyclerView();
        setupTabFilter();
        setupBottomNav();
        muatNamaPengguna(); // cek isAdmin di sini
        muatEvent();

        binding.fabTambahEvent.setOnClickListener(v ->
                startActivity(new Intent(this, TambahEventActivity.class)));

        binding.swipeRefresh.setOnRefreshListener(this::muatEvent);

        binding.imgProfil.setOnClickListener(v ->
                binding.bottomNav.setSelectedItemId(R.id.nav_profil));
    }

    // ── Bottom Nav ────────────────────────────────────────────────
    private void setupBottomNav() {
        binding.bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_beranda) {
                tampilkanBeranda();
            } else if (id == R.id.nav_notifikasi) {
                tampilkanFragment(new NotifikasiPenyelenggaraFragment());
            } else if (id == R.id.nav_profil) {
                tampilkanFragment(new ProfilPenyelenggaraFragment());
            } else if (id == R.id.nav_laporan) {
                tampilkanFragment(new LaporanPenyelenggaraFragment());
            } else if (id == R.id.nav_admin) {
                tampilkanFragment(new AdminFragment()); // ← ganti ini
                return true;
            }
            return true;
        });
        binding.bottomNav.setSelectedItemId(R.id.nav_beranda);
    }

    private void tampilkanFragment(Fragment fragment) {
        isFragmentMode = true;
        binding.layoutBeranda.setVisibility(View.GONE);
        binding.fabTambahEvent.setVisibility(View.GONE);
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
        binding.fabTambahEvent.setVisibility(View.VISIBLE);
    }

    @Override
    public void onBackPressed() {
        if (isFragmentMode) {
            binding.bottomNav.setSelectedItemId(R.id.nav_beranda);
        } else {
            super.onBackPressed();
        }
    }

    // ── Muat nama + cek isAdmin ───────────────────────────────────
    private void muatNamaPengguna() {
        if (mAuth.getCurrentUser() == null) return;
        db.collection(Konstanta.COL_USERS)
                .document(mAuth.getCurrentUser().getUid()).get()
                .addOnSuccessListener(doc -> {
                    String nama = doc.getString("nama");
                    if (nama != null) binding.tvHalo.setText("Halo, " + nama + "!");

                    // Cek apakah email login adalah admin
                    String emailLogin = mAuth.getCurrentUser().getEmail();
                    isAdmin = Konstanta.EMAIL_ADMIN.equals(emailLogin);

                    if (isAdmin) {
                        binding.bottomNav.getMenu()
                                .findItem(R.id.nav_admin)
                                .setVisible(true);
                        binding.tvTotalEvent.setText("✦ Botanicology Admin");
                    } else {
                        binding.bottomNav.getMenu()
                                .findItem(R.id.nav_admin)
                                .setVisible(false);
                    }
                });
    }

    // ── RecyclerView & Swipe ──────────────────────────────────────
    private void setupRecyclerView() {
        adapter = new EventPenyelenggaraAdapter(this, tampilEvent);
        binding.rvEvent.setLayoutManager(new LinearLayoutManager(this));
        binding.rvEvent.setAdapter(adapter);
        adapter.setOnItemClickListener(event -> {
            Intent intent = new Intent(this, DetailEventPenyelenggaraActivity.class);
            intent.putExtra(Konstanta.KEY_EVENT_ID, event.getEventId());
            startActivity(intent);
        });
        setupSwipeHapus();
    }

    private void setupSwipeHapus() {
        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {
            @Override
            public void onChildDraw(Canvas c, RecyclerView rv,
                                    RecyclerView.ViewHolder vh, float dX, float dY,
                                    int actionState, boolean isActive) {
                View item = vh.itemView;
                Paint paint = new Paint();
                paint.setColor(Color.parseColor("#E53935"));
                c.drawRect(item.getRight() + dX, item.getTop(),
                        item.getRight(), item.getBottom(), paint);
                Drawable icon = ContextCompat.getDrawable(
                        DashboardPenyelenggaraActivity.this, R.drawable.ic_delete_white);
                if (icon != null) {
                    int margin  = (item.getHeight() - icon.getIntrinsicHeight()) / 2;
                    int iconTop = item.getTop() + margin;
                    int iconBottom = item.getBottom() - margin;
                    int iconRight  = item.getRight() - 24;
                    int iconLeft   = iconRight - icon.getIntrinsicWidth();
                    icon.setBounds(iconLeft, iconTop, iconRight, iconBottom);
                    icon.draw(c);
                }
                super.onChildDraw(c, rv, vh, dX, dY, actionState, isActive);
            }

            @Override
            public boolean onMove(RecyclerView rv, RecyclerView.ViewHolder a,
                                  RecyclerView.ViewHolder b) { return false; }

            @Override
            public void onSwiped(RecyclerView.ViewHolder vh, int dir) {
                int pos = vh.getAdapterPosition();
                Event ev = tampilEvent.get(pos);
                new AlertDialog.Builder(DashboardPenyelenggaraActivity.this)
                        .setTitle("Hapus Event")
                        .setMessage("Hapus \"" + ev.getNamaEvent()
                                + "\"?\nTindakan ini tidak dapat dibatalkan.")
                        .setPositiveButton("Hapus", (d, w) -> hapusEvent(ev, pos))
                        .setNegativeButton("Batal", (d, w) -> adapter.notifyItemChanged(pos))
                        .setOnCancelListener(d -> adapter.notifyItemChanged(pos))
                        .show();
            }
        }).attachToRecyclerView(binding.rvEvent);
    }

    private void hapusEvent(Event ev, int pos) {
        db.collection(Konstanta.COL_EVENTS).document(ev.getEventId()).delete()
                .addOnSuccessListener(unused -> {
                    semuaEvent.remove(ev);
                    tampilEvent.remove(pos);
                    adapter.notifyItemRemoved(pos);
                    Toast.makeText(this, "Event dihapus", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    adapter.notifyItemChanged(pos);
                    Toast.makeText(this, "Gagal menghapus: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }

    // ── Tab Filter ────────────────────────────────────────────────
    private void setupTabFilter() {
        binding.tabFilter.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                switch (tab.getPosition()) {
                    case 1:  filterAktif = Konstanta.EVENT_BERLANGSUNG; break;
                    case 2:  filterAktif = Konstanta.EVENT_UPCOMING;    break;
                    case 3:  filterAktif = Konstanta.EVENT_BERAKHIR;    break;
                    default: filterAktif = "semua";
                }
                terapkanFilter();
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    // ── Muat Event ────────────────────────────────────────────────
    private void muatEvent() {
        if (mAuth.getCurrentUser() == null) return;
        String uid = mAuth.getCurrentUser().getUid();
        binding.swipeRefresh.setRefreshing(true);
        semuaEvent.clear();
        db.collection(Konstanta.COL_EVENTS)
                .whereEqualTo("penyelenggaraUid", uid)
                .orderBy("tanggalMulai", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(snap -> {
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        Event ev = doc.toObject(Event.class);
                        if (ev != null) { ev.setEventId(doc.getId()); semuaEvent.add(ev); }
                    }
                    terapkanFilter();
                    binding.swipeRefresh.setRefreshing(false);
                })
                .addOnFailureListener(err -> binding.swipeRefresh.setRefreshing(false));
    }

    private void terapkanFilter() {
        tampilEvent.clear();
        for (Event ev : semuaEvent) {
            if (filterAktif.equals("semua") || ev.getStatus().equals(filterAktif))
                tampilEvent.add(ev);
        }
        tampilEvent.sort((a, b) -> {
            int oa = urutan(a.getStatus()), ob = urutan(b.getStatus());
            return oa != ob ? Integer.compare(oa, ob)
                    : Long.compare(a.getTanggalMulai(), b.getTanggalMulai());
        });
        adapter.notifyDataSetChanged();
        boolean kosong = tampilEvent.isEmpty();
        binding.layoutEmpty.setVisibility(kosong ? View.VISIBLE : View.GONE);
        binding.rvEvent.setVisibility(kosong ? View.GONE : View.VISIBLE);

        // Update counter total event
        if (!isAdmin) {
            binding.tvTotalEvent.setText(semuaEvent.size() + " event dibuat");
        }
    }

    private int urutan(String s) {
        if (Konstanta.EVENT_BERLANGSUNG.equals(s)) return 0;
        if (Konstanta.EVENT_UPCOMING.equals(s))    return 1;
        return 2;
    }

    // ── Options Menu (Logout) ─────────────────────────────────────
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_toolbar_penyelenggara, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_logout) {
            new AlertDialog.Builder(this)
                    .setTitle("Logout").setMessage("Yakin ingin keluar?")
                    .setPositiveButton("Logout", (d, w) -> {
                        FirebaseAuth.getInstance().signOut();
                        getSharedPreferences(Konstanta.PREF_NAME, MODE_PRIVATE)
                                .edit().clear().apply();
                        Intent i = new Intent(this, AuthActivity.class);
                        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                                | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(i);
                    })
                    .setNegativeButton("Batal", null).show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!isFragmentMode) muatEvent();
    }
}