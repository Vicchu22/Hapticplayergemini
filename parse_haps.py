import json, math

with open("song.haps", "r", encoding="utf-8") as f:
    data = json.load(f)

vib = data["vibration"]
duration = 0.0
for m in vib.get("melodies", []):
    for n in m.get("notes", []):
        duration = max(duration, n.get("position", 0.0) + n.get("length", 0.0))
for t in vib.get("transients", []):
    duration = max(duration, t.get("position", 0.0) + 0.1)

total_frames = int(math.ceil(duration * 100)) + 10  # 10ms per frame
melody_env = [0.0] * total_frames

def eval_keyframes(keyframes, t):
    if not keyframes:
        return 0.0
    if t <= keyframes[0]["position"]:
        return keyframes[0]["value"]
    if t >= keyframes[-1]["position"]:
        return keyframes[-1]["value"]
    lo, hi = 0, len(keyframes) - 1
    while lo + 1 < hi:
        mid = (lo + hi) // 2
        if keyframes[mid]["position"] <= t:
            lo = mid
        else:
            hi = mid
    k0, k1 = keyframes[lo], keyframes[hi]
    dt = k1["position"] - k0["position"]
    if dt <= 1e-9:
        return k0["value"]
    frac = (t - k0["position"]) / dt
    return k0["value"] + frac * (k1["value"] - k0["value"])

# 1. Render continuous melody texture (modulating pitch + amplitude)
for m in vib.get("melodies", []):
    if m.get("mute"):
        continue
    m_gain = m.get("gain", 1.0)
    for n in m.get("notes", []):
        start = n.get("position", 0.0)
        length = n.get("length", 0.0)
        n_gain = n.get("m_gain", 1.0) * m_gain
        amp_kf = n.get("amplitude", {}).get("keyframes", [])
        pitch_kf = n.get("pitch", {}).get("keyframes", [])
        f_start = max(0, int(start * 100))
        f_end = min(total_frames, int((start + length) * 100))
        for idx in range(f_start, f_end):
            t = idx * 0.01
            a = eval_keyframes(amp_kf, t)
            p = eval_keyframes(pitch_kf, t)
            # Combine amplitude and pitch movement for tactile expression
            energy = max(a, p * 0.55) * n_gain
            melody_env[idx] = max(melody_env[idx], energy)

max_m = max(melody_env) if melody_env else 1.0
if max_m <= 1e-9:
    max_m = 1.0

amps = bytearray(total_frames)
for i in range(total_frames):
    # Scale continuous texture to 0..155 so transients still pop cleanly on top
    val = int((melody_env[i] / max_m) * 155)
    amps[i] = val if val >= 15 else 0

# 2. Overlay crisp Haptic Composer transients (kicks / beats)
for tr in vib.get("transients", []):
    pos = tr.get("position", 0.0)
    amp = tr.get("amplitude", 0.5)
    idx = int(round(pos * 100))
    peak = int(min(255, max(90, amp * 255)))
    # 20ms sharp punch (2 frames)
    for offset, scale in [(0, 1.0), (1, 0.7)]:
        if 0 <= idx + offset < total_frames:
            amps[idx + offset] = max(amps[idx + offset], int(peak * scale))

with open("app/src/main/res/raw/haptic_curve.bin", "wb") as out:
    out.write(amps)

print(f"Compiled {len(amps)} frames ({duration:.1f}s) with {len(vib.get('transients', []))} transients!")
