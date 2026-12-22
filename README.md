# Dungeon Dispatch

A one-game Android app that runs your own copy of the 2020 *Rescue Team DX* remake natively, without an emulator. "Dungeon Dispatch" is a working name.

This is an unofficial fan project, not affiliated with or endorsed by the game's owners. **No game files, keys or firmware are included, and none may be added to this repository.**

## Status

Early development. The APK has not been tested on a device yet.

## What you need

- Android 13 or later and a Snapdragon GPU with Vulkan 1.3
- Your own dump of the base game, **version 1.0.0** (title ID `01003D200BAA2000`). Leave out update 1.0.2, which can hang at startup, and the DLC, which is not supported yet
- `prod.keys` and firmware from your own console

## Playing

1. Install the APK, open it and tap **Set up**.
2. Follow the setup screens, then build the game. This converts it for your device once.
3. In **Settings, saves and drivers**, choose a Turnip GPU driver. The stock Adreno driver has missing textures in this game.
4. Tap **Play**. Turn on "Start the game when the app opens" to go straight in next time.

## Building

Open the **Actions** tab, choose **Build APK**, then **Run workflow**. The APK is in the finished run's Artifacts. To build on your own computer, see `scripts/build.sh`.

### Signing

Android only updates an app signed with the same key. Do this once, before you start keeping saves:

```sh
keytool -genkeypair -keystore debug.keystore -storepass android -keypass android \
  -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Dungeon Dispatch"
base64 -w0 debug.keystore     # macOS: base64 -i debug.keystore
```

Save the output as the repository secret `DEBUG_KEYSTORE_BASE64`, and keep a private backup of the file.

## How it is put together

| Path | What it is |
|---|---|
| `upstream.env` | The exact runtime version this app builds on, and the app's name and ID |
| `overlay/` | New and replaced files: the title screen (`DispatchHome.java`) and the icon |
| `patches/` | Small edits to the runtime's own files |
| `scripts/` | Fetch and patch the source, build the APK, pack the source archive |

The runtime is fetched at build time, so this repository holds only the parts that make this app different.

## Credits and license

Built on [Peanuts Native](https://github.com/igawa6/peanuts-native) by igawa6, davdxpx and contributors, which is based on Banana Native by moceure and nxnative by seedds. The game profile is by shamonj03. See [NOTICE](NOTICE).

GPL-3.0-or-later. Anyone who shares an APK must also share its source: publish the `-source.tar.gz` file from the same build beside it.
