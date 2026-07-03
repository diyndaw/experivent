package com.example.experivent.model;

import java.util.Map;

public class Registrasi {
    private String registrasiId;
    private String eventId;
    private String namaEvent;
    private String pesertaUid;
    private String namaPeserta;
    private String emailPeserta;
    private String noTelpPeserta;
    private String asalInstansi;
    private String namaPemilikRekening; // ← BARU: nama di mutasi rekening/QRIS
    private String buktiBayarUrl;
    // Status: "menunggu" | "disetujui" | "ditolak" | "hadir"
    private String status;
    private boolean berbayar;
    private long jumlahBayar;
    private long tanggalDaftar;
    private long tanggalApproval;
    private String qrToken;
    private boolean sudahDiScan;
    private boolean sudahRating;
    private Map<String, Object> jawabanDinamis;

    public Registrasi() {}

    public Registrasi(String eventId, String namaEvent, String pesertaUid,
                      String namaPeserta, String emailPeserta,
                      String noTelpPeserta, String asalInstansi,
                      boolean berbayar, long jumlahBayar,
                      String namaPemilikRekening) {
        this.eventId              = eventId;
        this.namaEvent            = namaEvent;
        this.pesertaUid           = pesertaUid;
        this.namaPeserta          = namaPeserta;
        this.emailPeserta         = emailPeserta;
        this.noTelpPeserta        = noTelpPeserta;
        this.asalInstansi         = asalInstansi;
        this.berbayar             = berbayar;
        this.jumlahBayar          = jumlahBayar;
        this.namaPemilikRekening  = (berbayar && namaPemilikRekening != null)
                ? namaPemilikRekening : "";
        this.buktiBayarUrl = "";
        this.status        = berbayar ? "menunggu" : "disetujui";
        this.tanggalDaftar = System.currentTimeMillis();
        this.sudahDiScan   = false;
        this.sudahRating   = false;
        if (!berbayar) {
            this.qrToken = java.util.UUID.randomUUID().toString();
        }
    }

    // Getters & Setters
    public Map<String, Object> getJawabanDinamis() { return jawabanDinamis; }
    public void setJawabanDinamis(Map<String, Object> v) { jawabanDinamis = v; }
    public String getRegistrasiId() { return registrasiId; }
    public void setRegistrasiId(String v) { registrasiId = v; }
    public String getEventId() { return eventId; }
    public void setEventId(String v) { eventId = v; }
    public String getNamaEvent() { return namaEvent; }
    public void setNamaEvent(String v) { namaEvent = v; }
    public String getPesertaUid() { return pesertaUid; }
    public void setPesertaUid(String v) { pesertaUid = v; }
    public String getNamaPeserta() { return namaPeserta; }
    public void setNamaPeserta(String v) { namaPeserta = v; }
    public String getEmailPeserta() { return emailPeserta; }
    public void setEmailPeserta(String v) { emailPeserta = v; }
    public String getNoTelpPeserta() { return noTelpPeserta; }
    public void setNoTelpPeserta(String v) { noTelpPeserta = v; }
    public String getAsalInstansi() { return asalInstansi; }
    public void setAsalInstansi(String v) { asalInstansi = v; }
    public String getNamaPemilikRekening() { return namaPemilikRekening; }
    public void setNamaPemilikRekening(String v) { namaPemilikRekening = v; }
    public String getStatus() { return status; }
    public void setStatus(String v) { status = v; }
    public boolean isBerbayar() { return berbayar; }
    public void setBerbayar(boolean v) { berbayar = v; }
    public long getJumlahBayar() { return jumlahBayar; }
    public void setJumlahBayar(long v) { jumlahBayar = v; }
    public String getBuktiBayarUrl() { return buktiBayarUrl; }
    public void setBuktiBayarUrl(String v) { buktiBayarUrl = v; }
    public long getTanggalDaftar() { return tanggalDaftar; }
    public void setTanggalDaftar(long v) { tanggalDaftar = v; }
    public long getTanggalApproval() { return tanggalApproval; }
    public void setTanggalApproval(long v) { tanggalApproval = v; }
    public String getQrToken() { return qrToken; }
    public void setQrToken(String v) { qrToken = v; }
    public boolean isSudahDiScan() { return sudahDiScan; }
    public void setSudahDiScan(boolean v) { sudahDiScan = v; }
    public boolean isSudahRating() { return sudahRating; }
    public void setSudahRating(boolean v) { sudahRating = v; }
}