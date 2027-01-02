# NetSwitch privacy policy

Prepared 2 January 2027 for version 1.0.0. This policy describes the Android app. GitHub, any future app store, Android and other apps have separate policies.

## What happens on the device

NetSwitch reads the names, icons, identifiers and system status of apps Android makes visible to the current profile. It checks package and UID information to avoid applying a rule to unrelated apps and observes the default network type. Icons are cached in memory.

Android routes selected apps to a local VPN interface. NetSwitch reads packets into a reusable memory buffer and discards them. It has no remote VPN endpoint, packet history, HTTPS decryption, advertising, analytics or crash reporting service. It requests no internet permission and sends no traffic or app list to the developer. Apps outside the tunnel can still communicate normally. NetSwitch does not provide anonymity.

Preferences DataStore holds package IDs, per-network choices, profile names and rules, schedules, timers, appearance, onboarding status and restart preferences inside private app storage. Android backup and transfer exclusions are configured. No additional database encryption is claimed.

## Permissions and control

| Android access | Why it is used |
| --- | --- |
| VPN consent | Route selected apps to the local discard interface. Android may replace another VPN. |
| Network state | Select Wi-Fi or cellular rules and detect visible VPN conflicts. |
| Foreground service and systemExempted type | Keep a user-enabled VPN session running under Android's foreground rules. |
| Notifications | Show status and a Stop action. Declining notification access may hide the drawer controls. |
| Boot completed | Check the optional restore preference after reboot. |
| Launcher package query | Populate the app list within platform visibility limits. |

AndroidX declares a private signature permission for receiver protection. Android restricts binding to the VPN and Quick Settings services. No root, accessibility service, broad package inventory access, exact alarm permission or battery exemption is requested.

## Retention and deletion

Stopping the firewall leaves settings intact. Rules can survive removal and reinstallation of another app under the same package ID. Expired timers stop applying at evaluation and are cleaned up on observation or later edits. Use Home to allow both networks, remove profile rules and schedules, or end timers. Clearing NetSwitch storage or uninstalling removes its local configuration. Review Android VPN settings to revoke access.

App names, status and notifications can be visible to someone with access to the screen. Android may create its own diagnostic information. Public issue reports are visible to others. Omit identifiers, browsing details, configuration files and unredacted logs.

For general questions use [project issues](https://github.com/Shamelesscodes/NetSwitch-Android-Firewall/issues). For confidential concerns follow [security reporting](SECURITY.md). Changes to these practices should accompany an updated policy and changelog.
