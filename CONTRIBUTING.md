# Contributing to AIROX Connect

Thanks for helping. AIROX Connect is the Android app for [AIRUX](https://github.com/Absurd28/AIRUX_OS),
and every bug report, test on a new phone or tablet and pull request makes it better.

Ways to help:

- **Try it on your phone or tablet** with a PC running AIRUX, and tell us what worked and what didn't.
  Different Android versions, screen sizes and hardware video decoders (for the second screen) are
  especially useful.
- **Report a bug** or **suggest a feature** with the
  [issue forms](https://github.com/Absurd28/AIROX_Connect/issues/new/choose).
- **Improve the docs**, including the protocol description in [docs/PROTOCOL.md](docs/PROTOCOL.md)
  (an iOS app would follow it).
- **Send a pull request**: look for issues labelled
  [`good first issue`](https://github.com/Absurd28/AIROX_Connect/labels/good%20first%20issue) or
  [`help wanted`](https://github.com/Absurd28/AIROX_Connect/labels/help%20wanted).

**Security problems do not go in public issues.** See [SECURITY.md](SECURITY.md).

The PC side of AIROX Connect (`airox-connectd` and the AIROX Connect window) lives in the AIRUX
repository, under [`connect/`](https://github.com/Absurd28/AIRUX_OS/tree/main/connect). Bugs on the PC
side can go to either repository; we will move them if needed.

## Build and run the tests

You need the Android SDK (platform 36) and JDK 17 or newer. Android Studio includes both; open the
project folder in it, or point `local.properties` at your SDK (`sdk.dir=...`).

```sh
git clone https://github.com/Absurd28/AIROX_Connect.git && cd AIROX_Connect
./gradlew assembleDebug              # app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleDebugAndroidTest   # the tests
```

On Windows use `gradlew.bat` instead of `./gradlew`.

What CI runs on every push and pull request ([.github/workflows/ci.yml](.github/workflows/ci.yml)):

```sh
./gradlew assembleDebug lintDebug
```

and the self-contained tests in `UnitTests.kt`, on an Android 14 (API 34) emulator. To run them on
your own emulator or a phone with USB debugging on:

```sh
./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=org.airux.connect.PairLinkTest,org.airux.connect.PinTest,org.airux.connect.LanTest,org.airux.connect.WavTest,org.airux.connect.H264Test,org.airux.connect.TranscriptTest
```

`E2E.kt`, `StrongConfirm.kt` and `Tour.kt` need a paired AIRUX PC. They run with AIRUX's
`tests/connect_check.py`, which boots the AIRUX ISO in QEMU (see [Tests](README.md#-tests) in the
README). CI does not run them; say in your pull request if you did.

## Report a bug well

Use the [bug report form](https://github.com/Absurd28/AIROX_Connect/issues/new?template=bug_report.yml).
A good report lets someone else see the bug on their own phone:

1. **Search first**: the bug may already be reported.
2. **Steps**: what you did in the app, one step per line, starting from a screen we can find (for
   example "Home → Tasks → Processes").
3. **Expected and actual**: what you thought would happen, and what did (the exact message, or a
   screenshot).
4. **Versions and devices**: the app version (Android **Settings → Apps → AIROX Connect** shows it),
   the phone or tablet model and Android version, the AIRUX version on the PC (`cat /etc/os-release`)
   and how the two are connected (same Wi-Fi, Ethernet, hotspot...).
5. **Logs**, if you can: with USB debugging on, `adb logcat -s AIROXConnect` shows the app's warnings,
   and `adb logcat` the whole system's log around the problem. On the PC,
   `journalctl --user -b | grep -i airox` may show `airox-connectd`'s messages. **Read logs before you
   paste them** and remove anything private (names of files, PCs, networks).

One bug per issue, please.

## Send a pull request

1. For anything bigger than a small fix, open an issue first so we can agree on the approach. Changes
   to the protocol must stay compatible with the PC side in AIRUX, and are documented in
   [docs/PROTOCOL.md](docs/PROTOCOL.md).
2. Fork the repository and create a branch from `main`.
3. Keep the change focused: one fix or feature per pull request.
4. Add or update tests for what you changed; logic that needs no PC belongs in `UnitTests.kt`.
5. Never weaken the security model in the README's [Safe by design](README.md#-safe-by-design):
   pairing, the pinned certificate, the Keystore-encrypted token, and the PC's permission broker
   deciding every action. A change that bypasses them will not be merged.
6. Run `./gradlew assembleDebug lintDebug` and the tests (above).
7. Write commit messages like the existing history: a short summary of what changed, and more
   detail below it if needed.
8. Open the pull request: say what it changes and why, how you tested it (emulator or which device),
   and link the issue (`Fixes #123`). For UI changes, add a screenshot. CI must pass before it can be
   merged.
9. New dependencies must have a licence compatible with MIT and be added to the README's licence
   section.

Reviews may ask for changes; that is normal, not a rejection.

## Licence

AIROX Connect is released under the [MIT License](LICENSE). By sending a contribution you agree that
it is released under the same licence, and that you have the right to submit it. You keep the
copyright to your work.

## Get featured on ByteDock

People whose contributions are accepted (code, docs, bug reports that lead to a fix, or device test
results) can be featured on ByteDock, the app store where AIROX Connect is listed. See
[bytedock.pages.dev/contribute](https://bytedock.pages.dev/contribute/).
