package com.example.experivent.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.example.experivent.databinding.ActivityProfilBinding;
import com.example.experivent.ui.auth.AuthActivity;
import com.example.experivent.ui.auth.LoginActivity;
import com.example.experivent.util.CloudinaryHelper;
import com.example.experivent.util.Helper;
import com.example.experivent.util.Konstanta;
import com.github.dhaval2404.imagepicker.ImagePicker;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public abstract class BaseProfilFragment extends Fragment {

    // Pakai binding yang sama dengan activity_profil.xml (tidak perlu buat layout baru)
    private ActivityProfilBinding binding;
    protected FirebaseFirestore db;
    protected FirebaseAuth mAuth;
    private Uri uriFotoBaru;

    protected abstract String getNamaRole();
    protected abstract String getRoleKonstanta();

    // ── Image picker launcher ────────────────────────────────────
    private final ActivityResultLauncher<Intent> pickerFoto =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == getActivity().RESULT_OK
                        && result.getData() != null) {
                    uriFotoBaru = result.getData().getData();
                    binding.imgFoto.setImageURI(uriFotoBaru);
                    binding.tvInisialFoto.setVisibility(View.GONE);
                    uploadFoto();
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        // Pakai layout activity_profil.xml yang sudah ada — tidak perlu buat fragment_profil.xml
        binding = ActivityProfilBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        db    = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        // Sembunyikan toolbar (fragment tidak butuh toolbar sendiri,
        // sudah ada toolbar di Dashboard)
        binding.toolbar.setVisibility(View.GONE);

        binding.tvRole.setText(getNamaRole());
        muatDataProfil();

        binding.btnEditFoto.setOnClickListener(v -> bukaImagePicker());
        binding.btnSimpan.setOnClickListener(v -> simpanProfil());
        binding.btnGantiPassword.setOnClickListener(v -> kirimEmailGantiPassword());
        binding.btnLogout.setOnClickListener(v -> logout());
    }

    // ── Muat data profil dari Firestore ──────────────────────────
    private void muatDataProfil() {
        if (mAuth.getCurrentUser() == null) return;
        db.collection(Konstanta.COL_USERS)
                .document(mAuth.getCurrentUser().getUid()).get()
                .addOnSuccessListener(doc -> {
                    if (binding == null) return; // fragment sudah detach
                    String nama   = doc.getString("nama");
                    String email  = doc.getString("email");
                    String noTelp = doc.getString("noTelp");
                    String foto   = doc.getString("fotoUrl");

                    if (nama != null) {
                        binding.etNama.setText(nama);
                        binding.tvNama.setText(nama);
                        binding.tvInisialFoto.setText(
                                String.valueOf(nama.charAt(0)).toUpperCase());
                    }
                    if (email != null)  binding.etEmail.setText(email);
                    if (noTelp != null) binding.etNoTelp.setText(noTelp);
                    if (foto != null && !foto.isEmpty()) {
                        binding.tvInisialFoto.setVisibility(View.GONE);
                        Glide.with(this).load(foto).circleCrop().into(binding.imgFoto);
                    }
                });
    }

    // ── Foto profil ───────────────────────────────────────────────
    private void bukaImagePicker() {
        ImagePicker.with(this)
                .crop(1f, 1f).compress(512).maxResultSize(400, 400)
                .createIntent(intent -> { pickerFoto.launch(intent); return null; });
    }

    private void uploadFoto() {
        if (uriFotoBaru == null || mAuth.getCurrentUser() == null) return;
        binding.btnSimpan.setEnabled(false);
        String uid = mAuth.getCurrentUser().getUid();

        CloudinaryHelper.upload(requireContext(), uriFotoBaru, "foto_profil",
                new CloudinaryHelper.UploadCallback() {
                    @Override public void onSuccess(String url) {
                        if (getActivity() == null) return;
                        getActivity().runOnUiThread(() -> {
                            if (binding == null) return;
                            db.collection(Konstanta.COL_USERS).document(uid)
                                    .update("fotoUrl", url);
                            binding.btnSimpan.setEnabled(true);
                            Toast.makeText(requireContext(),
                                    "Foto berhasil diperbarui", Toast.LENGTH_SHORT).show();
                        });
                    }
                    @Override public void onError(String pesan) {
                        if (getActivity() == null) return;
                        getActivity().runOnUiThread(() -> {
                            if (binding == null) return;
                            binding.btnSimpan.setEnabled(true);
                            Toast.makeText(requireContext(),
                                    "Gagal upload foto: " + pesan, Toast.LENGTH_SHORT).show();
                        });
                    }
                });
    }

    // ── Simpan profil ─────────────────────────────────────────────
    private void simpanProfil() {
        String nama   = binding.etNama.getText().toString().trim();
        String noTelp = binding.etNoTelp.getText().toString().trim();

        if (TextUtils.isEmpty(nama)) {
            binding.etNama.setError("Nama tidak boleh kosong"); return;
        }
        if (!TextUtils.isEmpty(noTelp) && !Helper.isPhoneValid(noTelp)) {
            binding.etNoTelp.setError("Nomor tidak valid"); return;
        }
        if (mAuth.getCurrentUser() == null) return;

        binding.btnSimpan.setEnabled(false);
        Map<String, Object> update = new HashMap<>();
        update.put("nama", nama);
        update.put("noTelp", noTelp);

        db.collection(Konstanta.COL_USERS)
                .document(mAuth.getCurrentUser().getUid())
                .update(update)
                .addOnSuccessListener(unused -> {
                    if (binding == null) return;
                    binding.tvNama.setText(nama);
                    binding.tvInisialFoto.setText(
                            String.valueOf(nama.charAt(0)).toUpperCase());
                    binding.btnSimpan.setEnabled(true);
                    Toast.makeText(requireContext(),
                            "Profil berhasil disimpan ✓", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    if (binding == null) return;
                    binding.btnSimpan.setEnabled(true);
                    Toast.makeText(requireContext(),
                            "Gagal menyimpan: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    // ── Ganti password ────────────────────────────────────────────
    private void kirimEmailGantiPassword() {
        if (mAuth.getCurrentUser() == null
                || mAuth.getCurrentUser().getEmail() == null) return;
        mAuth.sendPasswordResetEmail(mAuth.getCurrentUser().getEmail())
                .addOnSuccessListener(unused ->
                        new AlertDialog.Builder(requireContext())
                                .setTitle("Email Terkirim")
                                .setMessage("Link ganti password sudah dikirim ke "
                                        + mAuth.getCurrentUser().getEmail())
                                .setPositiveButton("OK", null).show())
                .addOnFailureListener(e ->
                        Toast.makeText(requireContext(),
                                "Gagal kirim email: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show());
    }

    // ── Logout ────────────────────────────────────────────────────
    private void logout() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Logout")
                .setMessage("Yakin ingin keluar dari akun?")
                .setPositiveButton("Logout", (d, w) -> {
                    FirebaseAuth.getInstance().signOut();
                    requireActivity()
                            .getSharedPreferences(Konstanta.PREF_NAME,
                                    requireActivity().MODE_PRIVATE)
                            .edit().clear().apply();
                    Intent intent = new Intent(requireContext(), AuthActivity.class);
                    intent.putExtra(Konstanta.KEY_ROLE, getRoleKonstanta());
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                            | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                })
                .setNegativeButton("Batal", null).show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}