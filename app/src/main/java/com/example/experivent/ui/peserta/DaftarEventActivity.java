package com.example.experivent.ui.peserta;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.bumptech.glide.Glide;
import com.example.experivent.adapter.MetodePembayaranAdapter;
import com.example.experivent.databinding.ActivityDaftarEventBinding;
import com.example.experivent.model.Event;
import com.example.experivent.model.FormField;
import com.example.experivent.model.Registrasi;
import com.example.experivent.util.CloudinaryHelper;
import com.example.experivent.util.Helper;
import com.example.experivent.util.Konstanta;
import com.github.dhaval2404.imagepicker.ImagePicker;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.example.experivent.util.NotifikasiHelper;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DaftarEventActivity extends AppCompatActivity {

    private ActivityDaftarEventBinding binding;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private Event event;
    private String eventId;
    private Uri uriBukti;
    private MetodePembayaranAdapter metodeAdapter;

    private final Map<String, View> mapFieldView = new HashMap<>();
    private final Map<String, List<CheckBox>> mapCheckboxes = new HashMap<>();

    private final ActivityResultLauncher<Intent> pickerBukti =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    uriBukti = result.getData().getData();
                    binding.imgBuktiPreview.setImageURI(uriBukti);
                    binding.tvUploadBukti.setVisibility(View.GONE);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDaftarEventBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db      = FirebaseFirestore.getInstance();
        mAuth   = FirebaseAuth.getInstance();
        eventId = getIntent().getStringExtra(Konstanta.KEY_EVENT_ID);

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        muatEvent();
        binding.frameBukti.setOnClickListener(v -> bukaImagePicker());
        binding.btnKirim.setOnClickListener(v -> prosesDaftar());

        if (mAuth.getCurrentUser() != null && mAuth.getCurrentUser().getEmail() != null)
            binding.etEmail.setText(mAuth.getCurrentUser().getEmail());
    }

    private void muatEvent() {
        if (eventId == null) { finish(); return; }
        db.collection(Konstanta.COL_EVENTS).document(eventId).get()
                .addOnSuccessListener(doc -> {
                    event = doc.toObject(Event.class);
                    if (event == null) { finish(); return; }
                    event.setEventId(doc.getId());
                    tampilkanInfoEvent();
                    renderFormDinamis();
                })
                .addOnFailureListener(e -> finish());
    }

    private void tampilkanInfoEvent() {
        binding.tvNamaEvent.setText(event.getNamaEvent());

        if (!event.isBerbayar()) {
            binding.tvInfoHarga.setText("🎟 Gratis");
            binding.layoutPembayaran.setVisibility(View.GONE);
            binding.btnKirim.setText("Daftar Sekarang");
        } else {
            binding.tvInfoHarga.setText("🎟 " + Helper.formatRupiah(event.getHargaTiket()));
            binding.layoutPembayaran.setVisibility(View.VISIBLE);
            binding.tvNominalBayar.setText(Helper.formatRupiah(event.getHargaTiket()));
            binding.btnKirim.setText("Kirim & Daftar");

            // Tampilkan metode pembayaran
            if (event.getMetodePembayaran() != null && !event.getMetodePembayaran().isEmpty()) {
                MetodePembayaranAdapter metodeAdapter = new MetodePembayaranAdapter(
                        this, event.getMetodePembayaran(), false);
                binding.rvMetodePembayaranDaftar.setLayoutManager(
                        new LinearLayoutManager(this));
                binding.rvMetodePembayaranDaftar.setAdapter(metodeAdapter);
            }

            // QRIS hanya tampil kalau ada
            if (event.getQrisUrl() != null && !event.getQrisUrl().isEmpty()) {
                binding.imgQris.setVisibility(View.VISIBLE);
                Glide.with(this).load(event.getQrisUrl())
                        .placeholder(android.R.color.white).into(binding.imgQris);
            } else {
                binding.imgQris.setVisibility(View.GONE);
            }
        }

        // Tampilkan metode pembayaran
        if (event.getMetodePembayaran() != null && !event.getMetodePembayaran().isEmpty()) {
            metodeAdapter = new MetodePembayaranAdapter(
                    this, event.getMetodePembayaran(), false);
            binding.rvMetodePembayaranDaftar.setLayoutManager(
                    new LinearLayoutManager(this));
            binding.rvMetodePembayaranDaftar.setAdapter(metodeAdapter);
            binding.rvMetodePembayaranDaftar.setNestedScrollingEnabled(false);
        }

        if (mAuth.getCurrentUser() != null) {
            db.collection(Konstanta.COL_USERS)
                    .document(mAuth.getCurrentUser().getUid()).get()
                    .addOnSuccessListener(doc -> {
                        if (doc.getString("nama") != null)
                            binding.etNama.setText(doc.getString("nama"));
                        if (doc.getString("noTelp") != null)
                            binding.etNoTelp.setText(doc.getString("noTelp"));
                    });
        }
    }

    // ── Render field dinamis ───────────────────────────────────────
    private void renderFormDinamis() {
        List<FormField> fields = event.getFormFields();
        if (fields == null || fields.isEmpty()) return;
        binding.layoutFieldDinamis.setVisibility(View.VISIBLE);
        for (FormField field : fields) {
            switch (field.getTipe()) {
                case FormField.TIPE_TEXT:     tambahFieldText(field);     break;
                case FormField.TIPE_DATE:     tambahFieldDate(field);     break;
                case FormField.TIPE_DROPDOWN: tambahFieldDropdown(field); break;
                case FormField.TIPE_CHECKBOX: tambahFieldCheckbox(field); break;
            }
        }
    }

    private void tambahFieldText(FormField field) {
        View row = LayoutInflater.from(this)
                .inflate(com.example.experivent.R.layout.item_form_field_input_text, null);
        TextInputLayout til = row.findViewById(com.example.experivent.R.id.tilDinamis);
        TextInputEditText et = row.findViewById(com.example.experivent.R.id.etDinamis);
        til.setHint(field.getLabel() + (field.isWajib() ? " *" : ""));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dpToPx(12);
        binding.containerFieldDinamis.addView(row, lp);
        mapFieldView.put(field.getFieldId(), et);
    }

    private void tambahFieldDate(FormField field) {
        View row = LayoutInflater.from(this)
                .inflate(com.example.experivent.R.layout.item_form_field_input_text, null);
        TextInputLayout til = row.findViewById(com.example.experivent.R.id.tilDinamis);
        TextInputEditText et = row.findViewById(com.example.experivent.R.id.etDinamis);
        til.setHint(field.getLabel() + (field.isWajib() ? " *" : ""));
        et.setFocusable(false);
        et.setClickable(true);
        et.setInputType(android.text.InputType.TYPE_NULL);
        et.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            new DatePickerDialog(this, (view, y, m, d) ->
                    et.setText(String.format(java.util.Locale.getDefault(),
                            "%02d/%02d/%04d", d, m + 1, y)),
                    cal.get(Calendar.YEAR), cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH)).show();
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dpToPx(12);
        binding.containerFieldDinamis.addView(row, lp);
        mapFieldView.put(field.getFieldId(), et);
    }

    private void tambahFieldDropdown(FormField field) {
        View row = LayoutInflater.from(this)
                .inflate(com.example.experivent.R.layout.item_form_field_input_dropdown, null);
        TextInputLayout til = row.findViewById(com.example.experivent.R.id.tilDinamisDropdown);
        android.widget.AutoCompleteTextView ac = row.findViewById(com.example.experivent.R.id.acDinamis);
        til.setHint(field.getLabel() + (field.isWajib() ? " *" : ""));
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line,
                field.getOpsi() != null ? field.getOpsi() : new ArrayList<>());
        ac.setAdapter(adapter);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dpToPx(12);
        binding.containerFieldDinamis.addView(row, lp);
        mapFieldView.put(field.getFieldId(), ac);
    }

    private void tambahFieldCheckbox(FormField field) {
        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        wlp.bottomMargin = dpToPx(12);

        TextView tvLabel = new TextView(this);
        tvLabel.setText(field.getLabel() + (field.isWajib() ? " *" : ""));
        tvLabel.setTextColor(getColor(com.example.experivent.R.color.text_secondary));
        tvLabel.setTextSize(12f);
        tvLabel.setPadding(dpToPx(4), 0, 0, dpToPx(4));
        wrapper.addView(tvLabel);

        List<CheckBox> cbList = new ArrayList<>();
        if (field.getOpsi() != null) {
            for (String opsi : field.getOpsi()) {
                CheckBox cb = new CheckBox(this);
                cb.setText(opsi);
                cb.setTextColor(getColor(com.example.experivent.R.color.text_primary));
                cb.setTextSize(14f);
                wrapper.addView(cb);
                cbList.add(cb);
            }
        }
        mapCheckboxes.put(field.getFieldId(), cbList);
        binding.containerFieldDinamis.addView(wrapper, wlp);
    }

    // ── Validasi & kumpulkan jawaban dinamis ───────────────────────
    private Map<String, Object> kumpulkanJawabanDinamis() {
        Map<String, Object> jawaban = new HashMap<>();
        List<FormField> fields = event.getFormFields();
        if (fields == null) return jawaban;

        for (FormField field : fields) {
            String id = field.getFieldId();
            if (FormField.TIPE_CHECKBOX.equals(field.getTipe())) {
                List<CheckBox> cbList = mapCheckboxes.get(id);
                List<String> dipilih = new ArrayList<>();
                if (cbList != null)
                    for (CheckBox cb : cbList)
                        if (cb.isChecked()) dipilih.add(cb.getText().toString());
                if (field.isWajib() && dipilih.isEmpty()) {
                    Toast.makeText(this, field.getLabel() + " wajib dipilih minimal satu",
                            Toast.LENGTH_SHORT).show();
                    return null;
                }
                jawaban.put(id, dipilih);
            } else {
                View v = mapFieldView.get(id);
                String nilai = "";
                if (v instanceof TextInputEditText)
                    nilai = ((TextInputEditText) v).getText() != null
                            ? ((TextInputEditText) v).getText().toString().trim() : "";
                else if (v instanceof android.widget.AutoCompleteTextView)
                    nilai = ((android.widget.AutoCompleteTextView) v).getText().toString().trim();
                if (field.isWajib() && nilai.isEmpty()) {
                    Toast.makeText(this, field.getLabel() + " wajib diisi",
                            Toast.LENGTH_SHORT).show();
                    return null;
                }
                jawaban.put(id, nilai);
            }
        }
        return jawaban;
    }

    // ── Proses daftar ──────────────────────────────────────────────
    private void bukaImagePicker() {
        ImagePicker.with(this).compress(1024).maxResultSize(1280, 720)
                .createIntent(intent -> { pickerBukti.launch(intent); return null; });
    }

    private void prosesDaftar() {
        if (event == null) return;

        String nama = binding.etNama.getText().toString().trim();
        String noTelp = binding.etNoTelp.getText().toString().trim();
        String email = binding.etEmail.getText().toString().trim();
        String asal = binding.etAsal.getText().toString().trim();

        if (TextUtils.isEmpty(nama)) {
            binding.etNama.setError("Wajib diisi");
            return;
        }
        if (TextUtils.isEmpty(noTelp) || !Helper.isPhoneValid(noTelp)) {
            binding.etNoTelp.setError("Nomor tidak valid");
            return;
        }
        if (TextUtils.isEmpty(email) || !Helper.isEmailValid(email)) {
            binding.etEmail.setError("Email tidak valid");
            return;
        }
        if (TextUtils.isEmpty(asal)) {
            binding.etAsal.setError("Wajib diisi");
            return;
        }
        if (event.isBerbayar() && uriBukti == null) {
            Toast.makeText(this, "Upload bukti transfer terlebih dahulu", Toast.LENGTH_SHORT).show(); return;
        }

        // ── BARU: validasi nama pemilik rekening untuk event berbayar ──
        String namaPemilikRekening = "";
        if (event.isBerbayar()) {
            namaPemilikRekening = binding.etNamaPemilikRekening.getText().toString().trim();
            if (TextUtils.isEmpty(namaPemilikRekening)) {
                binding.etNamaPemilikRekening.setError(
                        "Wajib diisi agar penyelenggara bisa verifikasi pembayaran");
                binding.etNamaPemilikRekening.requestFocus();
                return;
            }
        }

        Map<String, Object> jawabanDinamis = kumpulkanJawabanDinamis();
        // Event berbayar
        final String finalNamaPemilikRekening = namaPemilikRekening;
        if (event.isBerbayar()) {
            uploadBuktiDanDaftar(nama, noTelp, email, asal,
                    finalNamaPemilikRekening, jawabanDinamis);
        } else {
            // Event gratis — buktiBayarUrl null
            simpanRegistrasi(nama, noTelp, email, asal,
                    "", jawabanDinamis, null);
        }
    }

    // Ubah signature uploadBuktiDanDaftar — tambah parameter namaPemilikRekening
    private void uploadBuktiDanDaftar(String nama, String noTelp, String email,
                                      String asal, String namaPemilikRekening,
                                      Map<String, Object> jawabanDinamis) {
        CloudinaryHelper.upload(this, uriBukti, "bukti_bayar", new CloudinaryHelper.UploadCallback() {
            @Override public void onSuccess(String url) {
                // Update buktiBayarUrl di registrasi, bukan namaPemilikRekening
                runOnUiThread(() -> simpanRegistrasi(nama, noTelp, email, asal,
                        namaPemilikRekening, jawabanDinamis, url));
            }
            @Override public void onError(String pesan) {
                runOnUiThread(() -> {
                    setLoading(false);
                    Toast.makeText(DaftarEventActivity.this,
                            "Gagal upload bukti: " + pesan, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void simpanRegistrasi(String nama, String noTelp, String email,
                                  String asal, String namaPemilikRekening,
                                  Map<String, Object> jawabanDinamis,
                                  String buktiBayarUrl) {
        if (mAuth.getCurrentUser() == null) return;
        String uid   = mAuth.getCurrentUser().getUid();
        long harga = event.isBerbayar() ? event.getHargaTiket() : 0;

        Registrasi reg = new Registrasi(
                eventId, event.getNamaEvent(), uid,
                nama, email, noTelp, asal,
                event.isBerbayar(), harga,
                namaPemilikRekening
        );
        if (buktiBayarUrl != null) reg.setBuktiBayarUrl(buktiBayarUrl);
        reg.setJawabanDinamis(jawabanDinamis);

        db.collection(Konstanta.COL_REGISTRASI).add(reg)
                .addOnSuccessListener(ref -> {
                    ref.update("registrasiId", ref.getId());
                    Helper.simpanNotifikasi(db, event.getPenyelenggaraUid(),
                            "Ada Pendaftaran Baru!",
                            "Ada peserta baru! " + nama + " baru saja mendaftar ke \""
                                    + event.getNamaEvent() + "\""
                                    + (event.isBerbayar() ? ", segera cek dan verifikasi pembayarannya." : "."),
                            "pendaftaran_baru",
                            eventId);

                    if (!event.isBerbayar()) {
                        Helper.simpanNotifikasi(db, uid,
                                "Pendaftaran Berhasil! 🎉",
                                "Terima kasih sudah berpartisipasi di \"" + event.getNamaEvent()
                                        + "\"! Tiket QR kamu sudah aktif. Siapin diri kamu ya! 🎊",
                                "pendaftaran_berhasil",
                                eventId);
                    } else {
                        Helper.simpanNotifikasi(db, uid,
                                "Pendaftaran Dikirim",
                                "Mohon menunggu konfirmasi pembayaranmu untuk \""
                                        + event.getNamaEvent()
                                        + "\" ya. Kami akan memberitahumu segera! 🙏",
                                "menunggu_verifikasi",
                                eventId);
                    }

                    NotifikasiHelper.jadwalkanReminderH1Penyelenggara(
                            DaftarEventActivity.this,
                            event.getPenyelenggaraUid(),
                            eventId,
                            event.getNamaEvent(),
                            event.getLokasi(),
                            event.getTanggalMulai());

                    db.collection(Konstanta.COL_EVENTS).document(eventId)
                            .update("terdaftar",
                                    com.google.firebase.firestore.FieldValue.increment(1));
                    setLoading(false);
                    if (event.isBerbayar()) {
                        Toast.makeText(this,
                                "Pendaftaran dikirim! Menunggu konfirmasi penyelenggara.",
                                Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(this,
                                "Pendaftaran berhasil! Tiket QR sudah tersedia.",
                                Toast.LENGTH_LONG).show();
                        Intent intent = new Intent(this, TiketQrActivity.class);
                        intent.putExtra(Konstanta.KEY_REGISTRASI_ID, ref.getId());
                        startActivity(intent);
                    }
                    finish();
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Toast.makeText(this, "Gagal mendaftar: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    private void setLoading(boolean loading) {
        binding.btnKirim.setEnabled(!loading);
        binding.btnKirim.setText(loading ? "Memproses..." :
                (event != null && event.isBerbayar() ? "Kirim & Daftar" : "Daftar Sekarang"));
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }
}