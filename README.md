# Blockingo! 🟨

**Blockingo** is a minimalist 8x8 block puzzle game for Android 1.5+ with no ads, in-app purchases, telemetry, or rigged RNG.

## Features
- **Ultra-lightweight (~20 KB APK):** Written in pure Java using standard Android `Canvas`, with zero third-party dependencies.
- **Broad compatibility:** Runs smoothly on everything from **Android 1.5 Cupcake (API 3)** and **Android 2.3 Gingerbread** up to modern Android versions.
- **100% fair RNG:** Powered by standard `java.util.Random` — no hidden difficulty spikes, bait pieces, or rigged generation.
- **Procedural 8-bit audio:** Retro sound effects are synthesized on the fly via `AudioTrack` without any external audio files.
- **Classic retro look:** Features an Android 1.6-inspired icon and a clean old-school UI.

## Download
<a href="http://oldmarket.xyz/app.php?p=org.expert5.blockingo">
  <img src="https://expert5.mywire.org/OldMR.png" alt="Available on OldMarket" height="54">
</a>

Grab the latest ready-to-install `.apk` from the [Releases](https://github.com/expert5228/Blockingo/releases) page or via **OldMarket**.

## Building from Source
The project builds directly via Android SDK build-tools (`aapt`, `javac`, `dx`/`d8`, `apksigner`) without Gradle:

```bash
./build.fish
```

## License
This project is licensed under the **GNU General Public License v3.0** — see the [LICENSE](LICENSE) file for details.
