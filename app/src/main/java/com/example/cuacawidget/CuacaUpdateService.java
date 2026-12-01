package com.example.cuacawidget;

import android.annotation.SuppressLint;
import android.app.*;
import android.appwidget.AppWidgetManager;
import android.content.*;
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

    private final Runnable loop = new Runnable() {
        @Override
        public void run() {
            ambilCuaca();
            handler.postDelayed(this, 10000);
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
                .setContentText("Update otomatis tiap 10 detik")
                .setSmallIcon(android.R.drawable.ic_menu_compass).build();
        startForeground(1, n);
        handler.post(loop);
    }

    @SuppressLint("MissingPermission")
    private void ambilCuaca() {
        locClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null).addOnSuccessListener(loc -> {
            if (loc != null) new Thread(() -> fetch(loc.getLatitude(), loc.getLongitude())).start();
            else locClient.getLastLocation().addOnSuccessListener(last -> {
                if (last != null) new Thread(() -> fetch(last.getLatitude(), last.getLongitude())).start();
            });
        });
    }

    private void fetch(double lat, double lon) {
        try {
            URL url = new URL("https://open-meteo.com" + lat + "&longitude=" + lon + "&current_weather=true");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(5000);
            BufferedReader r = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            StringBuilder sb = new StringBuilder();
            String l;
            while ((l = r.readLine()) != null) sb.append(l);
            r.close();

            JSONObject cur = new JSONObject(sb.toString()).getJSONObject("current_weather");
            double temp = cur.getDouble("temperature");
            int code = cur.getInt("weathercode");
            String time = new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date());
            updateUI(temp + "°C", code, "Update: " + time);
        } catch (Exception e) {
            updateUI("--°C", -1, "Gagal memuat, mencoba lagi...");
        }
    }

    private void updateUI(String suhu, int code, String info) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(this);
        ComponentName w = new ComponentName(this, CuacaWidgetProvider.class);
        RemoteViews v = new RemoteViews(getPackageName(), R.layout.widget_cuaca);

        int anim = R.drawable.anim_cerah, bg = R.drawable.bg_cerah;
        String desc = "Cerah";
        if (code == 2 || code == 3 || code == 45 || code == 48) {
            desc = "Berawan"; anim = R.drawable.anim_berawan; bg = R.drawable.bg_berawan;
        } else if ((code >= 51 && code <= 67) || (code >= 80 && code <= 82)) {
            desc = "Hujan"; anim = R.drawable.anim_hujan; bg = R.drawable.bg_hujan;
        } else if (code >= 95) {
            desc = "Badai Petir"; anim = R.drawable.anim_petir; bg = R.drawable.bg_hujan;
        }

        v.setTextViewText(R.id.txt_suhu, suhu);
        v.setTextViewText(R.id.txt_kondisi, desc);
        v.setTextViewText(R.id.txt_info, info);
        v.setImageViewResource(R.id.img_animasi_cuaca, anim);
        v.setInt(R.id.widget_root, "setBackgroundResource", bg);
        mgr.updateAppWidget(w, v);
    }

    @Override
    public int onStartCommand(Intent i, int f, int s) { return START_STICKY; }
    @Override
    public IBinder onBind(Intent i) { return null; }
}
