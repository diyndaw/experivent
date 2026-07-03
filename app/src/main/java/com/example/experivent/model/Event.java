package com.example.experivent.model;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import com.example.experivent.model.FormField;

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
    private boolean adaEarlyBird;
    private long hargaEarlyBird;
    private long batasEarlyBird;
    private String bannerUrl;
    private String qrisUrl;
    private String noRekening;
    private String namaRekening;
    private double ratingRataRata;
    private int jumlahRating;
    private long createdAt;
    private List<String> coAdminUids;
    private List<FormField> formFields;

    public List<FormField> getFormFields() { return formFields; }
    public void setFormFields(List<FormField> v) { formFields = v; }

    public Event() {
        this.coAdminUids    = new ArrayList<>();
        this.terdaftar      = 0;
        this.ratingRataRata = 0;
        this.jumlahRating   = 0;
    }

    // ── Helper status ─────────────────────────────────────────

    public String getStatus() {
        long now             = System.currentTimeMillis();
        long tsMulaiAktual   = gabungTanggalJam(tanggalMulai, jamMulai);
        long tsSelesaiAktual = gabungTanggalJam(tanggalSelesai, jamSelesai);

        if (now < tsMulaiAktual)   return "upcoming";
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

    public long getHargaAktif() {
        long now = System.currentTimeMillis();
        if (adaEarlyBird && now < batasEarlyBird) return hargaEarlyBird;
        return hargaTiket;
    }

    public boolean isEarlyBirdAktif() {
        return adaEarlyBird && System.currentTimeMillis() < batasEarlyBird;
    }

    // ── Getters & Setters ────────────────────────────────────
    public String getEventId() { return eventId; }
    public void setEventId(String eventId) { this.eventId = eventId; }
    public String getPenyelenggaraUid() { return penyelenggaraUid; }
    public void setPenyelenggaraUid(String penyelenggaraUid) { this.penyelenggaraUid = penyelenggaraUid; }
    public String getNamaPenyelenggara() { return namaPenyelenggara; }
    public void setNamaPenyelenggara(String namaPenyelenggara) { this.namaPenyelenggara = namaPenyelenggara; }
    public String getNamaEvent() { return namaEvent; }
    public void setNamaEvent(String namaEvent) { this.namaEvent = namaEvent; }
    public String getDeskripsi() { return deskripsi; }
    public void setDeskripsi(String deskripsi) { this.deskripsi = deskripsi; }
    public String getKategori() { return kategori; }
    public void setKategori(String kategori) { this.kategori = kategori; }
    public String getLokasi() { return lokasi; }
    public void setLokasi(String lokasi) { this.lokasi = lokasi; }
    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }
    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }
    public long getTanggalMulai() { return tanggalMulai; }
    public void setTanggalMulai(long tanggalMulai) { this.tanggalMulai = tanggalMulai; }
    public long getTanggalSelesai() { return tanggalSelesai; }
    public void setTanggalSelesai(long tanggalSelesai) { this.tanggalSelesai = tanggalSelesai; }
    public String getJamMulai() { return jamMulai; }
    public void setJamMulai(String jamMulai) { this.jamMulai = jamMulai; }
    public String getJamSelesai() { return jamSelesai; }
    public void setJamSelesai(String jamSelesai) { this.jamSelesai = jamSelesai; }
    public int getKuota() { return kuota; }
    public void setKuota(int kuota) { this.kuota = kuota; }
    public int getTerdaftar() { return terdaftar; }
    public void setTerdaftar(int terdaftar) { this.terdaftar = terdaftar; }
    public boolean isBerbayar() { return berbayar; }
    public void setBerbayar(boolean berbayar) { this.berbayar = berbayar; }
    public long getHargaTiket() { return hargaTiket; }
    public void setHargaTiket(long hargaTiket) { this.hargaTiket = hargaTiket; }
    public boolean isAdaEarlyBird() { return adaEarlyBird; }
    public void setAdaEarlyBird(boolean adaEarlyBird) { this.adaEarlyBird = adaEarlyBird; }
    public long getHargaEarlyBird() { return hargaEarlyBird; }
    public void setHargaEarlyBird(long hargaEarlyBird) { this.hargaEarlyBird = hargaEarlyBird; }
    public long getBatasEarlyBird() { return batasEarlyBird; }
    public void setBatasEarlyBird(long batasEarlyBird) { this.batasEarlyBird = batasEarlyBird; }
    public String getBannerUrl() { return bannerUrl; }
    public void setBannerUrl(String bannerUrl) { this.bannerUrl = bannerUrl; }
    public String getQrisUrl() { return qrisUrl; }
    public void setQrisUrl(String qrisUrl) { this.qrisUrl = qrisUrl; }
    public String getNoRekening() { return noRekening; }
    public void setNoRekening(String noRekening) { this.noRekening = noRekening; }
    public String getNamaRekening() { return namaRekening; }
    public void setNamaRekening(String namaRekening) { this.namaRekening = namaRekening; }
    public double getRatingRataRata() { return ratingRataRata; }
    public void setRatingRataRata(double ratingRataRata) { this.ratingRataRata = ratingRataRata; }
    public int getJumlahRating() { return jumlahRating; }
    public void setJumlahRating(int jumlahRating) { this.jumlahRating = jumlahRating; }
    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
    public List<String> getCoAdminUids() { return coAdminUids; }
    public void setCoAdminUids(List<String> coAdminUids) { this.coAdminUids = coAdminUids; }
}