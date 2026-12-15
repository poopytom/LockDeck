package com.poopytom.lockdeck;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.Switch;
import android.widget.TextView;

/** Setup screen: grant the two permissions, toggle, preview. */
public class MainActivity extends Activity {

    private TextView statusNotif, statusOverlay;
    private Button btnNotif, btnOverlay;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        statusNotif = findViewById(R.id.status_notif);
        statusOverlay = findViewById(R.id.status_overlay);
        btnNotif = findViewById(R.id.btn_notif);
        btnOverlay = findViewById(R.id.btn_overlay);

        btnNotif.setOnClickListener(v -> startSafely(
                new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
        btnOverlay.setOnClickListener(v -> startSafely(
                new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName()))));

        Switch sw = findViewById(R.id.sw_enabled);
        sw.setChecked(Prefs.enabled(this));
        sw.setOnCheckedChangeListener((b, checked) -> Prefs.setEnabled(this, checked));

        findViewById(R.id.btn_preview).setOnClickListener(v -> {
            MediaHub.get().refresh(this);
            startActivity(new Intent(this, PlayerActivity.class));
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        boolean notif = hasNotificationAccess();
        boolean overlay = Settings.canDrawOverlays(this);
        statusNotif.setText(notif ? "✓ Allowed" : "✗ Not allowed yet");
        statusOverlay.setText(overlay ? "✓ Allowed" : "✗ Not allowed yet");
        btnNotif.setText(notif ? "Change in settings" : "Open settings");
        btnOverlay.setText(overlay ? "Change in settings" : "Open settings");
    }

    private boolean hasNotificationAccess() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        return nm != null && nm.isNotificationListenerAccessGranted(
                new ComponentName(this, MediaWatcherService.class));
    }

    private void startSafely(Intent i) {
        try {
            startActivity(i);
        } catch (Exception e) {
            startActivity(new Intent(Settings.ACTION_SETTINGS));
        }
    }
}
