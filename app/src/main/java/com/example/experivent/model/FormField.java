package com.example.experivent.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Model satu field dalam form pendaftaran dinamis.
 * Disimpan di Firestore sebagai sub-array di dokumen event.
 */
public class FormField {

    // Tipe field yang didukung
    public static final String TIPE_TEXT      = "text";
    public static final String TIPE_DROPDOWN  = "dropdown";
    public static final String TIPE_CHECKBOX  = "checkbox";
    public static final String TIPE_DATE      = "date";

    private String  fieldId;   // ID unik field (UUID)
    private String  label;     // Label yang tampil ke peserta, misal "NIK", "Ukuran Baju"
    private String  tipe;      // text / dropdown / checkbox / date
    private boolean wajib;     // apakah wajib diisi
    private List<String> opsi; // pilihan untuk dropdown & checkbox

    public FormField() { opsi = new ArrayList<>(); }

    public FormField(String fieldId, String label, String tipe, boolean wajib) {
        this.fieldId = fieldId;
        this.label   = label;
        this.tipe    = tipe;
        this.wajib   = wajib;
        this.opsi    = new ArrayList<>();
    }

    // Getters & Setters
    public String getFieldId()             { return fieldId; }
    public void   setFieldId(String v)     { fieldId = v; }
    public String getLabel()               { return label; }
    public void   setLabel(String v)       { label = v; }
    public String getTipe()                { return tipe; }
    public void   setTipe(String v)        { tipe = v; }
    public boolean isWajib()              { return wajib; }
    public void   setWajib(boolean v)     { wajib = v; }
    public List<String> getOpsi()         { return opsi; }
    public void   setOpsi(List<String> v) { opsi = v; }

    public String getTipeLabel() {
        switch (tipe) {
            case TIPE_TEXT:     return "Teks";
            case TIPE_DROPDOWN: return "Pilihan Tunggal";
            case TIPE_CHECKBOX: return "Pilihan Ganda";
            case TIPE_DATE:     return "Tanggal Lahir";
            default:            return tipe;
        }
    }
}