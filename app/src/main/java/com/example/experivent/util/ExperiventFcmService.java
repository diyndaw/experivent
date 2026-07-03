package com.example.experivent.util;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import androidx.core.app.NotificationCompat;

import com.example.experivent.R;
import com.example.experivent.ui.peserta.DashboardPesertaActivity;
import com.example.experivent.ui.peserta.DetailEventPesertaActivity;
import com.example.experivent.ui.penyelenggara.DashboardPenyelenggaraActivity;
import com.example.experivent.ui.penyelenggara.DetailEventPenyelenggaraActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.HashMap;
import java.util.Map;

public class ExperiventFcmService extends FirebaseMessagingService {

    private static final String CHANNEL_UMUM     = "ch_umum";
    private static final String CHANNEL_PEMBAYARAN = "ch_pembayaran";
    private static final String CHANNEL_ACARA    = "ch_acara";

    @Override
    public void onMessageReceived(RemoteMessage message) {
        super.onMessageReceived(message);

        // Ambil data payload
        Map<String, String> data = message.getData();
        String tipe    = data.getOrDefault("tipe", "umum");
        String eventId = data.get("eventId");

        String title, body;
        if (message.getNotification() != null) {
            title = message.getNotification().getTitle();
            body  = message.getNotification().getBody();
        } else {
            title = data.getOrDefault("title", "Experivent");
            body  = data.getOrDefault("body", "");
        }

        // Simpan ke Firestore koleksi notifikasi agar bisa dibaca di app
        simpanNotifikasiLokal(title, body, tipe, eventId);

        // Tampilkan notifikasi sistem
        tampilkanNotifikasi(title, body, tipe, eventId);
    }

    @Override
    public void onNewToken(String token) {
        super.onNewToken(token);
        // Simpan FCM token ke Firestore user document
        simpanFcmToken(token);
    }

    private void simpanFcmToken(String token) {
        if (FirebaseAuth.getInstance().getCurrentUser() == null) return;
        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();

        Map<String, Object> update = new HashMap<>();
        update.put("fcmToken", token);
        FirebaseFirestore.getInstance()
                .collection(Konstanta.COL_USERS)
                .document(uid)
                .update(update);

        // Simpan juga di SharedPreferences untuk akses offline
        getSharedPreferences(Konstanta.PREF_NAME, Context.MODE_PRIVATE)
                .edit().putString("fcm_token", token).apply();
    }

    private void simpanNotifikasiLokal(String title, String body, String tipe, String eventId) {
        if (FirebaseAuth.getInstance().getCurrentUser() == null) return;
        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();

        Map<String, Object> notif = new HashMap<>();
        notif.put("uid",       uid);
        notif.put("title",     title);
        notif.put("body",      body);
        notif.put("tipe",      tipe);
        notif.put("eventId",   eventId);
        notif.put("dibaca",    false);
        notif.put("createdAt", System.currentTimeMillis());

        FirebaseFirestore.getInstance()
                .collection(Konstanta.COL_NOTIFIKASI)
                .add(notif);
    }

    private void tampilkanNotifikasi(String title, String body, String tipe, String eventId) {
        buatChannel();

        String channelId = getChannelId(tipe);
        Intent intent    = buatIntent(tipe, eventId);
        PendingIntent pi = PendingIntent.getActivity(this, (int) System.currentTimeMillis(),
                intent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(this, channelId)
                        .setSmallIcon(android.R.drawable.ic_dialog_info)
                        .setContentTitle(title)
                        .setContentText(body)
                        .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                        .setAutoCancel(true)
                        .setContentIntent(pi)
                        .setPriority(NotificationCompat.PRIORITY_HIGH);

        NotificationManager mgr = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        mgr.notify((int) System.currentTimeMillis(), builder.build());
    }

    private void buatChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager mgr = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

        mgr.createNotificationChannel(new NotificationChannel(
                CHANNEL_UMUM, "Umum", NotificationManager.IMPORTANCE_DEFAULT));
        mgr.createNotificationChannel(new NotificationChannel(
                CHANNEL_PEMBAYARAN, "Pembayaran", NotificationManager.IMPORTANCE_HIGH));
        mgr.createNotificationChannel(new NotificationChannel(
                CHANNEL_ACARA, "Pengingat Acara", NotificationManager.IMPORTANCE_HIGH));
    }

    private String getChannelId(String tipe) {
        if ("pembayaran".equals(tipe)) return CHANNEL_PEMBAYARAN;
        if ("acara".equals(tipe))      return CHANNEL_ACARA;
        return CHANNEL_UMUM;
    }

    private Intent buatIntent(String tipe, String eventId) {
        SharedPreferences pref = getSharedPreferences(Konstanta.PREF_NAME, Context.MODE_PRIVATE);
        String role = pref.getString(Konstanta.PREF_ROLE, "");

        Intent intent;
        boolean isPenyelenggara = Konstanta.ROLE_PENYELENGGARA.equals(role);

        if (eventId != null && !eventId.isEmpty()) {
            // Deep link ke detail event
            intent = new Intent(this, isPenyelenggara
                    ? DetailEventPenyelenggaraActivity.class
                    : DetailEventPesertaActivity.class);
            intent.putExtra(Konstanta.KEY_EVENT_ID, eventId);
        } else {
            // Fallback ke dashboard
            intent = new Intent(this, isPenyelenggara
                    ? DashboardPenyelenggaraActivity.class
                    : DashboardPesertaActivity.class);
        }

        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return intent;
    }

    // ── Static helper: panggil saat login untuk update/refresh token ──
    public static void updateTokenJikaPerlu(Context context) {
        com.google.firebase.messaging.FirebaseMessaging.getInstance().getToken()
                .addOnSuccessListener(token -> {
                    if (FirebaseAuth.getInstance().getCurrentUser() == null) return;
                    String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();

                    Map<String, Object> update = new HashMap<>();
                    update.put("fcmToken", token);
                    FirebaseFirestore.getInstance()
                            .collection(Konstanta.COL_USERS).document(uid).update(update);
                });
    }
}