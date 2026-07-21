package com.example.experivent.ui.penyelenggara;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.experivent.R;
import com.example.experivent.databinding.FragmentLaporanPenyelenggaraBinding;
import com.example.experivent.model.Event;
import com.example.experivent.util.Helper;
import com.example.experivent.util.Konstanta;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class LaporanPenyelenggaraFragment extends Fragment {

    private FragmentLaporanPenyelenggaraBinding binding;
    private FirebaseFirestore db;
    private int tahunDipilih;

    private static final String[] NAMA_BULAN = {
            "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
            "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentLaporanPenyelenggaraBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = FirebaseFirestore.getInstance();
        tahunDipilih = Calendar.getInstance().get(Calendar.YEAR);
        binding.tvTahun.setText(String.valueOf(tahunDipilih));

        binding.btnTahunSebelumnya.setOnClickListener(v -> {
            tahunDipilih--;
            binding.tvTahun.setText(String.valueOf(tahunDipilih));
            muatLaporan();
        });
        binding.btnTahunBerikutnya.setOnClickListener(v -> {
            tahunDipilih++;
            binding.tvTahun.setText(String.valueOf(tahunDipilih));
            muatLaporan();
        });

        muatLaporan();
    }

    private void muatLaporan() {
        if (FirebaseAuth.getInstance().getCurrentUser() == null) return;
        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();

        // Hitung range timestamp awal dan akhir tahun
        Calendar awal = Calendar.getInstance();
        awal.set(tahunDipilih, Calendar.JANUARY, 1, 0, 0, 0);
        awal.set(Calendar.MILLISECOND, 0);

        Calendar akhir = Calendar.getInstance();
        akhir.set(tahunDipilih, Calendar.DECEMBER, 31, 23, 59, 59);
        akhir.set(Calendar.MILLISECOND, 999);

        db.collection(Konstanta.COL_EVENTS)
                .whereEqualTo("penyelenggaraUid", uid)
                .whereGreaterThanOrEqualTo("tanggalMulai", awal.getTimeInMillis())
                .whereLessThanOrEqualTo("tanggalMulai", akhir.getTimeInMillis())
                .get()
                .addOnSuccessListener(snapEvent -> {
                    if (binding == null) return;

                    List<Event> events = new ArrayList<>();
                    for (DocumentSnapshot doc : snapEvent.getDocuments()) {
                        Event e = doc.toObject(Event.class);
                        if (e != null) { e.setEventId(doc.getId()); events.add(e); }
                    }

                    // Hitung per bulan
                    int[] eventPerBulan   = new int[12];
                    int[] pesertaPerBulan = new int[12];
                    long[] pemasukanPerBulan = new long[12];
                    int totalEvent = 0, totalPeserta = 0;
                    long totalPemasukan = 0;

                    for (Event e : events) {
                        Calendar cal = Calendar.getInstance();
                        cal.setTimeInMillis(e.getTanggalMulai());
                        int bulan = cal.get(Calendar.MONTH); // 0-11
                        eventPerBulan[bulan]++;
                        pesertaPerBulan[bulan] += e.getTerdaftar();
                        totalEvent++;
                        totalPeserta += e.getTerdaftar();
                    }

                    // Hitung pemasukan dari registrasi
                    // Ambil semua registrasi event milik penyelenggara ini di tahun ini
                    List<String> eventIds = new ArrayList<>();
                    for (Event e : events) eventIds.add(e.getEventId());

                    // Update ringkasan
                    binding.tvTotalEvent.setText(String.valueOf(totalEvent));
                    binding.tvTotalPeserta.setText(String.valueOf(totalPeserta));

                    // Kalau tidak ada event, tetap render chart kosong
                    renderBarChart(binding.barChartEvent, eventPerBulan,
                            getColor(R.color.primary), "Event");
                    renderBarChart(binding.barChartPeserta, pesertaPerBulan,
                            getColor(R.color.status_berlangsung), "Peserta");

                    // Muat pemasukan dari registrasi
                    if (!eventIds.isEmpty()) {
                        muatPemasukan(eventIds, pemasukanPerBulan,
                                totalEvent, totalPeserta);
                    } else {
                        binding.tvTotalPemasukan.setText(Helper.formatRupiah(0));
                        renderDetailBulan(eventPerBulan, pesertaPerBulan,
                                pemasukanPerBulan);
                    }
                });
    }

    private void muatPemasukan(List<String> eventIds,
                               long[] pemasukanPerBulan,
                               int totalEvent, int totalPeserta) {
        // Firestore whereIn max 10 item — ambil batch pertama saja
        // kalau eventIds > 10, potong dulu
        List<String> batch = eventIds.size() > 10
                ? eventIds.subList(0, 10) : eventIds;

        db.collection(Konstanta.COL_REGISTRASI)
                .whereIn("eventId", batch)
                .whereEqualTo("status", Konstanta.STATUS_DISETUJUI)
                .get()
                .addOnSuccessListener(snapReg -> {
                    if (binding == null) return;
                    long totalPemasukan = 0;
                    for (DocumentSnapshot doc : snapReg.getDocuments()) {
                        Long jumlah = doc.getLong("jumlahBayar");
                        Long tgl    = doc.getLong("tanggalApproval");
                        if (jumlah != null && jumlah > 0 && tgl != null) {
                            Calendar cal = Calendar.getInstance();
                            cal.setTimeInMillis(tgl);
                            int bulan = cal.get(Calendar.MONTH);
                            pemasukanPerBulan[bulan] += jumlah;
                            totalPemasukan += jumlah;
                        }
                    }
                    binding.tvTotalPemasukan.setText(
                            Helper.formatRupiah(totalPemasukan));
                    renderDetailBulan(
                            // ambil kembali dari muatLaporan — simpan sementara
                            new int[12], new int[12], pemasukanPerBulan);
                });
    }

    private void renderBarChart(BarChart chart, int[] data,
                                int color, String label) {
        List<BarEntry> entries = new ArrayList<>();
        for (int i = 0; i < 12; i++) entries.add(new BarEntry(i, data[i]));

        BarDataSet dataSet = new BarDataSet(entries, label);
        dataSet.setColor(color);
        dataSet.setDrawValues(false);

        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.6f);
        chart.setData(barData);
        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.getAxisRight().setEnabled(false);
        chart.getAxisLeft().setGranularity(1f);
        chart.getAxisLeft().setAxisMinimum(0f);
        chart.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM);
        chart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(NAMA_BULAN));
        chart.getXAxis().setGranularity(1f);
        chart.getXAxis().setLabelCount(12);
        chart.setTouchEnabled(true);
        chart.setPinchZoom(false);
        chart.animateY(500);
        chart.invalidate();
    }

    private void renderDetailBulan(int[] eventPerBulan,
                                   int[] pesertaPerBulan,
                                   long[] pemasukanPerBulan) {
        if (binding == null) return;

        List<int[]> dataList = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            dataList.add(new int[]{i, eventPerBulan[i], pesertaPerBulan[i]});
        }

        binding.rvDetailBulan.setLayoutManager(
                new LinearLayoutManager(requireContext()));
        binding.rvDetailBulan.setAdapter(
                new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
                    @NonNull
                    @Override
                    public RecyclerView.ViewHolder onCreateViewHolder(
                            @NonNull ViewGroup parent, int viewType) {
                        View v = LayoutInflater.from(parent.getContext())
                                .inflate(R.layout.item_detail_bulan, parent, false);
                        return new RecyclerView.ViewHolder(v) {};
                    }

                    @Override
                    public void onBindViewHolder(
                            @NonNull RecyclerView.ViewHolder h, int pos) {
                        int[] row = dataList.get(pos);
                        int bulanIdx = row[0];
                        ((TextView) h.itemView.findViewById(R.id.tvBulan))
                                .setText(NAMA_BULAN[bulanIdx]);
                        ((TextView) h.itemView.findViewById(R.id.tvJmlEvent))
                                .setText(row[1] + " event");
                        ((TextView) h.itemView.findViewById(R.id.tvJmlPeserta))
                                .setText(row[2] + " peserta");

                        TextView tvPemasukan = h.itemView.findViewById(R.id.tvPemasukan);
                        if (pemasukanPerBulan[bulanIdx] > 0) {
                            tvPemasukan.setVisibility(View.VISIBLE);
                            tvPemasukan.setText(
                                    Helper.formatRupiah(pemasukanPerBulan[bulanIdx]));
                        } else {
                            tvPemasukan.setVisibility(View.GONE);
                        }
                    }

                    @Override
                    public int getItemCount() { return 12; }
                });
    }

    private int getColor(int colorRes) {
        return requireContext().getColor(colorRes);
    }

    @Override
    public void onResume() {
        super.onResume();
        muatLaporan();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}