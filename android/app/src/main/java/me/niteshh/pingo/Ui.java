package me.niteshh.pingo;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

/** The few native views the app has (lock screen, alarm screen), in the colours of the web app. */
final class Ui {

    static final int INK = 0xFF101B34;
    static final int SIGNAL = 0xFF2F4BFF;
    static final int LAMP = 0xFFFFC24B;
    static final int WHITE = 0xFFFFFFFF;
    static final int SOFT = 0xB3FFFFFF;

    private Ui() { }

    static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    static TextView text(Context context, String text, float sp, int color, boolean bold) {
        TextView view = new TextView(context);
        view.setText(text);
        view.setTextSize(sp);
        view.setTextColor(color);
        view.setGravity(Gravity.CENTER);
        if (bold) view.setTypeface(view.getTypeface(), Typeface.BOLD);
        return view;
    }

    /** A rounded button: filled, or an outline when {@code fill} is fully transparent. */
    static Button button(Context context, String label, int fill, int ink) {
        Button button = new Button(context);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(18);
        button.setTextColor(ink);
        button.setStateListAnimator(null);
        button.setMinHeight(0);
        button.setMinimumHeight(dp(context, 56));
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(dp(context, 28));
        shape.setColor(fill);
        if (Color.alpha(fill) == 0) shape.setStroke(dp(context, 2), 0x66FFFFFF);
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), shape, null));
        return button;
    }

    /** The Pingo mark: the notification icon in a blue disc. */
    static ImageView mark(Context context, int sizeDp) {
        ImageView view = new ImageView(context);
        GradientDrawable disc = new GradientDrawable();
        disc.setShape(GradientDrawable.OVAL);
        disc.setColor(SIGNAL);
        view.setBackground(disc);
        int pad = dp(context, sizeDp * 0.24f);
        view.setPadding(pad, pad, pad, pad);
        view.setImageResource(R.drawable.ic_stat_pingo);
        view.setColorFilter(WHITE);
        view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return view;
    }
}
