package com.poopytom.lockdeck;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.media.MediaDescription;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.PlaybackState;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.format.DateFormat;
import android.view.KeyEvent;
import android.view.View;
import android.widget.TextView;

import java.util.Date;

/** The retro player that sits on top of the lock screen. */
public class PlayerActivity extends Activity implements MediaHub.Listener {

    static final String EXTRA_FROM_LOCK = "from_lock";

    private ArtView art;
    private BackdropView backdrop;
    private TextView title, artist, elapsed, remaining, clock;
    private SeekSlider bar;
    private RetroButton prev, play, next;

    private boolean fromLock;
    private Bitmap shownArt;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            updateProgress();
            updateClock();
            handler.postDelayed(this, 500);
        }
    };

    private final BroadcastReceiver unlockedReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            // phone was unlocked some other way (fingerprint, PIN screen): get out of the way
            finish();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setShowWhenLocked(true);
        setContentView(R.layout.activity_player);
        fromLock = getIntent().getBooleanExtra(EXTRA_FROM_LOCK, false);

        art = findViewById(R.id.art);
        backdrop = findViewById(R.id.backdrop);
        title = findViewById(R.id.title);
        artist = findViewById(R.id.artist);
        elapsed = findViewById(R.id.elapsed);
        remaining = findViewById(R.id.remaining);
        clock = findViewById(R.id.clock);
        bar = findViewById(R.id.bar);
        prev = findViewById(R.id.prev);
        play = findViewById(R.id.play);
        next = findViewById(R.id.next);

        prev.setIcon(RetroButton.ICON_PREV);
        next.setIcon(RetroButton.ICON_NEXT);
        play.setFilled(true);
        applyArt(null);

        prev.setOnClickListener(v -> skipPrev());
        play.setOnClickListener(v -> togglePlay());
        next.setOnClickListener(v -> skipNext());
        bar.setOnSeekListener(this::seekTo);
        findViewById(R.id.unlock).setOnClickListener(v -> unlock());

        Prefs.registerSystemReceiver(this, unlockedReceiver, new IntentFilter(Intent.ACTION_USER_PRESENT));
        hideSystemBars();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent.getBooleanExtra(EXTRA_FROM_LOCK, false)) fromLock = true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        MediaHub.get().addListener(this);
        if (MediaHub.get().controller() == null) MediaHub.get().refresh(this);
        render();
        hideSystemBars();
        handler.removeCallbacks(tick);
        handler.post(tick);
    }

    @Override
    protected void onPause() {
        super.onPause();
        MediaHub.get().removeListener(this);
        handler.removeCallbacks(tick);
    }

    @Override
    protected void onDestroy() {
        try {
            unregisterReceiver(unlockedReceiver);
        } catch (Exception ignored) {
        }
        super.onDestroy();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemBars();
    }

    @Override
    public void onMediaChanged() {
        render();
    }

    // ---- UI ----

    private void render() {
        MediaController c = MediaHub.get().controller();
        if (c == null) {
            if (fromLock) {
                finish();
                return;
            }
            setTextIfChanged(title, "Nothing playing");
            setTextIfChanged(artist, "Start some music first");
            if (shownArt != null) {
                shownArt = null;
                applyArt(null);
            }
            play.setIcon(RetroButton.ICON_PLAY);
            bar.setEnabled(false);
            bar.setProgress(0);
            elapsed.setText("0:00");
            remaining.setText("0:00");
            return;
        }

        MediaMetadata m = c.getMetadata();
        PlaybackState s = c.getPlaybackState();

        String t = null;
        String a = null;
        if (m != null) {
            t = m.getString(MediaMetadata.METADATA_KEY_TITLE);
            a = m.getString(MediaMetadata.METADATA_KEY_ARTIST);
            if (empty(a)) a = m.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST);
            MediaDescription d = m.getDescription();
            if (empty(t) && d != null && d.getTitle() != null) t = d.getTitle().toString();
            if (empty(a) && d != null && d.getSubtitle() != null) a = d.getSubtitle().toString();
        }
        setTextIfChanged(title, empty(t) ? "Unknown track" : t);
        setTextIfChanged(artist, empty(a) ? "" : a);

        Bitmap bm = pickArt(m);
        if (bm != shownArt) {
            shownArt = bm;
            applyArt(bm);
        }

        boolean playing = MediaHub.isPlaying(s);
        play.setIcon(playing ? RetroButton.ICON_PAUSE : RetroButton.ICON_PLAY);

        long duration = m == null ? 0 : m.getLong(MediaMetadata.METADATA_KEY_DURATION);
        boolean canSeek = s != null && (s.getActions() & PlaybackState.ACTION_SEEK_TO) != 0;
        bar.setEnabled(duration > 0 && canSeek);
        updateProgress();
    }

    private void updateProgress() {
        MediaController c = MediaHub.get().controller();
        if (c == null) return;
        MediaMetadata m = c.getMetadata();
        long duration = m == null ? 0 : m.getLong(MediaMetadata.METADATA_KEY_DURATION);
        long pos = MediaHub.position(c.getPlaybackState());
        if (duration > 0) {
            if (bar.isDragging()) {
                pos = (long) (bar.getDragFraction() * duration);
            } else {
                bar.setProgress(pos / (float) duration);
            }
            pos = Math.min(pos, duration);
            elapsed.setText(format(pos));
            remaining.setText(format(duration));
        } else {
            bar.setProgress(0);
            elapsed.setText(format(pos));
            remaining.setText("--:--");
        }
    }

    /** Colors the whole screen from the album art, like Retro Music's player. */
    private void applyArt(Bitmap bm) {
        int accent = ArtColors.accent(bm);
        art.setArt(bm, accent);
        backdrop.set(ArtColors.blur(bm), accent);
        bar.setAccent(accent);
        play.setAccent(accent);
    }

    private void updateClock() {
        clock.setText(DateFormat.getTimeFormat(this).format(new Date()));
    }

    private static Bitmap pickArt(MediaMetadata m) {
        if (m == null) return null;
        Bitmap b = m.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
        if (b == null) b = m.getBitmap(MediaMetadata.METADATA_KEY_ART);
        if (b == null) b = m.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON);
        if (b == null && m.getDescription() != null) b = m.getDescription().getIconBitmap();
        return b;
    }

    private static String format(long ms) {
        long totalSec = ms / 1000;
        long h = totalSec / 3600;
        long min = (totalSec % 3600) / 60;
        long sec = totalSec % 60;
        if (h > 0) return String.format("%d:%02d:%02d", h, min, sec);
        return String.format("%d:%02d", min, sec);
    }

    private static boolean empty(String s) {
        return s == null || s.trim().isEmpty();
    }

    private static void setTextIfChanged(TextView tv, String text) {
        if (!text.contentEquals(tv.getText())) {
            tv.setText(text);
        }
        tv.setSelected(true); // keeps the marquee scrolling
    }

    @SuppressWarnings("deprecation")
    private void hideSystemBars() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    // ---- controls ----

    private void togglePlay() {
        MediaController c = MediaHub.get().controller();
        if (c == null) return;
        if (MediaHub.isPlaying(c.getPlaybackState())) {
            c.getTransportControls().pause();
        } else {
            c.getTransportControls().play();
        }
    }

    private void skipPrev() {
        MediaController c = MediaHub.get().controller();
        if (c != null) c.getTransportControls().skipToPrevious();
    }

    private void skipNext() {
        MediaController c = MediaHub.get().controller();
        if (c != null) c.getTransportControls().skipToNext();
    }

    private void seekTo(float fraction) {
        MediaController c = MediaHub.get().controller();
        if (c == null || c.getMetadata() == null) return;
        long duration = c.getMetadata().getLong(MediaMetadata.METADATA_KEY_DURATION);
        if (duration > 0) c.getTransportControls().seekTo((long) (fraction * duration));
    }

    private void unlock() {
        KeyguardManager km = getSystemService(KeyguardManager.class);
        if (km != null && km.isKeyguardLocked()) {
            km.requestDismissKeyguard(this, new KeyguardManager.KeyguardDismissCallback() {
                @Override
                public void onDismissSucceeded() {
                    finish();
                }
            });
        } else {
            finish();
        }
    }

    /**
     * Keypad: SELECT (center of the d-pad) brings up the real lock screen / PIN entry,
     * 4 = back, 5 = play/pause, 6 = next, d-pad left/right = back/next.
     * Handled here, before any button can grab the key.
     */
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        int code = event.getKeyCode();
        Runnable action = null;
        switch (code) {
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
                action = this::unlock;
                break;
            case KeyEvent.KEYCODE_5:
                action = this::togglePlay;
                break;
            case KeyEvent.KEYCODE_4:
            case KeyEvent.KEYCODE_DPAD_LEFT:
                action = this::skipPrev;
                break;
            case KeyEvent.KEYCODE_6:
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                action = this::skipNext;
                break;
            default:
                break;
        }
        if (action == null) return super.dispatchKeyEvent(event);
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
            action.run();
        }
        return true; // swallow both down and up so nothing else reacts
    }
}
