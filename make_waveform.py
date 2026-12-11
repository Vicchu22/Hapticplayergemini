import wave, struct, math

with wave.open("app/src/main/res/raw/haptic_test.wav", "rb") as w:
    rate = w.getframerate()
    frames = w.readframes(w.getnframes())

samples = struct.unpack(f"<{len(frames)//2}h", frames)

stereo = []
mono = []
for i in range(0, len(samples), 3):
    l, r = samples[i], samples[i+1]
    stereo.extend([l, r])
    mono.append((l + r) * 0.5)

with wave.open("app/src/main/res/raw/song.wav", "wb") as out:
    out.setnchannels(2)
    out.setsampwidth(2)
    out.setframerate(rate)
    out.writeframes(struct.pack(f"<{len(stereo)}h", *stereo))

# Generate 10ms continuous LRA amplitude frames (0-255)
step = int(rate * 0.010)  # 10ms per frame
amps = bytearray()
prev_rms = 0.0
peak_rms = 1.0

# First pass: find song peak for auto-normalization
rms_list = []
for i in range(0, len(mono), step):
    chunk = mono[i:i+step]
    if not chunk:
        break
    rms = math.sqrt(sum(x*x for x in chunk) / len(chunk))
    rms_list.append(rms)
    if rms > peak_rms:
        peak_rms = rms

for rms in rms_list:
    norm = rms / peak_rms
    transient = max(0.0, (rms - prev_rms) / peak_rms) * 2.2
    prev_rms = rms
    # Blend smooth instrument body (norm^0.75) + crisp transient punch
    val = int(min(255, max(0, (math.pow(norm, 0.75) * 210) + (transient * 180))))
    if val < 18:
        val = 0
    amps.append(val)

with open("app/src/main/res/raw/haptic_curve.bin", "wb") as f:
    f.write(amps)

print(f"Generated song.wav and {len(amps)} continuous 10ms haptic frames!")
