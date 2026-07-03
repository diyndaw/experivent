package com.example.experivent.ui.auth;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.experivent.databinding.ActivityDaftarBinding;
import com.example.experivent.model.User;
import com.example.experivent.ui.penyelenggara.DashboardPenyelenggaraActivity;
import com.example.experivent.ui.peserta.DashboardPesertaActivity;
import com.example.experivent.util.Helper;
import com.example.experivent.util.Konstanta;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class DaftarActivity extends AppCompatActivity {

    private ActivityDaftarBinding binding;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private String role;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDaftarBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        db    = FirebaseFirestore.getInstance();
        role  = getIntent().getStringExtra(Konstanta.KEY_ROLE);
        if (role == null) role = Konstanta.ROLE_PESERTA;

        // Set header sesuai role
        String labelRole = Konstanta.ROLE_PENYELENGGARA.equals(role) ? "Penyelenggara" : "Peserta";
        binding.tvRoleHeader.setText("Daftar sebagai " + labelRole);

        binding.btnDaftar.setOnClickListener(v -> prossesDaftar());
        binding.btnKeLogin.setOnClickListener(v -> {
            Intent intent = new Intent(this, LoginActivity.class);
            intent.putExtra(Konstanta.KEY_ROLE, role);
            startActivity(intent);
            finish();
        });
    }

    private void prossesDaftar() {
        String nama      = binding.etNama.getText().toString().trim();
        String email     = binding.etEmail.getText().toString().trim();
        String noTelp    = binding.etNoTelp.getText().toString().trim();
        String password  = binding.etPassword.getText().toString();
        String konfirmasi = binding.etKonfirmasi.getText().toString();

        // Validasi
        if (TextUtils.isEmpty(nama)) { binding.etNama.setError("Nama wajib diisi"); return; }
        if (TextUtils.isEmpty(email) || !Helper.isEmailValid(email)) { binding.etEmail.setError("Email tidak valid"); return; }
        if (TextUtils.isEmpty(noTelp) || !Helper.isPhoneValid(noTelp)) { binding.etNoTelp.setError("Nomor telepon tidak valid"); return; }
        if (password.length() < 6) { binding.etPassword.setError("Password minimal 6 karakter"); return; }
        if (!password.equals(konfirmasi)) { binding.etKonfirmasi.setError("Password tidak cocok"); return; }

        setLoading(true);
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    String uid = result.getUser().getUid();
                    User user  = new User(uid, nama, email, noTelp, role);

                    db.collection(Konstanta.COL_USERS).document(uid).set(user)
                            .addOnSuccessListener(unused -> {
                                // Simpan role ke SharedPreferences
                                SharedPreferences.Editor pref = getSharedPreferences(Konstanta.PREF_NAME, MODE_PRIVATE).edit();
                                pref.putString(Konstanta.PREF_ROLE, role);
                                pref.putString(Konstanta.PREF_UID, uid);
                                pref.apply();

                                setLoading(false);
                                Toast.makeText(this, "Akun berhasil dibuat!", Toast.LENGTH_SHORT).show();
                                bukaDashboard();
                            })
                            .addOnFailureListener(e -> {
                                setLoading(false);
                                Toast.makeText(this, "Gagal simpan data: " + e.getMessage(), Toast.LENGTH_LONG).show();
                            });
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Toast.makeText(this, "Gagal daftar: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void bukaDashboard() {
        Intent intent;
        if (Konstanta.ROLE_PENYELENGGARA.equals(role)) {
            intent = new Intent(this, DashboardPenyelenggaraActivity.class);
        } else {
            intent = new Intent(this, DashboardPesertaActivity.class);
        }
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }

    private void setLoading(boolean loading) {
        binding.btnDaftar.setEnabled(!loading);
        binding.btnDaftar.setText(loading ? "Memproses..." : "Daftar");
    }
}