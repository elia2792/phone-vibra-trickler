# Phone Vibra-Trickler — Zero-Cost Smartphone Auto Powder Trickler

Turn any spare **Android smartphone** + a **Lee Safety Powder Scale** into an **automatic precision powder trickler** with **ZERO electronics, ZERO microcontrollers, ZERO wires, and ZERO soldering**.

![Phone Vibra-Trickler Setup](01_cover_setup.jpg)

## 3D-Printed Parts (Exclusive on MakerWorld)
All support-free 3D models (phone stand, clip-on hopper with 85 mm sloped chute, and sliding flow gate) plus the ready-to-print Bambu Studio profile are available **exclusively on MakerWorld**:

👉 **https://makerworld.com/en/models/3769459**

---

## Companion App (MIT Open Source)
This repository hosts the **100% offline Android companion app** (`VibraTrickler.apk`, ~33 KB) and web-app source code:
- **Download `VibraTrickler.apk`:** [Latest Release (v1.0)](https://github.com/elia2792/phone-vibra-trickler/releases/latest)
- **Permissions:** Only `CAMERA` (rear camera zero-pointer tracking) and `VIBRATE` (alarm-level motor control). Fully offline, zero ads, zero telemetry.

| Zero Reference Dots | Live Camera Tracking |
|---|---|
| ![White Zero Dots](02_white_zero_dots.jpg) | ![Camera Tracking](03_camera_tracking.jpg) |

## Quick Setup & Calibration
1. **Protect phone ports:** Place a strip of tape over the USB-C port and speaker grille on the right edge before handling powder.
2. **Paint two tiny white dots** (correction fluid / white nail polish):
   - Fixed dot on the red Lee zero triangle (`REF`).
   - Moving dot on the sharp tip of the black beam (`BRACCIO`) — *to the left of the `"100"` markings*.
3. **Position on bench:** Put the phone in landscape in the stand (rear camera top-left, clip-on hopper top-right). Angle the Lee scale ~15° behind the phone so the zero tower sits ~13 cm from the camera and the pan sits under the chute tip.
4. **Calibrate once:** Tap **`🔵 Tocca ZERO`** on the fixed dot, **`🟢 Tocca BRACCIO`** on the beam tip, bring the scale to exact visual zero, and tap **`🎯 Fissa ZERO qui`**.
5. **Weigh:** Throw ~90–95% of your charge with a scoop/measure, adjust the sliding flow gate, and press **`▶ START`**!

## Safety Disclaimer
Follow standard reloading safety practices. Keep smokeless powder away from open flames, sparks, and exposed electrical ports. Always visually verify every charge on the mechanical beam scale before pouring into a case. Use at your own risk.

App source code licensed under the **MIT License**.
