#!/bin/bash

# Heartbeat using pinctrl (modern GPIO interface for Raspberry Pi OS Bookworm+)

HEARTBEAT_PIN=17
PULSE_WIDTH=0.5      # How long HIGH (seconds)
INTERVAL=2           # Time between pulses (seconds)

echo "Starting heartbeat signal on GPIO pin $HEARTBEAT_PIN using pinctrl"

# Set GPIO as output with no pull resistor (op = output, pn = pull none)
pinctrl set $HEARTBEAT_PIN op pn

echo "Heartbeat started - sending pulses every ${INTERVAL}s"

while true; do
    # Set HIGH (drive high)
    pinctrl set $HEARTBEAT_PIN dh
    sleep $PULSE_WIDTH

    # Set LOW (drive low)
    pinctrl set $HEARTBEAT_PIN dl
    sleep $(echo "$INTERVAL - $PULSE_WIDTH" | bc)
done