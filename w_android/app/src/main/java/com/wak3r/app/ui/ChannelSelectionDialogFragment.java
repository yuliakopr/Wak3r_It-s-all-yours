package com.wak3r.app.ui;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.DialogFragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.wak3r.app.R;

/**
 * Dialog for choosing the connection channel after a valid ON response.
 */
public class ChannelSelectionDialogFragment extends DialogFragment {

    /**
     * Callback interface for the selected channel.
     */
    public interface Listener {
        void onTailscaleSelected();
        void onIpv6Selected();
    }

    private final boolean tailscaleAvailable;
    private final boolean ipv6Available;
    private final Listener listener;

    /**
     * Creates the dialog with the available channel information.
     *
     * @param tailscaleAvailable true if "ts" is available in the response
     * @param ipv6Available true if IPv6 is available in the response
     * @param listener callback for channel selection
     */
    public ChannelSelectionDialogFragment(
            boolean tailscaleAvailable,
            boolean ipv6Available,
            Listener listener
    ) {
        this.tailscaleAvailable = tailscaleAvailable;
        this.ipv6Available = ipv6Available;
        this.listener = listener;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {

        View view = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_channel_selection, null);

        TextView tvClose = view.findViewById(R.id.tvClose);
        TextView btnTailscale = view.findViewById(R.id.btnTailscale);
        TextView btnIpv6 = view.findViewById(R.id.btnIpv6);

        btnTailscale.setEnabled(tailscaleAvailable);
        btnIpv6.setEnabled(ipv6Available);

        if (tailscaleAvailable) {
            btnTailscale.setBackgroundResource(R.drawable.bg_channel_option_active);
        } else {
            btnTailscale.setBackgroundResource(R.drawable.bg_channel_option_inactive);
        }

        if (ipv6Available) {
            btnIpv6.setBackgroundResource(R.drawable.bg_channel_option_active);
        } else {
            btnIpv6.setBackgroundResource(R.drawable.bg_channel_option_inactive);
        }

        tvClose.setOnClickListener(v -> dismiss());

        btnTailscale.setOnClickListener(v -> {
            listener.onTailscaleSelected();
            dismiss();
        });

        btnIpv6.setOnClickListener(v -> {
            listener.onIpv6Selected();
            dismiss();
        });


        MaterialAlertDialogBuilder builder =
                new MaterialAlertDialogBuilder(requireContext())
                        .setView(view);

        Dialog dialog = builder.create();

        dialog.setOnShowListener(d -> {
            if (dialog.getWindow() != null) {
                dialog.getWindow().setLayout(
                        android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                        android.view.ViewGroup.LayoutParams.WRAP_CONTENT
                );
            }
        });

        return dialog;
    }
}