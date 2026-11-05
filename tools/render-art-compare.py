"""Offline comparison render: our 0.3.94 art vs the supplied tiger-refined jar.

Nothing here loads Minecraft. Bedrock geometry is projected isometrically and flat-shaded
with the mean colour of its own texture, which is enough to judge silhouette and density.
"""
import json
import os
from PIL import Image, ImageDraw, ImageFont

MINE = os.path.join(os.environ["TEMP"], "sx-mine", "assets", "shengxian")
THEIRS = os.path.join(os.environ["TEMP"], "sx-theirs", "assets", "shengxian")
OUT = r"D:\daima\mcmod\升仙\docs\art"
os.makedirs(OUT, exist_ok=True)

def font(size):
    for p in (r"C:\Windows\Fonts\msyh.ttc", r"C:\Windows\Fonts\msyhbd.ttc", r"C:\Windows\Fonts\simhei.ttf"):
        if os.path.exists(p):
            try:
                return ImageFont.truetype(p, size)
            except Exception:
                pass
    return ImageFont.load_default()

F_TITLE, F_LABEL, F_SMALL = font(26), font(17), font(14)

def mean_color(png_path):
    try:
        im = Image.open(png_path).convert("RGBA")
        px = [p for p in im.getdata() if p[3] > 16]
        if not px:
            return (150, 150, 150)
        n = len(px)
        return (sum(p[0] for p in px) // n, sum(p[1] for p in px) // n, sum(p[2] for p in px) // n)
    except Exception:
        return (150, 150, 150)

def load_model(root, name):
    path = os.path.join(root, "geo", name + ".geo.json")
    if not os.path.exists(path):
        return None
    data = json.load(open(path, encoding="utf-8"))
    geo = data["minecraft:geometry"][0]
    cubes = []
    for bone in geo.get("bones", []):
        for c in bone.get("cubes", []):
            o, s = c.get("origin"), c.get("size")
            if not o or not s:
                continue
            cubes.append((tuple(o), tuple(s)))
    return cubes

FACES = [
    (((0, 0, 0), (1, 0, 0), (1, 1, 0), (0, 1, 0)), (0, 0, 1), 0.62),
    (((0, 0, 1), (1, 0, 1), (1, 1, 1), (0, 1, 1)), (0, 0, -1), 0.62),
    (((0, 1, 0), (1, 1, 0), (1, 1, 1), (0, 1, 1)), (0, 1, 0), 1.0),
    (((0, 0, 0), (1, 0, 0), (1, 0, 1), (0, 0, 1)), (0, -1, 0), 0.34),
    (((1, 0, 0), (1, 0, 1), (1, 1, 1), (1, 1, 0)), (1, 0, 0), 0.80),
    (((0, 0, 0), (0, 0, 1), (0, 1, 1), (0, 1, 0)), (-1, 0, 0), 0.52),
]

def render(cubes, color, size=(520, 520), pad=26):
    cos30, sin30 = 0.866025, 0.5
    pts = []
    for o, s in cubes:
        for dx in (0, s[0]):
            for dy in (0, s[1]):
                for dz in (0, s[2]):
                    x, y, z = o[0] + dx, o[1] + dy, o[2] + dz
                    pts.append(((x - z) * cos30, (x + z) * sin30 - y))
    if not pts:
        return Image.new("RGB", size, (24, 24, 28))
    minx = min(p[0] for p in pts); maxx = max(p[0] for p in pts)
    miny = min(p[1] for p in pts); maxy = max(p[1] for p in pts)
    w = max(maxx - minx, 1e-6); h = max(maxy - miny, 1e-6)
    k = min((size[0] - 2 * pad) / w, (size[1] - 2 * pad) / h)
    ox = (size[0] - w * k) / 2 - minx * k
    oy = (size[1] - h * k) / 2 - miny * k

    def proj(p):
        return (p[0] * k + ox, p[1] * k + oy)

    img = Image.new("RGB", size, (24, 24, 28))
    d = ImageDraw.Draw(img)
    # painter's algorithm on the camera-facing depth axis (+x, +y, +z closer)
    faces = []
    for o, s in cubes:
        for corners, normal, shade in FACES:
            quad = []
            depth = 0.0
            for cx, cy, cz in corners:
                x, y, z = o[0] + cx * s[0], o[1] + cy * s[1], o[2] + cz * s[2]
                depth += x + y + z
                quad.append(proj(((x - z) * cos30, (x + z) * sin30 - y)))
            faces.append((depth / 4.0, quad, shade))
    faces.sort(key=lambda t: t[0])
    for _, quad, shade in faces:
        col = (min(255, int(color[0] * shade)), min(255, int(color[1] * shade)), min(255, int(color[2] * shade)))
        d.polygon(quad, fill=col)
    return img

def stat(cubes):
    if not cubes:
        return 0, 0
    bones = 0
    return len(cubes), bones

PAIRS = [
    ("horned_tiger", "角虎 horned_tiger"),
    ("ancient_beast", "荒兽 ancient_beast"),
    ("jade_willow", "玉柳 jade_willow"),
    ("blood_core", "血核 blood_core"),
    ("eight_chimes", "八音 eight_chimes / chime_0"),
]

TEX_MINE = {"horned_tiger": "horned_tiger", "ancient_beast": "ancient_beast", "jade_willow": "jade_willow",
            "blood_core": "blood_core", "eight_chimes": "eight_chimes"}
TEX_THEIRS = {"horned_tiger": "horned_tiger", "ancient_beast": "ancient_beast", "jade_willow": "jade_willow",
              "blood_core": "blood_core", "eight_chimes": "chime_0"}

CELL = 520
ROW_H = CELL + 74
W = 60 + CELL * 2 + 40
H = 96 + ROW_H * len(PAIRS)

sheet = Image.new("RGB", (W, H), (18, 18, 22))
sd = ImageDraw.Draw(sheet)
sd.text((28, 24), "升仙 0.3.94（我方） vs 0.3.94-tiger-refined（对方） — Bedrock 模型等距投影", font=F_TITLE, fill=(240, 240, 245))
sd.text((28, 58), "我方 0.3.94", font=F_LABEL, fill=(130, 200, 255))
sd.text((28 + CELL + 24, 58), "对方 tiger-refined", font=F_LABEL, fill=(255, 190, 120))

for i, (name, label) in enumerate(PAIRS):
    y = 96 + i * ROW_H
    sd.line([(20, y - 8), (W - 20, y - 8)], fill=(48, 48, 56), width=1)
    sd.text((28, y + 4), label, font=F_LABEL, fill=(235, 235, 240))

    mineCubes = load_model(MINE, name)
    theirsName = "chime_0" if name == "eight_chimes" else name
    theirCubes = load_model(THEIRS, theirsName)

    mc = mean_color(os.path.join(MINE, "textures", "entity", TEX_MINE[name] + ".png"))
    tc = mean_color(os.path.join(THEIRS, "textures", "entity", TEX_THEIRS[name] + ".png"))

    left = render(mineCubes or [], mc, (CELL, CELL))
    right = render(theirCubes or [], tc, (CELL, CELL))

    lx, rx = 28, 28 + CELL + 24
    sheet.paste(left, (lx, y + 30))
    sheet.paste(right, (rx, y + 30))

    sd.text((lx, y + 30 + CELL - 18), f"{len(mineCubes or [])} cubes", font=F_SMALL, fill=(150, 220, 150))
    sd.text((rx, y + 30 + CELL - 18), f"{len(theirCubes or [])} cubes", font=F_SMALL, fill=(255, 190, 120))

sheet.save(os.path.join(OUT, "model-compare-tiger-refined.png"))
print("wrote model sheet", os.path.join(OUT, "model-compare-tiger-refined.png"))

# ---- texture sheet ----
names = [
    ("我方 horned_tiger", os.path.join(MINE, "textures", "entity", "horned_tiger.png")),
    ("我方 jade_willow", os.path.join(MINE, "textures", "entity", "jade_willow.png")),
    ("我方 eight_chimes", os.path.join(MINE, "textures", "entity", "eight_chimes.png")),
    ("对方 horned_tiger", os.path.join(THEIRS, "textures", "entity", "horned_tiger.png")),
    ("对方 jade_willow", os.path.join(THEIRS, "textures", "entity", "jade_willow.png")),
    ("对方 chime_0", os.path.join(THEIRS, "textures", "entity", "chime_0.png")),
    ("对方 chime_7", os.path.join(THEIRS, "textures", "entity", "chime_7.png")),
    ("对方 eight_chimes", os.path.join(THEIRS, "textures", "entity", "eight_chimes.png")),
]
import hashlib
T = 300
TS = 8 + 48 + T * 4 + 30
sheet2 = Image.new("RGB", (TS, 150 + (T + 62) * 2), (18, 18, 22))
d2 = ImageDraw.Draw(sheet2)
d2.text((24, 20), "实体贴图对比：同色标注 = 字节完全相同", font=F_TITLE, fill=(240, 240, 245))
seen = {}
for idx, (lab, p) in enumerate(names):
    col, row = idx % 4, idx // 4
    x = 24 + col * (T + 12)
    y = 96 + row * (T + 62)
    if os.path.exists(p):
        im = Image.open(p).convert("RGBA")
        im.thumbnail((T, T))
        sheet2.paste(im, (x, y), im)
        h = hashlib.sha256(open(p, "rb").read()).hexdigest()[:12]
        mark = ""
        if h not in seen:
            seen[h] = lab
        else:
            mark = "  = " + seen[h]
        col_txt = (255, 140, 120) if mark else (160, 220, 160)
        d2.text((x, y + im.size[1] + 6), f"{lab}", font=F_SMALL, fill=(225, 225, 230))
        d2.text((x, y + im.size[1] + 24), f"{h}{mark}", font=F_SMALL, fill=col_txt)
    else:
        d2.text((x, y), f"{lab}: MISSING", font=F_SMALL, fill=(255, 120, 120))
sheet2.save(os.path.join(OUT, "texture-compare-tiger-refined.png"))
print("wrote texture sheet")
