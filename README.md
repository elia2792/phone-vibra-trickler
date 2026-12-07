# Phone Vibra-Trickler — Zero-Cost Smartphone Auto Powder Trickler

Turn any spare **Android smartphone** + a **Lee Safety Powder Scale** into an **automatic precision powder trickler** with **ZERO electronics, ZERO microcontrollers, ZERO wires, and ZERO soldering**.

![Phone Vibra-Trickler Setup](photos/01_cover_setup.jpg)

## How It Works
1. **Vibration:** Uses your smartphone's internal vibration motor (plus an optional low-frequency speaker resonance boost) to gently trickle smokeless powder down a 3D-printed 8.4° sloped chute into the Lee scale pan.
2. **Computer Vision Zero-Stop:** Uses your smartphone's rear camera running a tiny offline Android app (`VibraTrickler.apk`, ~33 KB) that tracks two white reference dots (one on the red Lee zero tower, one on the beam tip) so even slight phone movement cannot cause zero drift.
3. **3-Stage Speed Control:**
   - **Continuous Turbo** while the beam is resting low
   - **Anti-Overshoot Braking + Proportional Medium** as the beam rises
   - **Fine Kernel-by-Kernel** in the final pixels until exact zero — then instant automatic STOP + confirmation beep!

| Zero Reference Dots | Live Camera Tracking |
|---|---|
| ![White Zero Dots](photos/02_white_zero_dots.jpg) | ![Camera Tracking](photos/03_camera_tracking.jpg) |

---

## Download the App (Offline Android APK)
- Download **`VibraTrickler.apk`** directly from the **[Releases](../../releases/latest)** page (33 KB, 100% offline, no internet/ads/permissions beyond Camera & Vibrate).
- Or use the standalone browser version **`phone_trickler.html`** over HTTPS / `localhost` in Chrome on Android.

---

## 3D-Printed Parts (`3d/` — 100% Support-Free!)
All models are generated parametrically by [`3d/generate_redmi_stls.py`](3d/generate_redmi_stls.py) (tested on **Xiaomi Redmi Note 7**, `159.2 × 75.2 × 8.1 mm`, and **Lee Safety Powder Scale**):

| File | Purpose | Print Settings |
|---|---|---|
| `3d/redmi_phone_stand.stl` | Raised anti-tip landscape stand (`95 × 74 × 42 mm`), keeps the vibrating right edge overhanging freely | PLA, 0.20 mm, 15–20% infill, no supports |
| `3d/redmi_clip_hopper_bare_8.5mm.stl` | Top-closed corner-clip mini-hopper (~21 cm³ / ~290–320 gr rifle powder) with 85 mm sloped chute (`8.4°`) and empty gate guides (for ~8.1 mm bare phone) | PLA, 0.20 mm, 15–20% infill, no supports |
| `3d/redmi_clip_hopper_case_10mm.stl` | Same clip-on hopper for phones with a thin case (~9.5 mm) | PLA, 0.20 mm, 15–20% infill, no supports |
| `3d/sportellino_gate.stl` | Separate sliding guillotine flow gate (`0 → 7 mm` opening + `0 mm` shut-off) with 2 / 4 / 6 mm marks | PLA, 0.20 mm, print flat, no supports |

*(Want to adapt the clip thickness or chute slope for another phone or powder? Edit the parameters at the top of `3d/generate_redmi_stls.py` and run `python 3d/generate_redmi_stls.py`!)*

---

## Quick Setup & Calibration
1. **Protect phone ports:** Place a strip of masking/electrical tape over the USB-C port and speaker grille on the right edge before handling powder.
2. **Paint two tiny white dots** (correction fluid / white nail polish):
   - Fixed dot on the red Lee zero triangle (`REF`).
   - Moving dot on the sharp tip of the black beam (`BRACCIO`) — *to the left of the `"100"` markings*.
3. **Position on bench:** Put the phone in landscape in the stand (rear camera top-left, clip-on hopper top-right). Angle the Lee scale slightly (~15°) behind the phone so the zero tower sits ~13 cm from the camera (sharp focus) and the pan sits directly under the chute tip.
4. **Calibrate once:**
   - Tap **`🔵 Tocca ZERO`** on the fixed white dot, then **`🟢 Tocca BRACCIO`** on the painted beam tip.
   - Set the scale to exact visual zero and tap **`🎯 Fissa ZERO qui`** to auto-save exact pixel alignment.
5. **Weigh:** Throw ~90–95% of your charge with a scoop/measure (e.g. ~21.5 gr for a 23.1 gr `.223 Rem` load), set the sliding flow gate, and press **`▶ START`**!

---

## Building the APK from Source
The complete Android wrapper source lives in [`android-app/`](android-app/) (pure Android SDK Java + WebView, zero third-party dependencies). See [`android-app/build_apk.ps1`](android-app/build_apk.ps1).

---

## Safety Disclaimer
Always follow standard reloading safety practices. Keep smokeless powder away from open flames, sparks, and exposed electrical ports. Always visually verify every charge weight on your mechanical beam scale before pouring into a cartridge case. Use at your own risk.

Inspired by Arve's open-source [Vibra-trickler-3](https://github.com/Arve2/Vibra-trickler-3). Licensed under the **MIT License**.
