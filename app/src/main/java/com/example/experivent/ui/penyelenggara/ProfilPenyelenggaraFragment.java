package com.example.experivent.ui.penyelenggara;

import android.os.Bundle;

import com.example.experivent.ui.BaseProfilFragment;
import com.example.experivent.util.Konstanta;

public class ProfilPenyelenggaraFragment extends BaseProfilFragment {

    @Override
    protected String getNamaRole() { return "Penyelenggara"; }

    @Override
    protected String getRoleKonstanta() { return Konstanta.ROLE_PENYELENGGARA; }
}