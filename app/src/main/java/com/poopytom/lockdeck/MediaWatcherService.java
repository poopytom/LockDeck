package com.poopytom.lockdeck;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.PixelFormat;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;

import java.util.List;

/**
 * Runs in the background once notification access is granted. Watches media sessions and,
 * when the screen turns OFF while music is playing, opens the player so it is already
 * sitting on top of the lock screen by the time the screen turns back on (no flicker).
 */
public class MediaWatcherService extends NotificationListenerService {

    private MediaSessionManager msm;
    private boolean receiverRegistered;
    private View keepAliveOverlay;

    private final MediaSessionManager.OnActiveSessionsChangedListener sessionsListener =
            new MediaSessionManager.OnActiveSessionsChangedListener() {
                @Override
                public void onActiveSessionsChanged(List<MediaController> controllers) {
                    MediaHub.get().updateSessions(controllers);
                }
            };

    private final BroadcastReceiver screenReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (Intent.ACTION_SCREEN_OFF.equals(intent.getAction())) {
                maybeShowPlayer();
            }
        }
    };

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        msm = getSystemService(MediaSessionManager.class);
        ComponentName cn = new ComponentName(this, MediaWatcherService.class);
        try {
            msm.addOnActiveSessionsChangedListener(sessionsListener, cn, new Handler(Looper.getMainLooper()));
            MediaHub.get().updateSessions(msm.getActiveSessions(cn));
        } catch (SecurityException ignored) {
        }
        if (!receiverRegistered) {
            Prefs.registerSystemReceiver(this, screenReceiver, new IntentFilter(Intent.ACTION_SCREEN_OFF));
            receiverRegistered = true;
        }
        addKeepAliveOverlay();
    }

    @Override
    public void onListenerDisconnected() {
        cleanup();
        super.onListenerDisconnected();
    }

    @Override
    public void onDestroy() {
        cleanup();
        super.onDestroy();
    }

    private void cleanup() {
        if (msm != null) {
            try {
                msm.removeOnActiveSessionsChangedListener(sessionsListener);
            } catch (Exception ignored) {
            }
        }
        if (receiverRegistered) {
            try {
                unregisterReceiver(screenReceiver);
            } catch (Exception ignored) {
            }
            receiverRegistered = false;
        }
        if (keepAliveOverlay != null) {
            try {
                getSystemService(WindowManager.class).removeView(keepAliveOverlay);
            } catch (Exception ignored) {
            }
            keepAliveOverlay = null;
        }
    }

    private void maybeShowPlayer() {
        if (!Prefs.enabled(this)) return;
        if (!MediaHub.get().isPlaying()) return;
        Intent i = new Intent(this, PlayerActivity.class)
                .putExtra(PlayerActivity.EXTRA_FROM_LOCK, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION);
        try {
            startActivity(i);
        } catch (Exception ignored) {
        }
    }

    /**
     * Newer Android versions only let "display over other apps" apps open screens from the
     * background if they have an overlay window showing. This is an invisible 1x1 pixel one.
     */
    private void addKeepAliveOverlay() {
        if (Build.VERSION.SDK_INT < 35 || keepAliveOverlay != null) return;
        if (!Settings.canDrawOverlays(this)) return;
        try {
            WindowManager wm = getSystemService(WindowManager.class);
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    1, 1,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                            | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.TOP | Gravity.START;
            View v = new View(this);
            wm.addView(v, lp);
            keepAliveOverlay = v;
        } catch (Exception ignored) {
        }
    }
}
