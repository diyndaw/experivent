package com.example.experivent.ui.auth;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.experivent.databinding.ActivityLoginBinding;
import com.example.experivent.ui.penyelenggara.DashboardPenyelenggaraActivity;
import com.example.experivent.ui.peserta.DashboardPesertaActivity;
import com.example.experivent.util.Konstanta;
import com.google.firebase.auth.FirebaseAuth;
import com.example.experivent.util.ExperiventFcmService;
import com.google.firebase.firestore.FirebaseFirestore;

public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private FirebaseAuth mAuth;
    private String role;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        role  = getIntent().getStringExtra(Konstanta.KEY_ROLE);
        if (role == null) role = Konstanta.ROLE_PESERTA;

        String labelRole = Konstanta.ROLE_PENYELENGGARA.equals(role) ? "Penyelenggara" : "Peserta";
        binding.tvRoleHeader.setText("Login sebagai " + labelRole);

        binding.btnLogin.setOnClickListener(v -> proseLogin());

        binding.btnKeDaftar.setOnClickListener(v -> {
            Intent intent = new Intent(this, DaftarActivity.class);
            intent.putExtra(Konstanta.KEY_ROLE, role);
            startActivity(intent);
            finish();
        });

        binding.btnGantiRole.setOnClickListener(v -> {
            startActivity(new Intent(this, PilihRoleActivity.class));
            finishAffinity();
        });
    }

    private void proseLogin() {
        String email    = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString();

        if (TextUtils.isEmpty(email)) { binding.etEmail.setError("Email wajib diisi"); return; }
        if (TextUtils.isEmpty(password)) { binding.etPassword.setError("Password wajib diisi"); return; }

        setLoading(true);
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    String uid = result.getUser().getUid();

                    // Verifikasi role di Firestore cocok dengan yang dipilih
                    FirebaseFirestore.getInstance()
                            .collection(Konstanta.COL_USERS).document(uid).get()
                            .addOnSuccessListener(doc -> {
                                String roleAkun = doc.getString("role");
                                if (!role.equals(roleAkun)) {
                                    // Role salah
                                    FirebaseAuth.getInstance().signOut();
                                    setLoading(false);
                                    String roleBenar = Konstanta.ROLE_PENYELENGGARA.equals(roleAkun) ? "Penyelenggara" : "Peserta";
                                    Toast.makeText(this,
                                            "Akun ini terdaftar sebagai " + roleBenar + ". Silakan pilih role yang benar.",
                                            Toast.LENGTH_LONG).show();
                                    return;
                                }

                                // Simpan ke SharedPreferences
                                SharedPreferences.Editor pref = getSharedPreferences(Konstanta.PREF_NAME, MODE_PRIVATE).edit();
                                pref.putString(Konstanta.PREF_ROLE, role);
                                pref.putString(Konstanta.PREF_UID, uid);
                                pref.apply();

                                // Update FCM token ke Firestore
                                ExperiventFcmService.updateTokenJikaPerlu(LoginActivity.this);
                                setLoading(false);
                                bukaDashboard();
                            })
                            .addOnFailureListener(e -> {
                                setLoading(false);
                                Toast.makeText(this, "Gagal verifikasi akun", Toast.LENGTH_SHORT).show();
                            });
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Toast.makeText(this, "Email atau password salah", Toast.LENGTH_SHORT).show();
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
        binding.btnLogin.setEnabled(!loading);
        binding.btnLogin.setText(loading ? "Memproses..." : "Login");
    }
}