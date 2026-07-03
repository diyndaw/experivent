package com.example.experivent.util;

import android.content.Context;
import android.net.Uri;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class CloudinaryHelper {

    // ── ISI SESUAI AKUN CLOUDINARYMU ────────────────────────────
    private static final String CLOUD_NAME = "dopwp1wqc";
    private static final String API_KEY    = "516299681674391";
    private static final String API_SECRET = "WUZV71q1JKwBy98LYGErrfK8ReU";
    // ────────────────────────────────────────────────────────────

    private static final String UPLOAD_URL =
            "https://api.cloudinary.com/v1_1/" + CLOUD_NAME + "/image/upload";

    public interface UploadCallback {
        void onSuccess(String url);
        void onError(String pesan);
    }

    public static void upload(Context context, Uri uri, String folder, UploadCallback callback) {

        new Thread(() -> {
            try {
                InputStream is = context.getContentResolver().openInputStream(uri);

                if (is == null) {
                    callback.onError("Gagal membaca file");
                    return;
                }

                // ✅ Cara aman untuk minSdk 24 (tanpa readAllBytes)
                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                byte[] data = new byte[4096];
                int nRead;

                while ((nRead = is.read(data, 0, data.length)) != -1) {
                    buffer.write(data, 0, nRead);
                }

                buffer.flush();
                byte[] bytes = buffer.toByteArray();
                is.close();

                long timestamp = System.currentTimeMillis() / 1000;

                String toSign = "folder=" + folder +
                        "&timestamp=" + timestamp +
                        API_SECRET;

                String signature = sha1Hex(toSign);

                RequestBody body = new MultipartBody.Builder()
                        .setType(MultipartBody.FORM)
                        .addFormDataPart(
                                "file",
                                "upload.jpg",
                                RequestBody.create(bytes, MediaType.parse("image/jpeg"))
                        )
                        .addFormDataPart("api_key", API_KEY)
                        .addFormDataPart("timestamp", String.valueOf(timestamp))
                        .addFormDataPart("folder", folder)
                        .addFormDataPart("signature", signature)
                        .build();

                Request request = new Request.Builder()
                        .url(UPLOAD_URL)
                        .post(body)
                        .build();

                new OkHttpClient().newCall(request).enqueue(new Callback() {

                    @Override
                    public void onFailure(Call call, IOException e) {
                        callback.onError("Upload gagal: " + e.getMessage());
                    }

                    @Override
                    public void onResponse(Call call, Response response) throws IOException {

                        if (!response.isSuccessful()) {
                            callback.onError("Error " + response.code());
                            return;
                        }

                        String responseBody =
                                response.body() != null ? response.body().string() : "";

                        try {
                            JSONObject json = new JSONObject(responseBody);
                            String secureUrl = json.getString("secure_url");
                            callback.onSuccess(secureUrl);
                        } catch (Exception e) {
                            callback.onError("Parse error: " + e.getMessage());
                        }
                    }
                });

            } catch (Exception e) {
                callback.onError("Error: " + e.getMessage());
            }
        }).start();
    }

    private static String sha1Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            byte[] hash = md.digest(input.getBytes("UTF-8"));

            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();

        } catch (Exception e) {
            return "";
        }
    }
}