# ying-zhang Etar Calendar

This repository is the Chinese localization and adaptation fork of [Etar-Group/Etar-Calendar](https://github.com/Etar-Group/Etar-Calendar).

The current Android package is `cn.ying.etar`. It includes the Etar calendar UI, Chinese lunar calendar support, Chinese holiday and adjusted workday display, date tools, and the online holiday source fallback used by the release build.

## Upstream review

The fork is based on the latest upstream commit reviewed on 2026-12-20: `c756d1e` (`Use the calendar's own color for the drawer checkboxes`, 2026-12-15). The recent upstream changes reviewed were:

- calendar visibility toggles in the phone drawer (`79d82b5`),
- bound arguments for Google Calendar event lookup (`6060559`),
- calendar owned colors in drawer checkboxes (`c756d1e`).

Correction from the 2026-12-21 review: the published `1ce1fbdb` source had overwritten the Google Calendar lookup hardening despite the earlier claim here. The pending local fix restores the upstream parser and bound selection arguments; it has not been built or released. See `docs/code-review-fixes-2026-12-21.md`. The upstream drawer and calendar color commits are present in the fork base, but the LineageOS based release has a different drawer integration and does not call `DrawerCalendarsMenu`; those UI changes remain a separate review item.

## Build

```sh
./gradlew :app:assembleRelease
```

The release signing configuration in this checkout is for the local test build. Do not publish private signing material.

## License

The calendar application remains GPLv3, with the upstream notices preserved. Added lunar library material retains its MIT license in `app/src/main/assets/licenses/`.
