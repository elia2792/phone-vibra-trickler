"""
Generatore STL manifold v6 (watertight, ZERO supporti) per Phone Vibra-Trickler
su Redmi Note 7 (159.2 x 75.2 x 8.1 mm) + Lee Safety Powder Scale (228 x 51 x 76 mm):

- redmi_clip_hopper_bare_8.5mm.stl : Clip angolo superiore-destro chiusa sopra + tramoggia 36x36x45 mm
                                     + GUIDE VERTICALI LIBERE per lo sportellino + canalina 85 mm (8.4°)
- redmi_clip_hopper_case_10mm.stl  : Stessa v6 per Redmi Note 7 con cover sottile (~9.5 mm)
- sportellino_gate.stl             : Sportellino scorrevole SEPARATO (stampa piatto in 2 min, si infila dall'alto)
- redmi_phone_stand.stl            : Stand alto 95 x 74 x 42 mm (rialzo +12 mm, presa 30 mm)
"""

import os
import struct
import numpy as np


def grid_to_triangles(xs, ys, zs, solid):
    tris = []

    def add_quad(v0, v1, v2, v3):
        tris.append((v0, v1, v2))
        tris.append((v0, v2, v3))

    padded_x = np.pad(solid, ((1, 1), (0, 0), (0, 0)), constant_values=False)
    for i, j, k in np.argwhere(solid & ~padded_x[:-2, :, :]):
        x = xs[i]
        add_quad((x, ys[j], zs[k]), (x, ys[j], zs[k + 1]), (x, ys[j + 1], zs[k + 1]), (x, ys[j + 1], zs[k]))
    for i, j, k in np.argwhere(solid & ~padded_x[2:, :, :]):
        x = xs[i + 1]
        add_quad((x, ys[j], zs[k]), (x, ys[j + 1], zs[k]), (x, ys[j + 1], zs[k + 1]), (x, ys[j], zs[k + 1]))

    padded_y = np.pad(solid, ((0, 0), (1, 1), (0, 0)), constant_values=False)
    for i, j, k in np.argwhere(solid & ~padded_y[:, :-2, :]):
        y = ys[j]
        add_quad((xs[i], y, zs[k]), (xs[i + 1], y, zs[k]), (xs[i + 1], y, zs[k + 1]), (xs[i], y, zs[k + 1]))
    for i, j, k in np.argwhere(solid & ~padded_y[:, 2:, :]):
        y = ys[j + 1]
        add_quad((xs[i], y, zs[k]), (xs[i], y, zs[k + 1]), (xs[i + 1], y, zs[k + 1]), (xs[i + 1], y, zs[k]))

    padded_z = np.pad(solid, ((0, 0), (0, 0), (1, 1)), constant_values=False)
    for i, j, k in np.argwhere(solid & ~padded_z[:, :, :-2]):
        z = zs[k]
        add_quad((xs[i], ys[j], z), (xs[i], ys[j + 1], z), (xs[i + 1], ys[j + 1], z), (xs[i + 1], ys[j], z))
    for i, j, k in np.argwhere(solid & ~padded_z[:, :, 2:]):
        z = zs[k + 1]
        add_quad((xs[i], ys[j], z), (xs[i + 1], ys[j], z), (xs[i + 1], ys[j + 1], z), (xs[i], ys[j + 1], z))

    return np.array(tris, dtype=np.float64)


def verify_and_write_stl(path, tris):
    edge_counts = {}
    for tri in tris:
        pts = [tuple(np.round(p, 4)) for p in tri]
        for a, b in ((pts[0], pts[1]), (pts[1], pts[2]), (pts[2], pts[0])):
            edge_counts[(a, b)] = edge_counts.get((a, b), 0) + 1

    unmatched = sum(1 for (a, b), c in edge_counts.items() if edge_counts.get((b, a), 0) != c)
    v0, v1, v2 = tris[:, 0, :], tris[:, 1, :], tris[:, 2, :]
    cross = np.cross(v1 - v0, v2 - v0)
    norms = np.linalg.norm(cross, axis=1, keepdims=True)
    unit_normals = np.divide(cross, norms, out=np.zeros_like(cross), where=norms > 0)
    vol_mm3 = np.sum(np.einsum("ij,ij->i", v0, np.cross(v1, v2))) / 6.0

    mins = tris.reshape(-1, 3).min(axis=0)
    maxs = tris.reshape(-1, 3).max(axis=0)
    size = maxs - mins

    assert unmatched == 0, f"Mesh non chiusa: {unmatched} bordi spaiati!"
    assert vol_mm3 > 0, f"Volume non valido: {vol_mm3}"

    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as f:
        header = b"Phone Vibra-Trickler v6 Separate Gate Redmi Note 7".ljust(80, b"\x00")[:80]
        f.write(header)
        f.write(struct.pack("<I", len(tris)))
        for n, t in zip(unit_normals, tris):
            f.write(
                struct.pack(
                    "<12fH",
                    float(n[0]), float(n[1]), float(n[2]),
                    float(t[0, 0]), float(t[0, 1]), float(t[0, 2]),
                    float(t[1, 0]), float(t[1, 1]), float(t[1, 2]),
                    float(t[2, 0]), float(t[2, 1]), float(t[2, 2]),
                    0,
                )
            )

    est_grams = (vol_mm3 / 1000.0) * 1.24 * 0.45
    print(
        f"OK {os.path.basename(path)}: {len(tris)} tri | "
        f"{size[0]:.1f}x{size[1]:.1f}x{size[2]:.1f} mm | "
        f"vol={vol_mm3/1000:.1f} cm3 (~{est_grams:.1f}g PLA) | watertight=SI"
    )


def unique_sorted(vals):
    return np.unique(np.round(np.array(vals, dtype=np.float64), 4))


def build_clip_hopper(out_path, phone_gap_mm):
    """
    Mini-tramoggia clip-on con GUIDE VERTICALI LIBERE (lo sportellino e' nel file sportellino_gate.stl):
    - Clip chiusa su 4 lati (angolo superiore-destro del Redmi Note 7)
    - Tramoggia 36 x 36 x 45 mm (~20.8 cm3 -> ~290-320 grani .223 Rem)
    - Guida verticale a C vuota (13.0 x 2.3 mm) con battuta piana a Z=15.5 mm
      (quando infili sportellino_gate.stl fino in fondo chiude al 100%)
    - Canalina dosatrice lunga 85 mm (pendenza 8.4°, ZERO supporti).
    """
    clip_front = 2.6
    clip_back = 2.6
    x_clip_end = clip_front + phone_gap_mm + clip_back
    x_hop_start = x_clip_end
    x_hop_end = x_hop_start + 36.0
    x_slot_end = x_hop_end + 2.3     # fessura guida libera da 2.3 mm (per lama da 1.9 mm)
    x_guide_end = x_slot_end + 2.0   # labbro di ritegno anteriore (2.0 mm)
    x_spout_end = x_hop_end + 85.0

    x_funnel = np.linspace(x_hop_start + 2.0, x_hop_start + 17.0, 21)
    x_spout = np.linspace(x_guide_end, x_spout_end, 49)
    xs = unique_sorted(
        [
            0.0, clip_front, clip_front + phone_gap_mm, x_clip_end,
            x_hop_start + 2.0, x_hop_end - 2.0, x_hop_end, x_slot_end, x_guide_end, x_spout_end,
        ]
        + list(x_funnel)
        + list(x_spout)
    )

    # Sistema destrorso: -Y = DESTRA, +Y = SINISTRA
    y_fun_neg = np.linspace(-16.0, -3.4, 17)
    y_fun_pos = np.linspace(3.4, 16.0, 17)
    ys = unique_sorted(
        [-18.0, -16.0, -15.4, -9.5, -6.5, -5.2, -4.4, -3.4, 3.4, 4.4, 5.2, 6.0, 6.5, 9.5, 16.0, 18.0]
        + list(y_fun_neg)
        + list(y_fun_pos)
    )

    z_slope = np.linspace(3.0, 15.5, 51)
    z_funnel = np.linspace(15.5, 28.5, 19)
    zs = unique_sorted([0.0, 3.0, 8.5, 15.5, 22.5, 28.5, 42.4, 45.0] + list(z_slope) + list(z_funnel))

    cx = 0.5 * (xs[:-1] + xs[1:])
    cy = 0.5 * (ys[:-1] + ys[1:])
    cz = 0.5 * (zs[:-1] + zs[1:])
    X, Y, Z = np.meshgrid(cx, cy, cz, indexing="ij")

    solid = np.zeros_like(X, dtype=bool)

    # 1. Clip chiusa su 4 lati (angolo superiore-destro)
    solid |= (X <= clip_front) & (Y >= -18.0) & (Y <= 6.0) & (Z <= 45.0)
    solid |= (X >= clip_front + phone_gap_mm) & (X <= x_clip_end) & (np.abs(Y) <= 18.0) & (Z <= 45.0)
    solid |= (X <= x_clip_end) & (Y >= -18.0) & (Y <= -15.4) & (Z <= 45.0)
    solid |= (X <= x_clip_end) & (Y >= -18.0) & (Y <= 6.0) & (Z >= 42.4) & (Z <= 45.0)

    # 2. Corpo mini-tramoggia (36 x 36 x 45 mm)
    solid |= (X >= x_hop_start) & (X <= x_hop_end) & (np.abs(Y) <= 18.0) & (Z <= 45.0)

    # 3. Guide verticali LIBERE a C (Z=0..45 -> ZERO supporti!)
    solid |= (X >= x_hop_end) & (X <= x_guide_end) & (np.abs(Y) >= 6.5) & (np.abs(Y) <= 9.5) & (Z <= 45.0)
    solid |= (X >= x_slot_end) & (X <= x_guide_end) & (np.abs(Y) >= 4.4) & (np.abs(Y) <= 9.5) & (Z <= 45.0)
    #    Battuta inferiore piana a Z=15.5 mm per chiusura 100% stagna
    solid |= (X >= x_hop_end) & (X <= x_guide_end) & (np.abs(Y) <= 9.5) & (Z <= 15.5)

    # 4. Canalina dosatrice esterna (parte da x_guide_end, pendenza 8.4° fino a x_spout_end)
    u = np.clip((X - x_guide_end) / (x_spout_end - x_guide_end), 0.0, 1.0)
    z_floor = 15.5 - 12.5 * u
    z_rail_top = z_floor + 5.5
    solid |= (X >= x_guide_end) & (X <= x_spout_end) & (np.abs(Y) <= 5.2) & (Z <= z_rail_top)

    # 5. Scavi interni tramoggia + imbuto 45° + bocca regolabile (max 7.0 mm) + canalina
    solid &= ~((X >= x_hop_start + 2.0) & (X <= x_hop_end - 2.0) & (np.abs(Y) <= 16.0) & (Z >= 28.5))
    t = np.clip((Z - 15.5) / (28.5 - 15.5), 0.0, 1.0)
    x_min_fun = (x_hop_start + 17.0) - 15.0 * t
    y_max_fun = 3.4 + 12.6 * t
    solid &= ~((Z >= 15.5) & (Z <= 28.5) & (X >= x_min_fun) & (X <= x_hop_end - 2.0) & (np.abs(Y) <= y_max_fun))
    solid &= ~((X >= x_hop_start + 17.0) & (X <= x_hop_end) & (np.abs(Y) <= 3.4) & (Z >= 15.5) & (Z <= 22.5))
    solid &= ~((X >= x_hop_end) & (X <= x_guide_end) & (np.abs(Y) <= 3.4) & (Z >= 15.5))
    solid &= ~((X >= x_guide_end) & (X <= x_spout_end) & (np.abs(Y) <= 3.4) & (Z >= z_floor))

    tris = grid_to_triangles(xs, ys, zs, solid)
    verify_and_write_stl(out_path, tris)


def build_shutter_gate(out_path):
    """
    Sportellino separato (stampa piatto in 2 minuti senza supporti, si infila dall'alto nella guida libera):
    - Lama: 12.4 x 1.9 x 29.5 mm (scorre con attrito morbido nella guida da 13.0 x 2.3 mm)
    - Linguetta di presa superiore: 16.0 x 8.0 x 3.4 mm
    - 3 tacche graduate incise sul dorso (apertura 2 / 4 / 6 mm).
    """
    xs = unique_sorted([0.0, 22.5, 23.1, 24.5, 25.1, 26.5, 27.1, 29.5, 37.5])
    ys = unique_sorted([-8.0, -6.2, -3.0, 3.0, 6.2, 8.0])
    zs = unique_sorted([0.0, 1.4, 1.9, 3.4])

    cx = 0.5 * (xs[:-1] + xs[1:])
    cy = 0.5 * (ys[:-1] + ys[1:])
    cz = 0.5 * (zs[:-1] + zs[1:])
    X, Y, Z = np.meshgrid(cx, cy, cz, indexing="ij")

    solid = np.zeros_like(X, dtype=bool)
    solid |= (X <= 29.5) & (np.abs(Y) <= 6.2) & (Z <= 1.9)
    solid |= (X >= 29.5) & (X <= 37.5) & (np.abs(Y) <= 8.0) & (Z <= 3.4)

    notches = (
        ((X >= 22.5) & (X <= 23.1))
        | ((X >= 24.5) & (X <= 25.1))
        | ((X >= 26.5) & (X <= 27.1))
    )
    solid &= ~(notches & (np.abs(Y) <= 3.0) & (Z >= 1.4))

    tris = grid_to_triangles(xs, ys, zs, solid)
    verify_and_write_stl(out_path, tris)


def build_phone_stand(out_path):
    xs = unique_sorted([0.0, 95.0])
    ys = unique_sorted([-30.0, -9.5, -5.5, 5.5, 9.5, 44.0])
    zs = unique_sorted([0.0, 5.0, 12.0, 42.0])

    cx = 0.5 * (xs[:-1] + xs[1:])
    cy = 0.5 * (ys[:-1] + ys[1:])
    cz = 0.5 * (zs[:-1] + zs[1:])
    X, Y, Z = np.meshgrid(cx, cy, cz, indexing="ij")

    solid = np.zeros_like(X, dtype=bool)
    solid |= (Z <= 5.0)
    solid |= (np.abs(Y) <= 9.5) & (Z <= 12.0)
    solid |= (np.abs(Y) >= 5.5) & (np.abs(Y) <= 9.5) & (Z <= 42.0)

    tris = grid_to_triangles(xs, ys, zs, solid)
    verify_and_write_stl(out_path, tris)


if __name__ == "__main__":
    base_dir = os.path.dirname(os.path.abspath(__file__))
    build_clip_hopper(os.path.join(base_dir, "redmi_clip_hopper_bare_8.5mm.stl"), phone_gap_mm=8.5)
    build_clip_hopper(os.path.join(base_dir, "redmi_clip_hopper_case_10mm.stl"), phone_gap_mm=10.0)
    build_shutter_gate(os.path.join(base_dir, "sportellino_gate.stl"))
    build_phone_stand(os.path.join(base_dir, "redmi_phone_stand.stl"))
