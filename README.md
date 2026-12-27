<p align="center">
  <img src="assets/icon-rounded.png" width="104" alt="Matewave icon">
</p>

<h1 align="center">Matewave: Offline Chess &amp; AI</h1>

<p align="center">
  <b>Play the AI, solve puzzles, learn openings and challenge friends nearby</b><br>
  <sub>A friendly, open-source chess app for Android — no account, no ads.</sub>
</p>

<p align="center">
  <a href="https://github.com/kalarina-bit/Matewave/releases/latest"><img src="assets/badges/release.svg" alt="Latest release"></a>
  <a href="LICENSE"><img src="assets/badges/license.svg" alt="License: GPL-3.0-or-later"></a>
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

Since version 2.1.0 the app opens only when it was installed through the [Alata](https://alata.skysparkle.cc) store:

1. Install Alata from [alata.skysparkle.cc](https://alata.skysparkle.cc).
2. Open [Matewave in Alata](https://alata.skysparkle.cc/g/matewave) and install it.

A copy from F-Droid, Google Play, GitHub or a sideloaded APK shows a page that asks you to install the app from Alata and lets you save a backup of your games and progress first. The app asks Alata on the same phone; the first check needs the internet, after that a confirmed copy also opens offline. Debug builds skip the check.

## Features

- **AI opponent** with adjustable difficulty, and premoves.
- **Two players on one phone**, face to face, with the game saved to continue later.
- **About 5,000 Lichess puzzles** picked for your rating, plus three paths of 100 levels each; solved puzzles count on Lichess.
- **Puzzle sprint**: three minutes, three misses, and every solved puzzle makes the next one harder.
- **My mistakes**: positions where you missed a better move come back until you find it. They are collected after your games and in the review.
- **Opening trainer** — learn lines and their variations step by step.
- **Play nearby** over Bluetooth or Wi-Fi/LAN, with up to 20 spectators.
- **Lichess** (optional): sign in to play friends or players worldwide, see who is online, bring your Lichess games into My games and count puzzles for your Lichess rating.
- **My games**: every finished game in one list, from this phone and from Lichess, each one open to review, share as PGN or upload to Lichess.
- **Electronic boards** over Bluetooth: Chessnut, Millennium (ChessLink) and DGT Pegasus. Play on the real board; its lights show the other side's move.
- **Stockfish analysis** marks every move (brilliant, best, mistake, blunder…) while you play.
- **Game review** after every game: accuracy for both sides, an advantage graph and the better move where one was missed.
- **Statistics** of your games: results by colour, your openings, streaks and accuracy.
- **Chess clock** for a game on a real board.
- **Backups** of your profile, games, progress and settings to a file on the device.
- **Share the app**: a QR code opens the page of Matewave in Alata.
- **A wooden board and pieces** made for the app, 16 more piece sets from Lichess and other dark colour styles.
- **Optional jazz radio** and no ads.
- **Seven languages** — English, Russian, German, Japanese, Lithuanian, Chinese and Spanish.

## Verify the APK

Every official APK is signed with the same key:

```sh
apksigner verify --print-certs Matewave-v<version>.apk
```

```
1C:3E:54:54:9D:09:9A:9D:3D:5B:BE:ED:C5:63:F5:7F:60:12:56:3C:88:85:99:B1:88:B4:FB:17:E3:46:46:A9
```

`apksigner` prints it in lowercase without colons. On Android, use [AppVerifier](https://github.com/soupslurpr/AppVerifier) with app ID `cc.skysparkle.matewave`.

## Build

JDK 17+ and Android Studio with AGP 9.2 support. Stockfish is built from source in `app/src/main/cpp`, so the Android NDK and CMake 3.22.1 are needed too (Android Studio installs them on first build):

```sh
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

Nearby play needs two real devices — emulators have no Bluetooth and often block mDNS.

## Contributing

Ideas, bug reports, translation fixes and pull requests are welcome in the [issue tracker](https://github.com/kalarina-bit/Matewave/issues) or at [cuken107@proton.me](mailto:cuken107@proton.me). Please read [CONTRIBUTING.md](CONTRIBUTING.md) before sending code.

## Support

Matewave is free and ad-free. If you'd like to, you can [support the project](https://buy.stripe.com/00wcN48ak8ZHgdIghof7i00).

## License

[GPL-3.0-or-later](LICENSE). 
