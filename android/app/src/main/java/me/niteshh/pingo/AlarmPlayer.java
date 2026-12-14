package me.niteshh.pingo;

import android.annotation.SuppressLint;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.media.ToneGenerator;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;

/** The "wake me at my stop" sound: loud, on the alarm volume, stops on its own after two minutes. */
final class AlarmPlayer {

    static final long LIMIT_MS = 2 * 60_000;

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final AudioAttributes ATTRIBUTES = new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build();

    private static MediaPlayer player;
    private static ToneGenerator tones;
    private static AudioFocusRequest focus;
    private static boolean ringing;
    @SuppressLint("StaticFieldLeak") // only ever the application context, which lives as long as the process
    private static Context app;
    private static volatile Runnable stopped;

    private static final Runnable BEEP = new Runnable() {
        @Override
        public void run() {
            synchronized (AlarmPlayer.class) {
                if (!ringing || tones == null) return;
                tones.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 700);
            }
            MAIN.postDelayed(this, 1200);
        }
    };

    private static final Runnable TIMEOUT = () -> stop(app);

    private AlarmPlayer() { }

    static synchronized boolean ringing() {
        return ringing;
    }

    /** The alarm screen asks to be told when the sound stops, to close itself. */
    static void whenStopped(Runnable listener) {
        stopped = listener;
    }

    /** The screen goes away: it must not stay referenced from here. */
    static void forget(Runnable listener) {
        if (stopped == listener) stopped = null;
    }

    static synchronized void start(Context context) {
        if (ringing) return;
        app = context.getApplicationContext();
        ringing = true;
        AudioManager audio = (AudioManager) app.getSystemService(Context.AUDIO_SERVICE);
        if (audio != null) {
            focus = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
                    .setAudioAttributes(ATTRIBUTES)
                    .build();
            audio.requestAudioFocus(focus);
        }
        if (!startRingtone()) startTones();
        startVibration();
        MAIN.postDelayed(TIMEOUT, LIMIT_MS);
    }

    private static boolean startRingtone() {
        try {
            Uri uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            if (uri == null) uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
            if (uri == null) return false;
            MediaPlayer next = new MediaPlayer();
            next.setAudioAttributes(ATTRIBUTES);
            next.setDataSource(app, uri);
            next.setLooping(true);
            next.prepare();
            next.start();
            player = next;
            return true;
        } catch (Exception e) {
            if (player != null) {
                player.release();
                player = null;
            }
            return false;
        }
    }

    private static void startTones() {
        try {
            tones = new ToneGenerator(AudioManager.STREAM_ALARM, 100);
            MAIN.post(BEEP);
        } catch (RuntimeException e) {
            tones = null; // the vibration still tells them
        }
    }

    private static void startVibration() {
        Vibrator vibrator = Haptics.vibrator(app);
        if (vibrator == null || !vibrator.hasVibrator()) return;
        try {
            vibrator.vibrate(VibrationEffect.createWaveform(new long[] {0, 600, 400, 600, 400}, 0), ATTRIBUTES);
        } catch (RuntimeException e) {
            // ignored
        }
    }

    static synchronized void stop(Context context) {
        if (!ringing) return;
        ringing = false;
        MAIN.removeCallbacks(TIMEOUT);
        MAIN.removeCallbacks(BEEP);
        if (player != null) {
            try {
                player.stop();
            } catch (IllegalStateException e) {
                // already stopped
            }
            player.release();
            player = null;
        }
        if (tones != null) {
            tones.release();
            tones = null;
        }
        Context c = context == null ? app : context.getApplicationContext();
        Vibrator vibrator = Haptics.vibrator(c);
        if (vibrator != null) vibrator.cancel();
        AudioManager audio = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        if (audio != null && focus != null) audio.abandonAudioFocusRequest(focus);
        focus = null;
        Notifier.cancelAlarms(c);
        Runnable listener = stopped;
        if (listener != null) MAIN.post(listener);
    }
}
