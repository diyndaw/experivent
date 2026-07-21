package com.example.experivent.util;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.Map;

public class Helper {

    // Notif ke penyelenggara saat event di-approve admin
    public static void notifEventDisetujuiAdmin(FirebaseFirestore db,
                                                String penyelenggaraUid,
                                                String namaEvent,
                                                String eventId) {
        simpanNotifikasi(db, penyelenggaraUid,
                "Event Disetujui ✓",
                "Event \"" + namaEvent + "\" kamu telah disetujui oleh admin "
                        + "dan sekarang sudah tampil ke publik!",
                "event_disetujui_admin",
                eventId);
    }

    // Notif ke penyelenggara saat event ditolak admin
    public static void notifEventDitolakAdmin(FirebaseFirestore db,
                                              String penyelenggaraUid,
                                              String namaEvent,
                                              String eventId,
                                              String catatan) {
        simpanNotifikasi(db, penyelenggaraUid,
                "Event Perlu Diperbaiki",
                "Event \"" + namaEvent + "\" belum dapat ditampilkan. "
                        + "Catatan admin: " + catatan,
                "event_ditolak_admin",
                eventId);
    }

    // ── Notifikasi ─────────────────────────────────────────────
    public static void simpanNotifikasi(FirebaseFirestore db, String uidPenerima,
                                        String judul, String isi,
                                        String tipe, String eventId) {
        if (uidPenerima == null || uidPenerima.isEmpty()) return;
        Map<String, Object> notif = new HashMap<>();
        notif.put("uid",       uidPenerima);
        notif.put("title",     judul);
        notif.put("body",      isi);
        notif.put("tipe",      tipe);
        notif.put("eventId",   eventId);
        notif.put("dibaca",    false);
        notif.put("createdAt", System.currentTimeMillis());
        db.collection(Konstanta.COL_NOTIFIKASI).add(notif)
                .addOnFailureListener(err ->
                        android.util.Log.e("NOTIF", "Gagal simpan: " + err.getMessage()));
    }

    // ── Format tanggal ─────────────────────────────────────────
    public static String formatTanggal(long timestamp) {
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMMM yyyy", new Locale("id", "ID"));
        return sdf.format(new Date(timestamp));
    }

    public static String formatTanggalPendek(long timestamp) {
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", new Locale("id", "ID"));
        return sdf.format(new Date(timestamp));
    }

    public static String formatTanggalWaktu(long timestamp) {
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, HH:mm", new Locale("id", "ID"));
        return sdf.format(new Date(timestamp));
    }

    // ── Format harga ───────────────────────────────────────────
    public static String formatRupiah(long nominal) {
        NumberFormat nf = NumberFormat.getInstance(new Locale("id", "ID"));
        return "Rp " + nf.format(nominal);
    }

    // ── Hitung jarak (Haversine) ───────────────────────────────
    public static double hitungJarak(double lat1, double lon1, double lat2, double lon2) {
        final double R = 6371; // radius bumi dalam km
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }

    public static String formatJarak(double jarakKm) {
        if (jarakKm < 1) {
            return (int)(jarakKm * 1000) + " m dari kamu";
        } else {
            return String.format(Locale.getDefault(), "%.1f km dari kamu", jarakKm);
        }
    }

    // ── Validasi ───────────────────────────────────────────────
    public static boolean isEmailValid(String email) {
        return android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches();
    }

    public static boolean isPhoneValid(String phone) {
        return phone.matches("^[0-9]{9,13}$");
    }
}