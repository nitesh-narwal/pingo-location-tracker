package me.niteshh.pingo;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.LinearInterpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * What "wake me at my stop" shows over the lock screen: a big way to stop the alarm. It is a small
 * native screen of its own, so the web page (and with it every place and reminder) never shows
 * over a locked phone. Only the app's own notification can start it.
 */
public final class AlarmActivity extends Activity {

    static final String EXTRA_ID = "id";
    static final String EXTRA_TITLE = "title";
    static final String EXTRA_BODY = "body";
    static final String EXTRA_LEAVING = "leaving";

    private final View[] rings = new View[3];
    private final Runnable leave = this::finishAndRemoveTask;
    private ValueAnimator pulse;
    private TextView title;
    private TextView body;
    private Button snooze;
    private String id = "";

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        showOverLock();
        build();
        if (bind(getIntent())) AlarmPlayer.whenStopped(leave);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        bind(intent);
    }

    @Override
    protected void onStart() {
        super.onStart();
        startPulse();
    }

    @Override
    protected void onStop() {
        stopPulse();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        AlarmPlayer.forget(leave); // the player is static: it must not keep this screen alive
        stopPulse();
        super.onDestroy();
    }

    @SuppressWarnings("deprecation")
    private void showOverLock() {
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        } else {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    /** Fills the screen from the intent; false (and closed) when the alarm was already stopped. */
    private boolean bind(Intent intent) {
        if (!AlarmPlayer.ringing()) {
            finishAndRemoveTask();
            return false;
        }
        String reminder = intent.getStringExtra(EXTRA_ID);
        id = reminder == null ? "" : reminder;
        title.setText(intent.getStringExtra(EXTRA_TITLE));
        body.setText(intent.getStringExtra(EXTRA_BODY));
        snooze.setVisibility(intent.getBooleanExtra(EXTRA_LEAVING, false) ? View.GONE : View.VISIBLE);
        return true;
    }

    // ---------------------------------------------------------------- view

    private void build() {
        FrameLayout stage = new FrameLayout(this);
        for (int i = 0; i < rings.length; i++) {
            View ring = new View(this);
            GradientDrawable shape = new GradientDrawable();
            shape.setShape(GradientDrawable.OVAL);
            shape.setStroke(Ui.dp(this, 3), Ui.LAMP);
            ring.setBackground(shape);
            ring.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            stage.addView(ring, new FrameLayout.LayoutParams(Ui.dp(this, 150), Ui.dp(this, 150), Gravity.CENTER));
            rings[i] = ring;
        }
        int mark = Ui.dp(this, 96);
        stage.addView(Ui.mark(this, 96), new FrameLayout.LayoutParams(mark, mark, Gravity.CENTER));

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setBackgroundColor(Ui.INK);
        int pad = Ui.dp(this, 28);
        column.setPadding(pad, Ui.dp(this, 24), pad, pad);

        column.addView(stage, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        title = Ui.text(this, "", 28, Ui.WHITE, true);
        column.addView(title);
        body = Ui.text(this, "", 18, Ui.SOFT, false);
        body.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 28));
        column.addView(body);

        Button stop = Ui.button(this, "Stop alarm", Ui.LAMP, Ui.INK);
        stop.setOnClickListener(view -> stopAlarm());
        column.addView(stop, buttonParams());

        snooze = Ui.button(this, "In " + Notifier.SNOOZE_MINUTES + " min", 0, Ui.WHITE);
        snooze.setOnClickListener(view -> snoozeAlarm());
        column.addView(snooze, buttonParams());

        Button open = Ui.button(this, "Open Pingo", 0, Ui.SOFT);
        open.setOnClickListener(view -> openApp());
        column.addView(open, buttonParams());

        setContentView(column);
    }

    private LinearLayout.LayoutParams buttonParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = Ui.dp(this, 12);
        return params;
    }

    private void startPulse() {
        if (pulse != null || !ValueAnimator.areAnimatorsEnabled()) return;
        pulse = ValueAnimator.ofFloat(0f, 1f);
        pulse.setDuration(2800);
        pulse.setRepeatCount(ValueAnimator.INFINITE);
        pulse.setInterpolator(new LinearInterpolator());
        pulse.addUpdateListener(animator -> {
            float t = (float) animator.getAnimatedValue();
            for (int i = 0; i < rings.length; i++) {
                float phase = (t + i / (float) rings.length) % 1f;
                float scale = 0.55f + 1.25f * phase;
                rings[i].setScaleX(scale);
                rings[i].setScaleY(scale);
                rings[i].setAlpha(0.65f * (1f - phase));
            }
        });
        pulse.start();
    }

    private void stopPulse() {
        if (pulse == null) return;
        pulse.cancel(); // an endless animation would keep this screen in memory
        pulse.removeAllUpdateListeners();
        pulse = null;
    }

    // ---------------------------------------------------------------- actions

    private void stopAlarm() {
        Context app = getApplicationContext();
        Alerts.dismiss(app, id);
        ActionReceiver.tellPage(app, id);
        finishAndRemoveTask();
    }

    private void snoozeAlarm() {
        Context app = getApplicationContext();
        Alerts.snooze(app, id, Notifier.SNOOZE_MINUTES);
        ActionReceiver.tellPage(app, id);
        finishAndRemoveTask();
    }

    /** The checklist is in the app: unlock the phone first, then show it. The alert stays waiting there. */
    private void openApp() {
        KeyguardManager keyguard = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
        if (keyguard != null && keyguard.isKeyguardLocked()) {
            keyguard.requestDismissKeyguard(this, new KeyguardManager.KeyguardDismissCallback() {
                @Override
                public void onDismissSucceeded() {
                    goToApp();
                }
            });
        } else {
            goToApp();
        }
    }

    private void goToApp() {
        AlarmPlayer.stop(getApplicationContext());
        startActivity(new Intent(this, MainActivity.class)
                .setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP));
        finishAndRemoveTask();
    }
}
