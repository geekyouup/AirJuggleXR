#!/usr/bin/env python3
"""
Procedural 3D glTF 2.0 (.glb) and Spatial Audio (.wav) asset generator for AirJuggle XR.
Produces PBR juggling balls, glowing hand-target rings, trajectory guide beads,
and mono PCM audio cues ready for Jetpack SceneCore & SpatialSoundPool.
"""

import json
import math
import os
import struct
import wave
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MODELS_DIR = ROOT / "app" / "src" / "main" / "assets" / "models"
SOUNDS_DIR = ROOT / "app" / "src" / "main" / "assets" / "sounds"


def build_uv_sphere(radius: float, stacks: int = 18, slices: int = 24):
    positions = []
    normals = []
    indices = []

    for i in range(stacks + 1):
        phi = math.pi * i / stacks
        sin_p = math.sin(phi)
        cos_p = math.cos(phi)
        for j in range(slices + 1):
            theta = 2.0 * math.pi * j / slices
            nx = sin_p * math.cos(theta)
            ny = cos_p
            nz = sin_p * math.sin(theta)
            positions.append((radius * nx, radius * ny, radius * nz))
            normals.append((nx, ny, nz))

    ring = slices + 1
    for i in range(stacks):
        for j in range(slices):
            a = i * ring + j
            b = (i + 1) * ring + j
            c = (i + 1) * ring + (j + 1)
            d = i * ring + (j + 1)
            indices.extend([a, b, d, b, c, d])

    return positions, normals, indices


def build_torus(major_r: float, minor_r: float, major_seg: int = 32, minor_seg: int = 14):
    """Builds a horizontal torus lying in the XZ plane (palm-up hand ring)."""
    positions = []
    normals = []
    indices = []

    for i in range(major_seg + 1):
        u = 2.0 * math.pi * i / major_seg
        cos_u = math.cos(u)
        sin_u = math.sin(u)
        for j in range(minor_seg + 1):
            v = 2.0 * math.pi * j / minor_seg
            cos_v = math.cos(v)
            sin_v = math.sin(v)
            r = major_r + minor_r * cos_v
            x = r * cos_u
            y = minor_r * sin_v
            z = r * sin_u
            nx = cos_v * cos_u
            ny = sin_v
            nz = cos_v * sin_u
            positions.append((x, y, z))
            normals.append((nx, ny, nz))

    ring = minor_seg + 1
    for i in range(major_seg):
        for j in range(minor_seg):
            a = i * ring + j
            b = (i + 1) * ring + j
            c = (i + 1) * ring + (j + 1)
            d = i * ring + (j + 1)
            indices.extend([a, b, d, b, c, d])

    return positions, normals, indices


def write_glb(
    output_path: Path,
    positions,
    normals,
    indices,
    base_color,
    metallic: float = 0.15,
    roughness: float = 0.30,
    emissive=(0.0, 0.0, 0.0),
    alpha_mode: str = "OPAQUE",
):
    pos_bytes = b"".join(struct.pack("<3f", *p) for p in positions)
    norm_bytes = b"".join(struct.pack("<3f", *n) for n in normals)
    idx_bytes = b"".join(struct.pack("<H", idx) for idx in indices)
    if len(idx_bytes) % 4 != 0:
        idx_bytes += b"\x00" * (4 - (len(idx_bytes) % 4))

    pos_offset = 0
    norm_offset = len(pos_bytes)
    idx_offset = norm_offset + len(norm_bytes)
    bin_blob = pos_bytes + norm_bytes + idx_bytes

    min_pos = [min(p[k] for p in positions) for k in range(3)]
    max_pos = [max(p[k] for p in positions) for k in range(3)]

    material = {
        "pbrMetallicRoughness": {
            "baseColorFactor": list(base_color),
            "metallicFactor": metallic,
            "roughnessFactor": roughness,
        },
        "emissiveFactor": list(emissive),
        "alphaMode": alpha_mode,
        "doubleSided": False,
    }

    gltf = {
        "asset": {"version": "2.0", "generator": "AirJuggleXR Asset Generator"},
        "scene": 0,
        "scenes": [{"nodes": [0]}],
        "nodes": [{"mesh": 0, "name": output_path.stem}],
        "materials": [material],
        "meshes": [
            {
                "name": output_path.stem,
                "primitives": [
                    {
                        "attributes": {"POSITION": 0, "NORMAL": 1},
                        "indices": 2,
                        "material": 0,
                    }
                ],
            }
        ],
        "buffers": [{"byteLength": len(bin_blob)}],
        "bufferViews": [
            {"buffer": 0, "byteOffset": pos_offset, "byteLength": len(pos_bytes), "target": 34962},
            {"buffer": 0, "byteOffset": norm_offset, "byteLength": len(norm_bytes), "target": 34962},
            {"buffer": 0, "byteOffset": idx_offset, "byteLength": len(indices) * 2, "target": 34963},
        ],
        "accessors": [
            {
                "bufferView": 0,
                "componentType": 5126,
                "count": len(positions),
                "type": "VEC3",
                "min": min_pos,
                "max": max_pos,
            },
            {
                "bufferView": 1,
                "componentType": 5126,
                "count": len(normals),
                "type": "VEC3",
            },
            {
                "bufferView": 2,
                "componentType": 5123,
                "count": len(indices),
                "type": "SCALAR",
            },
        ],
    }

    json_bytes = json.dumps(gltf, separators=(",", ":")).encode("utf-8")
    if len(json_bytes) % 4 != 0:
        json_bytes += b" " * (4 - (len(json_bytes) % 4))

    total_length = 12 + 8 + len(json_bytes) + 8 + len(bin_blob)
    header = struct.pack("<4sII", b"glTF", 2, total_length)
    json_chunk = struct.pack("<II", len(json_bytes), 0x4E4F534A) + json_bytes
    bin_chunk = struct.pack("<II", len(bin_blob), 0x004E4942) + bin_blob

    output_path.parent.mkdir(parents=True, exist_ok=True)
    output_path.write_bytes(header + json_chunk + bin_chunk)


def write_mono_wav(output_path: Path, sample_rate: int, duration_sec: float, sample_fn):
    output_path.parent.mkdir(parents=True, exist_ok=True)
    total_samples = int(sample_rate * duration_sec)
    frames = bytearray()
    for i in range(total_samples):
        t = i / sample_rate
        val = max(-1.0, min(1.0, sample_fn(t)))
        frames.extend(struct.pack("<h", int(val * 32767)))

    with wave.open(str(output_path), "wb") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(sample_rate)
        wf.writeframes(bytes(frames))


def generate_all():
    MODELS_DIR.mkdir(parents=True, exist_ok=True)
    SOUNDS_DIR.mkdir(parents=True, exist_ok=True)

    # 1. Stage juggling balls (76 mm diameter -> 0.038 m radius)
    ball_pos, ball_norm, ball_idx = build_uv_sphere(radius=0.038, stacks=18, slices=24)
    balls = [
        ("ball_coral.glb", (1.00, 0.37, 0.36, 1.0), (0.36, 0.10, 0.10)),
        ("ball_cyan.glb", (0.00, 0.90, 1.00, 1.0), (0.00, 0.30, 0.38)),
        ("ball_gold.glb", (1.00, 0.80, 0.16, 1.0), (0.36, 0.24, 0.04)),
        ("ball_violet.glb", (0.75, 0.52, 0.99, 1.0), (0.26, 0.14, 0.38)),
    ]
    for filename, color, emissive in balls:
        write_glb(
            MODELS_DIR / filename,
            ball_pos,
            ball_norm,
            ball_idx,
            base_color=color,
            metallic=0.16,
            roughness=0.28,
            emissive=emissive,
        )

    # 2. Glowing Left & Right hand target rings
    ring_pos, ring_norm, ring_idx = build_torus(major_r=0.056, minor_r=0.009, major_seg=32, minor_seg=14)
    write_glb(
        MODELS_DIR / "hand_ring_left.glb",
        ring_pos,
        ring_norm,
        ring_idx,
        base_color=(0.00, 0.92, 1.00, 0.92),
        metallic=0.10,
        roughness=0.20,
        emissive=(0.00, 0.62, 0.72),
        alpha_mode="BLEND",
    )
    write_glb(
        MODELS_DIR / "hand_ring_right.glb",
        ring_pos,
        ring_norm,
        ring_idx,
        base_color=(1.00, 0.68, 0.14, 0.92),
        metallic=0.10,
        roughness=0.20,
        emissive=(0.70, 0.42, 0.06),
        alpha_mode="BLEND",
    )

    # 3. Trajectory guide beads (regular + highlight throw)
    bead_pos, bead_norm, bead_idx = build_uv_sphere(radius=0.010, stacks=10, slices=14)
    write_glb(
        MODELS_DIR / "arc_marker.glb",
        bead_pos,
        bead_norm,
        bead_idx,
        base_color=(0.75, 0.95, 1.00, 0.55),
        metallic=0.0,
        roughness=0.35,
        emissive=(0.45, 0.72, 0.85),
        alpha_mode="BLEND",
    )
    hl_pos, hl_norm, hl_idx = build_uv_sphere(radius=0.013, stacks=10, slices=14)
    write_glb(
        MODELS_DIR / "arc_marker_highlight.glb",
        hl_pos,
        hl_norm,
        hl_idx,
        base_color=(1.00, 0.84, 0.25, 0.80),
        metallic=0.05,
        roughness=0.25,
        emissive=(0.78, 0.56, 0.10),
        alpha_mode="BLEND",
    )

    # 4. Crisp mono PCM audio rhythm cues for SpatialSoundPool
    sr = 44100
    write_mono_wav(
        SOUNDS_DIR / "throw_left.wav",
        sr,
        0.095,
        lambda t: (
            0.70 * math.sin(2.0 * math.pi * 440.0 * t)
            + 0.22 * math.sin(2.0 * math.pi * 880.0 * t)
        )
        * math.exp(-34.0 * t)
        * min(1.0, t / 0.003),
    )
    write_mono_wav(
        SOUNDS_DIR / "throw_right.wav",
        sr,
        0.095,
        lambda t: (
            0.70 * math.sin(2.0 * math.pi * 587.33 * t)
            + 0.22 * math.sin(2.0 * math.pi * 1174.66 * t)
        )
        * math.exp(-34.0 * t)
        * min(1.0, t / 0.003),
    )
    write_mono_wav(
        SOUNDS_DIR / "catch_soft.wav",
        sr,
        0.055,
        lambda t: (
            0.48 * math.sin(2.0 * math.pi * 240.0 * t)
            + 0.18 * math.sin(2.0 * math.pi * 360.0 * t)
        )
        * math.exp(-58.0 * t)
        * min(1.0, t / 0.002),
    )
    write_mono_wav(
        SOUNDS_DIR / "accent_beat.wav",
        sr,
        0.150,
        lambda t: (
            0.55 * math.sin(2.0 * math.pi * 880.0 * t)
            + 0.35 * math.sin(2.0 * math.pi * 1318.51 * t)
        )
        * math.exp(-22.0 * t)
        * min(1.0, t / 0.003),
    )

    print("Generated 3D models in", MODELS_DIR)
    for f in sorted(MODELS_DIR.iterdir()):
        print(f"  {f.name}: {f.stat().st_size} bytes")
    print("Generated audio cues in", SOUNDS_DIR)
    for f in sorted(SOUNDS_DIR.iterdir()):
        print(f"  {f.name}: {f.stat().st_size} bytes")


if __name__ == "__main__":
    generate_all()
