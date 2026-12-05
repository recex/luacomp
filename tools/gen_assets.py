"""Gera texturas, modelos 3D e blockstates do mod. Rode da raiz do projeto: python3 tools/gen_assets.py"""
import json, math, os, random, struct, zlib

RES = "src/main/resources/"
TEX = RES + "assets/luacomp/textures/block/"
ITEX = RES + "assets/luacomp/textures/item/"
MOD = RES + "assets/luacomp/models/block/"
IMOD = RES + "assets/luacomp/models/item/"
BST = RES + "assets/luacomp/blockstates/"
for d in (TEX, ITEX, MOD, IMOD, BST):
    os.makedirs(d, exist_ok=True)

# ------------------------------------------------------------------ imagem
def clamp(v): return max(0, min(255, int(round(v))))
def mul(c, f): return (clamp(c[0]*f), clamp(c[1]*f), clamp(c[2]*f))
def mix(a, b, t): return tuple(clamp(a[i]*(1-t) + b[i]*t) for i in range(3))

class Img:
    def __init__(self, w=16, h=16, fill=(0, 0, 0, 0)):
        self.w, self.h = w, h
        self.px = [[tuple(fill) if len(fill) == 4 else (*fill, 255) for _ in range(w)] for _ in range(h)]
    def set(self, x, y, c):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.px[y][x] = c if len(c) == 4 else (*c, 255)
    def get(self, x, y): return self.px[y][x]
    def rect(self, x0, y0, x1, y1, c):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1): self.set(x, y, c)
    def shade(self, x, y, f):
        if 0 <= x < self.w and 0 <= y < self.h:
            p = self.px[y][x]; self.px[y][x] = (*mul(p, f), p[3])
    def save(self, path):
        raw = b"".join(b"\x00" + b"".join(bytes(self.px[y][x]) for x in range(self.w)) for y in range(self.h))
        def chunk(t, d):
            c = struct.pack(">I", len(d)) + t + d
            return c + struct.pack(">I", zlib.crc32(t + d) & 0xffffffff)
        open(path, "wb").write(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", self.w, self.h, 8, 6, 0, 0, 0))
                               + chunk(b"IDAT", zlib.compress(raw)) + chunk(b"IEND", b""))

def metal(seed, base=(112, 118, 128), noise=6, brushed=False):
    r = random.Random(seed); img = Img(fill=(0, 0, 0))
    streak = [r.randint(-5, 5) for _ in range(16)]
    for y in range(16):
        for x in range(16):
            n = r.randint(-noise, noise) + (streak[x] if brushed else 0)
            g = 1.06 - y / 16 * 0.14
            img.set(x, y, tuple(clamp(base[i] * g + n) for i in range(3)))
    return img

def bevel(img, amt=0.22):
    for x in range(img.w):
        img.shade(x, 0, 1 + amt); img.shade(x, img.h - 1, 1 - amt * 1.2)
    for y in range(img.h):
        img.shade(0, y, 1 + amt * 0.6); img.shade(img.w - 1, y, 1 - amt * 0.9)

def rivets(img, m=2):
    for x, y in ((m, m), (img.w - 1 - m, m), (m, img.h - 1 - m), (img.w - 1 - m, img.h - 1 - m)):
        img.set(x, y, (58, 60, 68)); img.set(x - 1, y - 1, (176, 180, 190))

def radial(img, cx, cy, fn):
    for y in range(img.h):
        for x in range(img.w):
            c = fn(math.hypot(x + 0.5 - cx, y + 0.5 - cy), x, y)
            if c: img.set(x, y, c)

PAL = [0xF0F0F0, 0xF2B233, 0xE57FD8, 0x99B2F2, 0xDEDE6C, 0x7FCC19, 0xF2B2CC, 0x4C4C4C,
       0x999999, 0x4C99B2, 0xB266E5, 0x3366CC, 0x7F664C, 0x57A64E, 0xCC4C4C, 0x111111]
def rgb(i): return ((PAL[i] >> 16) & 255, (PAL[i] >> 8) & 255, PAL[i] & 255)

# ------------------------------------------------------------------ texturas: computador
def vent_slits(img, ys, x0=3, x1=12):
    for y in ys:
        for x in range(x0, x1 + 1):
            img.set(x, y, (46, 50, 58)); img.shade(x, y + 1, 1.12)

t = metal(1, (112, 118, 128)); vent_slits(t, (3, 5, 7)); rivets(t); bevel(t)
t.rect(4, 11, 11, 12, (96, 102, 112)); t.save(TEX + "computer_side.png")

t = metal(2, (128, 134, 144), brushed=True)
for i in range(16): t.shade(8, i, 0.82); t.shade(i, 8, 0.82)
rivets(t); bevel(t); t.save(TEX + "computer_top.png")

def computer_front(on):
    t = metal(3, (98, 104, 114)); 
    t.rect(1, 1, 14, 9, (38, 40, 48))                      # moldura da tela
    screen = (6, 8, 10) if on else (16, 20, 26)
    t.rect(2, 2, 13, 8, screen)
    if on:
        for x in range(2, 14): t.set(x, 2, (30, 90, 190))   # brilho superior
        for (x, y) in ((3, 3), (4, 4), (3, 5), (6, 5), (7, 5), (8, 5), (3, 7), (4, 7)):
            t.set(x, y, (90, 255, 110))
        for y in range(2, 9):
            if y % 2 == 0: 
                for x in range(2, 14):
                    p = t.get(x, y); t.set(x, y, (*mul(p, 0.82), 255))
    else:
        for i in range(0, 12, 3):
            t.set(3 + i, 3 + (i // 3), (46, 54, 66))        # reflexo
    for i, x in enumerate(range(3, 13)):                    # teclado
        t.set(x, 11, (178, 184, 194) if i % 2 == 0 else (128, 134, 144))
        t.set(x, 12, (150, 156, 166) if i % 2 == 0 else (106, 112, 122))
    t.set(13, 14, (80, 240, 100) if on else (120, 30, 30))   # LED
    t.set(12, 14, (60, 62, 70))
    rivets(t, 1); bevel(t); return t
computer_front(False).save(TEX + "computer_front_off.png")
computer_front(True).save(TEX + "computer_front_on.png")

# monitor
t = Img(fill=(40, 42, 50)); r = random.Random(4)
for y in range(16):
    for x in range(16):
        n = r.randint(-3, 3); t.set(x, y, (clamp(42 + n), clamp(44 + n), clamp(52 + n)))
for y in range(2, 14):
    for x in range(2, 14):
        g = 8 + (y - 2) * 0.8
        t.set(x, y, (clamp(8 + (x + y) % 2), clamp(10 + g * 0.3), clamp(14 + g * 0.5)))
for i in range(0, 8): t.set(3 + i, 3 + i // 2 * 1, (26 + i * 2, 34 + i * 2, 46 + i * 3)) if i < 6 else None
t.set(13, 14, (80, 240, 100)); bevel(t, 0.18); t.save(TEX + "monitor_front.png")

# ------------------------------------------------------------------ turtle
t = metal(5, (52, 120, 106)); t.rect(3, 4, 5, 6, (22, 30, 28)); t.rect(10, 4, 12, 6, (22, 30, 28))
t.rect(4, 5, 4, 5, (210, 255, 130)); t.rect(11, 5, 11, 5, (210, 255, 130)); t.set(5, 5, (120, 190, 80)); t.set(12, 5, (120, 190, 80))
for x in range(4, 12): t.set(x, 10, (22, 30, 28)); t.set(x, 12, (22, 30, 28))
rivets(t); bevel(t); t.save(TEX + "turtle_front.png")

t = metal(6, (46, 108, 94))
for y in range(11, 14):
    for x in range(1, 15): t.set(x, y, (232, 190, 40) if ((x + y) // 2) % 2 == 0 else (30, 30, 34))
for x in range(16): t.shade(x, 8, 0.8)
rivets(t); bevel(t); t.save(TEX + "turtle_side.png")

t = metal(7, (58, 128, 112), brushed=True)
radial(t, 8, 8, lambda d, x, y: (30, 44, 40) if 3.2 <= d < 4.2 else ((200, 210, 215) if d < 1.2 else None))
rivets(t); bevel(t); t.save(TEX + "turtle_top.png")

t = Img(fill=(36, 38, 44)); r = random.Random(8)
for y in range(16):
    for x in range(16):
        base = 46 if x % 4 else 24
        t.set(x, y, (clamp(base + r.randint(-3, 3)),) * 3)
bevel(t, 0.15); t.save(TEX + "turtle_tread.png")

# ------------------------------------------------------------------ leitor de disquete
t = metal(9, (104, 110, 120)); t.rect(2, 6, 13, 7, (8, 8, 10)); t.rect(2, 8, 13, 8, (150, 156, 166))
t.rect(11, 11, 13, 12, (150, 156, 166)); t.set(11, 11, (190, 196, 206)); t.set(3, 11, (80, 240, 100)); t.set(4, 11, (60, 170, 80))
for x in range(3, 8): t.set(x, 3, (58, 62, 72))
rivets(t, 1); bevel(t); t.save(TEX + "disk_drive_front.png")

# ------------------------------------------------------------------ câmera (peças do modelo 3D)
t = metal(10, (60, 64, 74), noise=4)
for y in (4, 6, 8): 
    for x in range(3, 13): t.set(x, y, (28, 30, 36)); t.shade(x, y + 1, 1.2)
t.rect(4, 11, 8, 12, (150, 156, 166)); t.rect(5, 12, 7, 12, (90, 96, 106)); t.set(11, 12, (230, 60, 50))
rivets(t); bevel(t); t.save(TEX + "camera_body.png")

def lens_fn(d, x, y):
    if d < 1.6: return (240, 250, 255) if (x, y) == (7, 7) else (36, 80, 200)
    if d < 3.2: return mix((20, 40, 120), (8, 10, 24), (d - 1.6) / 1.6)
    if d < 4.2: return (8, 10, 18)
    if d < 5.4: return (178, 184, 196) if int(d * 2) % 2 == 0 else (120, 126, 138)
    if d < 6.6: return (54, 58, 68)
    return (30, 32, 38)
t = Img(fill=(30, 32, 38)); radial(t, 8, 8, lens_fn)
t.set(6, 6, (190, 220, 255)); t.set(9, 9, (80, 120, 230)); t.save(TEX + "camera_lens.png")

t = metal(11, (150, 156, 166), noise=4, brushed=True); bevel(t, 0.2); t.save(TEX + "camera_mount.png")

t = Img(fill=(120, 20, 20))
radial(t, 8, 8, lambda d, x, y: (255, 90, 80) if d < 3 else ((230, 40, 40) if d < 6 else (150, 24, 24)))
t.save(TEX + "camera_led.png")

# ------------------------------------------------------------------ sensor
t = metal(12, (64, 104, 92)); vent_slits(t, (4, 6), 3, 12); t.rect(3, 10, 12, 12, (40, 64, 56)); rivets(t); bevel(t)
t.save(TEX + "sensor_body.png")
t = metal(13, (170, 178, 190), brushed=True)
radial(t, 8, 8, lambda d, x, y: (70, 76, 88) if int(d) % 3 == 2 else ((40, 220, 130) if d < 1.2 else None)); bevel(t)
t.save(TEX + "sensor_dish.png")
t = Img(fill=(30, 140, 90))
radial(t, 8, 8, lambda d, x, y: mix((200, 255, 220), (20, 120, 80), min(1, d / 9)))
t.save(TEX + "sensor_core.png")

# ------------------------------------------------------------------ alto-falante
def cone_fn(d, x, y):
    if d < 1.6: return (160, 164, 174)
    if d < 3.6: return (30, 32, 38)
    if d < 4.6: return (92, 96, 106)
    if d < 6.2: return (36, 38, 44)
    if d < 7.4: return (118, 124, 134)
    return None
t = metal(14, (74, 78, 88), noise=3); radial(t, 8, 8, cone_fn); rivets(t, 1); bevel(t, 0.15)
t.save(TEX + "speaker_cone.png")
t = metal(15, (86, 90, 100), brushed=True); bevel(t); t.set(8, 8, (200, 204, 214)); t.save(TEX + "speaker_top.png")
t = metal(16, (58, 62, 72), noise=3); rivets(t); bevel(t); t.save(TEX + "speaker_body.png")

# ------------------------------------------------------------------ impressora
t = metal(17, (108, 114, 124)); t.rect(3, 8, 12, 9, (10, 10, 12))
t.rect(4, 10, 11, 14, (244, 244, 238))
for y in (11, 13):
    for x in range(5, 10): t.set(x, y, (120, 124, 136))
t.rect(10, 2, 13, 4, (22, 40, 28)); t.set(11, 3, (90, 255, 120)); t.set(12, 3, (60, 200, 90)); t.set(3, 3, (230, 120, 50)); t.set(4, 3, (150, 70, 30))
rivets(t, 1); bevel(t); t.save(TEX + "printer_front.png")
t = metal(18, (104, 110, 120)); vent_slits(t, (4, 6, 8)); rivets(t); bevel(t); t.save(TEX + "printer_side.png")
t = metal(19, (120, 126, 136), brushed=True); t.rect(3, 3, 12, 12, (96, 102, 112)); bevel(t); t.save(TEX + "printer_top.png")
t = Img(fill=(244, 244, 238)); r = random.Random(20)
for y in range(2, 15, 2):
    for x in range(2, 14):
        if r.random() < 0.7: t.set(x, y, (96, 100, 112))
t.save(TEX + "printer_paper.png")

# ------------------------------------------------------------------ modems e cabo
t = metal(21, (140, 146, 156), brushed=True); rivets(t); bevel(t); t.save(TEX + "modem_plate.png")
t = metal(22, (140, 146, 156), brushed=True)
radial(t, 8, 8, lambda d, x, y: (40, 120, 255) if d < 2 else ((30, 34, 44) if d < 3.6 else None)); rivets(t); bevel(t)
t.save(TEX + "modem_wireless_top.png")
t = metal(23, (140, 146, 156), brushed=True)
radial(t, 8, 8, lambda d, x, y: (255, 160, 50) if d < 2 else ((30, 34, 44) if d < 3.6 else None)); rivets(t); bevel(t)
t.save(TEX + "modem_wired_top.png")
t = Img(fill=(24, 26, 32)); t.rect(4, 4, 11, 11, (255, 170, 60))
for x in (5, 7, 9): t.rect(x, 5, x, 10, (60, 40, 20))
t.save(TEX + "modem_port.png")
t = Img(fill=(48, 50, 58)); r = random.Random(24)
for y in range(16):
    for x in range(16): 
        n = r.randint(-3, 3); t.set(x, y, (clamp(52 + n), clamp(54 + n), clamp(62 + n)))
for y in range(16): 
    t.set(7, y, (232, 190, 40)); t.set(8, y, (200, 160, 30))
t.save(TEX + "cable.png")

# ------------------------------------------------------------------ lâmpadas (16 cores, acesa e apagada)
for i in range(16):
    c = rgb(i)
    for on in (True, False):
        t = Img(fill=(0, 0, 0))
        for y in range(16):
            for x in range(16):
                d = math.hypot(x + 0.5 - 8, y + 0.5 - 8) / 11.3
                col = mix(mix(c, (255, 255, 255), 0.55), c, min(1, d * 1.5)) if on else mul(mix(c, (90, 90, 96), 0.4), 0.42 + 0.1 * (1 - d))
                if on: col = mul(col, 1.0 - 0.18 * d)
                t.set(x, y, col)
        frame = mul(c, 0.5 if on else 0.28)
        for k in range(16):
            for (x, y) in ((k, 0), (k, 15), (0, k), (15, k)): t.set(x, y, frame)
            for (x, y) in ((k, 1), (1, k)): t.shade(x, y, 1.1)
        for k in (7, 8):
            for j in range(1, 15): t.shade(k, j, 0.88); t.shade(j, k, 0.88)
        t.save(TEX + f"lamp_{i}{'' if on else '_off'}.png")

# ------------------------------------------------------------------ itens
t = Img()
for y in range(1, 15):
    for x in range(1, 15): t.set(x, y, (40, 56, 128) if (x + y) % 9 else (46, 64, 142))
t.set(14, 1, (0, 0, 0, 0)); t.set(14, 2, (0, 0, 0, 0)); t.set(13, 1, (0, 0, 0, 0))
t.rect(4, 1, 11, 5, (204, 208, 218)); t.rect(8, 2, 9, 4, (30, 34, 44))
t.rect(3, 8, 12, 14, (240, 240, 232))
for y in (10, 12): t.rect(4, y, 10, y, (110, 120, 150))
t.rect(2, 14, 13, 14, (26, 36, 96)); t.save(ITEX + "disk.png")
t = Img()
for y in range(1, 15):
    for x in range(3, 13): t.set(x, y, (242, 242, 234))
t.set(12, 1, (0, 0, 0, 0)); t.set(12, 2, (200, 200, 190)); t.set(11, 2, (200, 200, 190))
for y in range(4, 13, 2): t.rect(5, y, 10 if y % 4 else 8, y, (70, 74, 88))
t.save(ITEX + "printout.png")

# ------------------------------------------------------------------ modelos 3D
FACES = ("north", "south", "east", "west", "up", "down")
def uv(face, f, t):
    x0, y0, z0 = f; x1, y1, z1 = t
    if face in ("north", "south"): return [x0, 16 - y1, x1, 16 - y0]
    if face in ("east", "west"): return [z0, 16 - y1, z1, 16 - y0]
    return [x0, z0, x1, z1]
def box(f, t, tex, custom_uv=None):
    m = tex if isinstance(tex, dict) else {k: tex for k in FACES}
    faces = {}
    for k in FACES:
        if k in m:
            faces[k] = {"uv": (custom_uv or {}).get(k, uv(k, f, t)), "texture": m[k]}
    return {"from": f, "to": t, "faces": faces}

def wjson(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    json.dump(obj, open(path, "w", encoding="utf-8"), indent=2, ensure_ascii=False)

def model(name, textures, elements):
    t = dict(textures); t.setdefault("particle", list(textures.values())[0])
    wjson(MOD + name + ".json", {"parent": "minecraft:block/block", "textures": t, "elements": elements})

def cardinal(name, with_on=False, rot_extra=0):
    v = {}
    for facing, rot in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        for on in (("false", "true") if with_on else (None,)):
            key = f"facing={facing}" + (f",on={on}" if on else "")
            m = {"model": f"luacomp:block/{name if not (with_on and on == 'true' and name == 'computer') else 'computer_on'}"}
            if name == "computer" and on == "false": m = {"model": "luacomp:block/computer_off"}
            y = (rot + rot_extra) % 360
            if y: m["y"] = y
            v[key] = m
    wjson(BST + name + ".json", {"variants": v})

def item_model(name, parent=None):
    wjson(IMOD + name + ".json", {"parent": parent or f"luacomp:block/{name}"})

def orientable(name, front, side="luacomp:block/computer_side", top="luacomp:block/computer_top", with_on=False):
    wjson(MOD + name + ".json", {"parent": "minecraft:block/orientable", "textures": {"top": top, "front": front, "side": side}})

# computador e monitor, leitor: cubos com textura nova
orientable("computer_off", "luacomp:block/computer_front_off")
orientable("computer_on", "luacomp:block/computer_front_on")
cardinal("computer", with_on=True); item_model("computer", "luacomp:block/computer_off")
orientable("monitor", "luacomp:block/monitor_front"); cardinal("monitor"); item_model("monitor")
orientable("disk_drive", "luacomp:block/disk_drive_front"); cardinal("disk_drive"); item_model("disk_drive")

# CÂMERA: suporte + haste + corpo + lente com aro + LED
model("camera", {"body": "luacomp:block/camera_body", "lens": "luacomp:block/camera_lens",
                  "mount": "luacomp:block/camera_mount", "led": "luacomp:block/camera_led"}, [
    box([4.5, 0, 4.5], [11.5, 1.5, 11.5], "#mount"),
    box([7, 1.5, 7], [9, 5, 9], "#mount"),
    box([6, 5, 6], [10, 6.5, 10], "#mount"),
    box([3.5, 6.5, 2.5], [12.5, 12.5, 13.5], "#body"),
    box([5, 7.5, 0.5], [11, 11.5, 2.5], {"north": "#lens", "south": "#mount", "east": "#mount", "west": "#mount", "up": "#mount", "down": "#mount"},
        {"north": [0, 0, 16, 16]}),
    box([4.5, 7, 0], [11.5, 12, 0.5], {"north": "#mount", "up": "#mount", "down": "#mount", "east": "#mount", "west": "#mount"}),
    box([10.5, 12.5, 11], [11.8, 13.3, 12.3], "#led"),
    box([4, 12.5, 4], [6, 13.5, 6], "#mount"),
])
cardinal("camera"); item_model("camera")

# SENSOR: base + mastro + prato + núcleo brilhante
model("sensor", {"body": "luacomp:block/sensor_body", "dish": "luacomp:block/sensor_dish", "core": "luacomp:block/sensor_core"}, [
    box([3, 0, 3], [13, 4, 13], "#body"),
    box([7, 4, 7], [9, 9, 9], "#body"),
    box([2.5, 9, 2.5], [13.5, 10.5, 13.5], {"up": "#dish", "down": "#body", "north": "#body", "south": "#body", "east": "#body", "west": "#body"}),
    box([6, 10.5, 6], [10, 14.5, 10], "#core"),
    box([3, 10.5, 3], [4.2, 13, 4.2], "#body"), box([11.8, 10.5, 11.8], [13, 13, 13], "#body"),
])
wjson(BST + "sensor.json", {"variants": {"": {"model": "luacomp:block/sensor"}}}); item_model("sensor")

# ALTO-FALANTE: caixa com cone nas laterais
model("speaker", {"cone": "luacomp:block/speaker_cone", "top": "luacomp:block/speaker_top", "body": "luacomp:block/speaker_body"}, [
    box([0.5, 0, 0.5], [15.5, 2, 15.5], "#body"),
    box([2, 2, 2], [14, 14, 14], {"north": "#cone", "south": "#cone", "east": "#cone", "west": "#cone", "up": "#top", "down": "#body"}),
    box([1, 14, 1], [15, 15, 15], "#top"),
])
wjson(BST + "speaker.json", {"variants": {"": {"model": "luacomp:block/speaker"}}}); item_model("speaker")

# IMPRESSORA: corpo + bandeja de papel + folha saindo na frente
model("printer", {"front": "luacomp:block/printer_front", "side": "luacomp:block/printer_side", "top": "luacomp:block/printer_top",
                  "paper": "luacomp:block/printer_paper"}, [
    box([1, 0, 2], [15, 10, 15], {"north": "#front", "south": "#side", "east": "#side", "west": "#side", "up": "#top", "down": "#side"}),
    box([3, 10, 8], [13, 11, 15], "#paper"),
    box([4, 10, 6.5], [12, 15, 7.5], "#paper"),
    box([3.5, 1.5, 0], [12.5, 2, 2], "#paper"),
])
cardinal("printer"); item_model("printer")

# TURTLE: corpo, esteiras, antena
model("turtle", {"front": "luacomp:block/turtle_front", "side": "luacomp:block/turtle_side", "top": "luacomp:block/turtle_top",
                 "tread": "luacomp:block/turtle_tread"}, [
    box([2.5, 2, 2.5], [13.5, 13, 13.5], {"north": "#front", "south": "#side", "east": "#side", "west": "#side", "up": "#top", "down": "#top"}),
    box([0, 0, 1.5], [2.5, 5, 14.5], "#tread"),
    box([13.5, 0, 1.5], [16, 5, 14.5], "#tread"),
    box([7.5, 13, 7.5], [8.5, 15.5, 8.5], "#top"),
    box([6, 5, 0.5], [10, 8, 2.5], "#top"),
])
cardinal("turtle", with_on=True); item_model("turtle")

# MODEMS: placa + antena / porta (base voltada para baixo; o blockstate gira)
model("wireless_modem", {"plate": "luacomp:block/modem_plate", "top": "luacomp:block/modem_wireless_top"}, [
    box([1, 0, 1], [15, 3, 15], {"up": "#top", "down": "#plate", "north": "#plate", "south": "#plate", "east": "#plate", "west": "#plate"}),
    box([7.25, 3, 7.25], [8.75, 11, 8.75], "#plate"),
    box([6.5, 10.5, 6.5], [9.5, 12, 9.5], "#top"),
])
model("wired_modem", {"plate": "luacomp:block/modem_plate", "top": "luacomp:block/modem_wired_top", "port": "luacomp:block/modem_port"}, [
    box([1, 0, 1], [15, 3, 15], {"up": "#top", "down": "#plate", "north": "#plate", "south": "#plate", "east": "#plate", "west": "#plate"}),
    box([4.5, 3, 4.5], [11.5, 6, 11.5], {"up": "#port", "down": "#plate", "north": "#plate", "south": "#plate", "east": "#plate", "west": "#plate"}),
])
rot = {"down": {}, "up": {"x": 180}, "south": {"x": 90}, "west": {"x": 90, "y": 90}, "north": {"x": 90, "y": 180}, "east": {"x": 90, "y": 270}}
for name in ("wireless_modem", "wired_modem"):
    v = {}
    for facing, r in rot.items():
        m = {"model": f"luacomp:block/{name}"}; m.update(r); v[f"facing={facing}"] = m
    wjson(BST + name + ".json", {"variants": v}); item_model(name)

# CABO
cube = lambda f, t: box(f, t, "#tex")
model("cable_core", {"tex": "luacomp:block/cable"}, [cube([5, 5, 5], [11, 11, 11])])
model("cable_arm", {"tex": "luacomp:block/cable"}, [cube([5.5, 5.5, 0], [10.5, 10.5, 5]), box([5, 5, 0], [11, 11, 1.5], "#tex")])
model("cable_inventory", {"tex": "luacomp:block/cable"}, [cube([5, 5, 0], [11, 11, 16])])
parts = [{"apply": {"model": "luacomp:block/cable_core"}}]
for prop, r in (("north", {}), ("east", {"y": 90}), ("south", {"y": 180}), ("west", {"y": 270}), ("up", {"x": 270}), ("down", {"x": 90})):
    a = {"model": "luacomp:block/cable_arm"}; a.update(r); parts.append({"when": {prop: "true"}, "apply": a})
wjson(BST + "cable.json", {"multipart": parts}); item_model("cable", "luacomp:block/cable_inventory")

# LÂMPADA (16 cores x acesa/apagada)
v = {}
for i in range(16):
    for on in (True, False):
        name = f"lamp_{i}" + ("" if on else "_off")
        wjson(MOD + name + ".json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"luacomp:block/{name}"}})
        v[f"color={i},lit={'true' if on else 'false'}"] = {"model": f"luacomp:block/{name}"}
wjson(BST + "lamp.json", {"variants": v}); item_model("lamp", "luacomp:block/lamp_0")

# CAIXA DE CHAT
t = metal(30, (92, 100, 120)); t.rect(3, 3, 12, 9, (28, 34, 52))
for y, w in ((4, 8), (6, 6), (8, 7)): t.rect(4, y, 3 + w, y, (120, 190, 255))
t.rect(3, 11, 12, 12, (60, 66, 84)); t.set(5, 12, (120, 190, 255)); rivets(t, 1); bevel(t); t.save(TEX + "chat_box_front.png")
orientable("chat_box", "luacomp:block/chat_box_front"); cardinal("chat_box"); item_model("chat_box")

# itens
wjson(IMOD + "disk.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "luacomp:item/disk"}})
wjson(IMOD + "printout.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "luacomp:item/printout"}})
print("assets gerados")
