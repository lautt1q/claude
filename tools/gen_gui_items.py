# Imagen de jumpscare (pantalla de muerte) + iconos de items
from PIL import Image, ImageDraw, ImageFilter
import numpy as np, math, random
random.seed(5); rng = np.random.default_rng(5)
S = 512
yy, xx = np.mgrid[0:S, 0:S]
r = np.hypot(xx-S/2, yy-S/2)/(S*0.72)
bg = np.zeros((S, S, 3), np.float32)
bg[..., 0] = 70*(1-r).clip(0, 1) + 6; bg[..., 1] = 3; bg[..., 2] = 5
img = Image.fromarray(bg.astype(np.uint8)); d = ImageDraw.Draw(img)
cx, cy = 256, 240
# agujas radiales detras de la cabeza
for k in range(46):
    a = random.uniform(0, 2*math.pi); r1 = random.uniform(250, 360)
    d.line([cx+math.cos(a)*150, cy+math.sin(a)*130, cx+math.cos(a)*r1, cy+math.sin(a)*r1*0.9],
           fill=(135, 118, 118), width=random.choice([1, 1, 2, 2, 3]))
# pelos colgantes
for k in range(40):
    x = random.uniform(95, 135) if k % 2 else random.uniform(380, 420); y = random.uniform(150, 240)
    d.line([x, y, x+random.uniform(-6, 6), y+random.uniform(90, 200)], fill=(110, 100, 100), width=1)
# carne
s1 = np.asarray(Image.fromarray((rng.random((20, 20))*255).astype(np.uint8)).resize((S, S), Image.BICUBIC))/255.0
s2 = np.asarray(Image.fromarray((rng.random((70, 70))*255).astype(np.uint8)).resize((S, S), Image.BICUBIC))/255.0
fl = np.zeros((S, S, 3), np.float32)
t = (0.6*s1 + 0.4*s2)[..., None]
fl[:] = np.array([70, 8, 12])*(1-t) + np.array([170, 42, 40])*t
fl[(s2 > 0.8)] = fl[(s2 > 0.8)]*0.4 + np.array([210, 100, 90])*0.6
fl[(s1 < 0.2)] *= 0.45
fimg = Image.fromarray(fl.clip(0, 255).astype(np.uint8)); fd = ImageDraw.Draw(fimg)
for k in range(140):
    x, y = random.uniform(80, 430), random.uniform(60, 450); pts = [(x, y)]
    for _ in range(random.randint(4, 9)):
        x += random.uniform(-14, 14); y += random.uniform(-8, 18); pts.append((x, y))
    fd.line(pts, fill=(48, 4, 8), width=random.choice([1, 1, 2]))
mask = Image.new('L', (S, S), 0); md = ImageDraw.Draw(mask)
md.polygon([(105, 100), (185, 62), (256, 55), (330, 62), (410, 98), (425, 160), (390, 240), (352, 330),
            (322, 425), (256, 462), (192, 425), (162, 330), (126, 240), (92, 160)], fill=255)
md.ellipse([70, 105, 140, 215], fill=255); md.ellipse([372, 105, 442, 215], fill=255)
mask = mask.filter(ImageFilter.GaussianBlur(2.2))
img.paste(fimg, (0, 0), mask); d = ImageDraw.Draw(img)
# cuencas y ojos
for ex in (196, 318):
    d.ellipse([ex-74, 138, ex+74, 270], fill=(22, 1, 4))
    d.ellipse([ex-54, 158, ex+54, 258], fill=(238, 232, 226))
    d.ellipse([ex-52, 156, ex+52, 160], fill=(120, 20, 20))
    d.ellipse([ex-27, 180, ex+27, 236], fill=(2, 2, 3))
    d.ellipse([ex-14, 188, ex-2, 200], fill=(210, 210, 220))
# nariz
d.ellipse([240, 262, 252, 282], fill=(14, 0, 3)); d.ellipse([262, 262, 274, 282], fill=(14, 0, 3))
# boca gigante
d.ellipse([168, 292, 346, 452], fill=(110, 18, 26))
d.ellipse([178, 300, 336, 446], fill=(2, 0, 0))
for x in range(190, 326, 17):
    d.polygon([(x, 308), (x+17, 308), (x+8, 308+random.randint(30, 52))], fill=(208, 196, 168))
for x in range(200, 316, 19):
    d.polygon([(x, 440), (x+19, 440), (x+9, 440-random.randint(26, 46))], fill=(196, 184, 156))
for x in (205, 300): d.line([x, 452, x+random.randint(-4, 4), 505], fill=(205, 175, 170), width=2)   # baba
# grano, viñeta y blur
img = img.filter(ImageFilter.GaussianBlur(0.9))
a = np.asarray(img).astype(np.float32)
a += rng.normal(0, 9, a.shape)
v = (1 - 0.65*np.clip(np.hypot(xx-S/2, yy-S/2)/(S*0.75), 0, 1)**2)[..., None]
Image.fromarray((a*v).clip(0, 255).astype(np.uint8)).save('src/main/resources/assets/sonriente/textures/gui/jumpscare.png')

# ---- items 16x16 ----
def draw(rows, pal, path):
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        assert len(row) == 16, (y, len(row))
        for x, ch in enumerate(row):
            if ch != '.': im.putpixel((x, y), pal[ch] + (255,))
    im.save(path)
pal = {'k': (38, 58, 92), 'g': (205, 232, 255), 'w': (100, 165, 255), 'W': (195, 228, 255), 'c': (160, 112, 58), 'y': (255, 218, 90)}
draw(["................",
      "......cccc......",
      "......cccc......",
      ".......kk.......",
      "......kggk......",
      ".....kgWWgk.....",
      "....kgwWWwgk....",
      "...kgwwwwwwgk...",
      "...kgwwywwwgk...",
      "...kgwyyyywgk...",
      "...kgwwywwwgk...",
      "...kgwwywwwgk...",
      "...kgwwwwwwgk...",
      "....kgwwwwgk....",
      ".....kkkkkk.....",
      "................"], pal, 'src/main/resources/assets/sonriente/textures/item/holy_water.png')
im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
for k in range(14):
    a = 2*math.pi*k/14 + 0.2
    x, y = int(round(7.5+math.cos(a)*5.2)), int(round(4.8+math.sin(a)*4.4))
    col = (255, 214, 90) if k % 5 == 0 else (150, 18, 30)
    im.putpixel((x, y), col + (255,))
    if k % 5 != 0: im.putpixel((x, max(0, y-1)) if False else (x, y), (180, 30, 42, 255))
for yy_ in (9, 10, 11): im.putpixel((7, yy_), (150, 18, 30, 255)) if yy_ != 10 else im.putpixel((7, yy_), (255, 214, 90, 255))
for yy_ in range(11, 16): im.putpixel((7, yy_), (255, 214, 90, 255))
for xx_ in (5, 6, 8, 9): im.putpixel((xx_, 12), (255, 214, 90, 255))
im.save('src/main/resources/assets/sonriente/textures/item/rosary.png')
Image.open('src/main/resources/assets/sonriente/textures/gui/jumpscare.png').save('/tmp/js_prev.png')
big = Image.new('RGBA', (320, 160), (90, 90, 90, 255))
for i, n in enumerate(['holy_water', 'rosary']):
    big.alpha_composite(Image.open(f'src/main/resources/assets/sonriente/textures/item/{n}.png').resize((144, 144), Image.NEAREST), (8+i*160, 8))
big.save('/tmp/items_prev.png'); print('ok')
