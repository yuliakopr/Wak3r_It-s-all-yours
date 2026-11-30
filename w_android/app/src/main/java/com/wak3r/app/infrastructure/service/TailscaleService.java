package com.wak3r.app.infrastructure.service;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

/**
 * Service to launch the Tailscale app.
 */
public final class TailscaleService {
    private final Context context;

    public TailscaleService(Context context) {
        this.context = context;
    }

    /**
     * Opens the Tailscale app. If not installed, redirects to Play Store.
     */
    public boolean launch() {

        //intent is needed to tell android to do sth (open tailscale)
        Intent intent = context.getPackageManager()
                .getLaunchIntentForPackage("com.tailscale.ipn");

        if (intent != null) {
            context.startActivity(intent);
            return true;  // Tailscale wurde gestartet
        } else {
            // if Tailscale not installed - open Play Store
            Intent playStoreIntent = new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=com.tailscale.ipn"));
            context.startActivity(playStoreIntent);
            return false;  // PlayStore wurde geöffnet, nicht Tailscale
        }
    }
}
