"""15초 숏츠용 배경음악 + 효과음을 numpy로 합성해 out/audio.wav 로 저장.
타이밍은 index.html 의 장면 타임라인과 맞춰져 있다."""
import numpy as np, wave, os

SR = 44100
DUR = 15.0
N = int(SR * DUR)
mus = np.zeros(N)
sfx = np.zeros(N)
rnd = np.random.default_rng(7)


def t_(d):
    return np.arange(int(SR * d)) / SR


def add(buf, start, sig, gain=1.0):
    i = int(start * SR)
    if i >= N:
        return
    sig = sig[: N - i]
    buf[i:i + len(sig)] += sig * gain


def env(n, a=0.005, r=None):
    e = np.ones(n)
    na = max(1, int(a * SR))
    e[:na] = np.linspace(0, 1, na)
    if r:
        nr = min(n, int(r * SR))
        e[-nr:] *= np.linspace(1, 0, nr)
    return e


def hz(note):  # MIDI → Hz
    return 440 * 2 ** ((note - 69) / 12)


# ---------- 악기 ----------
def pluck(f, d=0.6, bright=0.5):
    """카플러스-스트롱 (우쿨렐레 느낌)"""
    n = int(SR * d)
    p = max(2, int(SR / f))
    buf = rnd.uniform(-1, 1, p)
    out = np.empty(n)
    for i in range(n):
        out[i] = buf[i % p]
        buf[i % p] = 0.996 * (bright * buf[i % p] + (1 - bright) * buf[(i + 1) % p])
    return out * env(n, 0.002, 0.05)


def bell(f, d=0.8):
    tt = t_(d)
    s = np.sin(2 * np.pi * f * tt) + 0.35 * np.sin(2 * np.pi * f * 2.76 * tt) * np.exp(-tt * 9) + 0.2 * np.sin(2 * np.pi * f * 5.4 * tt) * np.exp(-tt * 14)
    return s * np.exp(-tt * 4.5) * env(len(tt), 0.002)


def bass(f, d=0.45):
    tt = t_(d)
    s = np.sin(2 * np.pi * f * tt) + 0.3 * np.sin(4 * np.pi * f * tt)
    return s * np.exp(-tt * 5) * env(len(tt), 0.004, 0.04)


def kick():
    tt = t_(0.25)
    f = 120 * np.exp(-tt * 18) + 45
    return np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-tt * 14)


def noise_burst(d, decay, hp=True):
    n = rnd.uniform(-1, 1, int(SR * d))
    if hp:
        n = np.diff(n, prepend=0)
    return n * np.exp(-t_(d) * decay)


def lowpass(x, a):
    y = np.empty_like(x)
    acc = 0.0
    for i, v in enumerate(x):
        acc += a * (v - acc)
        y[i] = acc
    return y


# ---------- 배경음악 (120 BPM, C - Am - F - G) ----------
BEAT = 0.5
chords = [[60, 64, 67], [57, 60, 64], [53, 57, 60], [55, 59, 62]]
roots = [36, 33, 29, 31]
melody = [  # (beat, midi, length beats) — 밝은 5음계 멜로디, 4마디 반복
    (0, 76, 1), (1, 79, 1), (2, 81, .5), (2.5, 79, .5), (3, 76, 1),
    (4, 72, 1), (5, 74, 1), (6, 76, 2),
    (8, 77, 1), (9, 81, 1), (10, 79, .5), (10.5, 77, .5), (11, 76, 1),
    (12, 74, 1), (13, 76, .5), (13.5, 74, .5), (14, 79, 2),
]
total_beats = 28  # 14초까지 반주, 마지막 1초는 엔딩 화음
for b in range(total_beats):
    bar = (b // 4) % 4
    tb = b * BEAT
    add(mus, tb, kick(), 0.55 if b % 2 == 0 else 0.0)
    if b % 2 == 1:
        add(mus, tb, noise_burst(0.12, 30), 0.18)  # 클랩
    add(mus, tb + BEAT / 2, noise_burst(0.05, 80), 0.08)  # 쉐이커
    add(mus, tb, bass(hz(roots[bar]), 0.45), 0.45)
    # 우쿨렐레 스트럼 (반박자 스트로크)
    for k, note in enumerate(chords[bar]):
        add(mus, tb + k * 0.012, pluck(hz(note), 0.45, 0.45), 0.16)
        add(mus, tb + BEAT / 2 + k * 0.012, pluck(hz(note + 12), 0.3, 0.45), 0.08)
for cycle in range(2):
    for beat, note, ln in melody:
        tb = (cycle * 16 + beat) * BEAT
        if tb < 14.0:
            add(mus, tb, bell(hz(note), min(1.2, ln * BEAT + .4)), 0.20)
# 엔딩 화음
for k, note in enumerate([60, 64, 67, 72, 76]):
    add(mus, 14.0 + k * 0.03, pluck(hz(note), 1.0, 0.5), 0.2)
    add(mus, 14.0 + k * 0.03, bell(hz(note + 12), 1.0), 0.1)
add(mus, 14.0, kick(), 0.6)


# ---------- 효과음 ----------
def whoosh(d=0.5, up=True):
    n = rnd.uniform(-1, 1, int(SR * d))
    tt = t_(d)
    a = (0.05 + 0.4 * (tt / d if up else 1 - tt / d))
    y = np.empty_like(n)
    acc = 0.0
    for i, v in enumerate(n):
        acc += a[i] * (v - acc)
        y[i] = acc
    return y * np.sin(np.pi * tt / d) ** 1.5 * 2.2


def pop(f0=500, f1=1200, d=0.09):
    tt = t_(d)
    f = f0 + (f1 - f0) * (tt / d)
    return np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-tt * 30) * env(len(tt), 0.001)


def boing(f0=180, f1=420, d=0.45):
    tt = t_(d)
    f = f0 + (f1 - f0) * (1 - np.exp(-tt * 9)) + 30 * np.sin(2 * np.pi * 14 * tt) * np.exp(-tt * 4)
    return np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-tt * 5) * env(len(tt), 0.003)


def slide_whistle(f0, f1, d):
    tt = t_(d)
    f = f0 * (f1 / f0) ** (tt / d) * (1 + 0.012 * np.sin(2 * np.pi * 6 * tt))
    return np.sin(2 * np.pi * np.cumsum(f) / SR) * env(len(tt), 0.02, 0.05)


def croak(d=0.16):
    tt = t_(d)
    f = 150 + 40 * np.sin(np.pi * tt / d)
    ph = np.cumsum(f) / SR
    saw = 2 * (ph % 1) - 1
    am = 0.5 + 0.5 * np.sign(np.sin(2 * np.pi * 38 * tt))
    return lowpass(saw * am, 0.25) * np.sin(np.pi * tt / d) * 2.0


def chime(base=84):
    s = np.zeros(int(SR * 1.2))
    for k, n in enumerate([0, 4, 7, 12, 16]):
        b = bell(hz(base + n), 0.9)
        i = int(k * 0.07 * SR)
        s[i:i + len(b)] += b[: len(s) - i]
    return s


def brush(d=0.9):
    n = rnd.uniform(-1, 1, int(SR * d))
    tt = t_(d)
    wob = 0.6 + 0.4 * np.abs(np.sin(2 * np.pi * 2.8 * tt))
    return lowpass(np.diff(n, prepend=0), 0.35) * wob * env(len(tt), 0.05, 0.15) * 1.4


def shing():
    tt = t_(0.9)
    s = sum(np.sin(2 * np.pi * f * tt) * np.exp(-tt * dcy) for f, dcy in [(2600, 5), (3920, 7), (5230, 9), (1750, 4)])
    return (s / 3 + noise_burst(0.9, 25) * 0.3) * env(len(tt), 0.001)


# 인트로
add(sfx, 0.0, slide_whistle(1400, 500, 0.5), 0.18)
add(sfx, 0.55, boing(140, 320, 0.4), 0.35)
add(sfx, 0.25, pop(), 0.35)
add(sfx, 0.5, pop(600, 1500), 0.35)
add(sfx, 1.1, pop(700, 1300), 0.3)
# 장면 전환 (붓 쓸기)
for T in [2.4, 5.6, 8.8, 12.0]:
    add(sfx, T - 0.3, whoosh(0.6), 0.5)
# 장면별
for k, T in enumerate([2.4, 5.6, 8.8]):
    add(sfx, T + 0.25, pop(450, 900), 0.3)       # 첫 줄 텍스트
    add(sfx, T + 0.45, pop(520, 1100), 0.3)      # 질문
    add(sfx, T + 0.7, whoosh(0.3, False), 0.25)  # 붓 날아옴
    add(sfx, T + 1.0, brush(0.9), 0.35)          # 붓질
    add(sfx, T + 1.9, chime(84 + [0, 2, 4][k]), 0.35)  # 정답 차임
    add(sfx, T + 1.95, pop(800, 1800), 0.3)
# 레서판다 등장
add(sfx, 2.5, boing(200, 520, 0.4), 0.3)
# 개구리 폴짝폴짝 + 개굴
add(sfx, 5.65, boing(260, 600, 0.3), 0.25)
add(sfx, 6.0, boing(260, 640, 0.3), 0.25)
add(sfx, 7.6, croak(), 0.5)
add(sfx, 7.82, croak(), 0.5)
# 몽실이 떨어짐 + 출렁
add(sfx, 8.85, slide_whistle(1600, 300, 0.42), 0.18)
add(sfx, 9.25, boing(110, 260, 0.6), 0.45)
# 아웃트로
for d in [0.05, 0.15, 0.25]:
    add(sfx, 12 + d, pop(500 + d * 2000, 1200 + d * 2000), 0.3)
for d in [0.55, 0.67, 0.79]:
    add(sfx, 12 + d, pop(900, 1600, 0.06), 0.25)
add(sfx, 12.8, shing(), 0.25)
add(sfx, 12.9, chime(79), 0.35)
add(sfx, 13.6, pop(600, 1300), 0.3)

mix_ = mus * 0.55 + sfx * 0.9
# 마지막 0.6초 페이드아웃
fo = int(0.6 * SR)
mix_[-fo:] *= np.linspace(1, 0, fo)
mix_[: int(0.02 * SR)] *= np.linspace(0, 1, int(0.02 * SR))
mix_ = np.tanh(mix_ / np.max(np.abs(mix_)) * 1.3) * 0.92
pcm = (mix_ * 32767).astype(np.int16)
os.makedirs(os.path.join(os.path.dirname(__file__), 'out'), exist_ok=True)
out = os.path.join(os.path.dirname(__file__), 'out', 'audio.wav')
with wave.open(out, 'wb') as w:
    w.setnchannels(1)
    w.setsampwidth(2)
    w.setframerate(SR)
    w.writeframes(pcm.tobytes())
print('saved', out)
