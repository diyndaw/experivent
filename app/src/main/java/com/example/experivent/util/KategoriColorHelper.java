package com.example.experivent.util;

import android.content.Context;
import com.example.experivent.R;

/**
 * Helper warna stripe & label per kategori event.
 *
 * Pakai di onBindViewHolder adapter:
 *   int color = KategoriColorHelper.getStripeColor(context, event.getKategori());
 *   holder.viewKategoriStripe.setBackgroundColor(color);
 *   holder.tvKategori.setTextColor(color);
 *   holder.tvKategori.setText(
 *       event.getKategori() != null ? event.getKategori().toUpperCase() : "EVENT");
 */
public class KategoriColorHelper {

    public static int getStripeColor(Context ctx, String kategori) {
        if (kategori == null) return ctx.getColor(R.color.primary);
        switch (kategori.toLowerCase()) {
            case "musik":
            case "hiburan":
            case "konser":
            case "seni":
                return ctx.getColor(R.color.cat_accent_1);   // peach

            case "kuliner":
            case "bazaar":
            case "festival":
            case "food":
                return ctx.getColor(R.color.cat_accent_2);   // butter

            case "olahraga":
            case "outdoor":
            case "kesehatan":
            case "kebugaran":
                return ctx.getColor(R.color.cat_accent_3);   // mint

            case "seminar":
            case "workshop":
            case "edukasi":
            case "pendidikan":
                return ctx.getColor(R.color.cat_accent_4);   // lavender

            case "teknologi":
            case "it":
            case "digital":
            case "startup":
                return ctx.getColor(R.color.cat_accent_5);   // sky

            case "sosial":
            case "komunitas":
            case "lingkungan":
            case "charity":
                return ctx.getColor(R.color.cat_accent_6);   // rose

            default:
                return ctx.getColor(R.color.cat_accent_7);   // mauve
        }
    }

    public static int getCardBg(Context ctx, String kategori) {
        if (kategori == null) return ctx.getColor(R.color.primary_light);
        switch (kategori.toLowerCase()) {
            case "musik": case "hiburan": case "konser": case "seni":
                return ctx.getColor(R.color.cat_bg_1);   // peach light
            case "kuliner": case "bazaar": case "festival": case "food":
                return ctx.getColor(R.color.cat_bg_2);   // butter light
            case "olahraga": case "outdoor": case "kesehatan": case "kebugaran":
                return ctx.getColor(R.color.cat_bg_3);   // mint light
            case "seminar": case "workshop": case "edukasi": case "pendidikan":
                return ctx.getColor(R.color.cat_bg_4);   // lavender light
            case "teknologi": case "it": case "digital": case "startup":
                return ctx.getColor(R.color.cat_bg_5);   // sky light
            case "sosial": case "komunitas": case "lingkungan": case "charity":
                return ctx.getColor(R.color.cat_bg_6);   // rose light
            default:
                return ctx.getColor(R.color.cat_bg_7);   // mauve light
        }
    }
}