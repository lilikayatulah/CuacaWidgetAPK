package com.example.cuacawidget;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import java.util.*;

public class MainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 48, 48, 48);
        TextView tv = new TextView(this);
        tv.setText("Widget Cuaca Real-Time (Update 10 Detik)\n\n1. Izinkan akses Lokasi & Notifikasi.\n2. Pasang widget 'Cuaca RealTime' di layar utama.");
        tv.setTextSize(16f);
        layout.addView(tv);
        Button btn = new Button(this);
        btn.setText("Aktifkan Izin & Layanan");
        btn.setOnClickListener(v -> cekIzin());
        layout.addView(btn);
        setContentView(layout);
        cekIzin();
    }

    private void cekIzin() {
        List<String> p = new ArrayList<>();
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED)
            p.add(Manifest.permission.ACCESS_FINE_LOCATION);
        if (Build.VERSION.SDK_INT >= 33 && ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            p.add(Manifest.permission.POST_NOTIFICATIONS);
        if (!p.isEmpty()) ActivityCompat.requestPermissions(this, p.toArray(new String[0]), 100);
        else mulai();
    }

    private void mulai() {
        Intent i = new Intent(this, CuacaUpdateService.class);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
        Toast.makeText(this, "Layanan Cuaca 10 Detik Aktif!", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onRequestPermissionsResult(int r, @NonNull String[] p, @NonNull int[] g) {
        super.onRequestPermissionsResult(r, p, g);
        mulai();
    }
}
