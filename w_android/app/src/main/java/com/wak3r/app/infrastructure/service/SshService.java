package com.wak3r.app.infrastructure.service;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import com.wak3r.app.domain.interfaces.HostnameConfig;
import com.wak3r.app.domain.interfaces.SshPortConfig;
import com.wak3r.app.domain.interfaces.SshUsernameConfig;

/**
 * Service responsible for launching ConnectBot with an SSH URI.
 *
 * Supports:
 * - Configured hostname
 * - Runtime hostname override (e.g., IPv6 received from MCU)
 *
 * IPv6 addresses are automatically wrapped in square brackets
 * when building the ssh:// URI.
 */
public final class SshService {

    private final Context context;
    private final SshUsernameConfig usernameConfig;
    private final HostnameConfig hostnameConfig;
    private final SshPortConfig portConfig;

    public SshService(
            Context context,
            SshUsernameConfig usernameConfig,
            HostnameConfig hostnameConfig,
            SshPortConfig portConfig
    ) {
        this.context = context;
        this.usernameConfig = usernameConfig;
        this.hostnameConfig = hostnameConfig;
        this.portConfig = portConfig;
    }

    /**
     * Launches ConnectBot using the configured hostname.
     */
    public boolean launch() {
        return launchInternal(null);
    }

    /**
     * Launches ConnectBot using a host override.
     *
     * @param hostnameOverride Hostname or IPv6 address to use.
     */
    public boolean launchWithHost(String hostnameOverride) {
        return launchInternal(hostnameOverride);
    }

    /**
     * Internal method that builds and starts the SSH intent.
     */
    private boolean launchInternal(String hostnameOverride) {

        String username = usernameConfig.getUsername();
        String hostname = (hostnameOverride != null && !hostnameOverride.isBlank())
                ? hostnameOverride
                : hostnameConfig.getHostname();
        int port = portConfig.getPort();

        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Missing SSH username");
        }

        if (hostname == null || hostname.isBlank()) {
            throw new IllegalArgumentException("Missing SSH hostname");
        }

        if (port <= 0 || port > 65535) {
            throw new IllegalArgumentException("Invalid SSH port");
        }

        /*
         * If hostname contains ":" it is treated as IPv6 and must be wrapped
         * in square brackets for use inside a URI.
         */
        if (hostname.contains(":")
                && !hostname.startsWith("[")
                && !hostname.endsWith("]")) {
            hostname = "[" + hostname + "]";
        }

        String uri = "ssh://" + username + "@" + hostname + ":" + port + "/#wak3r";

        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setData(Uri.parse(uri));
        intent.setClassName("org.connectbot", "org.connectbot.ConsoleActivity");

        try {
            context.startActivity(intent);
            return true;
        } catch (Exception e) {
            Intent playStoreIntent = new Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=org.connectbot")
            );
            context.startActivity(playStoreIntent);
            return false;
        }
    }
}