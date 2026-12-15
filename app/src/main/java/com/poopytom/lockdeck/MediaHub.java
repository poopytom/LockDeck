package com.poopytom.lockdeck;

import android.content.ComponentName;
import android.content.Context;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import java.util.ArrayList;
import java.util.List;

/** Keeps track of the music apps' media sessions and which one is "current". */
final class MediaHub {

    interface Listener {
        void onMediaChanged();
    }

    private static final MediaHub INSTANCE = new MediaHub();

    static MediaHub get() {
        return INSTANCE;
    }

    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<Listener> listeners = new ArrayList<>();
    private final List<MediaController> sessions = new ArrayList<>();
    private MediaController current;

    private final MediaController.Callback callback = new MediaController.Callback() {
        @Override
        public void onPlaybackStateChanged(PlaybackState state) {
            repick();
        }

        @Override
        public void onMetadataChanged(MediaMetadata metadata) {
            notifyListeners();
        }

        @Override
        public void onSessionDestroyed() {
            repick();
        }
    };

    private MediaHub() {
    }

    /** Pulls the session list directly (used when the listener service isn't connected yet). */
    void refresh(Context context) {
        try {
            MediaSessionManager msm = context.getSystemService(MediaSessionManager.class);
            if (msm == null) return;
            ComponentName cn = new ComponentName(context, MediaWatcherService.class);
            updateSessions(msm.getActiveSessions(cn));
        } catch (SecurityException ignored) {
            // notification access not granted yet
        }
    }

    void updateSessions(List<MediaController> list) {
        for (MediaController c : sessions) {
            try {
                c.unregisterCallback(callback);
            } catch (Exception ignored) {
            }
        }
        sessions.clear();
        if (list != null) {
            for (MediaController c : list) {
                sessions.add(c);
                c.registerCallback(callback, main);
            }
        }
        repick();
    }

    private void repick() {
        MediaController pick = null;
        for (MediaController c : sessions) {
            if (isPlaying(c.getPlaybackState())) {
                pick = c;
                break;
            }
        }
        if (pick == null && current != null) {
            for (MediaController c : sessions) {
                if (c.getSessionToken().equals(current.getSessionToken())) {
                    pick = c;
                    break;
                }
            }
        }
        if (pick == null && !sessions.isEmpty()) {
            pick = sessions.get(0);
        }
        current = pick;
        notifyListeners();
    }

    MediaController controller() {
        return current;
    }

    boolean isPlaying() {
        return current != null && isPlaying(current.getPlaybackState());
    }

    static boolean isPlaying(PlaybackState s) {
        if (s == null) return false;
        int st = s.getState();
        return st == PlaybackState.STATE_PLAYING || st == PlaybackState.STATE_BUFFERING;
    }

    /** Current position in ms, extrapolated while playing. */
    static long position(PlaybackState s) {
        if (s == null) return 0;
        long pos = s.getPosition();
        if (s.getState() == PlaybackState.STATE_PLAYING && s.getLastPositionUpdateTime() > 0) {
            long delta = SystemClock.elapsedRealtime() - s.getLastPositionUpdateTime();
            pos += (long) (delta * s.getPlaybackSpeed());
        }
        return Math.max(0, pos);
    }

    void addListener(Listener l) {
        if (!listeners.contains(l)) listeners.add(l);
    }

    void removeListener(Listener l) {
        listeners.remove(l);
    }

    private void notifyListeners() {
        for (Listener l : new ArrayList<>(listeners)) {
            l.onMediaChanged();
        }
    }
}
