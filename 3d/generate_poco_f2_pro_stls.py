"""
Generatore STL manifold (watertight, ZERO supporti) per Phone Vibra-Trickler
su Poco F2 Pro (163.3 x 75.4 x 8.9 mm) + Lee Safety Powder Scale:

- poco_f2_pro_clip_hopper_bare_9.3mm.stl : Clip angolo lato USB-C (motore Z-axis + speaker) per Poco F2 Pro nudo (8.9 mm)
- poco_f2_pro_clip_hopper_case_11mm.stl  : Stessa tramoggia per Poco F2 Pro con cover (~10.5 mm)
- poco_f2_pro_phone_stand.stl            : Stand con gola da 12.5 mm (per gommapiuma) e presa da 20 mm
                                           (resta sotto l'oblo' fotocamera centrale del Poco F2 Pro)

Compatibile al 100% con lo sportellino esistente: sportellino_gate.stl
"""

import os
import numpy as np
from generate_redmi_stls import build_clip_hopper, grid_to_triangles, unique_sorted, verify_and_write_stl


def build_poco_phone_stand(out_path):
    """
    Stand stabile per Poco F2 Pro (95 x 74 x 32 mm):
    - Rialzo +12 mm dal tavolo
    - Gola larga 12.5 mm (Y = -6.25 .. +6.25) -> ospita 8.9 mm nudo o ~10.5 mm con cover + gommapiuma
    - Pareti di presa alte 20 mm (Z = 12..32 mm) -> lascia completamente libero l'oblo' fotocamera centrale
      (che inizia a ~23.7 mm dal bordo inferiore in orizzontale) in entrambi gli orientamenti landscape.
    """
    xs = unique_sorted([0.0, 95.0])
    ys = unique_sorted([-30.0, -10.25, -6.25, 6.25, 10.25, 44.0])
    zs = unique_sorted([0.0, 5.0, 12.0, 32.0])

    cx = 0.5 * (xs[:-1] + xs[1:])
    cy = 0.5 * (ys[:-1] + ys[1:])
    cz = 0.5 * (zs[:-1] + zs[1:])
    X, Y, Z = np.meshgrid(cx, cy, cz, indexing="ij")

    solid = np.zeros_like(X, dtype=bool)
    solid |= (Z <= 5.0)
    solid |= (np.abs(Y) <= 10.25) & (Z <= 12.0)
    solid |= (np.abs(Y) >= 6.25) & (np.abs(Y) <= 10.25) & (Z <= 32.0)

    tris = grid_to_triangles(xs, ys, zs, solid)
    verify_and_write_stl(out_path, tris)


if __name__ == "__main__":
    base_dir = os.path.dirname(os.path.abspath(__file__))
    build_clip_hopper(os.path.join(base_dir, "poco_f2_pro_clip_hopper_bare_9.3mm.stl"), phone_gap_mm=9.3)
    build_clip_hopper(os.path.join(base_dir, "poco_f2_pro_clip_hopper_case_11mm.stl"), phone_gap_mm=11.0)
    build_poco_phone_stand(os.path.join(base_dir, "poco_f2_pro_phone_stand.stl"))
