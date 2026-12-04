package com.icontrol.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

public class ControlService extends Service {
    private WindowManager wm;
    private View handleView;
    private View panelView;
    private boolean torchOn = false;

    @Override
    public void onCreate() {
        super.onCreate();
        startMyForeground();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        showEdgeHandle();
    }

    private void startMyForeground() {
        String chId = "icontrol_channel";
        NotificationChannel ch = new NotificationChannel(chId, "iControl Glass", NotificationManager.IMPORTANCE_LOW);
        getSystemService(NotificationManager.class).createNotificationChannel(ch);
        Notification n = new Notification.Builder(this, chId)
                .setContentTitle("iControl Glass Active")
                .setContentText("Tap top-right edge bar to open Control Centre")
                .setSmallIcon(android.R.drawable.ic_menu_manage)
                .build();
        startForeground(1, n);
    }

    private void showEdgeHandle() {
        View bar = new View(this);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#AAFFFFFF"));
        bg.setCornerRadius(20);
        bar.setBackground(bg);
        bar.setOnClickListener(v -> openGlassPanel());

        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                22, 180,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.END;
        p.y = 140;
        handleView = bar;
        wm.addView(handleView, p);
    }

    private void openGlassPanel() {
        if (panelView != null) return;

        // Dimmed Frosted Backdrop
        LinearLayout backdrop = new LinearLayout(this);
        backdrop.setOrientation(LinearLayout.VERTICAL);
        backdrop.setGravity(Gravity.CENTER);
        backdrop.setBackgroundColor(Color.parseColor("#B8000000"));
        backdrop.setPadding(48, 80, 48, 80);
        backdrop.setOnClickListener(v -> closeGlassPanel());

        // Main Frosted Glass Card
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(40, 44, 40, 44);
        card.setBackground(glassBg("#CC1C1C1E", "#44FFFFFF", 56));
        card.setOnClickListener(v -> {}); // prevent backdrop click

        TextView header = new TextView(this);
        header.setText("Control Centre");
        header.setTextColor(Color.WHITE);
        header.setTextSize(18);
        header.setGravity(Gravity.CENTER);
        header.setPadding(0, 0, 0, 32);
        card.addView(header);

        // Row 1: Wi-Fi & Bluetooth Glass Tiles
        LinearLayout row1 = makeRow();
        row1.addView(makeTile("📶  Wi-Fi", v -> {
            closeGlassPanel();
            Intent i = new Intent(Build.VERSION.SDK_INT >= 29
                    ? Settings.Panel.ACTION_INTERNET_CONNECTIVITY
                    : Settings.ACTION_WIFI_SETTINGS);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        }));
        row1.addView(makeTile("ᛒ  Bluetooth", v -> {
            closeGlassPanel();
            Intent i = new Intent(Settings.ACTION_BLUETOOTH_SETTINGS);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        }));
        card.addView(row1);

        // Row 2: Torch & Silent Glass Tiles
        LinearLayout row2 = makeRow();
        TextView torchTile = makeTile("🔦  Torch OFF", null);
        torchTile.setOnClickListener(v -> {
            toggleTorch();
            torchTile.setText(torchOn ? "🔦  Torch ON" : "🔦  Torch OFF");
            torchTile.setBackground(glassBg(torchOn ? "#EEFFFFFF" : "#663A3A3C", "#55FFFFFF", 40));
            torchTile.setTextColor(torchOn ? Color.BLACK : Color.WHITE);
        });
        row2.addView(torchTile);

        row2.addView(makeTile("🔔  Sound Mode", v -> {
            AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            int mode = am.getRingerMode();
            int next = (mode == AudioManager.RINGER_MODE_NORMAL)
                    ? AudioManager.RINGER_MODE_VIBRATE : AudioManager.RINGER_MODE_NORMAL;
            am.setRingerMode(next);
            Toast.makeText(this, next == AudioManager.RINGER_MODE_VIBRATE ? "Vibrate ON" : "Ring ON", Toast.LENGTH_SHORT).show();
        }));
        card.addView(row2);

        // Brightness Glass Slider
        card.addView(makeLabel("☀️  Brightness"));
        SeekBar brightBar = new SeekBar(this);
        brightBar.setMax(255);
        try {
            brightBar.setProgress(Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS));
        } catch (Exception ignored) {}
        brightBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int val, boolean user) {
                if (user && Settings.System.canWrite(ControlService.this)) {
                    Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE,
                            Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
                    Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, Math.max(10, val));
                }
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        card.addView(brightBar);

        // Volume Glass Slider
        AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        card.addView(makeLabel("🔊  Volume"));
        SeekBar volBar = new SeekBar(this);
        volBar.setMax(am.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
        volBar.setProgress(am.getStreamVolume(AudioManager.STREAM_MUSIC));
        volBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int val, boolean user) {
                if (user) am.setStreamVolume(AudioManager.STREAM_MUSIC, val, 0);
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        card.addView(volBar);

        // Close Button
        TextView close = makeTile("✕  Close", v -> closeGlassPanel());
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.setMargins(0, 32, 0, 0);
        close.setLayoutParams(clp);
        card.addView(close);

        backdrop.addView(card, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        panelView = backdrop;
        wm.addView(panelView, p);
    }

    private void closeGlassPanel() {
        if (panelView != null) {
            wm.removeView(panelView);
            panelView = null;
        }
    }

    private void toggleTorch() {
        try {
            CameraManager cm = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
            String id = cm.getCameraIdList()[0];
            torchOn = !torchOn;
            cm.setTorchMode(id, torchOn);
        } catch (Exception e) {
            Toast.makeText(this, "Torch unavailable", Toast.LENGTH_SHORT).show();
        }
    }

    private GradientDrawable glassBg(String fillHex, String strokeHex, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(Color.parseColor(fillHex));
        d.setStroke(2, Color.parseColor(strokeHex));
        d.setCornerRadius(radius);
        return d;
    }

    private LinearLayout makeRow() {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, 20);
        r.setLayoutParams(lp);
        return r;
    }

    private TextView makeTile(String text, View.OnClickListener click) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(Color.WHITE);
        t.setTextSize(15);
        t.setGravity(Gravity.CENTER);
        t.setPadding(20, 38, 20, 38);
        t.setBackground(glassBg("#663A3A3C", "#44FFFFFF", 40));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(8, 0, 8, 0);
        t.setLayoutParams(lp);
        if (click != null) t.setOnClickListener(click);
        return t;
    }

    private TextView makeLabel(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(Color.parseColor("#CBD5E1"));
        t.setTextSize(13);
        t.setPadding(8, 20, 0, 8);
        return t;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        closeGlassPanel();
        if (handleView != null) wm.removeView(handleView);
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
