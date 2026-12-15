package dev.origindock;

import android.app.PendingIntent;
import android.content.Intent;
import android.service.quicksettings.TileService;

/** "Dock mode" tile in the phone's notification-bar quick settings: opens "Choose mode" from anywhere. */
public class ModeTile extends TileService {
    @Override public void onClick() {
        Intent i = new Intent(this, MainActivity.class).putExtra("chooseMode", true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivityAndCollapse(PendingIntent.getActivity(this, 0, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
    }
}
