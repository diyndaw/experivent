package com.example.experivent.model;

public class Rating {
    private String ratingId;
    private String eventId;
    private String pesertaUid;
    private String namaPeserta;
    private int bintang;      // 1-5
    private String ulasan;
    private long createdAt;

    public Rating() {}

    public Rating(String eventId, String pesertaUid, String namaPeserta, int bintang, String ulasan) {
        this.eventId = eventId;
        this.pesertaUid = pesertaUid;
        this.namaPeserta = namaPeserta;
        this.bintang = bintang;
        this.ulasan = ulasan;
        this.createdAt = System.currentTimeMillis();
    }

    public String getRatingId() { return ratingId; }
    public void setRatingId(String ratingId) { this.ratingId = ratingId; }
    public String getEventId() { return eventId; }
    public void setEventId(String eventId) { this.eventId = eventId; }
    public String getPesertaUid() { return pesertaUid; }
    public void setPesertaUid(String pesertaUid) { this.pesertaUid = pesertaUid; }
    public String getNamaPeserta() { return namaPeserta; }
    public void setNamaPeserta(String namaPeserta) { this.namaPeserta = namaPeserta; }
    public int getBintang() { return bintang; }
    public void setBintang(int bintang) { this.bintang = bintang; }
    public String getUlasan() { return ulasan; }
    public void setUlasan(String ulasan) { this.ulasan = ulasan; }
    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
}