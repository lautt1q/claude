# Sintetiza todos los sonidos del mod (gritos, risa, susurros, musica) -> .ogg
import numpy as np, soundfile as sf
from scipy.signal import butter, lfilter, fftconvolve
SR = 44100
rng = np.random.default_rng(666)
OUT = 'src/main/resources/assets/sonriente/sounds/'

def T(d): return np.arange(int(d*SR)) / SR
def bp(x, lo, hi, o=2):
    b, a = butter(o, [max(lo,20)/(SR/2), min(hi, SR/2-100)/(SR/2)], 'band'); return lfilter(b, a, x)
def lp(x, f, o=2):
    b, a = butter(o, f/(SR/2), 'low'); return lfilter(b, a, x)
def hp(x, f, o=2):
    b, a = butter(o, f/(SR/2), 'high'); return lfilter(b, a, x)
def norm(x, p=0.92): return x / (np.max(np.abs(x)) + 1e-9) * p
def noise(n): return rng.standard_normal(n)
def pad(x, s): return np.concatenate([x, np.zeros(int(s*SR))])
def reverb(x, rt=1.4, wet=0.3):
    n = int(rt*SR); ir = noise(n) * np.exp(-np.arange(n)/(rt*SR/5)); ir[:200] *= np.linspace(0, 1, 200)
    y = fftconvolve(x, ir)[:len(x)]; y *= np.max(np.abs(x)) / (np.max(np.abs(y)) + 1e-9)
    return (1-wet)*x + wet*y
def env_ad(n, a, d_pow=3.0):
    e = np.exp(-np.arange(n)/SR * d_pow); k = int(a*SR); e[:k] *= np.linspace(0, 1, k); return e
def saw(f):
    ph = np.cumsum(f) / SR; return 2*(ph % 1) - 1
def sine(f): return np.sin(2*np.pi*np.cumsum(f)/SR)
def write(name, x, stereo=False):
    x = np.asarray(x)
    sf.write(OUT + name + '.ogg', x, SR, format='OGG', subtype='VORBIS'); print(name, round(len(x)/SR, 1), 's')

FORMANTS_A = [(800, 140, 1.0), (1150, 160, .6), (2800, 320, .3), (3500, 380, .2)]
def voice(f0, formants=FORMANTS_A, breath=0.25):
    src = saw(f0); n = noise(len(f0)); out = np.zeros(len(f0))
    for f, bw, g in formants:
        out += g * bp(src, f-bw, f+bw) + breath * g * bp(n, f-bw, f+bw)
    return out

def scream(points, dur, drive=3.5, growl=70, lowmix=0.55):
    tt = T(dur); xs, ys = zip(*points)
    base = np.interp(tt, xs, ys)
    jit = lp(noise(len(tt)), 25); jit = jit / np.std(jit) * 0.025
    f0 = base * (1 + 0.025*np.sin(2*np.pi*6.5*tt) + jit)
    v = voice(f0) + lowmix * voice(f0*0.5*1.012) + 0.25 * voice(f0*1.5)
    v *= (0.65 + 0.35*np.sin(2*np.pi*growl*tt))
    a = np.minimum(1, tt/0.04) * np.minimum(1, (dur-tt)/0.35)
    v = np.tanh(norm(v, 1)*drive*a) * a
    return v

# --- gritos ---
sc = scream([(0, 350), (0.25, 1000), (0.8, 1250), (2.4, 1000), (3.2, 420)], 3.2)
write('scream', norm(reverb(pad(sc, 1.0), 1.6, .25)))
hurt = scream([(0, 900), (0.15, 1500), (0.7, 600)], 0.7, drive=4)
write('hurt', norm(reverb(pad(hurt, .5), 0.8, .2)))
death = scream([(0, 900), (0.15, 1300), (1.0, 700), (3.0, 200), (4.0, 85)], 4.0, drive=4, growl=45, lowmix=.8)
write('death', norm(reverb(pad(death, 1.5), 2.0, .3)))

# --- jumpscare ---
tt = T(2.0); n = len(tt)
boom = np.sin(2*np.pi*(38 + 60*np.exp(-tt*9))*tt) * np.exp(-tt*2.2)
scr = sum(saw(f*(1 - 0.12*tt/2) * (1 + 0.03*np.sin(2*np.pi*(9+i)*tt))) for i, f in enumerate([2300, 2437, 3100, 3511]))
scr = hp(scr, 1500) * env_ad(n, 0.005, 1.8)
nz = bp(noise(n), 2000, 9000) * env_ad(n, 0.003, 2.6)
ring = (np.sin(2*np.pi*1900*tt) * np.sin(2*np.pi*313*tt)) * env_ad(n, .003, 3)
hi = scream([(0, 1500), (0.4, 1900), (1.7, 800)], 1.7, drive=5)
hi = np.concatenate([hi, np.zeros(n - len(hi))])
js = 1.1*boom + 0.45*scr/ (np.max(np.abs(scr))+1e-9) + 0.7*nz/np.max(np.abs(nz)) + 0.3*ring + 0.9*hi
write('jumpscare', norm(np.tanh(norm(js, 1) * 3.2), 0.97))

# --- risa ---
dur = 3.0; tt = T(dur); n = len(tt)
f0 = np.zeros(n); amp = np.zeros(n)
for k in range(7):
    s = 0.15 + k*0.36; m = (tt >= s) & (tt < s+0.28); u = (tt[m]-s)/0.28
    f0[m] = (330 - 35*k) * (1 - 0.25*u); amp[m] = np.sin(np.pi*u)**0.6
f0[f0 == 0] = 200
lau = voice(f0, [(700, 120, 1), (1100, 150, .6), (2600, 300, .3)], .35) * amp
lau += 0.7 * voice(f0*0.5, [(500, 100, 1), (1000, 140, .5)], .2) * amp
write('laugh', norm(reverb(pad(np.tanh(norm(lau, 1)*2.2), 1.0), 1.5, .4), .85))

# --- susurros ---
dur = 4.0; tt = T(dur); n = len(tt)
nz = noise(n)
syl = np.zeros(n); t0 = 0.1
while t0 < dur-0.4:
    L = rng.uniform(.12, .32); k0, k1 = int(t0*SR), int((t0+L)*SR)
    syl[k0:k1] = np.hanning(k1-k0) * rng.uniform(.5, 1); t0 += L + rng.uniform(.03, .15)
w = np.zeros(n)
for lo in (1200, 2200, 3600):
    sweep = bp(nz, lo, lo*1.7); w += sweep * (0.5 + 0.5*np.sin(2*np.pi*rng.uniform(2, 5)*tt + rng.uniform(0, 6)))
w = w * syl + 0.15 * bp(nz, 300, 900) * syl
write('whisper', norm(reverb(pad(w, 1.2), 1.8, .45), .8))

# --- respiracion ---
dur = 3.4; tt = T(dur); n = len(tt)
e = np.exp(-((tt-0.9)/0.45)**2) + 0.85*np.exp(-((tt-2.3)/0.55)**2)
br = (bp(noise(n), 400, 3000) + 0.5*lp(noise(n), 500)) * e
write('breath', norm(reverb(pad(br, .8), 1.0, .25), .8))

# --- latido ---
tt = T(1.0); n = len(tt)
def thump(t0, g):
    x = np.zeros(n); m = tt >= t0; u = tt[m]-t0
    x[m] = np.sin(2*np.pi*(45 + 70*np.exp(-u*25))*u) * np.exp(-u*14) * g
    x[m] += lp(noise(m.sum()), 200) * np.exp(-u*40) * g * 0.8
    return x
hb = thump(0.0, 1.0) + thump(0.3, 0.75)
write('heartbeat', norm(hb, .95))

# --- paso humedo ---
tt = T(0.4); n = len(tt)
st = lp(noise(n), 700) * np.exp(-tt*22) + 0.8*np.sin(2*np.pi*(70+60*np.exp(-tt*30))*tt)*np.exp(-tt*18) + 0.4*bp(noise(n), 1500, 4000)*np.exp(-tt*60)
write('step', norm(st, .85))

# ================= MUSICA =================
def add(buf, sig, t0, gain=1.0, pan=.5):
    k = int(t0*SR); m = min(len(sig), buf.shape[0]-k)
    if m <= 0: return
    buf[k:k+m, 0] += sig[:m]*gain*(1-pan)*2*.5; buf[k:k+m, 1] += sig[:m]*gain*pan*2*.5
def fade_io(buf, a, b):
    n = buf.shape[0]; e = np.ones(n); ka, kb = int(a*SR), int(b*SR)
    e[:ka] = np.linspace(0, 1, ka); e[-kb:] = np.linspace(1, 0, kb); return buf * e[:, None]
def bell(f, d=5.0):
    tt = T(d); s = np.zeros(len(tt))
    for r, g, dec in [(1, 1, .9), (2.76, .6, 1.3), (5.4, .4, 1.8), (8.93, .25, 2.4)]:
        s += g*np.sin(2*np.pi*f*r*tt) * np.exp(-tt*dec)
    return s * np.minimum(1, tt/0.004)

# --- ambiente (40 s, estereo) ---
D = 40.0; tt = T(D); n = len(tt); amb = np.zeros((n, 2))
lfo = lambda r, ph=0: 0.5 + 0.5*np.sin(2*np.pi*r*tt + ph)
for f, g in [(55, .9), (55.4, .7), (77.8, .45), (82.4, .35), (110.7, .25)]:       # tritono sombrio
    s = np.sin(2*np.pi*f*tt) + 0.4*np.sin(2*np.pi*2*f*tt)
    amb[:, 0] += g*s*(0.5+0.5*lfo(.07, f)); amb[:, 1] += g*s*(0.5+0.5*lfo(.06, f+1))
pad_n = lp(noise(n), 260, 3) * 6 * lfo(.05)
amb[:, 0] += pad_n; amb[:, 1] += np.roll(pad_n, 4000)
for i, (f, g) in enumerate([(1396.9, .05), (1480.0, .05), (2217.5, .03), (2349.3, .03)]):   # cluster agudo
    gl = f * (1 + 0.01*np.sin(2*np.pi*.11*tt + i))
    s = sine(gl) * g * lfo(.09 + .02*i, i*1.7)
    amb[:, i % 2] += s
t0 = 3.0
while t0 < D-6:
    f = rng.choice([110, 116.5, 164.8, 185, 207.7, 233])
    add(amb, bell(f) * .18, t0, 1.0, rng.uniform(.15, .85)); t0 += rng.uniform(4, 8)
t0 = 6.0
while t0 < D-5:                                          # susurros lejanos
    wsp = bp(noise(int(3*SR)), 1500, 5000) * np.hanning(int(3*SR)) * (0.5+0.5*np.sin(2*np.pi*5*T(3)))
    add(amb, reverb(wsp, 1.2, .5) * .35, t0, 1, rng.uniform(.1, .9)); t0 += rng.uniform(7, 13)
amb = fade_io(amb, 4, 4); write('music_ambient', norm(amb, .7))

# --- persecucion (~22 s, estereo) ---
bpm = 128; beat = 60/bpm; nb = 46; D = nb*beat; n = int(D*SR) + SR; ch = np.zeros((n, 2))
def kick():
    t = T(.35); return np.sin(2*np.pi*(45+120*np.exp(-t*30))*t) * np.exp(-t*11)
def bass(f, d=.2):
    t = T(d); s = lp(saw(np.full(len(t), f)), 500) * np.exp(-t*9); return np.tanh(s*5)
def stab(fs, d=.16):
    t = T(d); s = sum(saw(np.full(len(t), f)) for f in fs); return lp(s, 3200) * np.exp(-t*18)
def snare():
    t = T(.18); return hp(noise(len(t)), 1800) * np.exp(-t*24)
pat = [55, 55, 58.27, 55, 55, 51.91, 55, 58.27]
for b in range(nb):
    t0 = b*beat; add(ch, kick(), t0, .9, .5)
    for k in range(2):
        add(ch, bass(pat[(b*2+k) % 8]), t0 + k*beat/2, .55, .5)
    if b % 2 == 1: add(ch, snare(), t0, .35, .5)
    if b % 2 == 0 and b > 3: add(ch, stab([220, 311.13, 466.16]), t0 + beat/2, .22, .25 if b % 4 == 0 else .75)
for b in range(4, nb-4, 8):                              # violines chirriantes
    t = T(beat*3); trem = .6 + .4*np.sin(2*np.pi*11*t)
    f = np.linspace(1568, 1661, len(t)) * (1 + .01*np.sin(2*np.pi*6*t))
    vio = (sine(f) + .5*sine(f*2) + .3*saw(f*1.003)*.3) * trem * np.minimum(1, t/.2) * np.minimum(1, (t[-1]-t)/.3)
    add(ch, vio, b*beat, .22, .3); add(ch, vio*np.interp(t, [0, t[-1]], [1, 1]), b*beat+beat*.5, .18, .7)
for b in range(0, nb-8, 16):                             # riser
    t = T(beat*8); r = sine(np.linspace(200, 2600, len(t))*(1 + .02*np.sin(2*np.pi*3*t))) * np.linspace(.0, 1, len(t))**2
    add(ch, r, b*beat, .22, .5)
ch = fade_io(ch[:int(D*SR)], 1.0, 1.5); write('music_chase', norm(np.tanh(ch*1.3), .75))
