package com.example.experivent.ui.auth;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.experivent.databinding.ActivityAuthBinding;
import com.example.experivent.model.User;
import com.example.experivent.ui.admin.DashboardAdminActivity;
import com.example.experivent.ui.penyelenggara.DashboardPenyelenggaraActivity;
import com.example.experivent.ui.peserta.DashboardPesertaActivity;
import com.example.experivent.util.ExperiventFcmService;
import com.example.experivent.util.Helper;
import com.example.experivent.util.Konstanta;
import com.google.android.material.tabs.TabLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class AuthActivity extends AppCompatActivity {

    private ActivityAuthBinding binding;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    private String role    = Konstanta.ROLE_PENYELENGGARA;
    private boolean isLogin = true; // true = form login, false = form daftar

    // Easter egg admin
    private int tapCount   = 0;
    private long lastTap   = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAuthBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        db    = FirebaseFirestore.getInstance();

        setupTabRole();
        setupTabForm();
        updateTampilan();

        binding.btnAksi.setOnClickListener(v -> {
            if (isLogin) prosesLogin();
            else prosesDaftar();
        });

    }

    // ── Tab Role ──────────────────────────────────────────────────
    private void setupTabRole() {
        binding.tabRole.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) {
                role = tab.getPosition() == 0
                        ? Konstanta.ROLE_PENYELENGGARA
                        : Konstanta.ROLE_PESERTA;
                bersihkanForm();
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    // ── Tab Form ──────────────────────────────────────────────────
    private void setupTabForm() {
        binding.tabForm.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) {
                isLogin = tab.getPosition() == 0;
                updateTampilan();
                bersihkanForm();
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void updateTampilan() {
        if (isLogin) {
            // Sembunyikan field khusus daftar
            binding.tilNama.setVisibility(View.GONE);
            binding.tilNoTelp.setVisibility(View.GONE);
            binding.tilKonfirmasi.setVisibility(View.GONE);
            binding.btnAksi.setText("Masuk");
        } else {
            // Tampilkan field khusus daftar
            binding.tilNama.setVisibility(View.VISIBLE);
            binding.tilNoTelp.setVisibility(View.VISIBLE);
            binding.tilKonfirmasi.setVisibility(View.VISIBLE);
            binding.btnAksi.setText("Daftar");
        }
    }

    private void bersihkanForm() {
        binding.etEmail.setText("");
        binding.etPassword.setText("");
        binding.etNama.setText("");
        binding.etNoTelp.setText("");
        binding.etKonfirmasi.setText("");
    }

    // ── Proses Login ──────────────────────────────────────────────
    private void prosesLogin() {
        String email    = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString();

        if (email.isEmpty())    { binding.etEmail.setError("Wajib diisi"); return; }
        if (password.isEmpty()) { binding.etPassword.setError("Wajib diisi"); return; }

        setLoading(true);
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    String uid = result.getUser().getUid();
                    db.collection(Konstanta.COL_USERS).document(uid).get()
                            .addOnSuccessListener(doc -> {
                                String roleAkun = doc.getString("role");

                                // Cek cocok dengan tab yang dipilih
                                if (!role.equals(roleAkun)) {
                                    FirebaseAuth.getInstance().signOut();
                                    setLoading(false);
                                    String roleBenar = Konstanta.ROLE_PENYELENGGARA.equals(roleAkun)
                                            ? "Penyelenggara" : "Peserta";
                                    Toast.makeText(this,
                                            "Akun ini terdaftar sebagai "
                                                    + roleBenar
                                                    + ". Pilih tab yang benar.",
                                            Toast.LENGTH_LONG).show();
                                    return;
                                }

                                // Simpan SharedPreferences
                                getSharedPreferences(Konstanta.PREF_NAME, MODE_PRIVATE)
                                        .edit()
                                        .putString(Konstanta.PREF_ROLE, role)
                                        .putString(Konstanta.PREF_UID, uid)
                                        .apply();

                                ExperiventFcmService.updateTokenJikaPerlu(this);
                                setLoading(false);
                                bukaDashboard(role);
                            })
                            .addOnFailureListener(e -> {
                                setLoading(false);
                                Toast.makeText(this, "Gagal verifikasi akun",
                                        Toast.LENGTH_SHORT).show();
                            });
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Toast.makeText(this, "Email atau password salah",
                            Toast.LENGTH_SHORT).show();
                });
    }

    // ── Proses Daftar ─────────────────────────────────────────────
    private void prosesDaftar() {
        String nama      = binding.etNama.getText().toString().trim();
        String email     = binding.etEmail.getText().toString().trim();
        String noTelp    = binding.etNoTelp.getText().toString().trim();
        String password  = binding.etPassword.getText().toString();
        String konfirmasi = binding.etKonfirmasi.getText().toString();

        if (nama.isEmpty())     { binding.etNama.setError("Wajib diisi"); return; }
        if (!Helper.isEmailValid(email)) { binding.etEmail.setError("Email tidak valid"); return; }
        if (!Helper.isPhoneValid(noTelp)) { binding.etNoTelp.setError("Nomor tidak valid"); return; }
        if (password.length() < 6) { binding.etPassword.setError("Minimal 6 karakter"); return; }
        if (!password.equals(konfirmasi)) { binding.etKonfirmasi.setError("Password tidak cocok"); return; }

        setLoading(true);
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    String uid = result.getUser().getUid();
                    User user  = new User(uid, nama, email, noTelp, role);
                    db.collection(Konstanta.COL_USERS).document(uid).set(user)
                            .addOnSuccessListener(unused -> {
                                getSharedPreferences(Konstanta.PREF_NAME, MODE_PRIVATE)
                                        .edit()
                                        .putString(Konstanta.PREF_ROLE, role)
                                        .putString(Konstanta.PREF_UID, uid)
                                        .apply();
                                setLoading(false);
                                Toast.makeText(this, "Akun berhasil dibuat!",
                                        Toast.LENGTH_SHORT).show();
                                bukaDashboard(role);
                            })
                            .addOnFailureListener(e -> {
                                setLoading(false);
                                Toast.makeText(this, "Gagal simpan data: " + e.getMessage(),
                                        Toast.LENGTH_LONG).show();
                            });
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Toast.makeText(this, "Gagal daftar: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    // ── Navigasi Dashboard ────────────────────────────────────────
    private void bukaDashboard(String role) {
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
        binding.btnAksi.setEnabled(!loading);
        binding.btnAksi.setText(loading ? "Memproses..."
                : (isLogin ? "Masuk" : "Daftar"));
    }
}