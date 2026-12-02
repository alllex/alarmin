# alarmin

> set alarm in few taps

Minimalistic alarm setter for Android.

<p align="center">
  <img src="./docs/screenshot-light.png" alt="alarmin in light mode" width="280">
  &nbsp;
  <img src="./docs/screenshot-dark.png" alt="alarmin in dark mode" width="280">
</p>

Pick the hour, pick the minute, tap **Set alarm**.
The alarm is set in the system Clock app, the same as one set there by hand.

- **AM** shows hours 00–11, **PM** shows 12–23.
- Minutes go in 5-minute steps.
- The line under the time shows how long until the alarm, e.g. "in 7h 25m".
- The last alarm you set is shown at the bottom. Tap it to open the Clock app's alarm list, where you can delete alarms. Android gives other apps no way to delete them.
- The theme is light or dark to match the system setting.

Requires Android 15 or newer.

## Building

You need JDK 17 or newer (21 is used for development) and the Android SDK with the compileSdk 37 platform.

```sh
./gradlew :app:assembleDebug       # build a debug APK
./gradlew :app:testDebugUnitTest   # run unit tests
```

To build and run the app on a device or emulator, you can also use the official Android CLI: `android run`.
