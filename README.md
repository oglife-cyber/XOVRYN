# XOVRYN Android launcher — GitHub build project

## Build the APK on GitHub from your phone
1. Create a GitHub repository named `xovryn`.
2. Upload the **contents** of this folder to the repository root. Keep `.github/workflows/build-apk.yml` (enable hidden files if your file picker hides `.github`).
3. Open the repository's **Actions** tab.
4. Choose **Build XOVRYN APK** and tap **Run workflow**. Pushing to `main` or `master` also starts a build.
5. Open the completed run and download the `xovryn-debug-apk` artifact.
6. Extract that artifact ZIP and install `app-debug.apk`. Android may ask you to allow installs from your browser or file manager.
7. Press Home and choose XOVRYN. Tap **Live wallpaper** in XOVRYN and apply it in Android's wallpaper preview.

## Included
- Native Android HOME activity.
- App list from Android launcher activities; selecting an app launches it.
- Searchable app drawer with slide animation.
- Android `WallpaperService` with slow, continuous drift of the included image.
- GitHub Actions workflow that builds and uploads a debug APK.

## Honest limitations
This is an early native starter, not a production-ready launcher. It has not been compiled or tested on a physical device in this environment. The app drawer currently uses the installed apps' original icons; system-app-only icon skins, widgets, gesture customization, and custom quick settings are not implemented yet. Ordinary launchers cannot change the internal screens of Gmail, Google, or other apps. The live wallpaper is a separate Android wallpaper service that must be selected in the system wallpaper preview. `QUERY_ALL_PACKAGES` is intended for personal sideloading; Google Play distribution has additional policy requirements.

Technical: package `com.cortext9.xovryn`, min Android 6.0 (API 23), compile/target SDK 35, Android Gradle Plugin 8.7.3, Gradle 8.9, JDK 17.
