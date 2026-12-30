# M2 physical-device checklist

Use a dedicated Android test device with a separate test profile. Starting NetSwitch can replace a VPN. Record any pre-existing VPN, Private DNS, always-on and lockdown settings. Restore them after testing. Do not test with essential services or sensitive accounts.

Record device, OS/API, build revision, transport, IP families, test time, results, gaps and observed delays. Repeat on API 26, a current Android version, and at least one vendor build. Check Wi-Fi, cellular, IPv4-only, IPv6-only and dual-stack where available. An unavailable baseline is inconclusive.

## Consent and lifecycle

- [ ] On a fresh install check Disabled and an unavailable start switch with no full rules. Partial rules alone must leave it unavailable.
- [ ] Select a disposable app with Block both. Reject VPN consent. Confirm Permission required, no new tunnel and working baseline connectivity.
- [ ] Approve VPN consent and notification access. Confirm Active, the routed count, Android VPN indicator, ongoing notification and Stop action. Check notification denial separately on API 33+.
- [ ] Disconnect or forget NetSwitch in Android VPN settings. Verify cleanup, normal connectivity and a new consent check on retry. Repeat by switching to a different VPN. Verify NetSwitch never retries by itself.
- [ ] Stop with the UI and the notification. Test idle and sustained traffic, screen off, rotation, leaving Home, force-stop and relaunch. Check for residual VPN routes, notifications, service, reader threads or growing descriptor counts over repeated cycles.

## Routing and recovery

- [ ] Establish fresh working connections in YouTube and Instagram. Block both networks for YouTube while Instagram stays allowed. Request unseen videos and refresh uncached content. Verify Instagram still transfers data. Compare against controlled test clients in separate UIDs.
- [ ] Block multiple apps, leave a third unchanged, then allow one blocked app. Check all three using fresh requests after each change. Check Partial rules bypass the VPN.
- [ ] Rapidly alternate rules and bulk changes during traffic. Verify final membership and a single tunnel. Check latency and continuity for unselected apps.
- [ ] Unblock or uninstall the last eligible app. Confirm Disabled, no TUN, no catch-all routing and normal connectivity. Test mixed missing and eligible apps, package replacement, hidden packages and shared UIDs. Verify skipped counts.
- [ ] Measure fresh IPv4 and IPv6 TCP connections and UDP request/reply against controlled endpoints. Confirm DNS using new unique names, both with ordinary and Private DNS. Test QUIC/HTTP3 with confirmed protocol negotiation, including fallback to TCP. Check LAN addresses separately.
- [ ] Start long-lived TCP, UDP and QUIC transfers before enabling. Record when previously opened flows stop or resume, including during handovers. Distinguish buffered media, cached DNS, reused sockets and retry backoff from new traffic. Repeat through Wi-Fi/cellular transitions.
- [ ] Compare idle and busy CPU, wakeups and memory. Check both emulator and device logs for errors without recording packet contents. Do not infer packet delivery from the VPN indicator alone.

M2 has no kill switch. Service loss, replacement and revocation may restore ordinary networking. Existing connections may outlive a rule change. No fixed enforcement or recovery deadline is promised.
