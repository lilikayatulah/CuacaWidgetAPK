package com.example.cuacawidget;

import android.appwidget.*;
import android.content.*;
import android.os.Build;

public class CuacaWidgetProvider extends AppWidgetProvider {
    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) { startSvc(c); }
    @Override
    public void onEnabled(Context c) { super.onEnabled(c); startSvc(c); }
    private void startSvc(Context c) {
        Intent i = new Intent(c, CuacaUpdateService.class);
        if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i); else c.startService(i);
    }
}
