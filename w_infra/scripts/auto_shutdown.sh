#!/bin/bash

IDLE_LIMIT=1200   # 20 minutes
LOG="/var/log/auto_shutdown.log"

log() {
    echo "[$(date '+%Y-%m-%d %H:%M:%S')] $1" >> "$LOG"
}

# Check if any SSH session is currently active
ACTIVE=$(ss -tnp | grep ':22 ' | grep ESTAB)

if [ -n "$ACTIVE" ]; then
    log "Active SSH connection detected."
    exit 0
fi

# Get timestamp of last SSH login
LAST_LOGIN=$(last -n 1 -F | grep pts)

if [ -z "$LAST_LOGIN" ]; then
    log "No SSH login history found."
    exit 0
fi

LAST_TS=$(echo "$LAST_LOGIN" | awk '{print $5,$6,$7,$8,$9}')
LAST_SEC=$(date -d "$LAST_TS" +%s 2>/dev/null)
NOW_SEC=$(date +%s)

if [ -z "$LAST_SEC" ]; then
    log "Could not parse last login time."
    exit 0
fi

DIFF=$((NOW_SEC - LAST_SEC))

if [ "$DIFF" -gt "$IDLE_LIMIT" ]; then
    log "SSH idle > 20 minutes. Shutting down."
    /sbin/shutdown -h now
else
    log "Idle time: $DIFF seconds."
fi