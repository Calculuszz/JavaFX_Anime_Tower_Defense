"""Generate the original placeholder test assets (a sprite and a click sound)."""
import math, struct, sys, wave, zlib, os

out = sys.argv[1]
os.makedirs(os.path.join(out, "images"), exist_ok=True)
os.makedirs(os.path.join(out, "sounds"), exist_ok=True)

def png(path, w, h, px):
    raw = b"".join(b"\x00" + b"".join(bytes(px(x, y)) for x in range(w)) for y in range(h))
    def chunk(t, d):
        return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d) & 0xffffffff)
    data = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)) \
        + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b"")
    open(path, "wb").write(data)

# 64x64 round "spirit" mascot: teal body, outline, two eyes, blush.
def mascot(x, y):
    cx, cy, r = 31.5, 34, 26
    d = math.hypot(x - cx, (y - cy) * 1.1)
    if d > r + 1.5:
        return (0, 0, 0, 0)
    if d > r - 1.5:
        return (20, 40, 60, 255)
    for ex in (22, 41):
        if math.hypot(x - ex, y - 30) < 4.2:
            return (255, 255, 255, 255) if math.hypot(x - ex - 1, y - 28.5) < 1.6 else (20, 30, 50, 255)
    for bx in (16, 47):
        if math.hypot(x - bx, y - 40) < 3.5:
            return (255, 140, 170, 255)
    if 28 <= x <= 35 and 41 <= y <= 43 and abs(x - 31.5) < 4 - (y - 41):
        return (20, 30, 50, 255)
    shade = max(0, min(1, (y - 10) / 50))
    return (int(90 - 40 * shade), int(220 - 60 * shade), int(200 - 50 * shade), 255)

png(os.path.join(out, "images", "test_sprite.png"), 64, 64, mascot)

# 1280x720 dark gradient background with a faint grid.
def bg(x, y):
    t = y / 720
    g = (x % 64 == 0) or (y % 64 == 0)
    base = (int(25 + 20 * t), int(20 + 15 * t), int(50 + 30 * t))
    return tuple(min(255, c + 12) for c in base) + (255,) if g else base + (255,)

png(os.path.join(out, "images", "menu_background.png"), 1280, 720, bg)

# Short UI click: 80 ms decaying two-tone blip, 44.1 kHz 16-bit mono.
rate, n = 44100, int(44100 * 0.08)
with wave.open(os.path.join(out, "sounds", "ui_click.wav"), "wb") as w:
    w.setnchannels(1); w.setsampwidth(2); w.setframerate(rate)
    frames = bytearray()
    for i in range(n):
        t = i / rate
        f = 880 if t < 0.03 else 1320
        v = math.sin(2 * math.pi * f * t) * math.exp(-t * 40) * 0.5
        frames += struct.pack("<h", int(v * 32767))
    w.writeframes(bytes(frames))
print("ok")
