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
    private boolean silentOn = true;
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
                .setContentTitle("iControl Liquid Glass")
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

        LinearLayout backdrop = new LinearLayout(this);
        backdrop.setOrientation(LinearLayout.VERTICAL);
        backdrop.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        backdrop.setBackgroundColor(Color.parseColor("#2E000000"));
        backdrop.setPadding(dp(20), dp(42), dp(20), dp(30));
        backdrop.setOnClickListener(v -> closeGlassPanel());

        // === TOP BAR: "+" (left) and Power Vector Icon (right) ===
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams topLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(36));
        topLp.setMargins(0, 0, 0, dp(22));

        IosIconView plusBtn = new IosIconView(this, "plus", Color.WHITE);
        plusBtn.setOnClickListener(v -> openSettings(Settings.ACTION_SETTINGS));
        topBar.addView(plusBtn, new LinearLayout.LayoutParams(dp(28), dp(28)));

        topBar.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));

        IosIconView powerBtn = new IosIconView(this, "power", Color.WHITE);
        powerBtn.setOnClickListener(v -> closeGlassPanel());
        topBar.addView(powerBtn, new LinearLayout.LayoutParams(dp(28), dp(28)));

        backdrop.addView(topBar, topLp);

        // === ROW 1: Connectivity 2x2 Card (Left) + Music Card (Right) ===
        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams row1Lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(156));
        row1Lp.setMargins(0, 0, 0, dp(16));

        // Left: Connectivity Liquid Glass Box
        LinearLayout connBox = new LinearLayout(this);
        connBox.setOrientation(LinearLayout.VERTICAL);
        connBox.setGravity(Gravity.CENTER);
        connBox.setPadding(dp(10), dp(10), dp(10), dp(10));
        connBox.setBackground(liquidGlass("#30FFFFFF", "#70FFFFFF", dp(32)));
        connBox.setOnClickListener(v -> {});

        LinearLayout cRow1 = new LinearLayout(this);
        cRow1.setGravity(Gravity.CENTER);
        cRow1.addView(makeConnCircle("airplane", "#45FFFFFF", v -> openSettings(Settings.ACTION_AIRPLANE_MODE_SETTINGS)));
        cRow1.addView(makeConnCircle("airdrop", "#E60A84FF", v -> openSettings(Settings.ACTION_WIRELESS_SETTINGS)));

        LinearLayout cRow2 = new LinearLayout(this);
        cRow2.setGravity(Gravity.CENTER);
        cRow2.addView(makeConnCircle("wifi", "#E60A84FF", v -> openSettings(
                Build.VERSION.SDK_INT >= 29 ? Settings.Panel.ACTION_INTERNET_CONNECTIVITY : Settings.ACTION_WIFI_SETTINGS)));

        // 4th quadrant: Mini 2x2 sub-circles (Data + Bluetooth + Hotspot + VPN)
        LinearLayout miniGrid = new LinearLayout(this);
        miniGrid.setOrientation(LinearLayout.VERTICAL);
        miniGrid.setGravity(Gravity.CENTER);
        miniGrid.setOnClickListener(v -> openSettings(Settings.ACTION_BLUETOOTH_SETTINGS));
        LinearLayout m1 = new LinearLayout(this);
        m1.setGravity(Gravity.CENTER);
        m1.addView(makeMiniDot("#30D158"));
        m1.addView(makeMiniDot("#0A84FF"));
        LinearLayout m2 = new LinearLayout(this);
        m2.setGravity(Gravity.CENTER);
        m2.addView(makeMiniDot("#45FFFFFF"));
        m2.addView(makeMiniDot("#45FFFFFF"));
        miniGrid.addView(m1);
        miniGrid.addView(m2);
        LinearLayout.LayoutParams mgLp = new LinearLayout.LayoutParams(dp(56), dp(56));
        mgLp.setMargins(dp(6), dp(6), dp(6), dp(6));
        cRow2.addView(miniGrid, mgLp);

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
        mediaBox.setBackground(liquidGlass("#30FFFFFF", "#70FFFFFF", dp(32)));
        mediaBox.setOnClickListener(v -> {});

        TextView nowPlaying = new TextView(this);
        nowPlaying.setText("Not Playing");
        nowPlaying.setTextColor(Color.WHITE);
        nowPlaying.setTextSize(14);
        nowPlaying.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        nowPlaying.setGravity(Gravity.CENTER);
        nowPlaying.setPadding(0, 0, 0, dp(22));
        mediaBox.addView(nowPlaying);

        LinearLayout mControls = new LinearLayout(this);
        mControls.setOrientation(LinearLayout.HORIZONTAL);
        mControls.setGravity(Gravity.CENTER);
        mControls.addView(makeMediaIcon("prev", KeyEvent.KEYCODE_MEDIA_PREVIOUS));
        mControls.addView(makeMediaIcon("play", KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE));
        mControls.addView(makeMediaIcon("next", KeyEvent.KEYCODE_MEDIA_NEXT));
        mediaBox.addView(mControls);

        LinearLayout.LayoutParams rightHalf = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        rightHalf.setMargins(dp(8), 0, 0, 0);
        row1.addView(mediaBox, rightHalf);
        backdrop.addView(row1, row1Lp);

        // === ROW 2: Left (2 Round Circles + Focus Pill) | Right (Brightness + Volume Pill Sliders) ===
        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams row2Lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(156));
        row2Lp.setMargins(0, 0, 0, dp(16));

        LinearLayout leftCol = new LinearLayout(this);
        leftCol.setOrientation(LinearLayout.VERTICAL);

        LinearLayout topCircles = new LinearLayout(this);
        topCircles.setOrientation(LinearLayout.HORIZONTAL);
        topCircles.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tcLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(72));
        tcLp.setMargins(0, 0, 0, dp(12));

        // Rotation Lock Circle
        LinearLayout rotBtn = makeRoundIconCircle("rotlock", "#30FFFFFF", Color.WHITE);
        IosIconView rotIcon = (IosIconView) rotBtn.getChildAt(0);
        rotBtn.setOnClickListener(v -> {
            rotLockOn = !rotLockOn;
            if (Settings.System.canWrite(this)) {
                Settings.System.putInt(getContentResolver(), Settings.System.ACCELEROMETER_ROTATION, rotLockOn ? 0 : 1);
            }
            rotBtn.setBackground(liquidGlass(rotLockOn ? "#F2FFFFFF" : "#30FFFFFF", "#80FFFFFF", dp(36)));
            rotIcon.setIconColor(rotLockOn ? Color.parseColor("#FF3B30") : Color.WHITE);
        });
        LinearLayout.LayoutParams c1Lp = new LinearLayout.LayoutParams(dp(70), dp(70));
        c1Lp.setMargins(0, 0, dp(12), 0);
        topCircles.addView(rotBtn, c1Lp);

        // Silent/Mute Circle (White with Red Bell like iOS screenshot)
        LinearLayout muteBtn = makeRoundIconCircle("bell", silentOn ? "#F2FFFFFF" : "#30FFFFFF",
                silentOn ? Color.parseColor("#FF3B30") : Color.WHITE);
        IosIconView muteIcon = (IosIconView) muteBtn.getChildAt(0);
        muteBtn.setOnClickListener(v -> {
            AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            silentOn = !silentOn;
            am.setRingerMode(silentOn ? AudioManager.RINGER_MODE_VIBRATE : AudioManager.RINGER_MODE_NORMAL);
            muteBtn.setBackground(liquidGlass(silentOn ? "#F2FFFFFF" : "#30FFFFFF", "#80FFFFFF", dp(36)));
            muteIcon.setIconColor(silentOn ? Color.parseColor("#FF3B30") : Color.WHITE);
        });
        topCircles.addView(muteBtn, new LinearLayout.LayoutParams(dp(70), dp(70)));
        leftCol.addView(topCircles, tcLp);

        // Focus Pill
        LinearLayout focusPill = new LinearLayout(this);
        focusPill.setOrientation(LinearLayout.HORIZONTAL);
        focusPill.setGravity(Gravity.CENTER);
        focusPill.setBackground(liquidGlass("#30FFFFFF", "#70FFFFFF", dp(36)));
        IosIconView moonIcon = new IosIconView(this, "moon", Color.WHITE);
        focusPill.addView(moonIcon, new LinearLayout.LayoutParams(dp(22), dp(22)));
        TextView focusText = new TextView(this);
        focusText.setText("  Focus");
        focusText.setTextColor(Color.WHITE);
        focusText.setTextSize(15);
        focusText.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        focusPill.addView(focusText);
        focusPill.setOnClickListener(v -> {
            focusOn = !focusOn;
            focusPill.setBackground(liquidGlass(focusOn ? "#F2FFFFFF" : "#30FFFFFF", "#80FFFFFF", dp(36)));
            int col = focusOn ? Color.parseColor("#5E5CE6") : Color.WHITE;
            moonIcon.setIconColor(col);
            focusText.setTextColor(col);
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

        VerticalPillSlider brightSlider = new VerticalPillSlider(this, "sun", 255, curBright, val -> {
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
        VerticalPillSlider volSlider = new VerticalPillSlider(this, "volume", maxVol, curVol,
                val -> am.setStreamVolume(AudioManager.STREAM_MUSIC, val, 0));
        LinearLayout.LayoutParams s2Lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        s2Lp.setMargins(dp(8), 0, 0, 0);
        slidersBox.addView(volSlider, s2Lp);

        row2.addView(slidersBox, rightHalf);
        backdrop.addView(row2, row2Lp);

        // === ROW 3: 4 Crisp White Vector Glass Circles ===
        LinearLayout row3 = new LinearLayout(this);
        row3.setOrientation(LinearLayout.HORIZONTAL);
        row3.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams row3Lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(76));
        row3Lp.setMargins(0, 0, 0, dp(14));

        LinearLayout torchBtn = makeRoundIconCircle("torch", torchOn ? "#F2FFFFFF" : "#30FFFFFF",
                torchOn ? Color.parseColor("#0A84FF") : Color.WHITE);
        IosIconView torchIcon = (IosIconView) torchBtn.getChildAt(0);
        torchBtn.setOnClickListener(v -> {
            toggleTorch();
            torchBtn.setBackground(liquidGlass(torchOn ? "#F2FFFFFF" : "#30FFFFFF", "#80FFFFFF", dp(36)));
            torchIcon.setIconColor(torchOn ? Color.parseColor("#0A84FF") : Color.WHITE);
        });
        addCircleToRow(row3, torchBtn);

        LinearLayout timerBtn = makeRoundIconCircle("timer", "#30FFFFFF", Color.WHITE);
        timerBtn.setOnClickListener(v -> openSettings(AlarmClock.ACTION_SHOW_TIMERS));
        addCircleToRow(row3, timerBtn);

        LinearLayout camBtn = makeRoundIconCircle("camera", "#30FFFFFF", Color.WHITE);
        camBtn.setOnClickListener(v -> openSettings(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA));
        addCircleToRow(row3, camBtn);

        LinearLayout recBtn = makeRoundIconCircle("record", "#30FFFFFF", Color.WHITE);
        recBtn.setOnClickListener(v -> openSettings(Settings.ACTION_DISPLAY_SETTINGS));
        addCircleToRow(row3, recBtn);

        backdrop.addView(row3, row3Lp);

        // === ROW 4: 4 More Crisp White Vector Glass Circles ===
        LinearLayout row4 = new LinearLayout(this);
        row4.setOrientation(LinearLayout.HORIZONTAL);
        row4.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams row4Lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(76));

        LinearLayout battBtn = makeRoundIconCircle("battery", "#30FFFFFF", Color.WHITE);
        battBtn.setOnClickListener(v -> openSettings(Intent.ACTION_POWER_USAGE_SUMMARY));
        addCircleToRow(row4, battBtn);

        LinearLayout darkBtn = makeRoundIconCircle("darkmode", "#30FFFFFF", Color.WHITE);
        darkBtn.setOnClickListener(v -> openSettings(Settings.ACTION_DISPLAY_SETTINGS));
        addCircleToRow(row4, darkBtn);

        LinearLayout setBtn = makeRoundIconCircle("settings", "#30FFFFFF", Color.WHITE);
        setBtn.setOnClickListener(v -> openSettings(Settings.ACTION_SETTINGS));
        addCircleToRow(row4, setBtn);

        LinearLayout closeBtn = makeRoundIconCircle("close", "#30FFFFFF", Color.WHITE);
        closeBtn.setOnClickListener(v -> closeGlassPanel());
        addCircleToRow(row4, closeBtn);

        backdrop.addView(row4, row4Lp);

        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_DIM_BEHIND,
                PixelFormat.TRANSLUCENT);
        p.dimAmount = 0.18f;
        if (Build.VERSION.SDK_INT >= 31) {
            p.flags |= WindowManager.LayoutParams.FLAG_BLUR_BEHIND;
            p.setBlurBehindRadius(65);
        }

        panelView = backdrop;
        wm.addView(panelView, p);
    }

    private View makeMiniDot(String hex) {
        View v = new View(this);
        v.setBackground(liquidGlass(hex, "#44FFFFFF", dp(12)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(22), dp(22));
        lp.setMargins(dp(2), dp(2), dp(2), dp(2));
        v.setLayoutParams(lp);
        return v;
    }

    private LinearLayout makeConnCircle(String iconName, String bgHex, View.OnClickListener click) {
        LinearLayout box = new LinearLayout(this);
        box.setGravity(Gravity.CENTER);
        box.setBackground(liquidGlass(bgHex, "#55FFFFFF", dp(28)));
        box.addView(new IosIconView(this, iconName, Color.WHITE), new LinearLayout.LayoutParams(dp(24), dp(24)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(56), dp(56));
        lp.setMargins(dp(6), dp(6), dp(6), dp(6));
        box.setLayoutParams(lp);
        box.setOnClickListener(click);
        return box;
    }

    private LinearLayout makeRoundIconCircle(String iconName, String bgHex, int iconColor) {
        LinearLayout box = new LinearLayout(this);
        box.setGravity(Gravity.CENTER);
        box.setBackground(liquidGlass(bgHex, "#70FFFFFF", dp(36)));
        box.addView(new IosIconView(this, iconName, iconColor), new LinearLayout.LayoutParams(dp(28), dp(28)));
        return box;
    }

    private View makeMediaIcon(String iconName, int keyCode) {
        IosIconView v = new IosIconView(this, iconName, Color.WHITE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(34), dp(34));
        lp.setMargins(dp(8), 0, dp(8), 0);
        v.setLayoutParams(lp);
        v.setOnClickListener(view -> {
            AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, keyCode));
            am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, keyCode));
        });
        return v;
    }

    private void addCircleToRow(LinearLayout row, View circle) {
        LinearLayout holder = new LinearLayout(this);
        holder.setGravity(Gravity.CENTER);
        holder.addView(circle, new LinearLayout.LayoutParams(dp(70), dp(70)));
        row.addView(holder, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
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

    // Crisp Custom-Drawn iOS Vector Icons (Zero Emojis!)
    private class IosIconView extends View {
        private final String type;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);

        IosIconView(Context ctx, String type, int color) {
            super(ctx);
            this.type = type;
            p.setColor(color);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
            fill.setColor(color);
            fill.setStyle(Paint.Style.FILL);
        }

        void setIconColor(int color) {
            p.setColor(color);
            fill.setColor(color);
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), cx = w / 2f, cy = h / 2f;
            float s = Math.min(w, h);
            p.setStrokeWidth(s * 0.09f);

            switch (type) {
                case "plus":
                    c.drawLine(cx - s * 0.32f, cy, cx + s * 0.32f, cy, p);
                    c.drawLine(cx, cy - s * 0.32f, cx, cy + s * 0.32f, p);
                    break;
                case "power":
                    RectF pr = new RectF(cx - s * 0.3f, cy - s * 0.3f, cx + s * 0.3f, cy + s * 0.3f);
                    c.drawArc(pr, -55, 290, false, p);
                    c.drawLine(cx, cy - s * 0.38f, cx, cy - s * 0.05f, p);
                    break;
                case "wifi":
                    c.drawCircle(cx, cy + s * 0.25f, s * 0.07f, fill);
                    c.drawArc(new RectF(cx - s * 0.22f, cy - s * 0.02f, cx + s * 0.22f, cy + s * 0.42f), -135, 90, false, p);
                    c.drawArc(new RectF(cx - s * 0.38f, cy - s * 0.18f, cx + s * 0.38f, cy + s * 0.58f), -135, 90, false, p);
                    break;
                case "airplane":
                    c.drawLine(cx - s * 0.32f, cy, cx + s * 0.34f, cy, p);
                    c.drawLine(cx + s * 0.04f, cy, cx - s * 0.12f, cy - s * 0.32f, p);
                    c.drawLine(cx + s * 0.04f, cy, cx - s * 0.12f, cy + s * 0.32f, p);
                    c.drawLine(cx - s * 0.24f, cy, cx - s * 0.34f, cy - s * 0.14f, p);
                    c.drawLine(cx - s * 0.24f, cy, cx - s * 0.34f, cy + s * 0.14f, p);
                    break;
                case "airdrop":
                    c.drawCircle(cx, cy + s * 0.04f, s * 0.07f, fill);
                    c.drawArc(new RectF(cx - s * 0.2f, cy - s * 0.16f, cx + s * 0.2f, cy + s * 0.24f), 140, 260, false, p);
                    c.drawArc(new RectF(cx - s * 0.34f, cy - s * 0.3f, cx + s * 0.34f, cy + s * 0.38f), 140, 260, false, p);
                    break;
                case "play":
                    Path playP = new Path();
                    playP.moveTo(cx - s * 0.22f, cy - s * 0.28f);
                    playP.lineTo(cx + s * 0.3f, cy);
                    playP.lineTo(cx - s * 0.22f, cy + s * 0.28f);
                    playP.close();
                    c.drawPath(playP, fill);
                    break;
                case "prev":
                    c.drawLine(cx - s * 0.26f, cy - s * 0.2f, cx - s * 0.26f, cy + s * 0.2f, p);
                    Path prP = new Path();
                    prP.moveTo(cx + s * 0.24f, cy - s * 0.22f);
                    prP.lineTo(cx - s * 0.16f, cy);
                    prP.lineTo(cx + s * 0.24f, cy + s * 0.22f);
                    prP.close();
                    c.drawPath(prP, fill);
                    break;
                case "next":
                    c.drawLine(cx + s * 0.26f, cy - s * 0.2f, cx + s * 0.26f, cy + s * 0.2f, p);
                    Path nxP = new Path();
                    nxP.moveTo(cx - s * 0.24f, cy - s * 0.22f);
                    nxP.lineTo(cx + s * 0.16f, cy);
                    nxP.lineTo(cx - s * 0.24f, cy + s * 0.22f);
                    nxP.close();
                    c.drawPath(nxP, fill);
                    break;
                case "rotlock":
                    c.drawArc(new RectF(cx - s * 0.34f, cy - s * 0.34f, cx + s * 0.34f, cy + s * 0.34f), -30, 300, false, p);
                    c.drawRoundRect(new RectF(cx - s * 0.14f, cy - s * 0.04f, cx + s * 0.14f, cy + s * 0.18f), 4, 4, fill);
                    c.drawArc(new RectF(cx - s * 0.09f, cy - s * 0.18f, cx + s * 0.09f, cy + s * 0.02f), 180, 180, false, p);
                    break;
                case "bell":
                    c.drawArc(new RectF(cx - s * 0.22f, cy - s * 0.26f, cx + s * 0.22f, cy + s * 0.26f), 180, 180, true, fill);
                    c.drawRect(cx - s * 0.22f, cy, cx + s * 0.22f, cy + s * 0.16f, fill);
                    c.drawLine(cx - s * 0.28f, cy + s * 0.18f, cx + s * 0.28f, cy + s * 0.18f, p);
                    c.drawLine(cx - s * 0.32f, cy - s * 0.32f, cx + s * 0.32f, cy + s * 0.32f, p);
                    break;
                case "moon":
                    Path m = new Path();
                    m.addCircle(cx, cy, s * 0.32f, Path.Direction.CW);
                    Path cut = new Path();
                    cut.addCircle(cx + s * 0.16f, cy - s * 0.1f, s * 0.26f, Path.Direction.CW);
                    m.op(cut, Path.Op.DIFFERENCE);
                    c.drawPath(m, fill);
                    break;
                case "torch":
                    c.drawRoundRect(new RectF(cx - s * 0.14f, cy - s * 0.32f, cx + s * 0.14f, cy - s * 0.16f), 4, 4, fill);
                    c.drawRoundRect(new RectF(cx - s * 0.09f, cy - s * 0.14f, cx + s * 0.09f, cy + s * 0.34f), 4, 4, fill);
                    break;
                case "timer":
                    c.drawCircle(cx, cy + s * 0.04f, s * 0.28f, p);
                    c.drawLine(cx, cy + s * 0.04f, cx + s * 0.14f, cy - s * 0.08f, p);
                    c.drawLine(cx - s * 0.1f, cy - s * 0.32f, cx + s * 0.1f, cy - s * 0.32f, p);
                    break;
                case "camera":
                    c.drawRoundRect(new RectF(cx - s * 0.34f, cy - s * 0.2f, cx + s * 0.34f, cy + s * 0.26f), 8, 8, p);
                    c.drawCircle(cx, cy + s * 0.03f, s * 0.13f, p);
                    break;
                case "record":
                    c.drawCircle(cx, cy, s * 0.32f, p);
                    c.drawCircle(cx, cy, s * 0.16f, fill);
                    break;
                case "battery":
                    c.drawRoundRect(new RectF(cx - s * 0.34f, cy - s * 0.18f, cx + s * 0.26f, cy + s * 0.18f), 6, 6, p);
                    c.drawRect(cx - s * 0.26f, cy - s * 0.1f, cx + s * 0.12f, cy + s * 0.1f, fill);
                    c.drawRect(cx + s * 0.3f, cy - s * 0.07f, cx + s * 0.36f, cy + s * 0.07f, fill);
                    break;
                case "darkmode":
                    c.drawCircle(cx, cy, s * 0.3f, p);
                    c.drawArc(new RectF(cx - s * 0.3f, cy - s * 0.3f, cx + s * 0.3f, cy + s * 0.3f), -90, 180, true, fill);
                    break;
                case "settings":
                    c.drawCircle(cx, cy, s * 0.24f, p);
                    c.drawCircle(cx, cy, s * 0.08f, fill);
                    for (int i = 0; i < 8; i++) {
                        double a = i * Math.PI / 4.0;
                        c.drawLine(cx + (float) Math.cos(a) * s * 0.24f, cy + (float) Math.sin(a) * s * 0.24f,
                                cx + (float) Math.cos(a) * s * 0.35f, cy + (float) Math.sin(a) * s * 0.35f, p);
                    }
                    break;
                case "close":
                    c.drawLine(cx - s * 0.24f, cy - s * 0.24f, cx + s * 0.24f, cy + s * 0.24f, p);
                    c.drawLine(cx + s * 0.24f, cy - s * 0.24f, cx - s * 0.24f, cy + s * 0.24f, p);
                    break;
            }
        }
    }

    // Liquid Glass Vertical Pill Slider with Crisp Vector Sun/Speaker Icon
    private class VerticalPillSlider extends View {
        private final String iconType;
        private final int max;
        private int value;
        private final OnSliderChange listener;
        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path clipPath = new Path();
        private final RectF rect = new RectF();

        VerticalPillSlider(Context ctx, String iconType, int max, int initial, OnSliderChange listener) {
            super(ctx);
            this.iconType = iconType;
            this.max = Math.max(1, max);
            this.value = initial;
            this.listener = listener;
            bgPaint.setColor(Color.parseColor("#30FFFFFF"));
            fillPaint.setColor(Color.parseColor("#F5FFFFFF"));
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeWidth(dp(1));
            strokePaint.setColor(Color.parseColor("#70FFFFFF"));
            iconPaint.setStrokeCap(Paint.Cap.ROUND);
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

            float cx = w / 2f, cy = h - dp(26);
            if ("sun".equals(iconType)) {
                int col = ratio > 0.25f ? Color.parseColor("#FFCC00") : Color.WHITE;
                iconPaint.setColor(col);
                iconPaint.setStyle(Paint.Style.FILL);
                c.drawCircle(cx, cy, dp(5), iconPaint);
                iconPaint.setStyle(Paint.Style.STROKE);
                iconPaint.setStrokeWidth(dp(2));
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4.0;
                    c.drawLine(cx + (float) Math.cos(a) * dp(8), cy + (float) Math.sin(a) * dp(8),
                            cx + (float) Math.cos(a) * dp(11), cy + (float) Math.sin(a) * dp(11), iconPaint);
                }
            } else {
                int col = ratio > 0.25f ? Color.parseColor("#0A84FF") : Color.WHITE;
                iconPaint.setColor(col);
                iconPaint.setStyle(Paint.Style.FILL);
                Path sp = new Path();
                sp.moveTo(cx - dp(9), cy - dp(4));
                sp.lineTo(cx - dp(4), cy - dp(4));
                sp.lineTo(cx + dp(2), cy - dp(9));
                sp.lineTo(cx + dp(2), cy + dp(9));
                sp.lineTo(cx - dp(4), cy + dp(4));
                sp.lineTo(cx - dp(9), cy + dp(4));
                sp.close();
                c.drawPath(sp, iconPaint);
                iconPaint.setStyle(Paint.Style.STROKE);
                iconPaint.setStrokeWidth(dp(2));
                c.drawArc(new RectF(cx + dp(2), cy - dp(6), cx + dp(9), cy + dp(6)), -50, 100, false, iconPaint);
            }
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
