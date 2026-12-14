package me.niteshh.pingo;

import android.annotation.SuppressLint;
import android.app.PendingIntent;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/** The "Pingo" tile in the quick settings: one tap to start or stop watching. */
public final class WatchTile extends TileService {

    @Override
    public void onStartListening() {
        paint(WatchService.running());
    }

    @Override
    public void onClick() {
        if (WatchService.running()) {
            Store.get(this).setPref("watch", "false");
            WatchService.stop(this);
            paint(false);
            return;
        }
        Store.get(this).setPref("watch", "true");
        if (WatchService.start(this)) {
            paint(true);
        } else {
            openApp(); // it needs a permission first: the app asks for it
        }
    }

    private void paint(boolean on) {
        Tile tile = getQsTile();
        if (tile == null) return;
        tile.setState(on ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        tile.setLabel("Pingo");
        if (android.os.Build.VERSION.SDK_INT >= 29) { // Tile subtitles arrived in Android 10
            String near = WatchService.headline();
            tile.setSubtitle(!on ? "Off" : near.isEmpty() ? "Watching" : near);
        }
        tile.setIcon(Icon.createWithResource(this, R.drawable.ic_tile));
        tile.updateTile();
    }

    // The Intent overload only runs below Android 14, where it is still allowed.
    @SuppressWarnings("deprecation")
    @SuppressLint("StartActivityAndCollapseDeprecated")
    private void openApp() {
        Intent open = new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (android.os.Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE));
        } else {
            startActivityAndCollapse(open);
        }
    }
}
