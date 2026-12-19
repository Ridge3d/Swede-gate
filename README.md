# Swede Gate

Android + Wear OS prototype for private-device testing by API LLC. Intended for a Galaxy S22 Ultra paired to a Galaxy Watch5 and the official Gatewise resident app. This is an independent companion, not a Gatewise product.

## What version 0.1 does

* On the phone, save the entrance latitude/longitude directly or take a fresh location fix while safely parked at the entrance. Choose a 350–2,000 ft radius (500 ft default).
* Turn on arrival alerts after granting precise/background location and notifications. A Google Play services geofence produces an entry alert, with a five-minute duplicate cooldown. Alerts are off by default; saving while already inside the zone does not intentionally trigger an immediate alert. Geofencing is not exact, may be delayed or missed, and does not detect your route or direction.
* The notification can be mirrored by Galaxy Wearable / Wear OS if allowed. It opens the official Gatewise app on the phone when tapped there; behavior of actions tapped on the watch must be tested.
* The watch app can be mapped to the Home button double-press. Its large Prepare Gate button sends a unique request to the nearby phone using the authenticated Wear Data Layer. It waits for the phone to acknowledge posting a notification. The watch does not claim the gate has opened.

The app does not send a gate-open command, automate tapping Gatewise, capture credentials, override device lock, or include a GPS auto-open mode. Gatewise retains all access decisions. A vendor-approved gate-opening interface and property approval would be necessary before implementing direct actuation. Do not interact with the app while riding or driving; use it once safely stopped. Keep a normal access method available.

No cloud account, telemetry or GPS history is implemented. Your saved coordinates live in phone app preferences, backup is disabled, and the watch request contains a random ID only. Android's geofencing provider and Wear OS may use their own location/communication services.

## Build and testing

Open the root folder in Android Studio with JDK 17, Android SDK 36 and Gradle 8.11.1 (AGP 8.10.1). Or run:

    gradle :phone:assembleDebug :watch:assembleDebug :phone:lintDebug :watch:lintDebug

The two modules share application ID com.apillc.swedegate for the Wear Data Layer. Install both signed with the same key; debug artifacts from one CI run use the same runner's debug signing key. Debug artifacts from separate runners may have different keys and cannot necessarily update each other. Do not distribute debug builds as the permanent installation.

The included GitHub Actions workflow tests the pure-Java rules, attempts a build/lint of both apps on pushes, and uploads debug APK artifacts. A manual workflow run on main, using the private-release environment with a persistent signing key, makes signed Play bundles; the workflow deliberately does not publish automatically before testing.

Local validation in the authoring environment: all 11 core rule checks passed using the Java source launcher; XML parsing, YAML parsing, Python syntax and source/configuration consistency checks also passed. Android SDK and Gradle were not installed; no APK was compiled or emulator/device tested.

## First device test (parked)

1. Confirm Galaxy Watch5 and S22 Ultra are paired and Gatewise is installed and signed in.
2. Install both matching signed apps (test builds via a developer setup, or via the future private Play test).
3. On the phone, open Swede Gate. Enable notifications and check that Swede Gate notifications are allowed to mirror in Galaxy Wearable. Test the arrival notification and confirm that its phone action opens Gatewise without issuing a gate command.
4. Open Swede Gate on the watch. Tap Prepare Gate, verify the phone notification appeared; disconnect the phone and ensure the watch displays an appropriate error.
5. While safely parked at the entrance, set current location and confirm coordinates; grant precise and background permission, then Enable arrival alerts. Try leaving and re-entering; note any delay. Test disabling, duplicate cooldown, reboot restoration, and no location permission.
6. On Watch5 go to Settings > Advanced features > Customize buttons > Home key > Double press, choose Swede Gate. Names may differ depending on software version.
7. Check a Gatewise notification while screen locked; use Gatewise normally to confirm the gate opens only on its official authenticated action.

## Private updates

Confirm CI succeeds and test APKs on the devices. The repository may be public; release credentials and tester distribution must remain private. Create a Play Console app and enable the Wear OS form factor and appropriate private test distribution. The phone targets API 36; watch targets API 35. Version codes are distinct for each module (2*n and 2*n+1). Maintain one app signing identity for the phone and watch.

For the manual release workflow configure the private-release environment's protected signing secrets:
* SIGNING_KEYSTORE_BASE64
* SIGNING_STORE_PASSWORD
* SIGNING_KEY_ALIAS
* SIGNING_KEY_PASSWORD

Never put signing files or passwords in Git. Use the same upload key throughout and configure Play App Signing. Upload the signed bundles to their appropriate internal testing tracks manually for the first release (or use the optional private publish step once configured), enroll only your chosen Google account(s), and install from Play. After verified private releases, Google Play handles device updates subject to Play auto-update settings and timing. The optional private publish step uses the official Play Developer API with a PLAY_SERVICE_ACCOUNT_JSON secret, only after a manual workflow dispatch with publish_internal selected. It is restricted to internal and wear:internal tracks, assumes initial Play Console setup, and has not been tested with live credentials. The Play Console setup, signing credentials and release tracks are not configured yet. GitHub commits alone cannot update either device.

## Official references

* Gatewise mobile app: https://gatewise.com/mobile-app
* Gatewise on Play: https://play.google.com/store/apps/details?id=com.gatewisemultifamily.android
* Android geofencing: https://developer.android.com/develop/sensors-and-location/location/geofencing
* Wear Data Layer: https://developer.android.com/training/wearables/data/overview
* Samsung Home key: https://www.samsung.com/us/support/answer/ANS10003380/
* Play internal tests: https://support.google.com/googleplay/android-developer/answer/9845334
* Play target APIs: https://support.google.com/googleplay/android-developer/answer/11926878
