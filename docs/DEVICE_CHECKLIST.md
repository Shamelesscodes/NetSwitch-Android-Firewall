# Firewall physical-device checklist

## M7 physical-device matrix

All cells start **unverified**. Use a dedicated device and disposable accounts and apps. A passing emulator case does not close a physical-device cell. Record build, model, OS patch level, target SDK, network, elapsed time, outcome and redacted evidence per case. Classify each result as pass, fail, inconclusive or unavailable.

| Android baseline | Required focus in addition to the common cases |
| --- | --- |
| 8.0–8.1 (26–27) | Notification channel, foreground startup deadline, IPv6 and reader cancellation on older kernels |
| 9–10 (28–29) | Private DNS modes, VPN revocation, background restart and three-button insets |
| 11 (30) | Package visibility, reinstall with a new UID, work profile separation |
| 12–12L (31–32) | Foreground start restrictions, immutable notification actions, idle alarms and large screens |
| 13 (33) | Denied notification permission, system Stop, tile start, reboot |
| 14 (34) | Configured VPN foreground type, tile PendingIntent, revocation while waiting |
| 15 (35) | Boot restrictions, force-stop and pending alarms, edge-to-edge |
| 16 (36 including 36.1) | Repeat emulator observations on physical radios, dual SIM, network selection and idle |
| 17 (37) | Target SDK behavior, foreground eligibility, LAN policy, tile and notification actions |

| Device family | Additional test conditions to compare with stock settings |
| --- | --- |
| Pixel / AOSP | Reference behavior, Doze, restricted standby and network handover |
| Samsung One UI | Sleeping and deep sleeping lists, power saving and reboot after unlock |
| Xiaomi / Redmi / POCO | HyperOS or MIUI background start controls and task removal |
| OnePlus / OPPO / realme | Background activity policy, standby optimization and overnight sleep |
| vivo / iQOO | Background power restrictions and startup policy |
| Motorola / low-memory Android | Memory pressure, process recreation and app standby |

Run the common cases below on each available OS and at least one recent model per family. Record the actual settings offered by that firmware. Keep default settings as the baseline. Restore all changed options. No exemption is required by NetSwitch.

### Common M7 protocol and performance cases

1. Use separate blocked and control UIDs. For each IP family verify a reachable controlled endpoint before, during and after blocking. Collect server-side receive times and client results with fresh random request IDs. A failed baseline proves nothing. Repeat with Wi-Fi, cellular, dual connectivity, airplane mode and NAT64 where available.
2. Test numeric TCP, UDP, negotiated QUIC with TCP fallback disabled, direct DNS over UDP and TCP, system resolver with fresh names and Private DNS off, automatic and strict. Check authoritative and resolver observations separately. Include app DoH, LAN, explicitly bound secondary networks and delegated downloads. Avoid capturing unrelated traffic.
3. Keep connections open before changing rules. Compare pre-existing flows with new ones across enable, block, unblock, VPN replacement, handover, lost consent and Stop. Record timestamps for input, system route, last successful response and first recovery. Observe traffic during loss of service as well as steady state.
4. Compare equal-duration screen-off runs with service off, waiting and active without traffic. Repeat three times at similar signal, charge, brightness and temperatures. Use battery historian or dumpsys batterystats deltas, CPU time and wakeups. Exclude charging and unrelated traffic. Do not extrapolate from emulator data.
5. With a rate-limited test sender, compare CPU, PSS, open descriptors and reader count before load, during steady drops and after 100 stop/start and route swaps. Record throughput and system load. Use Perfetto and Compose Layout Inspector on a large catalog to compare idle, scroll, selection, search and package replacement. Record frame timing, recompositions and bitmap churn without retaining package names.


## M6 visual and accessibility review

- On API 26 and a recent Android phone, check the first launch, Home, Profiles, Schedules, Settings and About in light and dark mode. Try different dynamic palettes and system theme changes. Check contrast, tap sizes, display cutouts and both gesture and button navigation.
- Try landscape, split screen, a tablet, large display scaling and 200% font. Open the keyboard in search, the profile picker, schedule times and custom timer. Check scrolling, wrapping and access to Save and Cancel.
- With TalkBack, confirm heading order, app identity, manual switch labels and checked state, timer buttons, profile menus, selected weekdays and firewall announcements. Confirm keyboard and switch access.
- With a disposable app, verify denied consent, waiting, active, interrupted and conflict states. Compare the live count to the routed packages while filtering and applying overrides. Check the empty search reset, error recovery and cancellations of bulk changes and deletions.


Use a dedicated Android test device with a separate test profile. Starting NetSwitch can replace a VPN. Record any pre-existing VPN, Private DNS, always-on and lockdown settings. Restore them after testing. Do not test with essential services or sensitive accounts.

Record device, OS/API, build revision, transport, IP families, test time, results, gaps and observed delays. Repeat on API 26, a current Android version, and at least one vendor build. Check Wi-Fi, cellular, IPv4-only, IPv6-only and dual-stack where available. An unavailable baseline is inconclusive.

## Consent and lifecycle

- [ ] On a fresh install check Disabled and an unavailable start switch with no rules. A single denial enables the start switch.
- [ ] Select a disposable app with Block both. Reject VPN consent. Confirm Permission required, no new tunnel and working baseline connectivity.
- [ ] Approve VPN consent and notification access. Confirm Active, the routed count, Android VPN indicator, ongoing notification and Stop action. Check notification denial separately on API 33+.
- [ ] Disconnect or forget NetSwitch in Android VPN settings. Verify cleanup, normal connectivity and a new consent check on retry. Repeat by switching to a different VPN. Verify NetSwitch never retries by itself.
- [ ] Stop with the UI and the notification. Test idle and sustained traffic, screen off, rotation, leaving Home, force-stop and relaunch. Check for residual VPN routes, notifications, service, reader threads or growing descriptor counts over repeated cycles.

## Routing and recovery

- [ ] Establish fresh working connections in YouTube and Instagram. Block both networks for YouTube while Instagram stays allowed. Request unseen videos and refresh uncached content. Verify Instagram still transfers data. Compare against controlled test clients in separate UIDs.
- [ ] Block multiple apps, leave a third unchanged, then allow one blocked app. Check all three using fresh requests after each change.
- [ ] Rapidly alternate rules and bulk changes during traffic. Verify final membership and a single tunnel. Check latency and continuity for unselected apps.
- [ ] Uninstall the last eligible app and verify Waiting with no TUN or catch-all routing. Remove all saved denials and confirm Disabled. Test mixed missing and eligible apps, package replacement, hidden packages and shared UIDs. Verify skipped counts.
- [ ] Measure fresh IPv4 and IPv6 TCP connections and UDP request/reply against controlled endpoints. Confirm DNS using new unique names, both with ordinary and Private DNS. Test QUIC/HTTP3 with confirmed protocol negotiation, including fallback to TCP. Check LAN addresses separately.
- [ ] Start long-lived TCP, UDP and QUIC transfers before enabling. Record when previously opened flows stop or resume, including during handovers. Distinguish buffered media, cached DNS, reused sockets and retry backoff from new traffic. Repeat through Wi-Fi/cellular transitions.
- [ ] Compare idle and busy CPU, wakeups and memory. Check both emulator and device logs for errors without recording packet contents. Do not infer packet delivery from the VPN indicator alone.

## M3 default-network transitions

- [ ] Set up test clients for all four rule combinations. Check fresh requests on Wi-Fi only and cellular only. Compare routed packages and Home labels before and after each transition.
- [ ] Keep both radios enabled and move the default between Wi-Fi and cellular. Include a captive or unvalidated Wi-Fi network if available. Confirm the default drives the policy even when the secondary network remains connected.
- [ ] Enable airplane mode with both radios unavailable. Restore Wi-Fi while airplane mode remains on, then recover cellular. Observe offline fallback, Wait with no tunnel when appropriate, and automatic restart without a new start request. Try Ethernet or USB networking and verify the both-denied fallback.
- [ ] Bind a test app to an available secondary network and record the resulting traffic. Send traffic continuously across handovers, including open TCP, UDP and QUIC sessions. Measure any allowed packets and excess blocking during callback delivery, debounce and replacement.

Service loss, replacement and revocation may restore ordinary networking. Existing connections may outlive a rule change.

## M4 restoration

- [ ] Persist theme, reboot opt-in and independent Wi-Fi/mobile rules. Relaunch after a process kill and verify the settings. Compare the UI with Android’s VPN and notification state.
- [ ] Reboot with opt-in off. Then test with opt-in on and an active session, and repeat after using Stop. Verify appropriate behavior before and after the first unlock. Test battery-restricted and force-stopped variants.
- [ ] Switch to a second VPN with NetSwitch Active and again while Waiting. Verify detection if the other VPN is visible, revocation cleanup and a clear inactive status. Check work profiles and managed devices separately.
- [ ] Use the notification to open Home and stop. Check that stop clears restart intent, with and without drawer permission where the OS exposes the action.
- [ ] Check the Always-on opt-out on supported OS releases and the older Android 8.0 settings behavior. Leave lockdown off during ordinary use because it blocks bypass traffic.

## M5 profiles, schedules and timers

- [ ] Create, rename, edit, activate, duplicate and delete a profile. Verify deletion removes dependent schedules and that a profile entry set to Inherit uses the manual rule.
- [ ] Run overlapping app and profile schedules with opposing permissions. Compare actual routing on Wi-Fi and mobile data. Check start-day selection and next-day end for overnight windows.
- [ ] Check future schedules and expiry on a sleeping or idle device. Record timing delays. Change time zone, then reboot inside and outside a window with boot restoration enabled. Verify Android evaluates the current window once it restores the service.
- [ ] Block and allow an app temporarily, replace its timer, and end a timer early. Let one expire after a scheduled or profile change and confirm the current lower rule takes over.
- [ ] Add the tile on API 26, 34 and a current release. Test locked and unlocked taps, permission rejection, start, Waiting, Stop and updates when Home or Android Settings stops the service.
