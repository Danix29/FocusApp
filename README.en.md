<div align="center">

<img src="docs/banner.png" alt="FocusLock" width="100%">

[Español](README.md) | **English**

Block the apps that distract you and manage your screen time like casino chips.

[![Release](https://img.shields.io/github/v/release/Danix29/FocusApp?label=release)](https://github.com/Danix29/FocusApp/releases/latest)
![Android 8+](https://img.shields.io/badge/Android-8%2B-3DDC84)
![Kotlin](https://img.shields.io/badge/Kotlin-native-7F52FF)
[![MIT](https://img.shields.io/badge/license-MIT-555555)](LICENSE)

**[Download the latest release](https://github.com/Danix29/FocusApp/releases/latest/download/FocusLock.apk)**

</div>

## Contents

- [What it is](#what-it-is)
- [Screens](#screens)
- [How it works](#how-it-works)
- [Games](#games)
- [Playing with friends](#playing-with-friends)
- [Themes and settings](#themes-and-settings)
- [Install](#install)
- [Permissions and privacy](#permissions-and-privacy)
- [Architecture](#architecture)
- [Development](#development)
- [Limitations](#limitations)
- [License](#license)

## What it is

You pick the apps that eat your time and get a daily allowance to use them. When it runs out they stay closed until the refill. You can bet that time in the built-in casino, win some back by solving challenges, or play it against your friends. No ads, no purchases and no real money. The app interface is in Spanish.

## Screens

| Home | Lock screen | Settings and themes |
|:---:|:---:|:---:|
| <img src="docs/screenshots/home.png" alt="Home" width="230"> | <img src="docs/screenshots/lock.png" alt="Lock screen" width="230"> | <img src="docs/screenshots/settings.png" alt="Settings and themes" width="230"> |

| Blackjack | Roulette | With friends |
|:---:|:---:|:---:|
| <img src="docs/screenshots/blackjack.png" alt="Blackjack" width="230"> | <img src="docs/screenshots/roulette.png" alt="Roulette" width="230"> | <img src="docs/screenshots/friends.png" alt="With friends" width="230"> |

## How it works

```mermaid
flowchart LR
    A["Pick apps"] --> B["Time is spent while you use them"] --> C{"Any time left?"}
    C -- Yes --> B
    C -- No --> D["Lock screen"]
    D --> E["Challenge: earn minutes"] --> B
    B -.-> F["Casino or friends: bet minutes"] -.-> B
    G["Daily refill"] --> B
```

## Games

| Game | Rules |
|---|---|
| Blackjack | Pays 1:1, ties go to the house, dealer hits soft 17 and keeps the second card face down. |
| Coin flip, High or low | You pick your side before betting. Configurable win probability. |
| European roulette | Single zero; pays ×2, ×3 and ×36. |
| Slots | Three reels, theoretical return close to 95 %. |
| Poker (Jacks or Better) | One hand, one draw. |
| Baccarat | Punto banco: player ×2, banker ×1.95, tie ×9. |
| Mental maths and Memory | No betting: you earn minutes, up to a daily cap. |

The stake is taken up front. Winnings never push the balance above four times the daily allowance.

## Playing with friends

You create a profile with a nickname and a friend code, no email or password. There are one-on-one duels (coin, dice or high card, expiring after 48 h) and a live blackjack table for 2 to 4 people with 30 seconds per turn. The server deals and judges.

## Themes and settings

Six themes (Felt, Midnight, Burgundy, Light, Carbon and Ocean), separate music and effects switches, daily allowance, challenge cap, odds of the quick games and refill hour. Rule changes apply the next day; appearance and sound apply at once.

## Install

1. Download [`FocusLock.apk`](https://github.com/Danix29/FocusApp/releases/latest/download/FocusLock.apk) or scan the QR code under **Compartir la app**.
2. Open it and enable the accessibility service when asked.
3. Later versions install themselves. The first time, Android asks you to allow it.

## Permissions and privacy

| Permission | Why |
|---|---|
| `BIND_ACCESSIBILITY_SERVICE` | Know which app is in front. It does not read screen contents. |
| `INTERNET`, `ACCESS_NETWORK_STATE` | Check for updates and play with friends. |
| `REQUEST_INSTALL_PACKAGES`, `UPDATE_PACKAGES_WITHOUT_USER_ACTION` | Install updates of the app itself. |
| `RECEIVE_BOOT_COMPLETED` | Keep checking for versions after a reboot. |

Your app usage and history never leave the phone. Only if you create an online profile does the server store your nickname, friendships, bets and results.

## Architecture

| Part | Where |
|---|---|
| Foreground detection and time charging | `service/AppBlockerService.kt`, `service/BlockMonitor.kt` |
| Balance, bets and refill | `restrict/RestrictionManager.kt` |
| Game rules | `games/` |
| Online client | `online/` |
| Updates | `update/` |
| Server (Supabase) and its tests | `supabase/migrations`, `supabase/tests` |

## Development

Needs JDK 17 and the Android SDK.

```bash
git clone https://github.com/Danix29/FocusApp.git
cd FocusApp
./gradlew testDebugUnitTest assembleDebug
```

Releasing: run `scripts/setup-signing.ps1` once; after that every `vX.Y.Z` tag builds, signs and publishes.

## Limitations

- It is a self-discipline tool: it can be turned off from Android settings.
- There is a brief moment between opening a blocked app and the lock screen.
- Online, the balance lives on each phone, so a modified APK could lie. It is a game among friends.
- A local `debug` build cannot update over a published release.

## License

Released under the [MIT](LICENSE) license.
