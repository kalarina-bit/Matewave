<p align="center">
  <img src="assets/icon-rounded.png" width="104" alt="Matewave icon">
</p>

<h1 align="center">Matewave: Offline Chess &amp; AI</h1>

<p align="center">
  <b>Play the AI, solve puzzles, learn openings and challenge friends nearby</b><br>
  <sub>A friendly, open-source chess app for Android — no account, no ads.</sub>
</p>

<p align="center">
  <a href="https://alata.skysparkle.cc/g/matewave"><img src="https://alata.skysparkle.cc/badge/matewave.svg?type=version" alt="Version on Alata"></a>
  <a href="https://alata.skysparkle.cc/g/matewave"><img src="https://alata.skysparkle.cc/badge/matewave.svg?type=downloads" alt="Downloads on Alata"></a>
  <a href="https://alata.skysparkle.cc/g/matewave"><img src="https://alata.skysparkle.cc/badge/matewave.svg?type=rating" alt="Rating on Alata"></a>
</p>

<p align="center">
  <a href="https://alata.skysparkle.cc/g/matewave"><img src="assets/badge_alata.png" height="60" alt="Get it on Alata"></a>
</p>

<p align="center">
  <img src="assets/screenshots/1-wooden-set.png" width="160" alt="A wooden board and pieces made for this app">
  <img src="assets/screenshots/2-home.png" width="160" alt="Every mode on its square of the home board">
  <img src="assets/screenshots/3-my-mistakes.png" width="160" alt="Moves you missed come back">
  <img src="assets/screenshots/4-puzzle-sprint.png" width="160" alt="Puzzle sprint: three minutes, three misses">
</p>

## Install

Install [Alata](https://alata.skysparkle.cc), then open [Matewave](https://alata.skysparkle.cc/g/matewave) in it.

Since version 2.1.0, copies from F-Droid, GitHub or a sideloaded APK open only a page that leads to Alata, where you can save a backup of your games first. The Google Play version will work without Alata.

## Features

- **Play the AI** with adjustable difficulty and premoves, or a friend on the same phone.
- **About 5,000 Lichess puzzles** picked for your rating, three paths of 100 levels and a three-minute puzzle sprint.
- **My mistakes** — positions where you missed a better move come back until you find it.
- **Opening trainer** — learn lines and their variations step by step.
- **Stockfish review** — every move marked, accuracy for both sides, an advantage graph and statistics of your games.
- **Play nearby** over Bluetooth or Wi-Fi, with up to 20 spectators, or on an electronic board: Chessnut, Millennium and DGT Pegasus.
- **Lichess** (optional) — play friends or players worldwide and keep all your games in one list.
- **A wooden board and pieces** made for the app, 16 more piece sets, a chess clock and jazz radio.
- **No ads, no account**, backups to a file, seven languages (EN, RU, DE, JA, LT, ZH, ES).

## Build

JDK 17+ and Android Studio with AGP 9.2 support. Stockfish is built from source in `app/src/main/cpp`, so the Android NDK and CMake 3.22.1 are needed too (Android Studio installs them on first build):

```sh
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

Nearby play needs two real devices — emulators have no Bluetooth and often block mDNS.

<details>
<summary>Verify the APK</summary>

Every official APK is signed with the same key:

```sh
apksigner verify --print-certs Matewave-v<version>.apk
```

```
1C:3E:54:54:9D:09:9A:9D:3D:5B:BE:ED:C5:63:F5:7F:60:12:56:3C:88:85:99:B1:88:B4:FB:17:E3:46:46:A9
```

`apksigner` prints it in lowercase without colons. On Android, use [AppVerifier](https://github.com/soupslurpr/AppVerifier) with app ID `cc.skysparkle.matewave`.

</details>

## Contributing

Ideas, bug reports, translation fixes and pull requests are welcome in the [issue tracker](https://github.com/kalarina-bit/Matewave/issues) or at [cuken107@proton.me](mailto:cuken107@proton.me). Please read [CONTRIBUTING.md](CONTRIBUTING.md) before sending code.

## Support

Matewave is free and ad-free. If you'd like to, you can [support the project](https://buy.stripe.com/00wcN48ak8ZHgdIghof7i00).

## License

[GPL-3.0-or-later](LICENSE).
