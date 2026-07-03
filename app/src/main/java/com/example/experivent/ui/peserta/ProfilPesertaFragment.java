package com.example.experivent.ui.peserta;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.experivent.ui.BaseProfilFragment;
import com.example.experivent.util.Konstanta;

public class ProfilPesertaFragment extends BaseProfilFragment {

    @Override
    protected String getNamaRole() { return "Peserta"; }

    @Override
    protected String getRoleKonstanta() { return Konstanta.ROLE_PESERTA; }
}