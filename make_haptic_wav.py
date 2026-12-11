import wave, struct, math

with wave.open("app/src/main/res/raw/test.wav", "rb") as w:
    channels = w.getnchannels()
    width = w.getsampwidth()
    rate = w.getframerate()
    frames = w.readframes(w.getnframes())

assert width == 2, "Please use a 16-bit PCM WAV file"
samples = struct.unpack(f"<{len(frames)//2}h", frames)

out_samples = []
lp = 0.0
alpha = 0.045  # Smooth low-pass filter for rich LRA response

for i in range(0, len(samples), channels):
    left = samples[i]
    right = samples[i + 1] if channels > 1 else left
    mono = (left + right) * 0.5
    lp = lp + alpha * (mono - lp)
    # Boost and clamp haptic channel
    haptic = int(max(-32767, min(32767, lp * 2.2)))
    out_samples.extend([left, right, haptic])

with wave.open("app/src/main/res/raw/haptic_test.wav", "wb") as out:
    out.setnchannels(3)
    out.setsampwidth(2)
    out.setframerate(rate)
    out.writeframes(struct.pack(f"<{len(out_samples)}h", *out_samples))

print(f"Created 3-channel haptic_test.wav at {rate} Hz")
