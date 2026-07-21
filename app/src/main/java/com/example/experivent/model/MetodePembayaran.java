package com.example.experivent.model;

public class MetodePembayaran {
    private String platform;   // "BCA", "GoPay", "OVO", dll
    private String nomorAkun;  // nomor rekening / ID e-wallet
    private String atasNama;   // nama pemilik

    public MetodePembayaran() {}

    public MetodePembayaran(String platform, String nomorAkun, String atasNama) {
        this.platform  = platform;
        this.nomorAkun = nomorAkun;
        this.atasNama  = atasNama;
    }

    public String getPlatform()  { return platform; }
    public void setPlatform(String v)  { platform = v; }
    public String getNomorAkun() { return nomorAkun; }
    public void setNomorAkun(String v) { nomorAkun = v; }
    public String getAtasNama()  { return atasNama; }
    public void setAtasNama(String v)  { atasNama = v; }
}