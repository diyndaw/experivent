package com.example.experivent.ui.auth;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;

import androidx.appcompat.app.AppCompatActivity;

import com.example.experivent.R;
import com.example.experivent.ui.penyelenggara.DashboardPenyelenggaraActivity;
import com.example.experivent.ui.peserta.DashboardPesertaActivity;
import com.example.experivent.util.Konstanta;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        new Handler().postDelayed(() -> {
            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            if (user != null) {
                // Sudah login, cek role dan langsung ke dashboard
                SharedPreferences pref = getSharedPreferences(Konstanta.PREF_NAME, MODE_PRIVATE);
                String role = pref.getString(Konstanta.PREF_ROLE, "");
                if (Konstanta.ROLE_PENYELENGGARA.equals(role)) {
                    startActivity(new Intent(this, DashboardPenyelenggaraActivity.class));
                } else if (Konstanta.ROLE_PESERTA.equals(role)) {
                    startActivity(new Intent(this, DashboardPesertaActivity.class));
                } else {
                    // Role tidak diketahui, kembali ke pilih role
                    FirebaseAuth.getInstance().signOut();
                    startActivity(new Intent(this, PilihRoleActivity.class));
                }
            } else {
                startActivity(new Intent(this, PilihRoleActivity.class));
            }
            finish();
        }, 1800);
    }
}