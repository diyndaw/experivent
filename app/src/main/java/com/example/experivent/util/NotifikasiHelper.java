package com.example.experivent.util;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;

import com.example.experivent.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Arrays;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

public class NotifikasiHelper {

    private static final String CHANNEL_ID       = "ch_acara";
    private static final String EXTRA_TITLE      = "notif_title";
    private static final String EXTRA_BODY       = "notif_body";
    private static final String EXTRA_EVENT      = "notif_event_id";
    private static final String EXTRA_UID        = "notif_uid";
    private static final String EXTRA_TIPE       = "notif_tipe";

    // ── H-1 reminder untuk PESERTA ───────────────────────────────
    public static void jadwalkanReminderH1(Context context) {
        if (FirebaseAuth.getInstance().getCurrentUser() == null) return;
        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();

        FirebaseFirestore.getInstance()
                .collection(Konstanta.COL_REGISTRASI)
                .whereEqualTo("pesertaUid", uid)
                .whereIn("status", Arrays.asList(
                        Konstanta.STATUS_DISETUJUI, Konstanta.STATUS_HADIR))
                .get()
                .addOnSuccessListener(snap -> {
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        String eventId = doc.getString("eventId");
                        String namaPeserta = doc.getString("namaPeserta");
                        if (eventId == null) continue;

                        FirebaseFirestore.getInstance()
                                .collection(Konstanta.COL_EVENTS).document(eventId).get()
                                .addOnSuccessListener(eventDoc -> {
                                    Long tanggalMulai = eventDoc.getLong("tanggalMulai");
                                    String namaEvent  = eventDoc.getString("namaEvent");
                                    String lokasi     = eventDoc.getString("lokasi");
                                    if (tanggalMulai == null || namaEvent == null) return;

                                    Calendar hMin1 = Calendar.getInstance();
                                    hMin1.setTimeInMillis(tanggalMulai);
                                    hMin1.add(Calendar.DAY_OF_YEAR, -1);
                                    hMin1.set(Calendar.HOUR_OF_DAY, 8);
                                    hMin1.set(Calendar.MINUTE, 0);
                                    hMin1.set(Calendar.SECOND, 0);

                                    if (hMin1.getTimeInMillis() <= System.currentTimeMillis()) return;

                                    String nama  = namaPeserta != null ? namaPeserta : "Kamu";
                                    String title = "⏰ Jangan sampai kelewatan!";
                                    String body  = "Halo " + nama + "! Jangan sampai terlewatkan, "
                                            + namaEvent + " akan berlangsung besok"
                                            + (lokasi != null ? " di " + lokasi : "")
                                            + ". Ditunggu kehadiranmu ya! 🎉";

                                    scheduleAlarm(context, hMin1.getTimeInMillis(),
                                            eventId, uid, title, body, "reminder_h1");
                                });
                    }
                });
    }

    // ── Schedule notif rating setelah event selesai (dipanggil dari ScanQrActivity) ──
    public static void jadwalkanNotifRating(Context context, String pesertaUid,
                                            String namaPeserta, String eventId,
                                            String namaEvent, long tanggalSelesai,
                                            String jamSelesai) {
        // Gabung tanggal selesai + jam selesai
        long tsSelesai = tanggalSelesai;
        if (jamSelesai != null && !jamSelesai.isEmpty()) {
            try {
                String[] parts = jamSelesai.split(":");
                Calendar cal = Calendar.getInstance();
                cal.setTimeInMillis(tanggalSelesai);
                cal.set(Calendar.HOUR_OF_DAY, Integer.parseInt(parts[0]));
                cal.set(Calendar.MINUTE,      Integer.parseInt(parts[1]));
                cal.set(Calendar.SECOND,      0);
                tsSelesai = cal.getTimeInMillis();
            } catch (Exception ignored) {}
        }

        // Kalau jam selesai sudah lewat, jangan schedule
        if (tsSelesai <= System.currentTimeMillis()) return;

        String nama  = namaPeserta != null ? namaPeserta : "Kamu";
        String title = "🌟 Terima kasih sudah hadir!";
        String body  = "Terima kasih sudah hadir di " + namaEvent
                + " hari ini, " + nama + "! Jangan lupa beri rating untuk event ini ya. "
                + "Sampai bertemu di kesempatan selanjutnya! 😊";

        scheduleAlarm(context, tsSelesai, eventId, pesertaUid, title, body, "notif_rating");
    }

    // ── H-1 reminder untuk PENYELENGGARA ─────────────────────────
    public static void jadwalkanReminderH1Penyelenggara(Context context,
                                                        String penyelenggaraUid,
                                                        String eventId,
                                                        String namaEvent,
                                                        String lokasi,
                                                        long tanggalMulai) {
        Calendar hMin1 = Calendar.getInstance();
        hMin1.setTimeInMillis(tanggalMulai);
        hMin1.add(Calendar.DAY_OF_YEAR, -1);
        hMin1.set(Calendar.HOUR_OF_DAY, 7); // penyelenggara dikasih tahu jam 7
        hMin1.set(Calendar.MINUTE, 0);
        hMin1.set(Calendar.SECOND, 0);

        if (hMin1.getTimeInMillis() <= System.currentTimeMillis()) return;

        String title = "📋 Persiapan event besok!";
        String body  = "Besok adalah hari pelaksanaan " + namaEvent
                + (lokasi != null ? " di " + lokasi : "")
                + ". Pastikan semua persiapan sudah siap ya! 💪";

        // reqCode beda dari peserta supaya tidak tabrakan
        scheduleAlarm(context, hMin1.getTimeInMillis(),
                eventId + "_org", penyelenggaraUid, title, body, "reminder_h1_penyelenggara");
    }

    // ── Internal: schedule alarm ──────────────────────────────────
    private static void scheduleAlarm(Context context, long triggerAt,
                                      String reqCodeKey, String uid,
                                      String title, String body, String tipe) {
        AlarmManager alarmMgr = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmMgr == null) return;

        Intent intent = new Intent(context, NotifikasiBroadcastReceiver.class);
        intent.putExtra(EXTRA_TITLE,  title);
        intent.putExtra(EXTRA_BODY,   body);
        intent.putExtra(EXTRA_EVENT,  reqCodeKey);
        intent.putExtra(EXTRA_UID,    uid);
        intent.putExtra(EXTRA_TIPE,   tipe);

        int reqCode = (reqCodeKey + uid).hashCode();
        PendingIntent pi = PendingIntent.getBroadcast(context, reqCode, intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                && !alarmMgr.canScheduleExactAlarms()) {
            alarmMgr.set(AlarmManager.RTC_WAKEUP, triggerAt, pi);
        } else {
            alarmMgr.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
        }
    }

    // ── BroadcastReceiver ─────────────────────────────────────────
    public static class NotifikasiBroadcastReceiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            String title   = intent.getStringExtra(EXTRA_TITLE);
            String body    = intent.getStringExtra(EXTRA_BODY);
            String eventId = intent.getStringExtra(EXTRA_EVENT);
            String uid     = intent.getStringExtra(EXTRA_UID);
            String tipe    = intent.getStringExtra(EXTRA_TIPE);

            tampilkanNotifSistem(context, title, body);
            simpanKeFirestore(uid, title, body, tipe,
                    eventId != null ? eventId.replace("_org", "") : null);
        }

        private void tampilkanNotifSistem(Context context, String title, String body) {
            NotificationManager mgr =
                    (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (mgr == null) return;

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationChannel ch = new NotificationChannel(
                        CHANNEL_ID, "Pengingat Acara", NotificationManager.IMPORTANCE_HIGH);
                mgr.createNotificationChannel(ch);
            }

            mgr.notify((int) System.currentTimeMillis(),
                    new NotificationCompat.Builder(context, CHANNEL_ID)
                            .setSmallIcon(android.R.drawable.ic_dialog_info)
                            .setContentTitle(title)
                            .setContentText(body)
                            .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                            .setAutoCancel(true)
                            .setPriority(NotificationCompat.PRIORITY_HIGH)
                            .build());
        }

        private void simpanKeFirestore(String uid, String title, String body,
                                       String tipe, String eventId) {
            if (uid == null || uid.isEmpty()) return;

            Map<String, Object> notif = new HashMap<>();
            notif.put("uid",       uid);
            notif.put("title",     title);
            notif.put("body",      body);
            notif.put("tipe",      tipe != null ? tipe : "acara");
            notif.put("eventId",   eventId);
            notif.put("dibaca",    false);
            notif.put("createdAt", System.currentTimeMillis());

            FirebaseFirestore.getInstance()
                    .collection(Konstanta.COL_NOTIFIKASI).add(notif);
        }
    }
}