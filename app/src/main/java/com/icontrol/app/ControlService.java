package com.icontrol.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.os.Build;
import android.os.IBinder;
import android.provider.AlarmClock;
import android.provider.MediaStore;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class ControlService extends Service {
    private WindowManager wm;
    private View handleView;
    private View panelView;
    private boolean torchOn = false;
    private boolean silentOn = false;
    private boolean focusOn = false;
    private boolean rotLockOn = false;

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
                .setContentTitle("iControl Liquid Glass Active")
                .setContentText("Tap top-right bar to open Control Centre")
                .setSmallIcon(android.R.drawable.ic_menu_manage)
                .build();
        startForeground(1, n);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private void showEdgeHandle() {
        View bar = new View(this);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#88FFFFFF"));
        bg.setCornerRadius(dp(6));
        bar.setBackground(bg);
        bar.setOnClickListener(v -> openGlassPanel());

        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                dp(6), dp(64),
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.END;
        p.y = dp(60);
        handleView = bar;
        wm.addView(handleView, p);
    }

    private void openGlassPanel() {
        if (panelView != null) return;

        // Fullscreen Liquid Glass Backdrop
        LinearLayout backdrop = new LinearLayout(this);
        backdrop.setOrientation(LinearLayout.VERTICAL);
        backdrop.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        backdrop.setBackgroundColor(Color.parseColor("#38000000"));
        backdrop.setPadding(dp(20), dp(42), dp(20), dp(30));
        backdrop.setOnClickListener(v -> closeGlassPanel());

        // === TOP BAR: "+" (left) and Power/Close (right) ===
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams topLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        topLp.setMargins(0, 0, 0, dp(22));

        TextView plusBtn = new TextView(this);
        plusBtn.setText("+");
        plusBtn.setTextColor(Color.WHITE);
        plusBtn.setTextSize(26);
        plusBtn.setPadding(dp(8), 0, dp(8), 0);
        plusBtn.setOnClickListener(v -> openSettings(Settings.ACTION_SETTINGS));
        topBar.addView(plusBtn);

        View spacer = new View(this);
        topBar.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));

        TextView powerBtn = new TextView(this);
        powerBtn.setText("⏻");
        powerBtn.setTextColor(Color.WHITE);
        powerBtn.setTextSize(22);
        powerBtn.setPadding(dp(8), 0, dp(8), 0);
        powerBtn.setOnClickListener(v -> closeGlassPanel());
        topBar.addView(powerBtn);

        backdrop.addView(topBar, topLp);

        // === ROW 1: Connectivity 2x2 Glass Card (Left) + Music Glass Card (Right) ===
        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams row1Lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(156));
        row1Lp.setMargins(0, 0, 0, dp(16));

        // Left: 2x2 Connectivity Liquid Glass Box
        LinearLayout connBox = new LinearLayout(this);
        connBox.setOrientation(LinearLayout.VERTICAL);
        connBox.setGravity(Gravity.CENTER);
        connBox.setPadding(dp(10), dp(10), dp(10), dp(10));
        connBox.setBackground(liquidGlass("#33FFFFFF", "#66FFFFFF", dp(30)));
        connBox.setOnClickListener(v -> {});

        LinearLayout cRow1 = new LinearLayout(this);
        cRow1.setGravity(Gravity.CENTER);
        cRow1.addView(makeSmallCircle("✈", "#44FFFFFF", v -> openSettings(Settings.ACTION_AIRPLANE_MODE_SETTINGS)));
        cRow1.addView(makeSmallCircle("◉", "#CC0A84FF", v -> openSettings(Settings.ACTION_WIRELESS_SETTINGS)));

        LinearLayout cRow2 = new LinearLayout(this);
        cRow2.setGravity(Gravity.CENTER);
        cRow2.addView(makeSmallCircle("Wi", "#CC0A84FF", v -> openSettings(
                Build.VERSION.SDK_INT >= 29 ? Settings.Panel.ACTION_INTERNET_CONNECTIVITY : Settings.ACTION_WIFI_SETTINGS)));
        cRow2.addView(makeSmallCircle("ᛒ", "#CC30D158", v -> openSettings(Settings.ACTION_BLUETOOTH_SETTINGS)));

        connBox.addView(cRow1);
        connBox.addView(cRow2);

        LinearLayout.LayoutParams leftHalf = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        leftHalf.setMargins(0, 0, dp(8), 0);
        row1.addView(connBox, leftHalf);

        // Right: Music Liquid Glass Box
        LinearLayout mediaBox = new LinearLayout(this);
        mediaBox.setOrientation(LinearLayout.VERTICAL);
        mediaBox.setGravity(Gravity.CENTER);
        mediaBox.setPadding(dp(14), dp(14), dp(14), dp(14));
        mediaBox.setBackground(liquidGlass("#33FFFFFF", "#66FFFFFF", dp(30)));
        mediaBox.setOnClickListener(v -> {});

        TextView nowPlaying = new TextView(this);
        nowPlaying.setText("Not Playing");
        nowPlaying.setTextColor(Color.WHITE);
        nowPlaying.setTextSize(14);
        nowPlaying.setTypeface(Typeface.DEFAULT_BOLD);
        nowPlaying.setGravity(Gravity.CENTER);
        nowPlaying.setPadding(0, 0, 0, dp(20));
        mediaBox.addView(nowPlaying);

        LinearLayout mControls = new LinearLayout(this);
        mControls.setOrientation(LinearLayout.HORIZONTAL);
        mControls.setGravity(Gravity.CENTER);
        mControls.addView(makeMediaBtn("⏮", KeyEvent.KEYCODE_MEDIA_PREVIOUS));
        mControls.addView(makeMediaBtn("▶", KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE));
        mControls.addView(makeMediaBtn("⏭", KeyEvent.KEYCODE_MEDIA_NEXT));
        mediaBox.addView(mControls);

        LinearLayout.LayoutParams rightHalf = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        rightHalf.setMargins(dp(8), 0, 0, 0);
        row1.addView(mediaBox, rightHalf);
        backdrop.addView(row1, row1Lp);

        // === ROW 2: Left (2 Circles + Focus Pill) | Right (2 Vertical White Pill Sliders) ===
        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams row2Lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(156));
        row2Lp.setMargins(0, 0, 0, dp(16));

        // Left Column
        LinearLayout leftCol = new LinearLayout(this);
        leftCol.setOrientation(LinearLayout.VERTICAL);

        // Top 2 Round Circles: Rotation Lock + Silent/Mute
        LinearLayout topCircles = new LinearLayout(this);
        topCircles.setOrientation(LinearLayout.HORIZONTAL);
        topCircles.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tcLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(72));
        tcLp.setMargins(0, 0, 0, dp(12));

        TextView rotBtn = makeRoundGlassBtn("🔒", "#33FFFFFF", Color.WHITE);
        rotBtn.setOnClickListener(v -> {
            rotLockOn = !rotLockOn;
            if (Settings.System.canWrite(this)) {
                Settings.System.putInt(getContentResolver(), Settings.System.ACCELEROMETER_ROTATION, rotLockOn ? 0 : 1);
            }
            rotBtn.setBackground(liquidGlass(rotLockOn ? "#EEFFFFFF" : "#33FFFFFF", "#77FFFFFF", dp(36)));
            rotBtn.setTextColor(rotLockOn ? Color.parseColor("#FF3B30") : Color.WHITE);
        });
        LinearLayout.LayoutParams c1Lp = new LinearLayout.LayoutParams(dp(70), dp(70));
        c1Lp.setMargins(0, 0, dp(12), 0);
        topCircles.addView(rotBtn, c1Lp);

        TextView muteBtn = makeRoundGlassBtn("🔔", silentOn ? "#EEFFFFFF" : "#33FFFFFF",
                silentOn ? Color.parseColor("#FF3B30") : Color.WHITE);
        muteBtn.setOnClickListener(v -> {
            AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            silentOn = !silentOn;
            am.setRingerMode(silentOn ? AudioManager.RINGER_MODE_VIBRATE : AudioManager.RINGER_MODE_NORMAL);
            muteBtn.setText(silentOn ? "🔕" : "🔔");
            muteBtn.setBackground(liquidGlass(silentOn ? "#EEFFFFFF" : "#33FFFFFF", "#77FFFFFF", dp(36)));
            muteBtn.setTextColor(silentOn ? Color.parseColor("#FF3B30") : Color.WHITE);
        });
        topCircles.addView(muteBtn, new LinearLayout.LayoutParams(dp(70), dp(70)));
        leftCol.addView(topCircles, tcLp);

        // Bottom Wide Focus Pill
        TextView focusPill = new TextView(this);
        focusPill.setText("🌙   Focus");
        focusPill.setTextColor(Color.WHITE);
        focusPill.setTextSize(15);
        focusPill.setTypeface(Typeface.DEFAULT_BOLD);
        focusPill.setGravity(Gravity.CENTER);
        focusPill.setBackground(liquidGlass("#33FFFFFF", "#66FFFFFF", dp(36)));
        focusPill.setOnClickListener(v -> {
            focusOn = !focusOn;
            focusPill.setBackground(liquidGlass(focusOn ? "#EEFFFFFF" : "#33FFFFFF", "#77FFFFFF", dp(36)));
            focusPill.setTextColor(focusOn ? Color.parseColor("#5E5CE6") : Color.WHITE);
            Toast.makeText(this, focusOn ? "Focus ON" : "Focus OFF", Toast.LENGTH_SHORT).show();
        });
        leftCol.addView(focusPill, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(72)));

        row2.addView(leftCol, leftHalf);

        // Right Column: Brightness + Volume Vertical Pill Sliders
        LinearLayout slidersBox = new LinearLayout(this);
        slidersBox.setOrientation(LinearLayout.HORIZONTAL);

        int curBright = 140;
        try {
            curBright = Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS);
        } catch (Exception ignored) {}

        VerticalPillSlider brightSlider = new VerticalPillSlider(this, "☀", 255, curBright, val -> {
            if (Settings.System.canWrite(ControlService.this)) {
                Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE,
                        Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
                Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, Math.max(10, val));
            }
        });
        LinearLayout.LayoutParams s1Lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        s1Lp.setMargins(0, 0, dp(8), 0);
        slidersBox.addView(brightSlider, s1Lp);

        AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        int maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        int curVol = am.getStreamVolume(AudioManager.STREAM_MUSIC);
        VerticalPillSlider volSlider = new VerticalPillSlider(this, "🔊", maxVol, curVol,
                val -> am.setStreamVolume(AudioManager.STREAM_MUSIC, val, 0));
        LinearLayout.LayoutParams s2Lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        s2Lp.setMargins(dp(8), 0, 0, 0);
        slidersBox.addView(volSlider, s2Lp);

        row2.addView(slidersBox, rightHalf);
        backdrop.addView(row2, row2Lp);

        // === ROW 3: 4 Round Liquid Glass Action Circles ===
        LinearLayout row3 = new LinearLayout(this);
        row3.setOrientation(LinearLayout.HORIZONTAL);
        row3.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams row3Lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(76));
        row3Lp.setMargins(0, 0, 0, dp(14));

        TextView torchCircle = makeRoundGlassBtn("🔦", torchOn ? "#EEFFFFFF" : "#33FFFFFF",
                torchOn ? Color.parseColor("#0A84FF") : Color.WHITE);
        torchCircle.setOnClickListener(v -> {
            toggleTorch();
            torchCircle.setBackground(liquidGlass(torchOn ? "#EEFFFFFF" : "#33FFFFFF", "#77FFFFFF", dp(36)));
            torchCircle.setTextColor(torchOn ? Color.parseColor("#0A84FF") : Color.WHITE);
        });
        addCircleToRow(row3, torchCircle);

        TextView timerCircle = makeRoundGlassBtn("⏱", "#33FFFFFF", Color.WHITE);
        timerCircle.setOnClickListener(v -> openSettings(AlarmClock.ACTION_SHOW_TIMERS));
        addCircleToRow(row3, timerCircle);

        TextView camCircle = makeRoundGlassBtn("📷", "#33FFFFFF", Color.WHITE);
        camCircle.setOnClickListener(v -> openSettings(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA));
        addCircleToRow(row3, camCircle);

        TextView battCircle = makeRoundGlassBtn("🔋", "#33FFFFFF", Color.WHITE);
        battCircle.setOnClickListener(v -> openSettings(Intent.ACTION_POWER_USAGE_SUMMARY));
        addCircleToRow(row3, battCircle);

        backdrop.addView(row3, row3Lp);

        // === ROW 4: 4 More Round Liquid Glass Circles ===
        LinearLayout row4 = new LinearLayout(this);
        row4.setOrientation(LinearLayout.HORIZONTAL);
        row4.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams row4Lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(76));

        TextView dispCircle = makeRoundGlassBtn("◐", "#33FFFFFF", Color.WHITE);
        dispCircle.setOnClickListener(v -> openSettings(Settings.ACTION_DISPLAY_SETTINGS));
        addCircleToRow(row4, dispCircle);

        TextView soundCircle = makeRoundGlassBtn("🎵", "#33FFFFFF", Color.WHITE);
        soundCircle.setOnClickListener(v -> openSettings(Settings.ACTION_SOUND_SETTINGS));
        addCircleToRow(row4, soundCircle);

        TextView setCircle = makeRoundGlassBtn("⚙", "#33FFFFFF", Color.WHITE);
        setCircle.setOnClickListener(v -> openSettings(Settings.ACTION_SETTINGS));
        addCircleToRow(row4, setCircle);

        TextView closeCircle = makeRoundGlassBtn("✕", "#33FFFFFF", Color.WHITE);
        closeCircle.setOnClickListener(v -> closeGlassPanel());
        addCircleToRow(row4, closeCircle);

        backdrop.addView(row4, row4Lp);

        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_DIM_BEHIND,
                PixelFormat.TRANSLUCENT);
        p.dimAmount = 0.22f;
        if (Build.VERSION.SDK_INT >= 31) {
            p.flags |= WindowManager.LayoutParams.FLAG_BLUR_BEHIND;
            p.setBlurBehindRadius(85);
        }

        panelView = backdrop;
        wm.addView(panelView, p);
    }

    private void addCircleToRow(LinearLayout row, View circle) {
        LinearLayout holder = new LinearLayout(this);
        holder.setGravity(Gravity.CENTER);
        holder.addView(circle, new LinearLayout.LayoutParams(dp(70), dp(70)));
        row.addView(holder, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
    }

    private TextView makeSmallCircle(String label, String bgHex, View.OnClickListener click) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(16);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setBackground(liquidGlass(bgHex, "#55FFFFFF", dp(28)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(54), dp(54));
        lp.setMargins(dp(6), dp(6), dp(6), dp(6));
        tv.setLayoutParams(lp);
        tv.setOnClickListener(click);
        return tv;
    }

    private TextView makeRoundGlassBtn(String icon, String bgHex, int textColor) {
        TextView tv = new TextView(this);
        tv.setText(icon);
        tv.setTextColor(textColor);
        tv.setTextSize(23);
        tv.setGravity(Gravity.CENTER);
        tv.setBackground(liquidGlass(bgHex, "#66FFFFFF", dp(36)));
        return tv;
    }

    private TextView makeMediaBtn(String icon, int keyCode) {
        TextView tv = new TextView(this);
        tv.setText(icon);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(22);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(12), dp(8), dp(12), dp(8));
        tv.setOnClickListener(v -> {
            AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, keyCode));
            am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, keyCode));
        });
        return tv;
    }

    private GradientDrawable liquidGlass(String fillHex, String strokeHex, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(Color.parseColor(fillHex));
        d.setStroke(dp(1), Color.parseColor(strokeHex));
        d.setCornerRadius(radius);
        return d;
    }

    private void openSettings(String action) {
        closeGlassPanel();
        try {
            Intent i = new Intent(action);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, "Unavailable", Toast.LENGTH_SHORT).show();
        }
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

    interface OnSliderChange {
        void onChange(int val);
    }

    // Liquid Glass Vertical Pill Slider
    private class VerticalPillSlider extends View {
        private final String icon;
        private final int max;
        private int value;
        private final OnSliderChange listener;
        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path clipPath = new Path();
        private final RectF rect = new RectF();

        VerticalPillSlider(Context ctx, String icon, int max, int initial, OnSliderChange listener) {
            super(ctx);
            this.icon = icon;
            this.max = Math.max(1, max);
            this.value = initial;
            this.listener = listener;
            bgPaint.setColor(Color.parseColor("#33FFFFFF"));
            fillPaint.setColor(Color.parseColor("#F2FFFFFF"));
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeWidth(dp(1));
            strokePaint.setColor(Color.parseColor("#66FFFFFF"));
            textPaint.setTextSize(dp(20));
            textPaint.setTextAlign(Paint.Align.CENTER);
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), r = dp(32);
            rect.set(0, 0, w, h);
            clipPath.reset();
            clipPath.addRoundRect(rect, r, r, Path.Direction.CW);

            c.save();
            c.clipPath(clipPath);
            c.drawRect(rect, bgPaint);

            float ratio = Math.max(0f, Math.min(1f, (float) value / max));
            float fillTop = h * (1f - ratio);
            c.drawRect(0, fillTop, w, h, fillPaint);

            textPaint.setColor(ratio > 0.25f ? Color.parseColor("#222222") : Color.WHITE);
            c.drawText(icon, w / 2f, h - dp(18), textPaint);
            c.restore();

            c.drawRoundRect(rect, r, r, strokePaint);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (e.getAction() == MotionEvent.ACTION_DOWN || e.getAction() == MotionEvent.ACTION_MOVE) {
                float ratio = 1f - (e.getY() / Math.max(1, getHeight()));
                ratio = Math.max(0f, Math.min(1f, ratio));
                value = Math.round(ratio * max);
                invalidate();
                if (listener != null) listener.onChange(value);
                return true;
            }
            return super.onTouchEvent(e);
        }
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
