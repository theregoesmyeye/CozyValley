# Cozy Valley

*Plant gardens, fish by moonlight, and light every cottage window in your own peaceful valley.*

Cozy Valley is a cozy 2D isometric village simulator for Android. Tend a little
village that lives on its own clock — dawn, day, golden hour, dusk, and night —
with dynamic lighting that shifts shadows across the grass and sets the cottage
windows glowing warm after dark.

## What's in the valley

- **Village** — an isometric village rendered on canvas, with ambient particles,
  a day–night cycle you can scrub with the Sky & Daylight controls, and
  relaxing village music and sound effects you can mix to taste.
- **Farm** — garden plots with growth stages. Plant turnips, pumpkins,
  strawberries, sunflowers, and lavender, then harvest when they're ready.
- **Fish** — cast at the pond, time your catch, and keep a fish journal of
  everything you've landed.
- **Decor** — step inside the cottage and arrange furniture from the catalog
  to make the place yours.
- **Avatar** — customize your villager: skin tone, hair style and color,
  outfit, hat, and accessories.

Sign in with Google and your village — crops, fish journal, cottage decor, and
villager — syncs to your account through Firebase (Auth + Firestore), so it's
waiting for you on your next visit.

## Tech

- Kotlin + Jetpack Compose (Material 3)
- Canvas-rendered isometric world and cottage interior
- Firebase Authentication and Cloud Firestore for account sync
- Coil for images, coroutines throughout
- `minSdk 24`, `targetSdk 37`, package `com.lilithivey.cozyvalley`

## Building

CI builds a debug APK on every push to `main` and publishes it to
[Releases](../../releases). To build locally you need JDK 21 and Gradle 9.3.1:

```sh
gradle testDebugUnitTest
gradle assembleDebug
```

The debug build signs with a local `debug.keystore` (standard Android debug
credentials); generate one if you don't have it:

```sh
keytool -genkeypair -v -keystore debug.keystore -storepass android \
  -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 \
  -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
```

Cloud sync needs your own Firebase project: drop your `google-services.json`
into `app/` and point `firestore_database_id` in
`app/src/main/res/values/firebase_applet_config.xml` at your Firestore
database. Without it the app still builds — the google-services plugin is set
to warn instead of fail — but sign-in and sync won't work.

## Status

Early and growing. The valley is playable; expect rough edges while the
seasons turn.
