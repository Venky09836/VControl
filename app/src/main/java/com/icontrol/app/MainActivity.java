package com.icontrol.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(Color.parseColor("#0B0F19"));
        root.setPadding(60, 80, 60, 80);

        TextView title = new TextView(this);
        title.setText("iControl Glass");
        title.setTextSize(28);
        title.setTextColor(Color.WHITE);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("iPhone-style Frosted Glass Control Centre");
        sub.setTextSize(14);
        sub.setTextColor(Color.parseColor("#94A3B8"));
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, 12, 0, 60);
        root.addView(sub);

        Button btnOverlay = makeBtn("1. Allow Overlay Permission", "#1E293B");
        btnOverlay.setOnClickListener(v -> {
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivity(i);
        });
        root.addView(btnOverlay);

        Button btnWrite = makeBtn("2. Allow Brightness Permission", "#1E293B");
        btnWrite.setOnClickListener(v -> {
            Intent i = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                    Uri.parse("package:" + getPackageName()));
            startActivity(i);
        });
        root.addView(btnWrite);

        Button btnStart = makeBtn("▶ START iCONTROL GLASS", "#10B981");
        btnStart.setTextColor(Color.parseColor("#06281E"));
        btnStart.setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "First allow Overlay Permission!", Toast.LENGTH_SHORT).show();
                return;
            }
            startForegroundService(new Intent(this, ControlService.class));
            Toast.makeText(this, "Active! Tap the white bar on top-right edge.", Toast.LENGTH_LONG).show();
        });
        root.addView(btnStart);

        Button btnStop = makeBtn("■ STOP SERVICE", "#7F1D1D");
        btnStop.setOnClickListener(v -> {
            stopService(new Intent(this, ControlService.class));
            Toast.makeText(this, "iControl Stopped", Toast.LENGTH_SHORT).show();
        });
        root.addView(btnStop);

        setContentView(root);
    }

    private Button makeBtn(String text, String hex) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        b.setTextSize(15);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor(hex));
        bg.setCornerRadius(32);
        b.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, 28);
        b.setLayoutParams(lp);
        b.setPadding(24, 34, 24, 34);
        return b;
    }
}
