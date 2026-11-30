#!/bin/bash

# Serial listener (service mode) — follows Wak3r protocol for MCU→Pi "info"
# Structure: global variables → helper functions → main()
# Behavior:
#  - Only respond to "info" (case-insensitive)
#  - Response values (exact formats required by spec):
#      "<[ipv6]>"          => public IPv6 only
#      "[ts]"               => tailscale running only
#      "[<ipv6> , ts]"      => both available
#      "none"               => neither available
#  - IPv6 is considered "public" only if it's a global unicast address
#    (exclude link-local `fe80::/10`, ULA `fc00::/7`/`fd00::/8`, loopback)

# -------------------------------
# Global variables
# -------------------------------
SERIAL_DEVICE="/dev/serial0"
BAUD_RATE=9600
LOG_FILE="$HOME/serial_listener.log"
TAILSCALE_SYSTEMD_NAME="tailscaled"   # common service name (fallbacks handled)

# -------------------------------
# Main
# -------------------------------
main() {
    log "Starting serial listener on $SERIAL_DEVICE (baud=$BAUD_RATE)"

    # wait for serial device to appear
    while [ ! -e "$SERIAL_DEVICE" ]; do
        log "Waiting for $SERIAL_DEVICE..."
        sleep 2
    done

    # configure serial port
    stty -F "$SERIAL_DEVICE" $BAUD_RATE cs8 -cstopb -parenb raw -echo 2>/dev/null || log "Warning: stty failed"

    # open serial device once and keep fd open for the lifetime of the process
    exec 3<>"$SERIAL_DEVICE"
    log "Opened $SERIAL_DEVICE on fd 3"

    # run loop — read from fd 3 (never re-opens the device)
    while true; do
        if ! read -t 1 -r line <&3 2>/dev/null; then
            continue
        fi

        line=$(trim "$line")
        [ -z "$line" ] && continue

        log "Received: '$line'"

        case "$line" in
            info|INFO)
                resp=$(compose_info_response)
                send_response "$resp"
                ;;
            *)
                log "Ignored: '$line' (only 'info' is handled)"
                ;;
        esac
    done
}

# -------------------------------
# Helpers
# -------------------------------
log() {
    # timestamped log to both journal/stdout and logfile
    echo "[$(date '+%Y-%m-%d %H:%M:%S')] $*" | tee -a "$LOG_FILE"
}

trim() { echo "$1" | tr -d '\r\n' | xargs; }

# Check whether tailscale daemon/service is active and appears usable.
# Returns: 0 = OK (tailscale present/running), 1 = not running/usable
get_tailscale_status() {
    # 1) check systemd service name(s)
    if systemctl is-active --quiet "$TAILSCALE_SYSTEMD_NAME" 2>/dev/null; then
        return 0
    fi
    if systemctl is-active --quiet tailscale 2>/dev/null; then
        return 0
    fi

    # 2) try tailscale CLI (if available) and see if it reports an IP or 'Logged out'
    if command -v tailscale >/dev/null 2>&1; then
        # `tailscale ip` prints assigned IPs when logged in; use that as a signal
        ips=$(tailscale ip --json 2>/dev/null || tailscale ip 2>/dev/null || true)
        if [ -n "$ips" ]; then
            return 0
        fi
    fi

    return 1
}

# Find a public (global) IPv6 address on the host. Exclude link-local/ULA/loopback.
# Prints IPv6 address (no CIDR) or nothing.
get_ipv6() {
    # List all global-scope IPv6 addresses, exclude ULA (fc/fd) and link-local (fe80)
    # Prefer non-tailscale interfaces (real public IPv6)
    while IFS= read -r candidate; do
        addr=$(echo "$candidate" | cut -d'/' -f1)
        low=$(echo "$addr" | tr 'A-F' 'a-f')
        # exclude link-local, ULA and loopback
        case "$low" in
            fe80:*|fc*:*|fd*:*|::1)
                continue
                ;;
        esac
        # accept addresses that begin with 2 or 3 (global unicast range 2000::/3)
        if [[ "$low" =~ ^[23] ]]; then
            printf "%s" "$addr"
            return 0
        fi
    done < <(ip -6 -o addr show scope global 2>/dev/null | awk '{print $4}')

    # nothing found
    return 1
}

# Write response to serial port via the persistent fd 3
send_response() {
    local resp="$1"
    printf "%s\n" "$resp" >&3 2>/dev/null || true
    log "Sent: $resp"
}

# Compose response according to spec using get_tailscale_status & get_ipv6
compose_info_response() {
    local ts_ok=1
    local ipv6

    if get_tailscale_status; then
        ts_ok=0
    else
        ts_ok=1
    fi

    ipv6=$(get_ipv6 || true)

    if [ "$ts_ok" -eq 0 ] && [ -n "$ipv6" ]; then
        # both available
        printf "[%s , ts]" "$ipv6"
        return 0
    fi

    if [ "$ts_ok" -eq 0 ]; then
        printf "[ts]"
        return 0
    fi

    if [ -n "$ipv6" ]; then
        printf "[%s]" "$ipv6"
        return 0
    fi

    printf "none"
    return 0
}



# -------------------------------
# Entrypoint
# -------------------------------
main "$@"