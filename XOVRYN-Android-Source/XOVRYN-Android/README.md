# XOVRYN Android Launcher (starter implementation)

A native Android HOME activity, not a web mockup.

## Included
- Declares the Android HOME/DEFAULT intent so Android can offer XOVRYN as a Home app.
- Discovers installed launcher activities and displays their real names and icons.
- Launches apps using their actual launcher components.
- Search, configurable 3–6 column grid, label visibility, and a configurable frequent-app dock.
- Long-press app actions (app info / add to dock).
- Time-aware greeting, date, battery percentage, and a lightweight animated atmospheric background.
- Animation is tied to the view lifecycle and stops when detached.

## Build
1. Open this folder in Android Studio (Giraffe or newer; Android Gradle Plugin 8.7.3).
2. Install a JDK 17 and Android SDK Platform 35.
3. Let Gradle sync, then Build > Build Bundle(s) / APK(s) > Build APK(s).
4. Install the APK on an Android device.
5. Open Android Settings > Apps > Default apps > Home app (wording varies by manufacturer) and select XOVRYN.

## Important limitations / next engineering milestones
This is a functional launcher foundation, not the complete product brief. Native Android widget hosting, drag-and-drop page editing, folders, shortcut pinning, notification access, weather/calendar integrations, screen-time reporting, and a production wallpaper catalog are not implemented in this starter. The current wallpaper is a procedural animated background, not a live-wallpaper service. Add these as native Android modules and request only the permissions each feature actually needs.

`QUERY_ALL_PACKAGES` is used because a launcher needs to enumerate installed apps. Google Play restricts broad package visibility; distribution must comply with its launcher/core-functionality policy. Device manufacturers may vary in their Home-app settings screens.
