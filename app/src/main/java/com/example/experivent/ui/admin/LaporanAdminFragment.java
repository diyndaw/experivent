package com.example.experivent.ui.admin;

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
import com.example.experivent.databinding.FragmentLaporanAdminBinding;
import com.example.experivent.model.Event;
import com.example.experivent.util.Konstanta;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class LaporanAdminFragment extends Fragment {

    private FragmentLaporanAdminBinding binding;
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
        binding = FragmentLaporanAdminBinding.inflate(inflater, container, false);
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
        Calendar awal = Calendar.getInstance();
        awal.set(tahunDipilih, Calendar.JANUARY, 1, 0, 0, 0);
        awal.set(Calendar.MILLISECOND, 0);

        Calendar akhir = Calendar.getInstance();
        akhir.set(tahunDipilih, Calendar.DECEMBER, 31, 23, 59, 59);
        akhir.set(Calendar.MILLISECOND, 999);

        // Ambil semua event platform di tahun ini
        db.collection(Konstanta.COL_EVENTS)
                .whereGreaterThanOrEqualTo("tanggalMulai", awal.getTimeInMillis())
                .whereLessThanOrEqualTo("tanggalMulai", akhir.getTimeInMillis())
                .get()
                .addOnSuccessListener(snap -> {
                    if (binding == null) return;

                    int[] eventPerBulan   = new int[12];
                    int[] pesertaPerBulan = new int[12];
                    int totalEvent = 0, totalPeserta = 0;

                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        Event e = doc.toObject(Event.class);
                        if (e == null) continue;
                        Calendar cal = Calendar.getInstance();
                        cal.setTimeInMillis(e.getTanggalMulai());
                        int bulan = cal.get(Calendar.MONTH);
                        eventPerBulan[bulan]++;
                        pesertaPerBulan[bulan] += e.getTerdaftar();
                        totalEvent++;
                        totalPeserta += e.getTerdaftar();
                    }

                    binding.tvTotalEvent.setText(String.valueOf(totalEvent));
                    binding.tvTotalPeserta.setText(String.valueOf(totalPeserta));

                    renderBarChart(binding.barChartEvent, eventPerBulan,
                            getColor(R.color.primary), "Event");
                    renderBarChart(binding.barChartPeserta, pesertaPerBulan,
                            getColor(R.color.status_berlangsung), "Peserta");
                    renderDetailBulan(eventPerBulan, pesertaPerBulan);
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

    private void renderDetailBulan(int[] eventPerBulan, int[] pesertaPerBulan) {
        if (binding == null) return;
        List<int[]> dataList = new ArrayList<>();
        for (int i = 0; i < 12; i++)
            dataList.add(new int[]{i, eventPerBulan[i], pesertaPerBulan[i]});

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
                        ((TextView) h.itemView.findViewById(R.id.tvBulan))
                                .setText(NAMA_BULAN[row[0]]);
                        ((TextView) h.itemView.findViewById(R.id.tvJmlEvent))
                                .setText(row[1] + " event");
                        ((TextView) h.itemView.findViewById(R.id.tvJmlPeserta))
                                .setText(row[2] + " peserta");
                        // Sembunyikan kolom pemasukan di laporan admin
                        h.itemView.findViewById(R.id.tvPemasukan)
                                .setVisibility(View.GONE);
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