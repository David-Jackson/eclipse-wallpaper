# Eclipse 2026 live wallpaper

An Android live wallpaper of the total solar eclipse of 12 August 2026, seen from Benavente, Spain.

There are two to choose from: the **Sun in the centre** of a black screen, held still while the eclipse goes on, or the
Sun crossing the sky **over the landscape**. Double tap an empty spot on the home screen to zoom from one to the other.

- It runs in real time, from before first contact to sunset, and starts again: about 109 minutes a round.
- Tap an empty spot on the home screen to watch the whole eclipse in 15 seconds. Tap again to stop.
- Every 12 August it follows the clock: totality comes at 20:30:35, as it did on the day.

The Suns come from a Seestar S30 Pro timelapse by Dave Jackson. Over the landscape, which was photographed from the same spot, they are
drawn 3x their true size.

## Installing

Get it from [Google Play](https://play.google.com/store/apps/details?id=io.github.davidjackson.eclipsewallpaper), then open the **Eclipse 2026** app, choose one and tap **Set wallpaper**.

The APKs under [releases](https://github.com/David-Jackson/eclipse-wallpaper/releases) may be signed with a different
key from the Play version. If so, uninstall one before installing the other.

## Building

GitHub Actions does it all: every push to `main` is tested, built, signed and run on a simulated phone, which leaves
screenshots with the run. Pushing a tag such as `v1.0` also publishes the APK as a release.

The signing key is in the repository secrets `KEYSTORE_BASE64` and `KEYSTORE_PASSWORD`. A phone only accepts updates
signed with the same key, so keep a backup outside GitHub.

The pictures in `app/src/main/assets` are made by `eclipse-mosaic-2026/seestar/wallpaper.py` in the `observatory`
repository.

## Rights

The photographs, and the pictures made from them, are all rights reserved. Please don't reuse them without permission.

The app collects nothing: see its [privacy policy](https://david-jackson.github.io/eclipse-wallpaper/privacy).
