package com.example.experivent.ui.peserta;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.experivent.adapter.NotifikasiAdapter;
import com.example.experivent.databinding.FragmentNotifikasiBinding;
import com.example.experivent.util.Konstanta;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class NotifikasiPesertaFragment extends Fragment {

    private FragmentNotifikasiBinding binding;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private NotifikasiAdapter adapter;
    private final List<Map<String, Object>> listNotif = new ArrayList<>();
    private final List<String> docIds = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentNotifikasiBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        db    = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        adapter = new NotifikasiAdapter(requireContext(), listNotif, docIds);
        binding.rvNotifikasi.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvNotifikasi.setAdapter(adapter);

        adapter.setOnItemClickListener((notif, docId) -> {
            db.collection(Konstanta.COL_NOTIFIKASI).document(docId)
                    .update("dibaca", true);
            notif.put("dibaca", true);
            adapter.notifyDataSetChanged();

            String eventId = (String) notif.get("eventId");
            if (eventId != null && !eventId.isEmpty()) {
                Intent intent = new Intent(requireContext(), DetailEventPesertaActivity.class);
                intent.putExtra(Konstanta.KEY_EVENT_ID, eventId);
                startActivity(intent);
            }
        });

        binding.swipeRefresh.setOnRefreshListener(this::muatNotifikasi);
        muatNotifikasi();
    }

    public void muatNotifikasi() {
        if (binding == null || mAuth.getCurrentUser() == null) return;
        String uid = mAuth.getCurrentUser().getUid();
        binding.swipeRefresh.setRefreshing(true);

        db.collection(Konstanta.COL_NOTIFIKASI)
                .whereEqualTo("uid", uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .get()
                .addOnSuccessListener(snap -> {
                    if (binding == null) return;
                    listNotif.clear();
                    docIds.clear();
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        listNotif.add(doc.getData());
                        docIds.add(doc.getId());
                    }
                    adapter.notifyDataSetChanged();
                    boolean kosong = listNotif.isEmpty();
                    binding.layoutEmpty.setVisibility(kosong ? View.VISIBLE : View.GONE);
                    binding.rvNotifikasi.setVisibility(kosong ? View.GONE : View.VISIBLE);
                    binding.swipeRefresh.setRefreshing(false);
                })
                .addOnFailureListener(e -> {
                    if (binding != null) binding.swipeRefresh.setRefreshing(false);
                });
    }

    @Override
    public void onResume() {
        super.onResume();
        muatNotifikasi();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}