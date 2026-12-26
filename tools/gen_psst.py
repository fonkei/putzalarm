"""Erzeugt assets/laute/psst.wav: ein geflüstertes „Psst“ (P-Knall, langes Zischen, kleines t).

Die Gerätestimme buchstabiert „Psst“ sonst als P, S, S, T (Konni, 26.12.2026).
Aufruf: python3 tools/gen_psst.py
"""
import math, random, struct, wave, os

SR = 22050
random.seed(7)
out = []

def silence(sec):
    out.extend([0.0] * int(SR * sec))

def burst(sec, amp, lp):
    """Kurzer Luftstoß: gefiltertes Rauschen mit schnellem Abklingen."""
    n = int(SR * sec); y = 0.0
    for i in range(n):
        y += lp * (random.uniform(-1, 1) - y)
        out.append(amp * y * math.exp(-i / (n * 0.25)))

def hiss(sec, amp):
    """Zischen „sss“: Rauschen mit Hochpass (Differenz) und etwas Glättung, sanft ein- und ausgeblendet."""
    n = int(SR * sec); prev = 0.0; y = 0.0
    for i in range(n):
        x = random.uniform(-1, 1)
        hp = x - prev; prev = x          # hohe Frequenzen betonen
        y += 0.55 * (hp - y)             # das Allerhöchste etwas weicher
        t = i / n
        env = min(1.0, t / 0.12) * min(1.0, (1 - t) / 0.25)
        out.append(amp * y * env)

silence(0.04)
burst(0.035, 0.55, 0.35)   # P
silence(0.03)
hiss(0.5, 0.42)            # ssss
silence(0.02)
burst(0.02, 0.35, 0.6)     # t
silence(0.08)

peak = max(abs(v) for v in out)
path = os.path.join(os.path.dirname(__file__), '..', 'app/src/main/assets/laute/psst.wav')
with wave.open(path, 'wb') as w:
    w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
    w.writeframes(b''.join(struct.pack('<h', int(v / peak * 0.8 * 32767)) for v in out))
print('geschrieben:', os.path.normpath(path), round(len(out) / SR, 2), 's')
