# Genera la textura del Sonriente (128x64) y su capa de brillo (glow)
from PIL import Image
import numpy as np
rng = np.random.default_rng(13)
TW, TH = 128, 64
tex = np.zeros((TH, TW, 4), np.uint8)
glow = np.zeros((TH, TW, 4), np.uint8)

def put(x, y, c, g=0.0):
    tex[y, x] = (*[int(max(0, min(255, v))) for v in c], 255)
    glow[y, x] = (*[int(max(0, min(255, v * g))) for v in c], 255)

def rects(u, v, w, h, d):
    return {'top': (u+d, v, w, d), 'bottom': (u+d+w, v, w, d), 'right': (u, v+d, d, h),
            'front': (u+d, v+d, w, h), 'left': (u+d+w, v+d, d, h), 'back': (u+2*d+w, v+d, w, h)}

def black(r, star=0.014):
    x0, y0, w, h = r
    for j in range(h):
        for i in range(w):
            v = 13 + int(rng.integers(0, 7)) + (7 if i == 1 else 0)
            c = (v, v, v + 3)
            if rng.random() < star:
                s = int(rng.integers(170, 235)); c = (s, s, s + 10)
            put(x0+i, y0+j, c)

def skin_c(shade=0.0):
    n = int(rng.integers(-6, 7))
    return (238 - 40*shade + n, 226 - 75*shade + n, 222 - 70*shade + n)

def skin(r, glowk=0.30):
    x0, y0, w, h = r
    for j in range(h):
        for i in range(w):
            rim = 1.0 if (i in (0, w-1) or j == h-1) else 0.0
            put(x0+i, y0+j, skin_c(0.25*rim + (0.12 if rng.random() < .08 else 0)), glowk)

def solid(r, c, noise=4, g=0.0):
    x0, y0, w, h = r
    for j in range(h):
        for i in range(w):
            n = int(rng.integers(-noise, noise+1))
            put(x0+i, y0+j, (c[0]+n, c[1]+n//2, c[2]+n//2), g)

# ---------- CABEZA (offs 0,0 ; 10x9x9) ----------
H = rects(0, 0, 10, 9, 9)
J = rects(40, 0, 10, 4, 9)
black(H['back']); black(H['top'], 0.02); solid(H['bottom'], (62, 6, 10))
skin(H['front'])
for name in ('right', 'left'):
    x0, y0, w, h = H[name]
    for j in range(h):
        for i in range(w):
            f = (i/(w-1)) if name == 'right' else 1-(i/(w-1))
            if f > 0.55 + rng.random()*0.12:
                put(x0+i, y0+j, skin_c(0.35 if f < 0.7 else 0.1), 0.25)
            elif f > 0.42:
                put(x0+i, y0+j, (120, 55, 58))      # borde rojizo
            else:
                v = 14 + int(rng.integers(0, 6)); put(x0+i, y0+j, (v, v, v+3))
# frente (parte alta de la cabeza arriba) blanca
x0, y0, w, h = H['top']
for j in range(h-2, h):
    for i in range(1, w-1):
        put(x0+i, y0+j, skin_c(0.2), 0.25)
# mandibula
solid(J['top'], (70, 6, 12)); solid(J['back'], (40, 4, 8)); skin(J['bottom'])
for name in ('right', 'left'):
    x0, y0, w, h = J[name]
    for j in range(h):
        for i in range(w):
            f = (i/(w-1)) if name == 'right' else 1-(i/(w-1))
            if f > 0.5: put(x0+i, y0+j, skin_c(0.25), 0.25)
            else:
                v = 14 + int(rng.integers(0, 6)); put(x0+i, y0+j, (v, v, v+3))
skin(J['front'])

# sombras rojizas alrededor de los ojos (cuencas)
fx0, fy0 = H['front'][0], H['front'][1]
for ex in (2.5, 7.5):
    for j in range(0, 7):
        for i in range(10):
            d = ((i+0.5-ex)/2.8)**2 + ((j+0.5-3.0)/3.3)**2
            if 0.55 < d < 1.1 and j < 7:
                put(fx0+i, fy0+j, (200, 140, 140), 0.22)

# ---------- BOCA (sonrisa enorme) ----------
import math
M = np.zeros((13, 10), bool)
for c in range(10):
    d = (c + 0.5 - 5) / 5.0
    top = 5.0 + 1.6*(1-d*d)
    bot = 5.4 + 6.3*(max(1-d*d, 0)**0.7)
    for r in range(13):
        if top <= r+0.5 < bot: M[r, c] = True
L = np.zeros_like(M)
for r in range(13):
    for c in range(10):
        if M[r, c]: continue
        for dr in (-1, 0, 1):
            for dc in (-1, 0, 1):
                rr, cc = r+dr, c+dc
                if 0 <= rr < 13 and 0 <= cc < 10 and M[rr, cc]: L[r, c] = True
def facepx(c, r):
    if r < 9: return fx0 + c, fy0 + r
    return J['front'][0] + c, J['front'][1] + (r-9)
for r in range(13):
    for c in range(10):
        x, y = facepx(c, r)
        if M[r, c]:
            edge = any(0 <= r+a < 13 and 0 <= c+b < 10 and L[r+a, c+b] for a in (-1,0,1) for b in (-1,0,1))
            put(x, y, (14, 2, 4) if not edge else (40, 3, 7), 0.0)
        elif L[r, c]:
            put(x, y, (150, 38, 52) if r < 8 else (214, 112, 118), 0.30)

# ---------- OJOS (offs 80,0 ; 4x4x2) ----------
E = rects(80, 0, 4, 4, 2)
for k in ('top', 'bottom', 'right', 'left'): solid(E[k], (232, 208, 204), 5, 0.4)
solid(E['back'], (200, 190, 190), 3)
x0, y0, w, h = E['front']
for j in range(4):
    for i in range(4):
        put(x0+i, y0+j, (246, 244, 240) if rng.random() > .12 else (225, 170, 170), 0.5)
for j in (1, 2):
    for i in (1, 2): put(x0+i, y0+j, (4, 4, 6), 0.0)
put(x0+1, y0+1, (150, 150, 165), 0.6)       # brillo humedo

# ---------- CUERPO / CUELLO / BRAZOS / PIERNAS ----------
B = rects(0, 22, 12, 10, 6)
for k in B: black(B[k])
N = rects(40, 22, 3, 8, 3)
for k in N: black(N[k], 0.02)
A = rects(56, 22, 3, 22, 3)
for k in A:
    black(A[k], 0.01)
    x0, y0, w, h = A[k]
    if k in ('right', 'front', 'left', 'back'):
        for j in range(h-5, h):
            for i in range(w): put(x0+i, y0+j, skin_c(0.35), 0.0)
solid(A['bottom'], (205, 190, 188), 5)
Lg = rects(72, 22, 3, 14, 3)
for k in Lg: black(Lg[k], 0.02)

Image.fromarray(tex, 'RGBA').save('src/main/resources/assets/sonriente/textures/entity/sonriente.png')
Image.fromarray(glow, 'RGBA').save('src/main/resources/assets/sonriente/textures/entity/sonriente_glow.png')
Image.fromarray(tex, 'RGBA').resize((TW*6, TH*6), Image.NEAREST).save('/tmp/preview_tex.png')
print('ok')
