package com.example.experivent.ui.penyelenggara;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.widget.AutoCompleteTextView;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;

import com.bumptech.glide.Glide;
import com.example.experivent.R;
import com.example.experivent.adapter.FormFieldAdapter;
import com.example.experivent.adapter.MetodePembayaranAdapter;
import com.example.experivent.databinding.ActivityTambahEventBinding;
import com.example.experivent.model.Event;
import com.example.experivent.model.FormField;
import com.example.experivent.model.MetodePembayaran;
import com.example.experivent.util.CloudinaryHelper;
import com.example.experivent.util.Konstanta;
import com.github.dhaval2404.imagepicker.ImagePicker;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class TambahEventActivity extends AppCompatActivity {

    private ActivityTambahEventBinding binding;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private Uri uriBanner, uriQris;
    private long tsMulai, tsSelesai;
    private double latTerpilih = 0, lngTerpilih = 0;

    private String editEventId = null;
    private Event  editEvent   = null;
    private boolean modeEdit   = false;

    private final List<FormField> listFormField = new ArrayList<>();
    private FormFieldAdapter formFieldAdapter;

    private final List<MetodePembayaran> listMetode = new ArrayList<>();
    private MetodePembayaranAdapter metodeAdapter;

    private static final String[] TIPE_LABELS = {
            "Teks", "Pilihan Tunggal (Dropdown)", "Pilihan Ganda (Checkbox)", "Tanggal Lahir"
    };
    private static final String[] TIPE_VALUES = {
            FormField.TIPE_TEXT, FormField.TIPE_DROPDOWN, FormField.TIPE_CHECKBOX, FormField.TIPE_DATE
    };

    private HasilLokasiAdapter hasilAdapter;
    private final List<LokasiItem> listHasil = new ArrayList<>();

    private final androidx.activity.result.ActivityResultLauncher<Intent> pickerBanner =
            registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    uriBanner = result.getData().getData();
                    binding.imgBannerPreview.setImageURI(uriBanner);
                    binding.tvUploadBanner.setVisibility(View.GONE);
                }
            });

    private final androidx.activity.result.ActivityResultLauncher<Intent> pickerQris =
            registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    uriQris = result.getData().getData();
                    binding.imgQrisPreview.setImageURI(uriQris);
                    binding.tvUploadQris.setVisibility(View.GONE);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityTambahEventBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db    = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        editEventId = getIntent().getStringExtra(Konstanta.KEY_EVENT_ID);
        modeEdit    = editEventId != null;

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(modeEdit ? "Edit Event" : "Tambah Event");
        }
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        setupKategori();
        setupToggleBerbayar();
        setupDateTimePicker();
        setupImagePicker();
        setupCariLokasi();
        setupFormBuilder();
        setupMetodePembayaran();

        binding.btnSimpan.setText(modeEdit ? "Simpan Perubahan" : "Simpan Event");
        binding.btnSimpan.setOnClickListener(v -> simpanEvent());

        if (modeEdit) muatDataEdit();
    }

    // ── Metode Pembayaran ──────────────────────────────────────────
    private void setupMetodePembayaran() {
        metodeAdapter = new MetodePembayaranAdapter(this, listMetode, true);
        metodeAdapter.setOnHapusListener(pos -> {
            listMetode.remove(pos);
            metodeAdapter.notifyDataSetChanged();
            updateInfoMetode();
        });
        binding.rvMetodePembayaran.setLayoutManager(new LinearLayoutManager(this));
        binding.rvMetodePembayaran.setAdapter(metodeAdapter);
        binding.rvMetodePembayaran.setNestedScrollingEnabled(false);
        binding.btnTambahMetode.setOnClickListener(v -> tampilkanDialogMetode());
    }

    private void updateInfoMetode() {
        if (listMetode.isEmpty()) {
            binding.tvInfoMetode.setText("Wajib tambahkan minimal 1 metode");
            binding.tvInfoMetode.setTextColor(getColor(R.color.rose));
        } else {
            binding.tvInfoMetode.setText(listMetode.size() + " metode ditambahkan");
            binding.tvInfoMetode.setTextColor(getColor(R.color.status_berlangsung));
        }
    }

    private void tampilkanDialogMetode() {
        int dp12 = Math.round(12 * getResources().getDisplayMetrics().density);

        android.widget.EditText etPlatform = new android.widget.EditText(this);
        etPlatform.setHint("Platform (contoh: BCA, GoPay, OVO)");
        etPlatform.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS);

        android.widget.EditText etNomor = new android.widget.EditText(this);
        etNomor.setHint("Nomor Rekening / ID E-Wallet");
        etNomor.setInputType(android.text.InputType.TYPE_CLASS_TEXT);

        android.widget.EditText etNama = new android.widget.EditText(this);
        etNama.setHint("Atas Nama");
        etNama.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS);

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp12 * 2, dp12, dp12 * 2, dp12);
        container.addView(etPlatform);
        container.addView(etNomor);
        container.addView(etNama);

        new AlertDialog.Builder(this)
                .setTitle("Tambah Metode Pembayaran")
                .setView(container)
                .setPositiveButton("Tambah", (d, w) -> {
                    String platform = etPlatform.getText().toString().trim();
                    String nomor    = etNomor.getText().toString().trim();
                    String nama     = etNama.getText().toString().trim();
                    if (platform.isEmpty() || nomor.isEmpty() || nama.isEmpty()) {
                        Toast.makeText(this, "Semua field wajib diisi",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    listMetode.add(new MetodePembayaran(platform, nomor, nama));
                    metodeAdapter.notifyDataSetChanged();
                    updateInfoMetode();
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    // ── Form Builder ───────────────────────────────────────────────
    private void setupFormBuilder() {
        formFieldAdapter = new FormFieldAdapter(this, listFormField,
                new FormFieldAdapter.Listener() {
                    @Override public void onEdit(int pos) { tampilkanDialogField(pos); }
                    @Override public void onHapus(int pos) {
                        new AlertDialog.Builder(TambahEventActivity.this)
                                .setTitle("Hapus Field")
                                .setMessage("Hapus field \"" + listFormField.get(pos).getLabel() + "\"?")
                                .setPositiveButton("Hapus", (d, w) -> {
                                    listFormField.remove(pos);
                                    formFieldAdapter.notifyDataSetChanged();
                                    updateLabelFormField();
                                })
                                .setNegativeButton("Batal", null).show();
                    }
                    @Override public void onNaikUrutan(int pos) {
                        if (pos > 0) {
                            FormField tmp = listFormField.remove(pos);
                            listFormField.add(pos - 1, tmp);
                            formFieldAdapter.notifyDataSetChanged();
                        }
                    }
                    @Override public void onTurunUrutan(int pos) {
                        if (pos < listFormField.size() - 1) {
                            FormField tmp = listFormField.remove(pos);
                            listFormField.add(pos + 1, tmp);
                            formFieldAdapter.notifyDataSetChanged();
                        }
                    }
                });
        binding.rvFormField.setLayoutManager(new LinearLayoutManager(this));
        binding.rvFormField.setAdapter(formFieldAdapter);
        binding.rvFormField.setNestedScrollingEnabled(false);
        binding.btnTambahField.setOnClickListener(v -> tampilkanDialogField(-1));
    }

    private void updateLabelFormField() {
        binding.tvJumlahField.setText(listFormField.isEmpty()
                ? "Belum ada field tambahan"
                : listFormField.size() + " field ditambahkan");
    }

    private void tampilkanDialogField(int pos) {
        boolean isEdit     = pos >= 0;
        FormField existing = isEdit ? listFormField.get(pos) : null;

        View dialogView = LayoutInflater.from(this)
                .inflate(R.layout.dialog_tambah_field, null);

        TextInputEditText etLabel      = dialogView.findViewById(R.id.etLabelField);
        AutoCompleteTextView acTipe    = dialogView.findViewById(R.id.acTipeField);
        SwitchMaterial switchWajib     = dialogView.findViewById(R.id.switchWajib);
        LinearLayout layoutOpsi        = dialogView.findViewById(R.id.layoutOpsi);
        LinearLayout containerOpsi     = dialogView.findViewById(R.id.containerOpsi);
        TextInputEditText etTambahOpsi = dialogView.findViewById(R.id.etTambahOpsi);
        View btnTambahOpsi             = dialogView.findViewById(R.id.btnTambahOpsi);

        ArrayAdapter<String> tipeAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, TIPE_LABELS);
        acTipe.setAdapter(tipeAdapter);

        List<String> opsiSementara = new ArrayList<>();

        if (isEdit && existing != null) {
            etLabel.setText(existing.getLabel());
            acTipe.setText(TIPE_LABELS[tipeIndexOf(existing.getTipe())], false);
            switchWajib.setChecked(existing.isWajib());
            if (existing.getOpsi() != null) opsiSementara.addAll(existing.getOpsi());
            tampilkanChipOpsi(containerOpsi, opsiSementara);
            boolean butuhOpsi = FormField.TIPE_DROPDOWN.equals(existing.getTipe())
                    || FormField.TIPE_CHECKBOX.equals(existing.getTipe());
            layoutOpsi.setVisibility(butuhOpsi ? View.VISIBLE : View.GONE);
        }

        acTipe.setOnItemClickListener((parent, v, idx, id) ->
                layoutOpsi.setVisibility(idx == 1 || idx == 2 ? View.VISIBLE : View.GONE));

        btnTambahOpsi.setOnClickListener(v -> {
            String opsiTeks = etTambahOpsi.getText().toString().trim();
            if (!opsiTeks.isEmpty()) {
                opsiSementara.add(opsiTeks);
                etTambahOpsi.setText("");
                tampilkanChipOpsi(containerOpsi, opsiSementara);
            }
        });

        new AlertDialog.Builder(this)
                .setTitle(isEdit ? "Edit Field" : "Tambah Field")
                .setView(dialogView)
                .setPositiveButton("Simpan", (dialog, which) -> {
                    String label     = etLabel.getText().toString().trim();
                    String tipeLabel = acTipe.getText().toString().trim();
                    int tipeIdx      = tipeIndexOfLabel(tipeLabel);
                    if (label.isEmpty()) {
                        Toast.makeText(this, "Label tidak boleh kosong", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (tipeIdx < 0) {
                        Toast.makeText(this, "Pilih tipe field", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String tipe = TIPE_VALUES[tipeIdx];
                    if ((FormField.TIPE_DROPDOWN.equals(tipe) || FormField.TIPE_CHECKBOX.equals(tipe))
                            && opsiSementara.isEmpty()) {
                        Toast.makeText(this, "Tambahkan minimal 1 opsi", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    FormField field = new FormField(
                            isEdit ? existing.getFieldId() : UUID.randomUUID().toString(),
                            label, tipe, switchWajib.isChecked());
                    field.setOpsi(new ArrayList<>(opsiSementara));
                    if (isEdit) listFormField.set(pos, field);
                    else        listFormField.add(field);
                    formFieldAdapter.notifyDataSetChanged();
                    updateLabelFormField();
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    private void tampilkanChipOpsi(LinearLayout container, List<String> opsiList) {
        container.removeAllViews();
        for (int i = 0; i < opsiList.size(); i++) {
            final int idx = i;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, 4, 0, 4);

            TextView tv = new TextView(this);
            tv.setText("• " + opsiList.get(i));
            tv.setTextColor(getColor(R.color.text_primary));
            tv.setTextSize(13f);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            tv.setLayoutParams(lp);

            ImageButton btnHapus = new ImageButton(this);
            btnHapus.setImageResource(android.R.drawable.ic_menu_close_clear_cancel);
            btnHapus.setBackground(null);
            btnHapus.setOnClickListener(v -> {
                opsiList.remove(idx);
                tampilkanChipOpsi(container, opsiList);
            });
            row.addView(tv);
            row.addView(btnHapus);
            container.addView(row);
        }
    }

    private int tipeIndexOf(String tipeValue) {
        for (int i = 0; i < TIPE_VALUES.length; i++)
            if (TIPE_VALUES[i].equals(tipeValue)) return i;
        return 0;
    }

    private int tipeIndexOfLabel(String label) {
        for (int i = 0; i < TIPE_LABELS.length; i++)
            if (TIPE_LABELS[i].equals(label)) return i;
        return -1;
    }

    // ── Muat data edit ─────────────────────────────────────────────
    private void muatDataEdit() {
        binding.btnSimpan.setEnabled(false);
        db.collection(Konstanta.COL_EVENTS).document(editEventId).get()
                .addOnSuccessListener(doc -> {
                    editEvent = doc.toObject(Event.class);
                    if (editEvent == null) { finish(); return; }
                    editEvent.setEventId(doc.getId());
                    preFillForm(editEvent);
                    if (editEvent.getFormFields() != null) {
                        listFormField.addAll(editEvent.getFormFields());
                        formFieldAdapter.notifyDataSetChanged();
                        updateLabelFormField();
                    }
                    if (editEvent.getMetodePembayaran() != null) {
                        listMetode.addAll(editEvent.getMetodePembayaran());
                        metodeAdapter.notifyDataSetChanged();
                        updateInfoMetode();
                    }
                    binding.btnSimpan.setEnabled(true);
                })
                .addOnFailureListener(err -> finish());
    }

    private void preFillForm(Event e) {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        binding.etNamaEvent.setText(e.getNamaEvent());
        binding.etDeskripsi.setText(e.getDeskripsi());
        binding.acKategori.setText(e.getKategori(), false);
        binding.etLokasi.setText(e.getLokasi());
        binding.etKuota.setText(String.valueOf(e.getKuota()));
        if (e.getTanggalMulai() > 0) {
            tsMulai = e.getTanggalMulai();
            binding.etTanggalMulai.setText(sdf.format(new Date(tsMulai)));
        }
        if (e.getTanggalSelesai() > 0) {
            tsSelesai = e.getTanggalSelesai();
            binding.etTanggalSelesai.setText(sdf.format(new Date(tsSelesai)));
        }
        if (e.getJamMulai() != null)   binding.etJamMulai.setText(e.getJamMulai());
        if (e.getJamSelesai() != null) binding.etJamSelesai.setText(e.getJamSelesai());
        latTerpilih = e.getLatitude();
        lngTerpilih = e.getLongitude();
        if (latTerpilih != 0 || lngTerpilih != 0) {
            binding.tvLokasiTerpilih.setText("📍 " + e.getLokasi());
            binding.tvKoordinatTerpilih.setText(
                    String.format(Locale.getDefault(), "%.6f, %.6f", latTerpilih, lngTerpilih));
            binding.layoutLokasiTerpilih.setVisibility(View.VISIBLE);
        }
        binding.switchBerbayar.setChecked(e.isBerbayar());
        if (e.isBerbayar()) {
            binding.layoutHarga.setVisibility(View.VISIBLE);
            binding.etHarga.setText(String.valueOf(e.getHargaTiket()));
            if (e.getQrisUrl() != null && !e.getQrisUrl().isEmpty()) {
                Glide.with(this).load(e.getQrisUrl()).into(binding.imgQrisPreview);
                binding.tvUploadQris.setVisibility(View.GONE);
            }
        }
        if (e.getBannerUrl() != null && !e.getBannerUrl().isEmpty()) {
            Glide.with(this).load(e.getBannerUrl()).into(binding.imgBannerPreview);
            binding.tvUploadBanner.setVisibility(View.GONE);
        }
    }

    // ── Setup ──────────────────────────────────────────────────────
    private void setupKategori() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, Konstanta.KATEGORI_LIST);
        binding.acKategori.setAdapter(adapter);
    }

    private void setupToggleBerbayar() {
        binding.switchBerbayar.setOnCheckedChangeListener((btn, isChecked) ->
                binding.layoutHarga.setVisibility(isChecked ? View.VISIBLE : View.GONE));
    }

    private void setupDateTimePicker() {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        binding.etTanggalMulai.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            new DatePickerDialog(this, (view, y, m, d) -> {
                Calendar c = Calendar.getInstance();
                c.set(y, m, d, 0, 0, 0); c.set(Calendar.MILLISECOND, 0);
                tsMulai = c.getTimeInMillis();
                binding.etTanggalMulai.setText(sdf.format(new Date(tsMulai)));
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH)).show();
        });
        binding.etJamMulai.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            new TimePickerDialog(this, (view, h, min) ->
                    binding.etJamMulai.setText(
                            String.format(Locale.getDefault(), "%02d:%02d", h, min)),
                    cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show();
        });
        binding.etTanggalSelesai.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            new DatePickerDialog(this, (view, y, m, d) -> {
                Calendar c = Calendar.getInstance();
                c.set(y, m, d, 23, 59, 59);
                tsSelesai = c.getTimeInMillis();
                binding.etTanggalSelesai.setText(sdf.format(new Date(tsSelesai)));
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH)).show();
        });
        binding.etJamSelesai.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            new TimePickerDialog(this, (view, h, min) ->
                    binding.etJamSelesai.setText(
                            String.format(Locale.getDefault(), "%02d:%02d", h, min)),
                    cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show();
        });
    }

    private void setupImagePicker() {
        binding.frameBanner.setOnClickListener(v ->
                ImagePicker.with(this).crop(16f, 9f).compress(1024).maxResultSize(1280, 720)
                        .createIntent(intent -> { pickerBanner.launch(intent); return null; }));
        binding.frameQris.setOnClickListener(v ->
                ImagePicker.with(this).crop(1f, 1f).compress(512).maxResultSize(800, 800)
                        .createIntent(intent -> { pickerQris.launch(intent); return null; }));
    }

    private void setupCariLokasi() {
        hasilAdapter = new HasilLokasiAdapter(listHasil, item -> {
            latTerpilih = item.lat; lngTerpilih = item.lng;
            binding.etLatitude.setText(String.valueOf(item.lat));
            binding.etLongitude.setText(String.valueOf(item.lng));
            binding.tvLokasiTerpilih.setText("📍 " + item.nama);
            binding.tvKoordinatTerpilih.setText(
                    String.format(Locale.getDefault(), "%.6f, %.6f", item.lat, item.lng));
            binding.layoutLokasiTerpilih.setVisibility(View.VISIBLE);
            String namaVenue = binding.etLokasi.getText().toString().trim();
            if (namaVenue.isEmpty()) binding.etLokasi.setText(item.nama);
            binding.rvHasilLokasi.setVisibility(View.GONE);
            listHasil.clear(); hasilAdapter.notifyDataSetChanged();
            InputMethodManager imm =
                    (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            imm.hideSoftInputFromWindow(binding.etCariLokasi.getWindowToken(), 0);
        });
        binding.rvHasilLokasi.setLayoutManager(new LinearLayoutManager(this));
        binding.rvHasilLokasi.setAdapter(hasilAdapter);
        binding.btnCariLokasi.setOnClickListener(v -> cariLokasi());
        binding.etCariLokasi.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) { cariLokasi(); return true; }
            return false;
        });
    }

    private void cariLokasi() {
        String query = binding.etCariLokasi.getText().toString().trim();
        if (query.isEmpty()) {
            Toast.makeText(this, "Masukkan nama tempat", Toast.LENGTH_SHORT).show();
            return;
        }
        binding.progressCariLokasi.setVisibility(View.VISIBLE);
        binding.rvHasilLokasi.setVisibility(View.GONE);
        listHasil.clear();
        String url = "https://nominatim.openstreetmap.org/search?q=" + Uri.encode(query)
                + "&format=json&addressdetails=1&limit=5&countrycodes=id";
        new OkHttpClient().newCall(new Request.Builder().url(url)
                .header("User-Agent", "Experivent/1.0").build()).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> {
                    binding.progressCariLokasi.setVisibility(View.GONE);
                    Toast.makeText(TambahEventActivity.this,
                            "Gagal mencari lokasi", Toast.LENGTH_SHORT).show();
                });
            }
            @Override public void onResponse(Call call, Response response) throws IOException {
                String body = response.body() != null ? response.body().string() : "[]";
                runOnUiThread(() -> {
                    binding.progressCariLokasi.setVisibility(View.GONE);
                    try {
                        JSONArray arr = new JSONArray(body);
                        listHasil.clear();
                        for (int i = 0; i < arr.length(); i++) {
                            JSONObject obj = arr.getJSONObject(i);
                            LokasiItem item = new LokasiItem();
                            item.lat  = obj.getDouble("lat");
                            item.lng  = obj.getDouble("lon");
                            item.nama = obj.optString("display_name", "");
                            String[] parts = item.nama.split(",");
                            item.namaRingkas = parts[0].trim();
                            item.alamat = item.nama.length() > parts[0].length()
                                    ? item.nama.substring(parts[0].length() + 1).trim() : "";
                            listHasil.add(item);
                        }
                        hasilAdapter.notifyDataSetChanged();
                        binding.rvHasilLokasi.setVisibility(
                                listHasil.isEmpty() ? View.GONE : View.VISIBLE);
                        if (listHasil.isEmpty())
                            Toast.makeText(TambahEventActivity.this,
                                    "Lokasi tidak ditemukan", Toast.LENGTH_SHORT).show();
                    } catch (Exception e) {
                        Toast.makeText(TambahEventActivity.this,
                                "Error parsing hasil", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    // ── Simpan Event ───────────────────────────────────────────────
    private void simpanEvent() {
        String nama      = binding.etNamaEvent.getText().toString().trim();
        String deskripsi = binding.etDeskripsi.getText().toString().trim();
        String kategori  = binding.acKategori.getText().toString().trim();
        String lokasi    = binding.etLokasi.getText().toString().trim();
        String kuotaStr  = binding.etKuota.getText().toString().trim();
        boolean berbayar = binding.switchBerbayar.isChecked();

        if (TextUtils.isEmpty(nama))      { binding.etNamaEvent.setError("Wajib diisi"); return; }
        if (TextUtils.isEmpty(deskripsi)) { binding.etDeskripsi.setError("Wajib diisi"); return; }
        if (TextUtils.isEmpty(kategori))  { binding.acKategori.setError("Pilih kategori"); return; }
        if (tsMulai == 0)   { Toast.makeText(this, "Pilih tanggal mulai", Toast.LENGTH_SHORT).show(); return; }
        if (tsSelesai == 0) { Toast.makeText(this, "Pilih tanggal selesai", Toast.LENGTH_SHORT).show(); return; }
        if (TextUtils.isEmpty(kuotaStr))  { binding.etKuota.setError("Wajib diisi"); return; }
        if (latTerpilih == 0 && lngTerpilih == 0) {
            Toast.makeText(this, "Cari dan pilih lokasi terlebih dahulu",
                    Toast.LENGTH_SHORT).show(); return;
        }
        if (berbayar && listMetode.isEmpty()) {
            Toast.makeText(this, "Tambahkan minimal 1 metode pembayaran",
                    Toast.LENGTH_SHORT).show(); return;
        }

        String namaLokasi = TextUtils.isEmpty(lokasi)
                ? binding.tvLokasiTerpilih.getText().toString().replace("📍 ", "") : lokasi;

        setLoading(true);

        if (uriBanner != null) {
            CloudinaryHelper.upload(this, uriBanner, "banner", new CloudinaryHelper.UploadCallback() {
                @Override public void onSuccess(String url) {
                    runOnUiThread(() -> prosesQrisDanSimpan(url, nama, deskripsi,
                            kategori, namaLokasi, kuotaStr, berbayar));
                }
                @Override public void onError(String pesan) {
                    runOnUiThread(() -> {
                        setLoading(false);
                        Toast.makeText(TambahEventActivity.this,
                                "Gagal upload banner: " + pesan, Toast.LENGTH_SHORT).show();
                    });
                }
            });
        } else {
            String bannerLama = modeEdit && editEvent != null ? editEvent.getBannerUrl() : "";
            prosesQrisDanSimpan(bannerLama, nama, deskripsi, kategori, namaLokasi, kuotaStr, berbayar);
        }
    }

    private void prosesQrisDanSimpan(String bannerUrl, String nama, String deskripsi,
                                     String kategori, String lokasi,
                                     String kuotaStr, boolean berbayar) {
        if (berbayar && uriQris != null) {
            CloudinaryHelper.upload(this, uriQris, "qris", new CloudinaryHelper.UploadCallback() {
                @Override public void onSuccess(String url) {
                    runOnUiThread(() -> simpanKeFirestore(bannerUrl, url, nama,
                            deskripsi, kategori, lokasi, kuotaStr, berbayar));
                }
                @Override public void onError(String pesan) {
                    runOnUiThread(() -> {
                        setLoading(false);
                        Toast.makeText(TambahEventActivity.this,
                                "Gagal upload QRIS: " + pesan, Toast.LENGTH_SHORT).show();
                    });
                }
            });
        } else {
            String qrisLama = modeEdit && editEvent != null ? editEvent.getQrisUrl() : "";
            simpanKeFirestore(bannerUrl, qrisLama, nama, deskripsi,
                    kategori, lokasi, kuotaStr, berbayar);
        }
    }

    private void simpanKeFirestore(String bannerUrl, String qrisUrl, String nama,
                                   String deskripsi, String kategori, String lokasi,
                                   String kuotaStr, boolean berbayar) {
        if (mAuth.getCurrentUser() == null) return;
        String uid = mAuth.getCurrentUser().getUid();

        if (modeEdit) {
            Map<String, Object> update = new HashMap<>();
            update.put("namaEvent",        nama);
            update.put("deskripsi",        deskripsi);
            update.put("kategori",         kategori);
            update.put("lokasi",           lokasi);
            update.put("latitude",         latTerpilih);
            update.put("longitude",        lngTerpilih);
            update.put("tanggalMulai",     tsMulai);
            update.put("tanggalSelesai",   tsSelesai);
            update.put("jamMulai",         binding.etJamMulai.getText().toString());
            update.put("jamSelesai",       binding.etJamSelesai.getText().toString());
            update.put("kuota",            Integer.parseInt(kuotaStr));
            update.put("berbayar",         berbayar);
            update.put("bannerUrl",        bannerUrl);
            update.put("qrisUrl",          qrisUrl);
            update.put("formFields",       listFormField);
            update.put("metodePembayaran", listMetode);
            update.put("statusAdmin", Konstanta.EVENT_MENUNGGU_REVIEW);
            if (berbayar) {
                String h = binding.etHarga.getText().toString().trim();
                update.put("hargaTiket", TextUtils.isEmpty(h) ? 0L : Long.parseLong(h));
            }
            db.collection(Konstanta.COL_EVENTS).document(editEventId).update(update)
                    .addOnSuccessListener(unused -> {
                        setLoading(false);
                        Toast.makeText(this, "Event berhasil diperbarui ✓",
                                Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .addOnFailureListener(err -> {
                        setLoading(false);
                        Toast.makeText(this, "Gagal update: " + err.getMessage(),
                                Toast.LENGTH_LONG).show();
                    });
        } else {
            Event event = new Event();
            event.setPenyelenggaraUid(uid);
            event.setNamaEvent(nama);
            event.setDeskripsi(deskripsi);
            event.setKategori(kategori);
            event.setLokasi(lokasi);
            event.setLatitude(latTerpilih);
            event.setLongitude(lngTerpilih);
            event.setTanggalMulai(tsMulai);
            event.setTanggalSelesai(tsSelesai);
            event.setJamMulai(binding.etJamMulai.getText().toString());
            event.setJamSelesai(binding.etJamSelesai.getText().toString());
            event.setKuota(Integer.parseInt(kuotaStr));
            event.setBerbayar(berbayar);
            event.setBannerUrl(bannerUrl);
            event.setQrisUrl(qrisUrl);
            event.setCreatedAt(System.currentTimeMillis());
            event.setStatusAdmin(Konstanta.EVENT_MENUNGGU_REVIEW);
            event.setFormFields(listFormField);
            event.setMetodePembayaran(listMetode);
            if (berbayar) {
                String h = binding.etHarga.getText().toString().trim();
                event.setHargaTiket(TextUtils.isEmpty(h) ? 0 : Long.parseLong(h));
            }
            db.collection(Konstanta.COL_USERS).document(uid).get()
                    .addOnSuccessListener(doc -> {
                        event.setNamaPenyelenggara(doc.getString("nama"));
                        db.collection(Konstanta.COL_EVENTS).add(event)
                                .addOnSuccessListener(ref -> {
                                    setLoading(false);
                                    Toast.makeText(this, "Event berhasil dibuat!",
                                            Toast.LENGTH_SHORT).show();
                                    finish();
                                })
                                .addOnFailureListener(err -> {
                                    setLoading(false);
                                    Toast.makeText(this, "Gagal simpan: " + err.getMessage(),
                                            Toast.LENGTH_LONG).show();
                                });
                    });
        }
    }

    private void setLoading(boolean loading) {
        binding.btnSimpan.setEnabled(!loading);
        binding.btnSimpan.setText(loading ? "Menyimpan..."
                : (modeEdit ? "Simpan Perubahan" : "Simpan Event"));
    }

    // ── Model & Adapter lokasi ─────────────────────────────────────
    static class LokasiItem { String nama, namaRingkas, alamat; double lat, lng; }
    interface OnLokasiDipilih { void onPilih(LokasiItem item); }

    static class HasilLokasiAdapter extends RecyclerView.Adapter<HasilLokasiAdapter.VH> {
        private final List<LokasiItem> list;
        private final OnLokasiDipilih listener;
        HasilLokasiAdapter(List<LokasiItem> list, OnLokasiDipilih listener) {
            this.list = list; this.listener = listener;
        }
        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_hasil_lokasi, parent, false);
            return new VH(v);
        }
        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            LokasiItem item = list.get(pos);
            h.tvNama.setText(item.namaRingkas);
            h.tvAlamat.setText(item.alamat);
            h.itemView.setOnClickListener(v -> listener.onPilih(item));
        }
        @Override public int getItemCount() { return list.size(); }
        static class VH extends RecyclerView.ViewHolder {
            TextView tvNama, tvAlamat;
            VH(@NonNull View v) {
                super(v);
                tvNama   = v.findViewById(R.id.tvNamaLokasi);
                tvAlamat = v.findViewById(R.id.tvAlamatLokasi);
            }
        }
    }
}