package me.niteshh.pingo;

import android.content.Context;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Covers the page while Pingo is locked: nothing of the places or reminders shows behind it. */
final class LockView extends LinearLayout {

    LockView(Context context, Runnable unlock) {
        super(context);
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER);
        setBackgroundColor(Ui.INK);
        setClickable(true); // touches stop here, they never reach the page underneath
        setFocusable(true);
        int pad = Ui.dp(context, 32);
        setPadding(pad, pad, pad, pad);

        int size = Ui.dp(context, 88);
        addView(Ui.mark(context, 88), new LayoutParams(size, size));

        TextView title = Ui.text(context, "Pingo is locked", 26, Ui.WHITE, true);
        title.setPadding(0, Ui.dp(context, 24), 0, Ui.dp(context, 8));
        addView(title);
        addView(Ui.text(context, "Your places and reminders stay private.", 16, Ui.SOFT, false));

        Button open = Ui.button(context, "Unlock", Ui.LAMP, Ui.INK);
        open.setOnClickListener(view -> unlock.run());
        LayoutParams params = new LayoutParams(Ui.dp(context, 240), LayoutParams.WRAP_CONTENT);
        params.topMargin = Ui.dp(context, 36);
        addView(open, params);
    }
}
