package me.niteshh.pingo;

import android.content.Context;
import android.media.AudioAttributes;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;

/** Reads an alert out loud, also with the screen off. */
final class Voice {

    private static final long KEEP_MS = 45_000;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Runnable LET_GO = Voice::release;
    private static TextToSpeech speech;
    private static boolean ready;
    private static String waiting;

    private Voice() { }

    static void say(Context context, String text) {
        final Context app = context.getApplicationContext();
        MAIN.post(() -> speak(app, text));
    }

    private static void speak(Context app, String text) {
        // the speech engine is a separate app that stays bound: let it go even if it never says it is done
        MAIN.removeCallbacks(LET_GO);
        MAIN.postDelayed(LET_GO, KEEP_MS);
        if (speech != null) {
            if (ready) {
                speech.speak(text, TextToSpeech.QUEUE_FLUSH, null, "pingo");
            } else {
                waiting = text;
            }
            return;
        }
        waiting = text;
        speech = new TextToSpeech(app, status -> {
            if (status != TextToSpeech.SUCCESS || speech == null) {
                release();
                return;
            }
            speech.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build());
            speech.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                @Override
                public void onStart(String utteranceId) { }

                @Override
                public void onDone(String utteranceId) {
                    MAIN.post(Voice::release);
                }

                @Override
                public void onError(String utteranceId) {
                    MAIN.post(Voice::release);
                }
            });
            ready = true;
            if (waiting != null) speech.speak(waiting, TextToSpeech.QUEUE_FLUSH, null, "pingo");
            waiting = null;
        });
    }

    private static void release() {
        MAIN.removeCallbacks(LET_GO);
        if (speech != null) speech.shutdown();
        speech = null;
        ready = false;
        waiting = null;
    }
}
