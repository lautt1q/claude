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
    x = np.ascontiguousarray(np.clip(np.nan_to_num(np.asarray(x, dtype=np.float64)), -1, 1).astype(np.float32))
    with sf.SoundFile(OUT + name + '.ogg', 'w', samplerate=SR, channels=(1 if x.ndim == 1 else x.shape[1]), format='OGG', subtype='VORBIS') as fh:
        for i in range(0, len(x), 8192):
            fh.write(np.ascontiguousarray(x[i:i+8192]))
    print(name, round(len(x)/SR, 1), 's')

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

import glob, os
for f in glob.glob(OUT + '*.ogg'): os.remove(f)
snd = {}
def mk(points, dur, name, rt=1.4, wet=.25, **kw):
    x = norm(reverb(pad(scream(points, dur, **kw), 1.0), rt, wet)); snd[name] = x; write(name, x); return x

# ---------------- MUCHOS GRITOS ----------------
mk([(0, 300), (0.2, 1100), (0.7, 1400), (2.0, 1200), (3.0, 500)], 3.0, 'scream_1', drive=4.5, growl=80)
mk([(0, 500), (0.5, 1700), (2.5, 1900), (3.5, 900)], 3.5, 'scream_2', drive=3, growl=120, lowmix=.3)
mk([(0, 150), (0.3, 420), (1.5, 380), (2.5, 160)], 2.5, 'scream_3', drive=5, growl=40, lowmix=1.0)
parts = []
for f in [1200, 1500, 1000, 1700, 1300]:
    parts.append(scream([(0, f*.6), (0.1, f), (0.45, f*.8)], 0.55, drive=5, growl=90)); parts.append(np.zeros(int(.07*SR)))
x = norm(reverb(pad(np.concatenate(parts), 1.0), 1.2, .25)); snd['scream_4'] = x; write('scream_4', x)
a = scream([(0, 400), (0.3, 1300), (2.2, 1100), (3.0, 300)], 3.0, drive=4)
b = scream([(0, 250), (0.4, 800), (2.0, 700), (3.0, 200)], 3.0, drive=5, growl=55, lowmix=1)
st = hp(noise(len(a)), 3000) * np.minimum(1, T(3.0)/0.1) * 0.15
x = norm(reverb(pad(np.tanh(norm(a + 0.9*b, 1)*2.5) + st, 1.0), 1.8, .35)); snd['scream_5'] = x; write('scream_5', x)
mk([(0, 900), (0.15, 1500), (0.7, 600)], 0.7, 'hurt_1', rt=.8, wet=.2, drive=4)
mk([(0, 700), (0.2, 1900), (0.9, 1000)], 0.9, 'hurt_2', rt=.8, wet=.2, drive=5, growl=100)
mk([(0, 900), (0.15, 1300), (1.0, 700), (3.0, 200), (4.0, 85)], 4.0, 'death', rt=2.0, wet=.3, drive=4, growl=45, lowmix=.8)

# aullido lejano
dur = 5.0; tt = T(dur)
f0 = np.interp(tt, [0, 1.2, 3.0, 5.0], [180, 520, 420, 170]) * (1 + 0.02*np.sin(2*np.pi*5*tt))
v = voice(f0, [(350, 90, 1), (800, 140, .6), (2400, 300, .1)], .15) * np.minimum(1, tt/.6) * np.minimum(1, (dur-tt)/1.0)
write('howl', norm(reverb(pad(np.tanh(norm(v, 1)*1.8), 1.5), 2.5, .5), .85))

# ---------------- JUMPSCARES ----------------
def make_js(freqs, hi_pts, seed):
    r2 = np.random.default_rng(seed)
    tt = T(2.0); n = len(tt)
    boom = np.sin(2*np.pi*(38 + 60*np.exp(-tt*9))*tt) * np.exp(-tt*2.2)
    scr = sum(saw(f*(1 - 0.12*tt/2) * (1 + 0.03*np.sin(2*np.pi*(9+i)*tt))) for i, f in enumerate(freqs))
    scr = hp(scr, 1500) * env_ad(n, 0.005, 1.8)
    nz = bp(r2.standard_normal(n), 2000, 9000) * env_ad(n, 0.003, 2.6)
    ring = (np.sin(2*np.pi*1900*tt) * np.sin(2*np.pi*313*tt)) * env_ad(n, .003, 3)
    hi = scream(hi_pts, 1.7, drive=5); hi = np.concatenate([hi, np.zeros(n-len(hi))])
    js = 1.1*boom + 0.45*scr/(np.max(np.abs(scr))+1e-9) + 0.7*nz/np.max(np.abs(nz)) + 0.3*ring + 0.9*hi
    return norm(np.tanh(norm(js, 1)*3.2), .97)
js1 = make_js([2300, 2437, 3100, 3511], [(0, 1500), (0.4, 1900), (1.7, 800)], 1)
js2 = make_js([1800, 2650, 3333, 4100], [(0, 1100), (0.3, 2100), (1.7, 600)], 2)
write('jumpscare_1', js1); write('jumpscare_2', js2)

# ---------------- PANTALLA DE MUERTE (5.5 s) ----------------
L = int(5.5*SR); mix = np.zeros(L)
def place(sig, t0, g):
    k = int(t0*SR); m = min(len(sig), L-k)
    if m > 0: mix[k:k+m] += sig[:m]*g
place(js1, 0.0, 1.0); place(snd['scream_5'], 0.15, .9); place(snd['scream_2'], 0.9, .8)
place(snd['scream_1'], 1.6, .8); place(snd['scream_4'], 2.6, .7); place(js2, 3.2, .8); place(snd['scream_3'], 3.6, .7)
tt = T(5.5); mix += 0.35 * bp(noise(L), 1500, 12000) * (np.exp(-tt*1.2) + 0.2)
mix = np.tanh(norm(mix, 1)*2.4) * np.minimum(1, (5.5-tt)/1.5)
write('death_scream', norm(mix, .98))

# ---------------- AMBIENTE ----------------
dur = 4.0; tt = T(dur); n = len(tt); nz = noise(n)
syl = np.zeros(n); t0 = 0.1
while t0 < dur-0.4:
    Ls = rng.uniform(.12, .32); k0, k1 = int(t0*SR), int((t0+Ls)*SR)
    syl[k0:k1] = np.hanning(k1-k0) * rng.uniform(.5, 1); t0 += Ls + rng.uniform(.03, .15)
w = np.zeros(n)
for lo in (1200, 2200, 3600):
    w += bp(nz, lo, lo*1.7) * (0.5 + 0.5*np.sin(2*np.pi*rng.uniform(2, 5)*tt + rng.uniform(0, 6)))
w = w * syl + 0.15 * bp(nz, 300, 900) * syl
write('whisper', norm(reverb(pad(w, 1.2), 1.8, .45), .8))
dur = 3.4; tt = T(dur); n = len(tt)
e = np.exp(-((tt-0.9)/0.45)**2) + 0.85*np.exp(-((tt-2.3)/0.55)**2)
write('breath', norm(reverb(pad((bp(noise(n), 400, 3000) + 0.5*lp(noise(n), 500)) * e, .8), 1.0, .25), .8))
tt = T(1.0); n = len(tt)
def thump(t0, g):
    x = np.zeros(n); m = tt >= t0; u = tt[m]-t0
    x[m] = np.sin(2*np.pi*(45 + 70*np.exp(-u*25))*u) * np.exp(-u*14) * g + lp(noise(m.sum()), 200) * np.exp(-u*40) * g * 0.8
    return x
write('heartbeat', norm(thump(0, 1.0) + thump(0.3, .75), .95))
tt = T(0.4); n = len(tt)
write('step', norm(lp(noise(n), 700)*np.exp(-tt*22) + 0.8*np.sin(2*np.pi*(70+60*np.exp(-tt*30))*tt)*np.exp(-tt*18) + 0.4*bp(noise(n), 1500, 4000)*np.exp(-tt*60), .85))

# ================= MUSICA =================
def add(buf, sig, t0, gain=1.0, pan=.5):
    k = int(t0*SR); m = min(len(sig), buf.shape[0]-k)
    if m <= 0: return
    buf[k:k+m, 0] += sig[:m]*gain*(1-pan); buf[k:k+m, 1] += sig[:m]*gain*pan
def fade_io(buf, a, b):
    n = buf.shape[0]; e = np.ones(n); ka, kb = int(a*SR), int(b*SR)
    e[:ka] = np.linspace(0, 1, ka); e[-kb:] = np.linspace(1, 0, kb); return buf * e[:, None]
def bell(f, d=5.0):
    tt = T(d); s = np.zeros(len(tt))
    for r, g, dec in [(1, 1, .9), (2.76, .6, 1.3), (5.4, .4, 1.8), (8.93, .25, 2.4)]:
        s += g*np.sin(2*np.pi*f*r*tt) * np.exp(-tt*dec)
    return s * np.minimum(1, tt/0.004)
def mbox(f, d=3.0):
    t = T(d)
    s = (np.sin(2*np.pi*f*t)*np.exp(-t*2.0) + .45*np.sin(2*np.pi*2*f*t)*np.exp(-t*3.2)
         + .18*np.sin(2*np.pi*3.01*f*t)*np.exp(-t*6) + .08*np.sin(2*np.pi*5.2*f*t)*np.exp(-t*9))
    return s * np.minimum(1, t/0.002)


def tape(x, rate, depth):
    n = len(x); i = np.arange(n, dtype=np.float64); A = depth*SR/(2*np.pi*rate)
    idx = np.clip(i + A*np.sin(2*np.pi*rate*i/SR), 0, n-1)
    if x.ndim == 1: return np.interp(idx, i, x)
    return np.stack([np.interp(idx, i, x[:, c]) for c in range(x.shape[1])], 1)
def eas_tone(d):
    t = T(d); s = (np.sin(2*np.pi*853*t) + np.sin(2*np.pi*960*t)) * 0.5
    return np.tanh(s*2.2) * np.minimum(1, t/0.01) * np.minimum(1, (d-t)/0.05)

# --- ambiente inquietante: caja de musica desafinada + drones + susurros + gritos lejanos (48 s) ---
D = 48.0; tt = T(D); n = len(tt); amb = np.zeros((n, 2))
lfo = lambda r, ph=0: 0.5 + 0.5*np.sin(2*np.pi*r*tt + ph)
for f, g in [(55, .8), (55.35, .7), (77.8, .4), (116.5, .2), (82.4, .3)]:
    s = np.sin(2*np.pi*f*tt) + 0.4*np.sin(2*np.pi*2*f*tt)
    amb[:, 0] += g*s*(0.4+0.6*lfo(.07, f)); amb[:, 1] += g*s*(0.4+0.6*lfo(.06, f+1))
pn = lp(noise(n), 260, 3) * 6 * lfo(.05); amb[:, 0] += pn; amb[:, 1] += np.roll(pn, 4000)
for i, (f, g) in enumerate([(1396.9, .05), (1480.0, .05), (2217.5, .03), (2349.3, .03)]):
    amb[:, i % 2] += sine(f*(1 + 0.01*np.sin(2*np.pi*.11*tt + i))) * g * lfo(.09 + .02*i, i*1.7)
mel = [(440, 1), (523.25, 1), (659.25, 2), (587.33, 1), (523.25, 1), (493.88, 2), (440, 1), (415.3, 1), (440, 3)]
beat = 0.66; t = 2.0; rep = 0
while t < D-6:
    for f, bts in mel:
        if t > D-5: break
        if not (rep >= 1 and rng.random() < 0.07*rep):
            ff = f*(1 + rng.normal(0, 0.003*(1+rep*2)))*(1 - 0.012*rep*rng.random())
            add(amb, mbox(ff)*.34, t, 1, 0.5+rng.uniform(-.25, .25))
        t += bts*beat
    t += 3.0; rep += 1
t0 = 8.0
while t0 < D-8:
    f = rng.choice([110, 116.5, 164.8, 185, 207.7, 233])
    add(amb, bell(f)[::-1]*.12, t0, 1, rng.uniform(.15, .85)); t0 += rng.uniform(9, 14)
t0 = 6.0
while t0 < D-5:
    wsp = bp(noise(int(3*SR)), 1500, 5000) * np.hanning(int(3*SR)) * (0.5+0.5*np.sin(2*np.pi*5*T(3)))
    add(amb, reverb(wsp, 1.2, .5)*.35, t0, 1, rng.uniform(.1, .9)); t0 += rng.uniform(7, 13)
for t0, key in [(21.0, 'scream_2'), (39.0, 'scream_1')]:         # gritos muy lejanos
    add(amb, lp(reverb(snd[key], 2.0, .6), 2500)*.16, t0, 1, rng.uniform(.2, .8))
amb = tape(amb, 0.31, 0.010); amb += (hp(noise(len(amb)), 4000)*0.02)[:, None]
amb = fade_io(amb, 4, 4); write('music_ambient', norm(amb, .7))

# --- persecucion: 150 bpm, bajos distorsionados, gritos y violines chirriantes (19.2 s) ---
bpm = 150; beat = 60/bpm; nb = 48; D = nb*beat; n = int(D*SR) + SR; ch = np.zeros((n, 2))
def kick(): t = T(.35); return np.sin(2*np.pi*(45+120*np.exp(-t*30))*t) * np.exp(-t*11)
def bass(f, d=.2): t = T(d); return np.tanh(lp(saw(np.full(len(t), f)), 500) * np.exp(-t*9) * 6)
def stab(fs, d=.16): t = T(d); return lp(sum(saw(np.full(len(t), f)) for f in fs), 3200) * np.exp(-t*18)
def snare(): t = T(.18); return hp(noise(len(t)), 1800) * np.exp(-t*24)
pat = [55, 55, 58.27, 55, 55, 51.91, 55, 58.27]
for b in range(nb):
    t0 = b*beat; add(ch, kick(), t0, .95, .5)
    for k in range(2): add(ch, bass(pat[(b*2+k) % 8]), t0 + k*beat/2, .6, .5)
    if b % 2 == 1: add(ch, snare(), t0, .4, .5)
    if b % 2 == 0 and b > 3: add(ch, stab([220, 311.13, 466.16]), t0 + beat/2, .25, .25 if b % 4 == 0 else .75)
for b in range(4, nb-4, 8):
    t = T(beat*3); trem = .6 + .4*np.sin(2*np.pi*11*t)
    f = np.linspace(1568, 1661, len(t)) * (1 + .01*np.sin(2*np.pi*6*t))
    vio = (sine(f) + .5*sine(f*2)) * trem * np.minimum(1, t/.2) * np.minimum(1, (t[-1]-t)/.3)
    add(ch, vio, b*beat, .22, .3); add(ch, vio, b*beat + beat*.5, .18, .7)
for b in range(0, nb-8, 16):
    t = T(beat*8); r = sine(np.linspace(200, 2600, len(t))*(1 + .02*np.sin(2*np.pi*3*t))) * np.linspace(0, 1, len(t))**2
    add(ch, r, b*beat, .22, .5)
short = scream([(0, 1300), (0.1, 1800), (0.7, 1200)], 0.8, drive=5, growl=90)
for b in range(2, nb-3, 6):
    add(ch, short, b*beat, .38, rng.uniform(.2, .8))
ch = ch[:int(D*SR)]
for b in range(6, nb-4, 12): add(ch, eas_tone(1.2), b*beat, .22, .5)
ch = tape(ch, 0.8, 0.006); ch += (hp(noise(len(ch)), 3500)*0.03)[:, None]
ch = fade_io(ch, 0.5, 1.2); write('music_chase', norm(np.tanh(ch*1.4), .78))

# ---------------- ANALOG HORROR: estatica, tono EAS, musica de "mirada fija" ----------------
tt = T(2.0); n = len(tt)
stat = bp(noise(n), 400, 14000)*np.exp(-tt*0.8) + 0.5*np.sin(2*np.pi*(3200-1200*tt)*tt)*(0.5+0.5*np.sin(2*np.pi*23*tt))*np.exp(-tt*1.2)
write('static', norm(np.tanh(norm(stat, 1)*2.5), .95))
write('eas', norm(reverb(pad(eas_tone(3.0), 1.0), 1.0, .2) * (0.8+0.2*np.sin(2*np.pi*6*T(4.0))), .9))
D = 7.0; tt = T(D); n = len(tt)
st = np.sin(2*np.pi*np.cumsum(np.linspace(40, 130, n))/SR) * 0.9 + 0.4*np.sin(2*np.pi*np.cumsum(np.linspace(41.5, 134, n))/SR)
st += 0.25*sine(np.linspace(1500, 3600, n)) * np.linspace(0, 1, n)**2
st += bp(noise(n), 800, 9000) * (np.linspace(0, 1, n)**3) * 0.4
for k in range(10):
    tk = k*0.7*(1 - 0.03*k); m = tt >= tk; u = tt[m]-tk
    st[m] += np.sin(2*np.pi*(45+70*np.exp(-u*25))*u) * np.exp(-u*14) * 0.8
st = tape(st, 0.5, 0.01)
write('music_stare', norm(np.tanh(norm(st, 1)*1.8) * np.minimum(1, (D-tt)/.6), .9))
