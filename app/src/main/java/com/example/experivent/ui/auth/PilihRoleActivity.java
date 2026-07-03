package com.example.experivent.ui.auth;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.experivent.R;
import com.example.experivent.util.Konstanta;

public class PilihRoleActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pilih_role);

        findViewById(R.id.cardPenyelenggara).setOnClickListener(v -> bukaHalamanAuth(Konstanta.ROLE_PENYELENGGARA));
        findViewById(R.id.cardPeserta).setOnClickListener(v -> bukaHalamanAuth(Konstanta.ROLE_PESERTA));
    }

    private void bukaHalamanAuth(String role) {
        Intent intent = new Intent(this, DaftarActivity.class);
        intent.putExtra(Konstanta.KEY_ROLE, role);
        startActivity(intent);
    }
}