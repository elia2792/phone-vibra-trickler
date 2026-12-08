# Phone Vibra-Trickler â€” Zero-Cost Smartphone Auto Powder Trickler

Turn any spare **Android smartphone** + a **Lee Safety Powder Scale** into an **automatic precision powder trickler** with **ZERO electronics, ZERO microcontrollers, ZERO wires, and ZERO soldering**.

![Phone Vibra-Trickler Setup](01_cover_setup.jpg)

## How It Works
1. **Vibration:** Uses your smartphone's internal vibration motor (plus an optional low-frequency speaker resonance boost) to gently trickle smokeless powder down a 3D-printed 8.4Â° sloped chute into the Lee scale pan.
2. **Computer Vision Zero-Stop:** Uses your smartphone's rear camera running a tiny offline Android app (`VibraTrickler.apk`, ~33 KB) that tracks two white reference dots (one on the red Lee zero tower, one on the beam tip) so even slight phone movement cannot cause zero drift.
3. **3-Stage Speed Control:**
   - **Continuous Turbo** while the beam is resting low
   - **Anti-Overshoot Braking + Proportional Medium** as the beam rises
   - **Fine Kernel-by-Kernel** in the final pixels until exact zero â€” then instant automatic STOP + confirmation beep!

| Zero Reference Dots | Live Camera Tracking |
|---|---|
| ![White Zero Dots](02_white_zero_dots.jpg) | ![Camera Tracking](03_camera_tracking.jpg) |

---

## Download the App (Offline Android APK)
- Download **`VibraTrickler.apk`** directly from the **[Releases](https://github.com/elia2792/phone-vibra-trickler/releases/latest)** page (33 KB, 100% offline, no internet/ads/permissions beyond Camera & Vibrate).
- Or use the standalone browser version **`phone_trickler.html`** over HTTPS / `localhost` in Chrome on Android.

---

## 3D-Printed Parts (Exclusive on MakerWorld)
The 3D-printable models (tested on **Xiaomi Redmi Note 7** and **Lee Safety Powder Scale**) — including the anti-tip landscape phone stand, bare/case corner-clip mini-hoppers with 8.4° sloped chute, and sliding guillotine flow gate — are hosted exclusively on MakerWorld:

- **Download 3D Models & Print Profiles on MakerWorld:** https://makerworld.com/en/models/3769459

---

## Quick Setup & Calibration
1. **Protect phone ports:** Place a strip of masking/electrical tape over the USB-C port and speaker grille on the right edge before handling powder.
2. **Paint two tiny white dots** (correction fluid / white nail polish):
   - Fixed dot on the red Lee zero triangle (`REF`).
   - Moving dot on the sharp tip of the black beam (`BRACCIO`) â€” *to the left of the `"100"` markings*.
3. **Position on bench:** Put the phone in landscape in the stand (rear camera top-left, clip-on hopper top-right). Angle the Lee scale slightly (~15Â°) behind the phone so the zero tower sits ~13 cm from the camera (sharp focus) and the pan sits directly under the chute tip.
4. **Calibrate once:**
   - Tap **`ðŸ”µ Tocca ZERO`** on the fixed white dot, then **`ðŸŸ¢ Tocca BRACCIO`** on the painted beam tip.
   - Set the scale to exact visual zero and tap **`ðŸŽ¯ Fissa ZERO qui`** to auto-save exact pixel alignment.
5. **Weigh:** Throw ~90â€“95% of your charge with a scoop/measure (e.g. ~21.5 gr for a 23.1 gr `.223 Rem` load), set the sliding flow gate, and press **`â–¶ START`**!

---

## Building the APK from Source
The complete Android wrapper source lives in [``]() (pure Android SDK Java + WebView, zero third-party dependencies). See [`build_apk.ps1`](build_apk.ps1).

---

## Safety Disclaimer
Always follow standard reloading safety practices. Keep smokeless powder away from open flames, sparks, and exposed electrical ports. Always visually verify every charge weight on your mechanical beam scale before pouring into a cartridge case. Use at your own risk.

Inspired by Arve's open-source [Vibra-trickler-3](https://github.com/Arve2/Vibra-trickler-3). Licensed under the **MIT License**.
