package com.example.experivent.util;

public class Konstanta {
    // Firestore collections
    public static final String COL_USERS        = "users";
    public static final String COL_EVENTS       = "events";
    public static final String COL_REGISTRASI   = "registrasi";
    public static final String COL_RATINGS      = "ratings";
    public static final String COL_NOTIFIKASI   = "notifikasi";
    public static final String COL_ADMIN        = "admin";
    public static final String EMAIL_ADMIN = "botanicology@gmail.com";

    // Role
    public static final String ROLE_PENYELENGGARA = "penyelenggara";
    public static final String ROLE_PESERTA       = "peserta";
    public static final String ROLE_ADMIN = "admin";

    // Status registrasi
    public static final String STATUS_MENUNGGU  = "menunggu";
    public static final String STATUS_DISETUJUI = "disetujui";
    public static final String STATUS_DITOLAK   = "ditolak";
    public static final String STATUS_HADIR     = "hadir";

    // Status admin event
    public static final String EVENT_MENUNGGU_REVIEW  = "menunggu_review";
    public static final String EVENT_DISETUJUI_ADMIN  = "disetujui_admin";
    public static final String EVENT_DITOLAK_ADMIN    = "ditolak_admin";

    // Status event
    public static final String EVENT_UPCOMING      = "upcoming";
    public static final String EVENT_BERLANGSUNG   = "berlangsung";
    public static final String EVENT_BERAKHIR      = "berakhir";

    // Kategori event
    public static final String[] KATEGORI_LIST = {
            "Seminar", "Workshop", "Konferensi", "Pertunjukan Seni",
            "Olahraga", "Komunitas", "Pameran", "Musik", "Lainnya"
    };

    // Storage paths
    public static final String STORAGE_BANNER      = "banner/";
    public static final String STORAGE_QRIS        = "qris/";
    public static final String STORAGE_BUKTI       = "bukti_bayar/";
    public static final String STORAGE_FOTO        = "foto_profil/";
    public static final String STORAGE_FOTO_PROFIL = "foto_profil/";

    // Intent keys
    public static final String KEY_EVENT_ID        = "event_id";
    public static final String KEY_REGISTRASI_ID   = "registrasi_id";
    public static final String KEY_ROLE            = "role";

    // SharedPreferences
    public static final String PREF_NAME  = "experivent_pref";
    public static final String PREF_ROLE  = "user_role";
    public static final String PREF_UID   = "user_uid";
}