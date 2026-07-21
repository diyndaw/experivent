package com.example.experivent.model;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class Event {
    private String eventId;
    private String penyelenggaraUid;
    private String namaPenyelenggara;
    private String namaEvent;
    private String deskripsi;
    private String kategori;
    private String lokasi;
    private double latitude;
    private double longitude;
    private long tanggalMulai;
    private long tanggalSelesai;
    private String jamMulai;
    private String jamSelesai;
    private int kuota;
    private int terdaftar;
    private boolean berbayar;
    private long hargaTiket;
    private String bannerUrl;
    private String qrisUrl;
    private String noRekening;
    private String namaRekening;

    private String statusAdmin;   // "menunggu_review" | "disetujui_admin" | "ditolak_admin"
    private String catatanAdmin;  // alasan penolakan dari admin
    public String getStatusAdmin() { return statusAdmin; }
    public void setStatusAdmin(String v) { statusAdmin = v; }
    public String getCatatanAdmin() { return catatanAdmin; }
    public void setCatatanAdmin(String v) { catatanAdmin = v; }

    private double ratingRataRata;
    private int jumlahRating;
    private long createdAt;
    private List<FormField> formFields;
    private List<MetodePembayaran> metodePembayaran;

    public Event() {
        this.terdaftar      = 0;
        this.ratingRataRata = 0;
        this.jumlahRating   = 0;
    }

    // ── Helper status ─────────────────────────────────────────
    public String getStatus() {
        long now             = System.currentTimeMillis();
        long tsMulaiAktual   = gabungTanggalJam(tanggalMulai, jamMulai);
        long tsSelesaiAktual = gabungTanggalJam(tanggalSelesai, jamSelesai);

        if (now < tsMulaiAktual)    return "upcoming";
        if (now <= tsSelesaiAktual) return "berlangsung";
        return "berakhir";
    }

    private long gabungTanggalJam(long tanggalMs, String jam) {
        if (jam == null || jam.isEmpty()) return tanggalMs;
        try {
            String[] parts = jam.split(":");
            int hour = Integer.parseInt(parts[0]);
            int min  = Integer.parseInt(parts[1]);
            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(tanggalMs);
            cal.set(Calendar.HOUR_OF_DAY, hour);
            cal.set(Calendar.MINUTE,      min);
            cal.set(Calendar.SECOND,      0);
            cal.set(Calendar.MILLISECOND, 0);
            return cal.getTimeInMillis();
        } catch (Exception e) {
            return tanggalMs;
        }
    }

    public boolean isSisaKuota() {
        return terdaftar < kuota;
    }

    // ── Getters & Setters ─────────────────────────────────────
    public String getEventId() { return eventId; }
    public void setEventId(String v) { eventId = v; }
    public String getPenyelenggaraUid() { return penyelenggaraUid; }
    public void setPenyelenggaraUid(String v) { penyelenggaraUid = v; }
    public String getNamaPenyelenggara() { return namaPenyelenggara; }
    public void setNamaPenyelenggara(String v) { namaPenyelenggara = v; }
    public String getNamaEvent() { return namaEvent; }
    public void setNamaEvent(String v) { namaEvent = v; }
    public String getDeskripsi() { return deskripsi; }
    public void setDeskripsi(String v) { deskripsi = v; }
    public String getKategori() { return kategori; }
    public void setKategori(String v) { kategori = v; }
    public String getLokasi() { return lokasi; }
    public void setLokasi(String v) { lokasi = v; }
    public double getLatitude() { return latitude; }
    public void setLatitude(double v) { latitude = v; }
    public double getLongitude() { return longitude; }
    public void setLongitude(double v) { longitude = v; }
    public long getTanggalMulai() { return tanggalMulai; }
    public void setTanggalMulai(long v) { tanggalMulai = v; }
    public long getTanggalSelesai() { return tanggalSelesai; }
    public void setTanggalSelesai(long v) { tanggalSelesai = v; }
    public String getJamMulai() { return jamMulai; }
    public void setJamMulai(String v) { jamMulai = v; }
    public String getJamSelesai() { return jamSelesai; }
    public void setJamSelesai(String v) { jamSelesai = v; }
    public int getKuota() { return kuota; }
    public void setKuota(int v) { kuota = v; }
    public int getTerdaftar() { return terdaftar; }
    public void setTerdaftar(int v) { terdaftar = v; }
    public boolean isBerbayar() { return berbayar; }
    public void setBerbayar(boolean v) { berbayar = v; }
    public long getHargaTiket() { return hargaTiket; }
    public void setHargaTiket(long v) { hargaTiket = v; }
    public String getBannerUrl() { return bannerUrl; }
    public void setBannerUrl(String v) { bannerUrl = v; }
    public String getQrisUrl() { return qrisUrl; }
    public void setQrisUrl(String v) { qrisUrl = v; }
    public String getNoRekening() { return noRekening; }
    public void setNoRekening(String v) { noRekening = v; }
    public String getNamaRekening() { return namaRekening; }
    public void setNamaRekening(String v) { namaRekening = v; }
    public double getRatingRataRata() { return ratingRataRata; }
    public void setRatingRataRata(double v) { ratingRataRata = v; }
    public int getJumlahRating() { return jumlahRating; }
    public void setJumlahRating(int v) { jumlahRating = v; }
    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long v) { createdAt = v; }
    public List<FormField> getFormFields() { return formFields; }
    public void setFormFields(List<FormField> v) { formFields = v; }
    public List<MetodePembayaran> getMetodePembayaran() { return metodePembayaran; }
    public void setMetodePembayaran(List<MetodePembayaran> v) { metodePembayaran = v; }
}