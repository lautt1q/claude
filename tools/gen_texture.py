# Textura 256x64 de la criatura (cuerpo de gusano negro con espinas + cabeza de carne roja) y capa glow
from PIL import Image
import numpy as np
rng = np.random.default_rng(21)
TW, TH = 256, 64
tex = np.zeros((TH, TW, 4), np.uint8)
glow = np.zeros((TH, TW, 4), np.uint8)

def put(x, y, c, g=0.0):
    tex[y, x] = (*[int(max(0, min(255, v))) for v in c], 255)
    glow[y, x] = (*[int(max(0, min(255, v * g))) for v in c], 255)

def rects(u, v, w, h, d):
    return {'top': (u+d, v, w, d), 'bottom': (u+d+w, v, w, d), 'right': (u, v+d, d, h),
            'front': (u+d, v+d, w, h), 'left': (u+d+w, v+d, d, h), 'back': (u+2*d+w, v+d, w, h)}

def smooth(w, h, s=3):
    small = rng.random((h//s+2, w//s+2))
    im = Image.fromarray((small*255).astype(np.uint8)).resize((w, h), Image.BILINEAR)
    return np.asarray(im)/255.0

def lerp(a, b, t): return tuple(a[i]+(b[i]-a[i])*t for i in range(3))

def flesh(r, g=0.20, dark=1.0):
    x0, y0, w, h = r
    n, m = smooth(w, h, 3), smooth(w, h, 2)
    for j in range(h):
        for i in range(w):
            c = lerp((72, 8, 12), (150, 34, 34), n[j, i])
            if m[j, i] > 0.78: c = lerp(c, (195, 85, 72), 0.6)
            if m[j, i] < 0.15: c = lerp(c, (35, 3, 6), 0.7)
            k = int(rng.integers(-8, 9))
            put(x0+i, y0+j, (c[0]*dark+k, c[1]*dark+k//3, c[2]*dark+k//3), g)
    for _ in range(max(1, (w*h)//45)):          # venas
        x, y = int(rng.integers(0, w)), int(rng.integers(0, h))
        for _ in range(int(rng.integers(3, 8))):
            put(x0+x, y0+y, (46, 4, 8), g*0.4)
            x = min(w-1, max(0, x+int(rng.integers(-1, 2)))); y = min(h-1, max(0, y+int(rng.integers(-1, 2))))

def black(r, ribs=True, stains=0.02):
    x0, y0, w, h = r
    for j in range(h):
        for i in range(w):
            v = 9 + int(rng.integers(0, 8))
            if ribs and j % 4 == 0: v -= 4
            if i % 6 == 1: v += 7
            c = (v, v, v+2)
            if rng.random() < stains: c = (52, 6, 9)
            put(x0+i, y0+j, c)

def solid(r, c, noise=3, g=0.0):
    x0, y0, w, h = r
    for j in range(h):
        for i in range(w):
            k = int(rng.integers(-noise, noise+1)); put(x0+i, y0+j, (c[0]+k, c[1]+k, c[2]+k), g)

# ---- segmentos del cuerpo (negro, anillados) ----
for (u, w, d, hh) in [(0, 12, 12, 8), (50, 11, 11, 8), (96, 10, 10, 8), (138, 8, 8, 8), (172, 6, 6, 8)]:
    R = rects(u, 0, w, hh, d)
    for k in R: black(R[k])

# ---- craneo (offs 0,22 ; 12x5x10) ----
C = rects(0, 22, 12, 5, 10)
for k in C: flesh(C[k])
# ---- cara media (offs 46,22 ; 10x4x9) ----
M = rects(46, 22, 10, 4, 9)
for k in M: flesh(M[k])
solid(M['bottom'], (6, 0, 2), 2)          # paladar negro
# ---- mandibula (offs 86,22 ; 8x8x7) ----
J = rects(86, 22, 8, 8, 7)
for k in J: flesh(J[k], 0.18, 1.1)
solid(J['top'], (5, 0, 2), 2)              # interior de la boca negro
# ---- orejas (offs 118,22 ; 2x6x5) ----
E2 = rects(118, 22, 2, 6, 5)
for k in E2: flesh(E2[k], 0.2, 0.9)

# cuencas oscuras alrededor de los ojos (en craneo y cara media)
def socket(rect, ox, oy):
    x0, y0, w, h = rect
    for j in range(h):
        for i in range(w):
            x, y = i+0.5-ox, j+0.5-oy
            for ex in (-2.5, 2.5):
                d = np.hypot(x-ex, y+7)
                if d < 3.5:
                    t = min(1, (3.5-d)/1.3); c = tuple(tex[y0+j, x0+i, :3].astype(float))
                    put(x0+i, y0+j, lerp(c, (24, 2, 5), t), 0.05)
socket(C['front'], 6, 12)
socket(M['front'], 5, 7)
# nariz (dos ranuras) y labio superior
fx, fy, fw, fh = M['front']
for xx in (4, 5):
    put(fx+xx, fy+1, (10, 0, 2)); 
for xx in range(fw): put(fx+xx, fy+fh-1, (60, 5, 9), 0.1)
# jaw: costuras / tajos y baba
jx, jy, jw, jh = J['front']
for yy in range(jh):
    if yy % 3 != 2: put(jx+jw//2, jy+yy, (45, 3, 7), 0.05)
for xx in (1, 6): put(jx+xx, jy+jh-1, (210, 130, 120), 0.3)

# ---- ojos (offs 134,22 ; 4x4x2) ----
EY = rects(134, 22, 4, 4, 2)
for k in ('top', 'bottom', 'right', 'left'): solid(EY[k], (225, 200, 195), 6, 0.4)
solid(EY['back'], (120, 30, 30), 4)
x0, y0, w, h = EY['front']
for j in range(4):
    for i in range(4): put(x0+i, y0+j, (240, 236, 230) if rng.random() > .1 else (220, 150, 150), 0.5)
for j in (1, 2):
    for i in (1, 2): put(x0+i, y0+j, (3, 3, 4))
put(x0+1, y0+1, (150, 150, 165), 0.6)

# ---- dientes (offs 148,22 ; 8x2x1) ----
TT = rects(148, 22, 8, 2, 1)
for k in TT: solid(TT[k], (26, 3, 6), 2)
x0, y0, w, h = TT['front']
for i in range(8):
    put(x0+i, y0, (214, 204, 178)); 
    if i % 2 == 0: put(x0+i, y0+1, (200, 188, 160))
    else: put(x0+i, y0+1, (24, 2, 5))
for k in ('top', 'bottom'): solid(TT[k], (190, 180, 155), 5)

# ---- brazo / dedos / pelos / espinas / agujas ----
A = rects(168, 22, 2, 10, 2)
for k in A: black(A[k], ribs=False, stains=0.0)
solid(rects(178, 22, 1, 4, 1)['front'], (34, 30, 32), 4)
F = rects(178, 22, 1, 4, 1)
for k in F: solid(F[k], (34, 30, 32), 4)
S = rects(184, 22, 1, 13, 1)
for k in S: solid(S[k], (52, 44, 46), 8)
SP = rects(190, 22, 6, 1, 1)
for k in SP: solid(SP[k], (24, 22, 26), 3)
ND = rects(206, 22, 16, 1, 1)
for k in ND: solid(ND[k], (20, 20, 24), 3)

Image.fromarray(tex, 'RGBA').save('src/main/resources/assets/sonriente/textures/entity/sonriente.png')
Image.fromarray(glow, 'RGBA').save('src/main/resources/assets/sonriente/textures/entity/sonriente_glow.png')
bg = np.full((TH, TW, 3), 90, np.uint8)
prev = tex[..., :3].copy(); prev[tex[..., 3] == 0] = 90
Image.fromarray(prev).resize((TW*4, TH*4), Image.NEAREST).save('/tmp/preview_tex.png')
print('ok')
