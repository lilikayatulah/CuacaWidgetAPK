package com.example.cuacawidget;

import android.annotation.SuppressLint;
import android.app.*;
import android.appwidget.AppWidgetManager;
import android.content.*;
import android.location.*;
import android.os.*;
import android.widget.RemoteViews;
import com.google.android.gms.location.*;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class CuacaUpdateService extends Service {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private FusedLocationProviderClient locClient;
    private int frame = 0;
    private String lastSuhu = "--°C";
    private String lastDesc = "Memuat...";
    private String lastInfo = "Mencari GPS...";
    private int lastCode = 0;

    private final Runnable loop = new Runnable() {
        @Override
        public void run() {
            ambilCuaca();
            handler.postDelayed(this, 10000); // Update data cuaca tiap 10 detik
        }
    };

    private final Runnable animLoop = new Runnable() {
        @Override
        public void run() {
            frame = (frame + 1) % 2;
            renderWidget();
            handler.postDelayed(this, 1000); // Efek animasi berkedip/bergerak tiap 1 detik
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        locClient = LocationServices.getFusedLocationProviderClient(this);
        NotificationChannel ch = new NotificationChannel("cuaca_ch", "Widget Cuaca", NotificationManager.IMPORTANCE_LOW);
        getSystemService(NotificationManager.class).createNotificationChannel(ch);
        Notification n = new Notification.Builder(this, "cuaca_ch")
                .setContentTitle("Cuaca RealTime Aktif")
                .setContentText("Sinkronisasi cuaca otomatis")
                .setSmallIcon(android.R.drawable.ic_menu_compass).build();
        startForeground(1, n);
        handler.post(loop);
        handler.post(animLoop);
    }

    @SuppressLint("MissingPermission")
    private void ambilCuaca() {
        locClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null).addOnSuccessListener(loc -> {
            if (loc != null) {
                new Thread(() -> fetch(loc.getLatitude(), loc.getLongitude())).start();
            } else {
                locClient.getLastLocation().addOnSuccessListener(last -> {
                    if (last != null) new Thread(() -> fetch(last.getLatitude(), last.getLongitude())).start();
                    else {
                        // Fallback ke Android LocationManager jika Google Play Services belum mengunci GPS
                        LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);
                        Location netLoc = lm != null ? lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) : null;
                        if (netLoc != null) new Thread(() -> fetch(netLoc.getLatitude(), netLoc.getLongitude())).start();
                        else lastInfo = "Aktifkan GPS di pengaturan HP";
                    }
                });
            }
        });
    }

    private void fetch(double lat, double lon) {
        try {
            String apiUrl = String.format(Locale.US, "https://open-meteo.com", lat, lon);
            HttpURLConnection conn = (HttpURLConnection) new URL(apiUrl).openConnection();
            conn.setRequestProperty("User-Agent", "Mozilla/5.0");
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);

            BufferedReader r = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            StringBuilder sb = new StringBuilder();
            String l;
            while ((l = r.readLine()) != null) sb.append(l);
            r.close();

            JSONObject cur = new JSONObject(sb.toString()).getJSONObject("current");
            double temp = cur.getDouble("temperature_2m");
            int code = cur.getInt("weather_code");
            String time = new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date());

            lastSuhu = Math.round(temp) + "°C";
            lastCode = code;
            lastDesc = getDeskripsi(code);
            lastInfo = String.format(Locale.US, "%.2f, %.2f | %s", lat, lon, time);
            renderWidget();
        } catch (Exception e) {
            lastInfo = "Cek internet (" + e.getClass().getSimpleName() + ")";
            renderWidget();
        }
    }

    private String getDeskripsi(int code) {
        if (code == 0 || code == 1) return "Cerah";
        if (code == 2 || code == 3) return "Berawan";
        if (code == 45 || code == 48) return "Berkabut";
        if ((code >= 51 && code <= 67) || (code >= 80 && code <= 82)) return "Hujan";
        if (code >= 95) return "Badai Petir";
        return "Berawan";
    }

    private void renderWidget() {
        AppWidgetManager mgr = AppWidgetManager.getInstance(this);
        ComponentName w = new ComponentName(this, CuacaWidgetProvider.class);
        RemoteViews v = new RemoteViews(getPackageName(), R.layout.widget_cuaca);

        int anim = R.drawable.anim_cerah;
        int bg = R.drawable.bg_cerah;

        if (lastCode == 2 || lastCode == 3 || lastCode == 45 || lastCode == 48) {
            anim = (frame == 0) ? R.drawable.anim_berawan : R.drawable.anim_cerah;
            bg = R.drawable.bg_berawan;
        } else if ((lastCode >= 51 && lastCode <= 67) || (lastCode >= 80 && lastCode <= 82)) {
            anim = (frame == 0) ? R.drawable.anim_hujan : R.drawable.anim_berawan;
            bg = R.drawable.bg_hujan;
        } else if (lastCode >= 95) {
            anim = (frame == 0) ? R.drawable.anim_petir : R.drawable.anim_hujan;
            bg = R.drawable.bg_hujan;
        } else {
            anim = (frame == 0) ? R.drawable.anim_cerah : R.drawable.anim_berawan;
            bg = R.drawable.bg_cerah;
        }

        v.setTextViewText(R.id.txt_suhu, lastSuhu);
        v.setTextViewText(R.id.txt_kondisi, lastDesc);
        v.setTextViewText(R.id.txt_info, lastInfo);
        v.setImageViewResource(R.id.img_animasi_cuaca, anim);
        v.setInt(R.id.widget_root, "setBackgroundResource", bg);
        mgr.updateAppWidget(w, v);
    }

    @Override
    public int onStartCommand(Intent i, int f, int s) { return START_STICKY; }
    @Override
    public IBinder onBind(Intent i) { return null; }
}
