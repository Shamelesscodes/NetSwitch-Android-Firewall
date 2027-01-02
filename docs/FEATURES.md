# Feature guide

## Manual rules

| Wi-Fi | Mobile data | Saved state | When the manual block applies |
| --- | --- | --- | --- |
| On | On | Allowed | Never |
| Off | On | Partial | Wi-Fi is the default |
| On | Off | Partial | Mobile data is the default |
| Off | Off | Blocked | Both, including unknown network states |

For example, to save mobile data, leave Wi-Fi on and turn mobile data off for a video app. Check the displayed network when both radios are available. Compare the package identifiers of similarly named apps. Select all applies to the visible results. Changing the filter or search clears the selection.

## Using NetSwitch

On first launch, read the local VPN explanation and tap **Choose apps**. This opens Home without requesting permission. Revisit the explanation under **Settings → About and privacy**. Android 12 and later use system dynamic colors. Choose System default, Light or Dark under Appearance.

1. Search visible apps by label or package name. Turn off Wi-Fi, mobile data or both for an app. To edit several apps, select them and choose **Edit rules**.
2. Turn on **Local firewall**. Starting may replace another VPN in the current Android profile. Accept the Android VPN prompt. Notification access makes the ongoing Stop action visible.
3. Check **Blocked now** for the total number of packages currently routed into the tunnel, independent of search and filters. Check the default network and each app's routing label. **Currently blocked** means the app is routed into the discard tunnel. Filters describe saved rules. Missing and shared-UID packages are skipped.
4. Stop with the main switch or notification. If the current network has no eligible blocks, NetSwitch waits without a tunnel and resumes when a rule matches. If there are no existing or future blocks, the service stops.

## Automation

Use **Profiles** to activate, rename, edit, duplicate or delete a rule set. The four starter profiles are empty so you can pick apps from your own device. Under **Profiles → Schedules**, schedule selected apps or a profile by local time and weekday. If the end is earlier than the start, the schedule ends the following day.

Tap the clock icon beside an app to block or allow both networks for 15 minutes, 30 minutes, one hour or a custom number of minutes. **Profiles** shows running timers and offers **End now**. Add **Local firewall** from Quick Settings to stop the session or start from Home, where Android can request VPN consent.

Schedules and timers work within an enabled firewall session. Android can delay background boundaries. When a timer expires, the rules that apply at that moment take over. [Precedence and timing](ARCHITECTURE.md#profiles-schedules-and-temporary-rules)

## Network and recovery

Rules follow Android's default network for NetSwitch, even when both Wi-Fi and cellular are available. During offline periods or on an unsupported or unknown transport, only rules that block both apply. Selected apps enter a UID-wide discard tunnel that also covers local IP destinations. Apps explicitly using another network may see different results from their saved preference for that transport. Traffic may pass during handover before routes update. Always-on and lockdown are unsupported.

Rules persist locally by package ID, including across reinstallation. Settings saves the theme and offers optional firewall restoration after reboot. Restoration requires an enabled session at shutdown, user unlock, existing VPN consent and Android allowing the service to start. Home shows whether protection is active or was interrupted. Android controls notification visibility and VPN consent. [Lifecycle and recovery](ARCHITECTURE.md#local-vpn-lifecycle)

See the [security and performance audit](AUDIT.md), [test evidence and limitations](PROGRESS.md) and the [physical-device checklist](DEVICE_CHECKLIST.md).

## Resolving conflicts

Global off takes priority. While enabled, a current timer overrides matching schedules, which override the active profile, which overrides manual rules. Concurrent schedules combine denials per network. An inherited profile entry falls back to manual settings. Deleting a profile also deletes its schedules.

A Monday 22:00–06:00 schedule ends Tuesday morning. Weekdays refer to the start day. Start and end must differ. Directly selected apps are blocked on both networks. A scheduled profile uses its own transport choices.

If protection is interrupted, assume traffic can flow. Resolve VPN conflicts, check consent and start again. If a rule shows pending, check the default network, app installation and shared UID status. Test a fresh connection to rule out cached content.
