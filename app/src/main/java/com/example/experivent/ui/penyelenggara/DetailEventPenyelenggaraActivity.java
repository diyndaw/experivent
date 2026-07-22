package com.example.experivent.ui.penyelenggara;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.experivent.R;
import com.example.experivent.adapter.PesertaEventAdapter;
import com.example.experivent.databinding.ActivityDetailEventPenyelenggaraBinding;
import com.example.experivent.model.Event;
import com.example.experivent.model.Registrasi;
import com.example.experivent.util.ExportHelper;
import com.example.experivent.util.Helper;
import com.example.experivent.util.Konstanta;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.google.android.material.tabs.TabLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class DetailEventPenyelenggaraActivity extends AppCompatActivity {

    private ActivityDetailEventPenyelenggaraBinding binding;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private Event event;
    private String eventId;

    private final List<Registrasi> semuaReg = new ArrayList<>();
    private final List<Registrasi> tampilReg = new ArrayList<>();

    private PesertaEventAdapter pesertaAdapter;
    private String filterStatus = "semua";

    private View viewTabPeserta;
    private View viewTabStatistik;
    private View viewTabKeuangan;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityDetailEventPenyelenggaraBinding.inflate(
                getLayoutInflater()
        );

        setContentView(binding.getRoot());

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        eventId = getIntent().getStringExtra(
                Konstanta.KEY_EVENT_ID
        );

        setSupportActionBar(binding.toolbar);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        binding.toolbar.setNavigationOnClickListener(
                v -> finish()
        );

        inflateTabViews();

        muatEvent();

        binding.tabLayout.addOnTabSelectedListener(
                new TabLayout.OnTabSelectedListener() {

                    @Override
                    public void onTabSelected(TabLayout.Tab tab) {
                        tampilkanTab(tab.getPosition());
                    }

                    @Override
                    public void onTabUnselected(TabLayout.Tab tab) {
                    }

                    @Override
                    public void onTabReselected(TabLayout.Tab tab) {
                    }
                }
        );
    }

    private void inflateTabViews() {

        LayoutInflater inflater = LayoutInflater.from(this);

        viewTabPeserta = inflater.inflate(
                R.layout.fragment_tab_peserta,
                binding.frameContent,
                false
        );

        viewTabStatistik = inflater.inflate(
                R.layout.fragment_tab_statistik,
                binding.frameContent,
                false
        );

        viewTabKeuangan = inflater.inflate(
                R.layout.fragment_tab_keuangan,
                binding.frameContent,
                false
        );
    }

    private void tampilkanTab(int pos) {

        binding.frameContent.removeAllViews();

        switch (pos) {

            case 0:
                binding.frameContent.addView(viewTabPeserta);
                setupTabPeserta();
                break;

            case 1:
                binding.frameContent.addView(viewTabStatistik);
                setupTabStatistik();
                break;

            case 2:
                binding.frameContent.addView(viewTabKeuangan);
                setupTabKeuangan();
                break;

            case 3:
                bukaEditEvent();
                break;
        }
    }

    private void muatEvent() {

        if (eventId == null) {
            finish();
            return;
        }

        db.collection(Konstanta.COL_EVENTS)
                .document(eventId)
                .get()
                .addOnSuccessListener(doc -> {

                    event = doc.toObject(Event.class);

                    if (event == null) {
                        finish();
                        return;
                    }

                    event.setEventId(doc.getId());

                    tampilkanHeaderEvent();

                    tampilkanTab(0);

                    muatSemuaRegistrasi();

                    // Dialog penolakan event oleh admin
                    if (Konstanta.EVENT_DITOLAK_ADMIN.equals(
                            event.getStatusAdmin()
                    )
                            && event.getCatatanAdmin() != null
                            && !event.getCatatanAdmin().isEmpty()) {

                        new AlertDialog.Builder(this)
                                .setTitle("⚠️ Event Ditolak Admin")
                                .setMessage(
                                        "Alasan: "
                                                + event.getCatatanAdmin()
                                                + "\n\nSilakan edit event dan ajukan ulang."
                                )
                                .setPositiveButton(
                                        "Edit Event",
                                        (d, w) -> bukaEditEvent()
                                )
                                .setNegativeButton(
                                        "Nanti",
                                        null
                                )
                                .show();
                    }
                })
                .addOnFailureListener(e -> finish());
    }

    private void tampilkanHeaderEvent() {

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(
                    event.getNamaEvent()
            );
        }

        binding.tvNamaEvent.setText(
                event.getNamaEvent()
        );

        binding.tvTanggalLokasi.setText(
                Helper.formatTanggalPendek(
                        event.getTanggalMulai()
                )
                        + " · "
                        + event.getLokasi()
        );

        switch (event.getStatus()) {

            case Konstanta.EVENT_BERLANGSUNG:

                binding.tvStatusEvent.setText(
                        "● Berlangsung"
                );

                binding.tvStatusEvent.setBackgroundResource(
                        R.drawable.bg_badge_berlangsung
                );

                break;

            case Konstanta.EVENT_BERAKHIR:

                binding.tvStatusEvent.setText(
                        "Berakhir"
                );

                binding.tvStatusEvent.setBackgroundResource(
                        R.drawable.bg_badge_berakhir
                );

                break;

            default:

                binding.tvStatusEvent.setText(
                        "Upcoming"
                );

                binding.tvStatusEvent.setBackgroundResource(
                        R.drawable.bg_badge_upcoming
                );
        }

        if (event.getBannerUrl() != null
                && !event.getBannerUrl().isEmpty()) {

            Glide.with(this)
                    .load(event.getBannerUrl())
                    .into(binding.imgBanner);
        }
    }

    private void muatSemuaRegistrasi() {

        db.collection(Konstanta.COL_REGISTRASI)
                .whereEqualTo(
                        "eventId",
                        eventId
                )
                .orderBy(
                        "tanggalDaftar",
                        Query.Direction.ASCENDING
                )
                .get()
                .addOnSuccessListener(snap -> {

                    semuaReg.clear();

                    for (DocumentSnapshot doc : snap.getDocuments()) {

                        Registrasi r =
                                doc.toObject(
                                        Registrasi.class
                                );

                        if (r != null) {

                            r.setRegistrasiId(
                                    doc.getId()
                            );

                            semuaReg.add(r);
                        }
                    }

                    setupTabPeserta();

                    setupTabStatistik();

                    setupTabKeuangan();
                });
    }

    // ============================================================
    // TAB PESERTA
    // ============================================================

    private void setupTabPeserta() {

        if (viewTabPeserta.getParent() == null) {
            return;
        }

        RecyclerView rv =
                viewTabPeserta.findViewById(
                        R.id.rvPeserta
                );

        View layoutEmpty =
                viewTabPeserta.findViewById(
                        R.id.layoutEmpty
                );

        TextView tvDaftar =
                viewTabPeserta.findViewById(
                        R.id.tvTotalDaftar
                );

        TextView tvMenunggu =
                viewTabPeserta.findViewById(
                        R.id.tvTotalMenunggu
                );

        TextView tvHadir =
                viewTabPeserta.findViewById(
                        R.id.tvTotalHadir
                );

        View fabScan =
                viewTabPeserta.findViewById(
                        R.id.fabScan
                );

        int jmlMenunggu = 0;
        int jmlHadir = 0;

        for (Registrasi r : semuaReg) {

            if (Konstanta.STATUS_MENUNGGU.equals(
                    r.getStatus()
            )) {
                jmlMenunggu++;
            }

            if (Konstanta.STATUS_HADIR.equals(
                    r.getStatus()
            )) {
                jmlHadir++;
            }
        }

        tvDaftar.setText(
                String.valueOf(
                        semuaReg.size()
                )
        );

        tvMenunggu.setText(
                String.valueOf(
                        jmlMenunggu
                )
        );

        tvHadir.setText(
                String.valueOf(
                        jmlHadir
                )
        );

        fabScan.setVisibility(
                Konstanta.EVENT_BERLANGSUNG.equals(
                        event.getStatus()
                )
                        ? View.VISIBLE
                        : View.GONE
        );

        fabScan.setOnClickListener(v -> {

            Intent i = new Intent(
                    this,
                    ScanQrActivity.class
            );

            i.putExtra(
                    Konstanta.KEY_EVENT_ID,
                    eventId
            );

            startActivity(i);
        });

        viewTabPeserta.findViewById(
                R.id.btnExportPdf
        ).setOnClickListener(v -> {

            if (semuaReg.isEmpty()) {

                Toast.makeText(
                        this,
                        "Belum ada peserta untuk diekspor",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

            Toast.makeText(
                    this,
                    "Membuat PDF...",
                    Toast.LENGTH_SHORT
            ).show();

            new Thread(() ->

                    ExportHelper.exportPesertaPdf(
                            this,
                            event.getNamaEvent(),
                            semuaReg,
                            new ExportHelper.ExportCallback() {

                                @Override
                                public void onSuccess(
                                        android.net.Uri uri,
                                        String fileName
                                ) {

                                    runOnUiThread(() -> {

                                        Toast.makeText(
                                                DetailEventPenyelenggaraActivity.this,
                                                "PDF berhasil: "
                                                        + fileName,
                                                Toast.LENGTH_LONG
                                        ).show();

                                        ExportHelper.bukaFile(
                                                DetailEventPenyelenggaraActivity.this,
                                                uri,
                                                "application/pdf"
                                        );
                                    });
                                }

                                @Override
                                public void onError(
                                        String pesan
                                ) {

                                    runOnUiThread(() ->

                                            Toast.makeText(
                                                    DetailEventPenyelenggaraActivity.this,
                                                    "Gagal export: "
                                                            + pesan,
                                                    Toast.LENGTH_LONG
                                            ).show()
                                    );
                                }
                            }
                    )

            ).start();
        });

        // Filter peserta
        viewTabPeserta.findViewById(
                R.id.chipSemua
        ).setOnClickListener(v -> {

            filterStatus = "semua";

            terapkanFilter(
                    rv,
                    layoutEmpty
            );
        });

        viewTabPeserta.findViewById(
                R.id.chipMenunggu
        ).setOnClickListener(v -> {

            filterStatus =
                    Konstanta.STATUS_MENUNGGU;

            terapkanFilter(
                    rv,
                    layoutEmpty
            );
        });

        viewTabPeserta.findViewById(
                R.id.chipDisetujui
        ).setOnClickListener(v -> {

            filterStatus =
                    Konstanta.STATUS_DISETUJUI;

            terapkanFilter(
                    rv,
                    layoutEmpty
            );
        });

        viewTabPeserta.findViewById(
                R.id.chipHadir
        ).setOnClickListener(v -> {

            filterStatus =
                    Konstanta.STATUS_HADIR;

            terapkanFilter(
                    rv,
                    layoutEmpty
            );
        });

        pesertaAdapter =
                new PesertaEventAdapter(
                        this,
                        tampilReg
                );

        rv.setLayoutManager(
                new LinearLayoutManager(this)
        );

        rv.setAdapter(
                pesertaAdapter
        );

        pesertaAdapter.setOnApprovalListener(
                new PesertaEventAdapter.OnApprovalListener() {

                    @Override
                    public void onSetujui(
                            Registrasi reg,
                            int position
                    ) {

                        konfirmasiApproval(
                                reg,
                                position,
                                true
                        );
                    }

                    @Override
                    public void onTolak(
                            Registrasi reg,
                            int position
                    ) {

                        konfirmasiApproval(
                                reg,
                                position,
                                false
                        );
                    }

                    @Override
                    public void onLihatBukti(
                            Registrasi reg
                    ) {

                        lihatBuktiBayar(
                                reg
                        );
                    }
                }
        );

        terapkanFilter(
                rv,
                layoutEmpty
        );
    }

    private void terapkanFilter(
            RecyclerView rv,
            View layoutEmpty
    ) {

        tampilReg.clear();

        for (Registrasi r : semuaReg) {

            if ("semua".equals(
                    filterStatus
            )
                    || filterStatus.equals(
                    r.getStatus()
            )) {

                tampilReg.add(r);
            }
        }

        if (pesertaAdapter != null) {

            pesertaAdapter.notifyDataSetChanged();
        }

        boolean kosong =
                tampilReg.isEmpty();

        layoutEmpty.setVisibility(
                kosong
                        ? View.VISIBLE
                        : View.GONE
        );

        rv.setVisibility(
                kosong
                        ? View.GONE
                        : View.VISIBLE
        );
    }

    private void konfirmasiApproval(
            Registrasi reg,
            int position,
            boolean setujui
    ) {

        String infoRekening =
                reg.getNamaPemilikRekening() != null
                        && !reg.getNamaPemilikRekening().isEmpty()

                        ? "\nAtas nama: "
                        + reg.getNamaPemilikRekening()

                        : "";

        new AlertDialog.Builder(this)

                .setTitle(
                        setujui
                                ? "Setujui Pembayaran"
                                : "Tolak Pembayaran"
                )

                .setMessage(
                        (setujui
                                ? "Setujui"
                                : "Tolak")
                                + " pembayaran dari "
                                + reg.getNamaPeserta()
                                + "?"
                                + infoRekening
                )

                .setPositiveButton(
                        "Ya",
                        (d, w) ->
                                prosesApproval(
                                        reg,
                                        position,
                                        setujui
                                )
                )

                .setNegativeButton(
                        "Batal",
                        null
                )

                .show();
    }

    private void prosesApproval(
            Registrasi reg,
            int position,
            boolean setujui
    ) {

        String statusBaru =
                setujui
                        ? Konstanta.STATUS_DISETUJUI
                        : Konstanta.STATUS_DITOLAK;

        Map<String, Object> update =
                new HashMap<>();

        update.put(
                "status",
                statusBaru
        );

        update.put(
                "tanggalApproval",
                System.currentTimeMillis()
        );

        if (setujui) {

            update.put(
                    "qrToken",
                    UUID.randomUUID().toString()
            );
        }

        db.collection(
                        Konstanta.COL_REGISTRASI
                )
                .document(
                        reg.getRegistrasiId()
                )
                .update(
                        update
                )
                .addOnSuccessListener(unused -> {

                    reg.setStatus(
                            statusBaru
                    );

                    if (setujui) {

                        reg.setQrToken(
                                (String) update.get(
                                        "qrToken"
                                )
                        );
                    }

                    if (pesertaAdapter != null) {

                        pesertaAdapter.notifyItemChanged(
                                position
                        );
                    }

                    Toast.makeText(
                            this,
                            setujui
                                    ? "Pembayaran disetujui ✓"
                                    : "Pembayaran ditolak",
                            Toast.LENGTH_SHORT
                    ).show();

                    // Kirim notifikasi ke peserta
                    Helper.simpanNotifikasi(
                            db,
                            reg.getPesertaUid(),

                            setujui
                                    ? "Pembayaran Dikonfirmasi ✓"
                                    : "Pembayaran Belum Terverifikasi",

                            setujui

                                    ? "Pembayaranmu sudah terkonfirmasi! "
                                    + "Terima kasih sudah mendaftar di \""
                                    + event.getNamaEvent()
                                    + "\". Siapin diri kamu ya, "
                                    + "sampai jumpa di eventnya! 🎉"

                                    : "Mohon maaf, pembayaranmu untuk \""
                                    + event.getNamaEvent()
                                    + "\" belum terverifikasi. "
                                    + "Silahkan hubungi penyelenggara "
                                    + "untuk info lebih lanjut.",

                            setujui
                                    ? "pembayaran_disetujui"
                                    : "pembayaran_ditolak",

                            eventId
                    );

                    muatSemuaRegistrasi();
                })
                .addOnFailureListener(err ->

                        Toast.makeText(
                                this,
                                "Gagal update: "
                                        + err.getMessage(),
                                Toast.LENGTH_SHORT
                        ).show()
                );
    }

    private void lihatBuktiBayar(
            Registrasi reg
    ) {

        if (reg.getBuktiBayarUrl() == null
                || reg.getBuktiBayarUrl().isEmpty()) {

            return;
        }

        ImageView img =
                new ImageView(this);

        img.setLayoutParams(
                new android.view.ViewGroup.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        800
                )
        );

        img.setScaleType(
                ImageView.ScaleType.FIT_CENTER
        );

        Glide.with(this)
                .load(reg.getBuktiBayarUrl())
                .into(img);

        new AlertDialog.Builder(this)

                .setTitle(
                        "Bukti Transfer — "
                                + reg.getNamaPeserta()
                )

                .setView(
                        img
                )

                .setPositiveButton(
                        "Tutup",
                        null
                )

                .setNeutralButton(
                        "Setujui",
                        (d, w) -> {

                            int pos =
                                    tampilReg.indexOf(
                                            reg
                                    );

                            if (pos >= 0) {

                                prosesApproval(
                                        reg,
                                        pos,
                                        true
                                );
                            }
                        }
                )

                .setNegativeButton(
                        "Tolak",
                        (d, w) -> {

                            int pos =
                                    tampilReg.indexOf(
                                            reg
                                    );

                            if (pos >= 0) {

                                prosesApproval(
                                        reg,
                                        pos,
                                        false
                                );
                            }
                        }
                )

                .show();
    }

    // ============================================================
    // TAB STATISTIK
    // ============================================================

    private void setupTabStatistik() {

        if (viewTabStatistik.getParent() == null
                || event == null) {

            return;
        }

        int totalDaftar =
                semuaReg.size();

        int totalHadir =
                (int) semuaReg.stream()
                        .filter(r ->
                                Konstanta.STATUS_HADIR.equals(
                                        r.getStatus()
                                )
                        )
                        .count();

        int persen =
                totalDaftar > 0
                        ? totalHadir * 100 / totalDaftar
                        : 0;

        ((TextView) viewTabStatistik.findViewById(
                R.id.tvAngkaDaftar
        )).setText(
                String.valueOf(
                        totalDaftar
                )
        );

        ((TextView) viewTabStatistik.findViewById(
                R.id.tvAngkaHadir
        )).setText(
                String.valueOf(
                        totalHadir
                )
        );

        ((TextView) viewTabStatistik.findViewById(
                R.id.tvAngkaKehadiran
        )).setText(
                persen + "%"
        );

        ((TextView) viewTabStatistik.findViewById(
                R.id.tvJumlahUlasan
        )).setText(
                event.getJumlahRating()
                        + " ulasan"
        );

        ((TextView) viewTabStatistik.findViewById(
                R.id.tvRatingBesar
        )).setText(
                event.getJumlahRating() > 0

                        ? String.format(
                        "⭐ %.1f",
                        event.getRatingRataRata()
                )

                        : "⭐ -"
        );

        BarChart chart =
                viewTabStatistik.findViewById(
                        R.id.barChart
                );

        List<BarEntry> entries =
                new ArrayList<>();

        entries.add(
                new BarEntry(
                        0,
                        totalDaftar
                )
        );

        entries.add(
                new BarEntry(
                        1,
                        totalHadir
                )
        );

        entries.add(
                new BarEntry(
                        2,
                        totalDaftar - totalHadir
                )
        );

        BarDataSet dataSet =
                new BarDataSet(
                        entries,
                        ""
                );

        dataSet.setColors(
                getColor(
                        R.color.primary
                ),

                getColor(
                        R.color.status_berlangsung
                ),

                getColor(
                        R.color.status_berakhir
                )
        );

        dataSet.setDrawValues(
                true
        );

        BarData data =
                new BarData(
                        dataSet
                );

        data.setBarWidth(
                0.5f
        );

        chart.setData(
                data
        );

        chart.getDescription()
                .setEnabled(
                        false
                );

        chart.getLegend()
                .setEnabled(
                        false
                );

        chart.getAxisRight()
                .setEnabled(
                        false
                );

        chart.getAxisLeft()
                .setGranularity(
                        1f
                );

        chart.getXAxis()
                .setPosition(
                        XAxis.XAxisPosition.BOTTOM
                );

        chart.getXAxis()
                .setValueFormatter(
                        new com.github.mikephil.charting.formatter.IndexAxisValueFormatter(
                                new String[]{
                                        "Daftar",
                                        "Hadir",
                                        "Tidak Hadir"
                                }
                        )
                );

        chart.getXAxis()
                .setGranularity(
                        1f
                );

        chart.animateY(
                600
        );

        chart.invalidate();
    }

    // ============================================================
    // TAB KEUANGAN
    // ============================================================

    private void setupTabKeuangan() {

        if (viewTabKeuangan.getParent() == null) {
            return;
        }

        List<Registrasi> disetujui =
                new ArrayList<>();

        long total = 0;

        for (Registrasi r : semuaReg) {

            if (r.isBerbayar()
                    && (
                    Konstanta.STATUS_DISETUJUI.equals(
                            r.getStatus()
                    )

                            || Konstanta.STATUS_HADIR.equals(
                            r.getStatus()
                    )
            )
            ) {

                disetujui.add(
                        r
                );

                total += r.getJumlahBayar();
            }
        }

        ((TextView) viewTabKeuangan.findViewById(
                R.id.tvTotalPemasukan
        )).setText(
                Helper.formatRupiah(
                        total
                )
        );

        ((TextView) viewTabKeuangan.findViewById(
                R.id.tvJumlahTransaksi
        )).setText(
                disetujui.size()
                        + " transaksi berhasil"
        );

        RecyclerView rv =
                viewTabKeuangan.findViewById(
                        R.id.rvTransaksi
                );

        View layoutEmpty =
                viewTabKeuangan.findViewById(
                        R.id.layoutEmptyKeuangan
                );

        rv.setLayoutManager(
                new LinearLayoutManager(
                        this
                )
        );

        rv.setAdapter(
                new RecyclerView.Adapter<RecyclerView.ViewHolder>() {

                    @Override
                    @androidx.annotation.NonNull
                    public RecyclerView.ViewHolder onCreateViewHolder(
                            @androidx.annotation.NonNull
                            android.view.ViewGroup p,
                            int t
                    ) {

                        View v =
                                LayoutInflater.from(
                                        p.getContext()
                                ).inflate(
                                        R.layout.item_transaksi,
                                        p,
                                        false
                                );

                        return new RecyclerView.ViewHolder(
                                v
                        ) {
                        };
                    }

                    @Override
                    public void onBindViewHolder(
                            @androidx.annotation.NonNull
                            RecyclerView.ViewHolder h,
                            int pos
                    ) {

                        Registrasi r =
                                disetujui.get(
                                        pos
                                );

                        ((TextView) h.itemView.findViewById(
                                R.id.tvNamaPeserta
                        )).setText(
                                r.getNamaPeserta()
                        );

                        ((TextView) h.itemView.findViewById(
                                R.id.tvTanggalBayar
                        )).setText(
                                Helper.formatTanggalWaktu(
                                        r.getTanggalApproval()
                                )
                        );

                        ((TextView) h.itemView.findViewById(
                                R.id.tvJumlah
                        )).setText(
                                Helper.formatRupiah(
                                        r.getJumlahBayar()
                                )
                        );
                    }

                    @Override
                    public int getItemCount() {

                        return disetujui.size();
                    }
                }
        );

        boolean kosong =
                disetujui.isEmpty();

        layoutEmpty.setVisibility(
                kosong
                        ? View.VISIBLE
                        : View.GONE
        );

        rv.setVisibility(
                kosong
                        ? View.GONE
                        : View.VISIBLE
        );

        long finalTotal =
                total;

        List<Registrasi> finalDisetujui =
                disetujui;

        viewTabKeuangan.findViewById(
                R.id.btnExportExcel
        ).setOnClickListener(v -> {

            if (finalDisetujui.isEmpty()) {

                Toast.makeText(
                        this,
                        "Belum ada transaksi untuk diekspor",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

            Toast.makeText(
                    this,
                    "Membuat Excel...",
                    Toast.LENGTH_SHORT
            ).show();

            new Thread(() ->

                    ExportHelper.exportKeuanganExcel(
                            this,
                            event.getNamaEvent(),
                            finalDisetujui,
                            finalTotal,
                            new ExportHelper.ExportCallback() {

                                @Override
                                public void onSuccess(
                                        android.net.Uri uri,
                                        String fileName
                                ) {

                                    runOnUiThread(() -> {

                                        Toast.makeText(
                                                DetailEventPenyelenggaraActivity.this,
                                                "Excel berhasil: "
                                                        + fileName,
                                                Toast.LENGTH_LONG
                                        ).show();

                                        ExportHelper.bukaFile(
                                                DetailEventPenyelenggaraActivity.this,
                                                uri,
                                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                                        );
                                    });
                                }

                                @Override
                                public void onError(
                                        String pesan
                                ) {

                                    runOnUiThread(() ->

                                            Toast.makeText(
                                                    DetailEventPenyelenggaraActivity.this,
                                                    "Gagal export: "
                                                            + pesan,
                                                    Toast.LENGTH_LONG
                                            ).show()
                                    );
                                }
                            }
                    )

            ).start();
        });
    }

    private void bukaEditEvent() {

        binding.tabLayout.selectTab(
                binding.tabLayout.getTabAt(
                        0
                )
        );

        Intent intent =
                new Intent(
                        this,
                        TambahEventActivity.class
                );

        intent.putExtra(
                Konstanta.KEY_EVENT_ID,
                eventId
        );

        startActivity(
                intent
        );
    }

    @Override
    protected void onResume() {

        super.onResume();

        if (eventId != null) {
            muatEvent();
        }
    }
}