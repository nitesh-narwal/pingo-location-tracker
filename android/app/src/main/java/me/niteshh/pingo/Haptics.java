package me.niteshh.pingo;

import android.content.Context;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;

/** Short buzzes that mean something: a tick, "done", "pay attention". */
final class Haptics {

    private Haptics() { }

    static Vibrator vibrator(Context context) {
        if (Build.VERSION.SDK_INT >= 31) {
            VibratorManager manager = (VibratorManager) context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
            return manager == null ? null : manager.getDefaultVibrator();
        }
        return (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
    }

    static void play(Context context, String kind) {
        Vibrator vibrator = vibrator(context);
        if (vibrator == null || !vibrator.hasVibrator()) return;
        VibrationEffect effect;
        switch (kind == null ? "" : kind) {
            case "done":
                effect = VibrationEffect.createWaveform(new long[] {0, 20, 50, 20}, -1);
                break;
            case "alert":
                effect = VibrationEffect.createWaveform(new long[] {0, 300, 150, 300}, -1);
                break;
            default:
                effect = VibrationEffect.createOneShot(12, VibrationEffect.DEFAULT_AMPLITUDE);
        }
        try {
            vibrator.vibrate(effect);
        } catch (RuntimeException e) {
            // no vibration is not worth a crash
        }
    }
}
