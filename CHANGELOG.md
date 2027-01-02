# Changelog

## 1.0.0 — Unreleased

First public release candidate, Android version code 2. No release date or project license has been approved.

### Added

- Local IPv4 and IPv6 VPN discard routing, independent Wi-Fi and mobile preferences, live status and safe empty-rule handling.
- Search, filters, bulk edits, profiles, overnight schedules and temporary rules.
- Notification controls, Quick Settings tile, optional reboot restoration, onboarding and dynamic colors.
- On-device preferences, automated rule and service checks, release documentation and CI configuration.

### Hardened

- Bounded route update delays during sustained edits, handled lost consent and stale callbacks, and retired observed expired timers.
- Removed automatic font-provider initialization and upgraded the Gradle wrapper.

### Known limitations

Android package visibility, shared UIDs, alternate networks, existing connections and service outages can affect enforcement. See [release readiness](docs/RELEASE_READINESS.md).
