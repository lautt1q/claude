# Caras en alta resolucion (estilo analog horror) + overlay de estatica + imagen de jumpscare
from PIL import Image, ImageDraw, ImageFilter
import numpy as np, math, random
random.seed(11); rng = np.random.default_rng(11)
OUT = 'src/main/resources/assets/sonriente/textures/'
SS = 2   # supersampling

def noise_field(w, h, cells):
    small = rng.random((cells, cells)).astype(np.float32)
    return np.asarray(Image.fromarray((small*255).astype(np.uint8)).resize((w, h), Image.BICUBIC), np.float32)/255.0

def flesh_img(w, h):
    t = 0.45*noise_field(w, h, 6) + 0.3*noise_field(w, h, 18) + 0.25*noise_field(w, h, 60)
    dark, light = np.array([78, 9, 14], np.float32), np.array([168, 46, 42], np.float32)
    a = dark*(1-t[..., None]) + light*t[..., None]
    n2 = noise_field(w, h, 30)
    a = np.where((n2 > 0.76)[..., None], a*0.45 + np.array([210, 100, 86])*0.55, a)
    a = np.where((noise_field(w, h, 12) < 0.18)[..., None], a*0.4, a)
    yy = np.linspace(0, 1, h)[:, None, None]
    a = a*(1 - 0.35*np.clip(1-yy*2.2, 0, 1)) + np.array([60, 0, 4])*0.0
    im = Image.fromarray(a.clip(0, 255).astype(np.uint8)); d = ImageDraw.Draw(im)
    for _ in range(int(w*h/1800)):
        x, y = random.uniform(0, w), random.uniform(0, h); pts = [(x, y)]
        for _ in range(random.randint(4, 10)):
            x += random.uniform(-10, 10)*SS/2; y += random.uniform(-6, 12)*SS/2; pts.append((x, y))
        d.line(pts, fill=(46, 3, 9), width=random.choice([1, 2])*SS//2 or 1)
    return im

def poly(pts, k=SS): return [(x*k, y*k) for x, y in pts]

def teeth(d, edge_pts, up, color=(206, 192, 150), n=None, hmin=8, hmax=30, k=SS):
    # dientes irregulares a lo largo de una linea (polilinea); up=True apuntan hacia arriba
    xs = [p[0] for p in edge_pts]; x = min(xs)+6
    def ey(xv):
        for a, b in zip(edge_pts, edge_pts[1:]):
            if a[0] <= xv <= b[0]:
                t = (xv-a[0])/max(1e-6, b[0]-a[0]); return a[1]+(b[1]-a[1])*t
        return edge_pts[-1][1]
    while x < max(xs)-8:
        wd = random.uniform(8, 17); 
        if random.random() > 0.16:
            hh = random.uniform(hmin, hmax); y0 = ey(x+wd/2); lean = random.uniform(-4, 4)
            tip = (x+wd/2+lean, y0 + (-hh if up else hh))
            tri = [(x, ey(x)), (x+wd, ey(x+wd)), tip]
            d.polygon(poly(tri), fill=color, outline=(70, 50, 40))
            d.line(poly([tri[0], tip]), fill=(120, 100, 80), width=k)
        x += wd + random.uniform(-1, 5)

def vhs(img):
    a = np.asarray(img.convert('RGBA'), np.float32)
    h, w = a.shape[:2]
    rgb = a[..., :3].copy()
    rgb[..., 0] = np.roll(rgb[..., 0], 2, axis=1); rgb[..., 2] = np.roll(rgb[..., 2], -2, axis=1)
    lum = rgb.mean(axis=2, keepdims=True); rgb = rgb*0.88 + lum*0.12
    rgb[::3] *= 0.84
    rgb += rng.normal(0, 7, rgb.shape)
    a[..., :3] = rgb
    for _ in range(3):
        y0 = random.randint(0, h-10); hh = random.randint(2, 7); sh = random.choice([-1, 1])*random.randint(4, 10)
        a[y0:y0+hh] = np.roll(a[y0:y0+hh], sh, axis=1)
    return Image.fromarray(a.clip(0, 255).astype(np.uint8), 'RGBA')

# ================= CARA SUPERIOR (256x192) =================
def upper_face():
    W, H = 256*SS, 192*SS
    base = flesh_img(W, H)
    mask = Image.new('L', (W, H), 0); md = ImageDraw.Draw(mask)
    md.polygon(poly([(44, 26), (86, 8), (128, 4), (170, 7), (212, 24), (232, 46), (248, 78), (252, 116), (236, 142),
                     (214, 154), (200, 192), (58, 192), (46, 156), (22, 146), (6, 116), (10, 76), (26, 46)]), fill=255)
    md.polygon(poly([(26, 46), (14, 14), (46, 30)]), fill=255); md.polygon(poly([(230, 46), (244, 12), (210, 28)]), fill=255)  # orejas en punta
    img = base.copy(); d = ImageDraw.Draw(img)
    # ojos deformes: sockets, esclera, pupilas fijas mirando al frente
    for (ex, ey, rx, ry) in [(84, 88, 36, 33), (172, 98, 40, 37)]:
        d.ellipse(poly([(ex-rx-16, ey-ry-15), (ex+rx+16, ey+ry+15)]), fill=(22, 2, 6))
        d.ellipse(poly([(ex-rx-6, ey-ry-5), (ex+rx+6, ey+ry+5)]), fill=(70, 8, 14))
        d.ellipse(poly([(ex-rx, ey-ry), (ex+rx, ey+ry)]), fill=(236, 230, 220))
        for _ in range(16):
            a = random.uniform(0, 2*math.pi); r0 = random.uniform(.6, 1.0)
            d.line(poly([(ex+math.cos(a)*rx*r0, ey+math.sin(a)*ry*r0), (ex+math.cos(a)*rx*.35, ey+math.sin(a)*ry*.35)]), fill=(176, 40, 44), width=SS)
        pr = rx*0.42
        d.ellipse(poly([(ex-pr, ey-pr), (ex+pr, ey+pr)]), fill=(3, 3, 4))
        d.ellipse(poly([(ex-pr*.45, ey-pr*.65), (ex-pr*.05, ey-pr*.2)]), fill=(205, 205, 215))
        d.arc(poly([(ex-rx-3, ey-ry-4), (ex+rx+3, ey+ry+4)]), 200, 340, fill=(30, 3, 8), width=7*SS)   # parpado pesado
    # nariz
    d.ellipse(poly([(118, 118), (126, 136)]), fill=(12, 0, 3)); d.ellipse(poly([(134, 116), (143, 134)]), fill=(12, 0, 3))
    # boca deformada (esquina izq. estirada hacia la mejilla)
    edge = [(56, 118), (74, 138), (96, 130), (122, 142), (150, 132), (178, 148), (202, 138), (220, 156)]
    mouth = edge + [(214, 192), (50, 192)]
    d.polygon(poly(mouth), fill=(5, 0, 2))
    d.line(poly(edge), fill=(118, 16, 24), width=6*SS)
    for sx, sy, ex2, ey2 in [(56, 118, 28, 92), (56, 118, 26, 120), (220, 156, 246, 176), (220, 156, 244, 150)]:
        d.line(poly([(sx, sy), (ex2, ey2)]), fill=(40, 2, 8), width=2*SS)
    teeth(d, edge, up=False, hmin=10, hmax=34)
    img.putalpha(mask)
    img = img.resize((256, 192), Image.LANCZOS)
    return vhs(img)

# ================= MANDIBULA (160x144) =================
def jaw_face():
    W, H = 160*SS, 144*SS
    base = flesh_img(W, H)
    mask = Image.new('L', (W, H), 0); md = ImageDraw.Draw(mask)
    md.polygon(poly([(8, 0), (152, 0), (148, 58), (134, 104), (104, 138), (80, 144), (56, 138), (28, 104), (12, 58)]), fill=255)
    img = base.copy(); d = ImageDraw.Draw(img)
    d.polygon(poly([(8, 0), (152, 0), (148, 56), (130, 60), (100, 50), (70, 62), (30, 54), (12, 58)]), fill=(5, 0, 2))   # interior negro
    lip = [(12, 58), (30, 54), (70, 62), (100, 50), (130, 60), (148, 56)]
    d.line(poly(lip), fill=(120, 18, 26), width=9*SS)
    teeth(d, lip, up=True, hmin=8, hmax=30)
    for x in (34, 78, 118):                       # baba colgando
        d.line(poly([(x, 66), (x+random.randint(-3, 3), 66+random.randint(30, 66))]), fill=(228, 204, 202), width=2*SS)
    d.line(poly([(80, 72), (80, 120)]), fill=(48, 3, 9), width=SS)
    img.putalpha(mask)
    img = img.resize((160, 144), Image.LANCZOS)
    return vhs(img)

U = upper_face(); Jw = jaw_face()
U.save(OUT + 'entity/face_upper.png'); Jw.save(OUT + 'entity/face_jaw.png')

# ================= ESTATICA (overlay analog) =================
st = rng.integers(0, 256, (256, 256), dtype=np.uint8)
a = np.zeros((256, 256, 4), np.uint8)
a[..., :3] = st[..., None]; a[..., 3] = (rng.integers(60, 255, (256, 256))).astype(np.uint8)
a[::3, :, 3] = (a[::3, :, 3]*0.4).astype(np.uint8)
Image.fromarray(a, 'RGBA').save(OUT + 'gui/static.png')

# ================= JUMPSCARE (512x512): la misma cara =================
S = 512
yy, xx = np.mgrid[0:S, 0:S]
r = np.hypot(xx-S/2, yy-S/2)/(S*0.72)
bg = np.zeros((S, S, 3), np.float32); bg[..., 0] = 60*(1-r).clip(0, 1)+5; bg[..., 1] = 2; bg[..., 2] = 4
cv = Image.fromarray(bg.astype(np.uint8)).convert('RGBA'); d = ImageDraw.Draw(cv)
for k in range(60):
    a = random.uniform(0, 2*math.pi); r1 = random.uniform(260, 380)
    d.line([256+math.cos(a)*170, 215+math.sin(a)*150, 256+math.cos(a)*r1, 215+math.sin(a)*r1*.9],
           fill=(140, 124, 124, 255), width=random.choice([1, 1, 2, 3]))
for k in range(40):
    x = random.uniform(40, 120) if k % 2 else random.uniform(390, 470); y = random.uniform(120, 250)
    d.line([x, y, x+random.uniform(-6, 6), y+random.uniform(100, 220)], fill=(120, 108, 108, 255), width=1)
up = U.resize((int(256*1.85), int(192*1.85)), Image.LANCZOS)
jw = Jw.resize((int(160*1.85), int(144*1.85)), Image.LANCZOS)
ux, uy = (S-up.width)//2, -10
# interior negro entre mandibula y cara
d.polygon([(ux+90, uy+up.height-70), (ux+up.width-90, uy+up.height-70), (ux+up.width-110, uy+up.height+90), (ux+110, uy+up.height+90)], fill=(2, 0, 0, 255))
cv.alpha_composite(jw, ((S-jw.width)//2, uy+up.height-18+34))
cv.alpha_composite(up, (ux, uy))
final = vhs(cv.filter(ImageFilter.GaussianBlur(0.6)))
vig = (1 - 0.6*np.clip(np.hypot(xx-S/2, yy-S/2)/(S*0.78), 0, 1)**2)[..., None]
f = np.asarray(final.convert('RGB'), np.float32)*vig
Image.fromarray(f.clip(0, 255).astype(np.uint8)).save(OUT + 'gui/jumpscare.png')
Image.open(OUT+'gui/jumpscare.png').save('/tmp/js_prev.png')
sheet = Image.new('RGBA', (440, 200), (70, 70, 70, 255)); sheet.alpha_composite(U, (0, 0)); sheet.alpha_composite(Jw, (270, 0)); sheet.save('/tmp/face_prev.png')
print('ok')
