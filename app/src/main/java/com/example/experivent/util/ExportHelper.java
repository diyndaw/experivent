package com.example.experivent.util;

import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Environment;

import androidx.core.content.FileProvider;

import com.example.experivent.model.Registrasi;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ExportHelper {

    public interface ExportCallback {
        void onSuccess(Uri fileUri, String fileName);
        void onError(String pesan);
    }

    // ── Export Daftar Peserta ke PDF ───────────────────────────────
    public static void exportPesertaPdf(Context context, String namaEvent,
                                        List<Registrasi> listReg, ExportCallback callback) {
        try {
            PdfDocument doc = new PdfDocument();
            int pageW = 595, pageH = 842; // A4
            int margin = 40;
            int rowH   = 28;
            int y      = margin + 80;
            int pageNum = 1;

            // Paint styles
            Paint paintJudul = new Paint();
            paintJudul.setColor(Color.parseColor("#1B4F72"));
            paintJudul.setTextSize(18f);
            paintJudul.setFakeBoldText(true);

            Paint paintSub = new Paint();
            paintSub.setColor(Color.parseColor("#555555"));
            paintSub.setTextSize(11f);

            Paint paintHeader = new Paint();
            paintHeader.setColor(Color.WHITE);
            paintHeader.setTextSize(11f);
            paintHeader.setFakeBoldText(true);

            Paint paintCell = new Paint();
            paintCell.setColor(Color.parseColor("#222222"));
            paintCell.setTextSize(10f);

            Paint paintCellAlt = new Paint();
            paintCellAlt.setColor(Color.parseColor("#222222"));
            paintCellAlt.setTextSize(10f);

            Paint paintBgHeader = new Paint();
            paintBgHeader.setColor(Color.parseColor("#1B4F72"));
            paintBgHeader.setStyle(Paint.Style.FILL);

            Paint paintBgAlt = new Paint();
            paintBgAlt.setColor(Color.parseColor("#EAF2FF"));
            paintBgAlt.setStyle(Paint.Style.FILL);

            Paint paintLine = new Paint();
            paintLine.setColor(Color.parseColor("#CCCCCC"));
            paintLine.setStrokeWidth(0.5f);

            // Kolom: No, Nama, Email, No Telp, Asal, Status
            int[] colW = {30, 140, 140, 90, 90, 75};
            int[] colX = new int[colW.length];
            colX[0] = margin;
            for (int i = 1; i < colW.length; i++) colX[i] = colX[i-1] + colW[i-1];

            PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create();
            PdfDocument.Page page = doc.startPage(pageInfo);
            Canvas canvas = page.getCanvas();

            // Header halaman
            Paint paintBgTop = new Paint();
            paintBgTop.setColor(Color.parseColor("#1B4F72"));
            paintBgTop.setStyle(Paint.Style.FILL);
            canvas.drawRect(0, 0, pageW, 65, paintBgTop);

            Paint paintTitle = new Paint();
            paintTitle.setColor(Color.WHITE);
            paintTitle.setTextSize(16f);
            paintTitle.setFakeBoldText(true);
            canvas.drawText("DAFTAR PESERTA EVENT", margin, 28, paintTitle);

            Paint paintNamaEvent = new Paint();
            paintNamaEvent.setColor(Color.parseColor("#AED6F1"));
            paintNamaEvent.setTextSize(11f);
            canvas.drawText(namaEvent, margin, 50, paintNamaEvent);

            // Tanggal cetak
            String tglCetak = "Dicetak: " + new SimpleDateFormat("dd MMM yyyy HH:mm",
                    Locale.getDefault()).format(new Date());
            Paint paintTgl = new Paint();
            paintTgl.setColor(Color.parseColor("#777777"));
            paintTgl.setTextSize(10f);
            canvas.drawText(tglCetak, margin, 80, paintTgl);

            // Header tabel
            canvas.drawRect(margin, y, pageW - margin, y + rowH, paintBgHeader);
            String[] headers = {"No", "Nama Peserta", "Email", "No. Telp", "Asal", "Status"};
            for (int i = 0; i < headers.length; i++) {
                canvas.drawText(headers[i], colX[i] + 4, y + 18, paintHeader);
            }
            y += rowH;

            // Rows
            for (int idx = 0; idx < listReg.size(); idx++) {
                // Ganti halaman jika perlu
                if (y + rowH > pageH - margin) {
                    doc.finishPage(page);
                    pageNum++;
                    pageInfo = new PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create();
                    page = doc.startPage(pageInfo);
                    canvas = page.getCanvas();
                    y = margin;

                    // Ulangi header tabel
                    canvas.drawRect(margin, y, pageW - margin, y + rowH, paintBgHeader);
                    for (int i = 0; i < headers.length; i++) {
                        canvas.drawText(headers[i], colX[i] + 4, y + 18, paintHeader);
                    }
                    y += rowH;
                }

                Registrasi r = listReg.get(idx);

                // Warna baris selang-seling
                if (idx % 2 == 1) {
                    canvas.drawRect(margin, y, pageW - margin, y + rowH, paintBgAlt);
                }

                // Garis bawah baris
                canvas.drawLine(margin, y + rowH, pageW - margin, y + rowH, paintLine);

                String[] cells = {
                        String.valueOf(idx + 1),
                        r.getNamaPeserta() != null ? r.getNamaPeserta() : "-",
                        r.getEmailPeserta() != null ? r.getEmailPeserta() : "-",
                        r.getNoTelpPeserta() != null ? r.getNoTelpPeserta() : "-",
                        r.getAsalInstansi() != null ? r.getAsalInstansi() : "-",
                        statusLabel(r.getStatus())
                };

                for (int i = 0; i < cells.length; i++) {
                    // Truncate jika terlalu panjang
                    String val = truncate(cells[i], colW[i] - 8, paintCell);
                    canvas.drawText(val, colX[i] + 4, y + 18, paintCell);
                }
                y += rowH;
            }

            // Footer
            Paint paintFooter = new Paint();
            paintFooter.setColor(Color.parseColor("#999999"));
            paintFooter.setTextSize(9f);
            canvas.drawText("Total peserta: " + listReg.size() + " orang  |  Experivent",
                    margin, pageH - 20, paintFooter);

            doc.finishPage(page);

            // Simpan file
            String fileName = "Peserta_" + namaEvent.replaceAll("[^a-zA-Z0-9]", "_") + ".pdf";
            File outDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
            if (outDir != null && !outDir.exists()) outDir.mkdirs();
            File outFile = new File(outDir, fileName);

            FileOutputStream fos = new FileOutputStream(outFile);
            doc.writeTo(fos);
            fos.close();
            doc.close();

            Uri uri = FileProvider.getUriForFile(context,
                    context.getPackageName() + ".provider", outFile);
            callback.onSuccess(uri, fileName);

        } catch (Exception e) {
            callback.onError(e.getMessage());
        }
    }

    // ── Export Laporan Keuangan ke Excel ───────────────────────────
    public static void exportKeuanganExcel(Context context, String namaEvent,
                                           List<Registrasi> listTransaksi, long totalPemasukan,
                                           ExportCallback callback) {
        try {
            XSSFWorkbook wb = new XSSFWorkbook();
            XSSFSheet sheet = wb.createSheet("Laporan Keuangan");

            // Style header biru
            CellStyle styleHeader = wb.createCellStyle();
            styleHeader.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            styleHeader.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            styleHeader.setAlignment(HorizontalAlignment.CENTER);
            styleHeader.setBorderBottom(BorderStyle.THIN);
            XSSFFont fontHeader = wb.createFont();
            fontHeader.setColor(IndexedColors.WHITE.getIndex());
            fontHeader.setBold(true);
            fontHeader.setFontHeightInPoints((short) 11);
            styleHeader.setFont(fontHeader);

            // Style judul
            CellStyle styleJudul = wb.createCellStyle();
            XSSFFont fontJudul = wb.createFont();
            fontJudul.setBold(true);
            fontJudul.setFontHeightInPoints((short) 14);
            styleJudul.setFont(fontJudul);

            // Style total
            CellStyle styleTotal = wb.createCellStyle();
            styleTotal.setFillForegroundColor(IndexedColors.LIGHT_GREEN.getIndex());
            styleTotal.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            styleTotal.setAlignment(HorizontalAlignment.RIGHT);
            XSSFFont fontTotal = wb.createFont();
            fontTotal.setBold(true);
            styleTotal.setFont(fontTotal);

            // Style cell biasa
            CellStyle styleCell = wb.createCellStyle();
            styleCell.setBorderBottom(BorderStyle.THIN);
            styleCell.setBorderTop(BorderStyle.THIN);
            styleCell.setBorderLeft(BorderStyle.THIN);
            styleCell.setBorderRight(BorderStyle.THIN);

            // Style cell alt
            CellStyle styleCellAlt = wb.createCellStyle();
            styleCellAlt.setFillForegroundColor(IndexedColors.LIGHT_CORNFLOWER_BLUE.getIndex());
            styleCellAlt.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            styleCellAlt.setBorderBottom(BorderStyle.THIN);

            int row = 0;

            // Judul
            XSSFRow rowJudul = sheet.createRow(row++);
            XSSFCell cellJudul = rowJudul.createCell(0);
            cellJudul.setCellValue("LAPORAN KEUANGAN EVENT");
            cellJudul.setCellStyle(styleJudul);

            XSSFRow rowNama = sheet.createRow(row++);
            rowNama.createCell(0).setCellValue(namaEvent);

            XSSFRow rowTgl = sheet.createRow(row++);
            rowTgl.createCell(0).setCellValue("Dicetak: " +
                    new SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()).format(new Date()));

            row++; // Spasi

            // Header tabel
            String[] headers = {"No", "Nama Peserta", "Email", "Jumlah Bayar", "Tanggal Bayar", "Status"};
            XSSFRow rowHeader = sheet.createRow(row++);
            for (int i = 0; i < headers.length; i++) {
                XSSFCell c = rowHeader.createCell(i);
                c.setCellValue(headers[i]);
                c.setCellStyle(styleHeader);
            }

            // Data
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
            for (int i = 0; i < listTransaksi.size(); i++) {
                Registrasi r = listTransaksi.get(i);
                XSSFRow dataRow = sheet.createRow(row++);
                CellStyle cs = (i % 2 == 1) ? styleCellAlt : styleCell;

                setCell(dataRow, 0, String.valueOf(i + 1), cs);
                setCell(dataRow, 1, r.getNamaPeserta() != null ? r.getNamaPeserta() : "-", cs);
                setCell(dataRow, 2, r.getEmailPeserta() != null ? r.getEmailPeserta() : "-", cs);
                setCell(dataRow, 3, "Rp " + String.format(Locale.getDefault(), "%,d", r.getJumlahBayar()), cs);
                setCell(dataRow, 4, r.getTanggalApproval() > 0
                        ? sdf.format(new Date(r.getTanggalApproval())) : "-", cs);
                setCell(dataRow, 5, statusLabel(r.getStatus()), cs);
            }

            row++; // Spasi

            // Baris total
            XSSFRow rowTotal = sheet.createRow(row);
            setCell(rowTotal, 3, "TOTAL: Rp " +
                    String.format(Locale.getDefault(), "%,d", totalPemasukan), styleTotal);
            setCell(rowTotal, 4, listTransaksi.size() + " transaksi", styleTotal);

            // Auto-size kolom
            for (int i = 0; i < headers.length; i++) sheet.autoSizeColumn(i);

            // Simpan file
            String fileName = "Keuangan_" + namaEvent.replaceAll("[^a-zA-Z0-9]", "_") + ".xlsx";
            File outDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
            if (outDir != null && !outDir.exists()) outDir.mkdirs();
            File outFile = new File(outDir, fileName);

            FileOutputStream fos = new FileOutputStream(outFile);
            wb.write(fos);
            fos.close();
            wb.close();

            Uri uri = FileProvider.getUriForFile(context,
                    context.getPackageName() + ".provider", outFile);
            callback.onSuccess(uri, fileName);

        } catch (Exception e) {
            callback.onError(e.getMessage());
        }
    }

    // ── Helper ─────────────────────────────────────────────────────
    private static void setCell(XSSFRow row, int col, String val, CellStyle style) {
        XSSFCell cell = row.createCell(col);
        cell.setCellValue(val);
        cell.setCellStyle(style);
    }

    private static String statusLabel(String status) {
        if (status == null) return "-";
        switch (status) {
            case "disetujui": return "Disetujui";
            case "hadir":     return "Hadir";
            case "ditolak":   return "Ditolak";
            case "menunggu":  return "Menunggu";
            default:          return status;
        }
    }

    private static String truncate(String text, int maxWidth, Paint paint) {
        if (paint.measureText(text) <= maxWidth) return text;
        while (text.length() > 0 && paint.measureText(text + "...") > maxWidth) {
            text = text.substring(0, text.length() - 1);
        }
        return text + "...";
    }

    // Buka file setelah export
    public static void bukaFile(Context context, Uri uri, String mimeType) {
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(uri, mimeType);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        context.startActivity(Intent.createChooser(intent, "Buka dengan..."));
    }
}