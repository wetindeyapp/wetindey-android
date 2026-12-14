/*
 * Wetin Dey — pop-up that tells the user when the phone has no network, and closes itself when it is back.
 * Licensed under GNU GPL v. 2 or later, like the rest of this project.
 */

package org.telegram.ui;

import android.app.Activity;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.ui.ActionBar.AlertDialog;

public final class WetinDeyNetworkDialog {

    /** Wait this long before showing it, so short drops (lift, tunnel) don't pop it up. */
    private static final long DELAY_MS = 4000;

    private static AlertDialog dialog;
    private static Runnable pending;
    private static boolean dismissedByUser;

    private WetinDeyNetworkDialog() {
    }

    /** Call with every connection-state change. */
    public static void onConnectionState(Activity activity, int state) {
        if (state == ConnectionsManager.ConnectionStateWaitingForNetwork) {
            if (pending != null || dialog != null || dismissedByUser || activity == null) {
                return;
            }
            pending = () -> {
                pending = null;
                if (activity.isFinishing() || dismissedByUser) {
                    return;
                }
                try {
                    dialog = new AlertDialog.Builder(activity)
                        .setTitle("You're offline")
                        .setMessage("No network right now. Check your mobile data or Wi-Fi.\n\nYour messages will send by themselves as soon as you're back online.")
                        .setPositiveButton("OK", (d, which) -> dismissedByUser = true)
                        .create();
                    dialog.setOnDismissListener(d -> dialog = null);
                    dialog.show();
                } catch (Exception e) {
                    FileLog.e(e);
                }
            };
            AndroidUtilities.runOnUIThread(pending, DELAY_MS);
        } else if (state == ConnectionsManager.ConnectionStateConnected
                || state == ConnectionsManager.ConnectionStateUpdating
                || state == ConnectionsManager.ConnectionStateConnecting) {
            if (pending != null) {
                AndroidUtilities.cancelRunOnUIThread(pending);
                pending = null;
            }
            if (state == ConnectionsManager.ConnectionStateConnected) {
                dismissedByUser = false; // the next outage may show it again
            }
            if (dialog != null) {
                try {
                    dialog.dismiss();
                } catch (Exception e) {
                    FileLog.e(e);
                }
                dialog = null;
            }
        }
    }
}
