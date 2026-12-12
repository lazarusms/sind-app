# Gera o ícone do app ("S." em Fraunces peso 280, opsz 144) como VectorDrawable.
# Uso: uv run --with fonttools tools/gen_launcher_icon.py
from fontTools.ttLib import TTFont
from fontTools.varLib.instancer import instantiateVariableFont
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.pens.boundsPen import BoundsPen
import pathlib

ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / "app/src/main/res"
font = TTFont(RES / "font/fraunces.ttf")
font = instantiateVariableFont(font, {"wght": 280, "opsz": 144, "SOFT": 0, "WONK": 0})
gs = font.getGlyphSet()
cmap = font.getBestCmap()
upm = font["head"].unitsPerEm
S = gs[cmap[ord("S")]]

bp = BoundsPen(gs)
S.draw(bp)
xmin, ymin, xmax, ymax = bp.bounds

# Ícone adaptativo: viewport 108, zona segura central de 66 (21..87).
CAP = 40.0  # altura do S no ícone
scale = CAP / (ymax - ymin)
dot_d = 0.17 * upm * scale          # ponto de 0,17em
gap = 0.04 * upm * scale            # 0,04em após a letra
total_w = (xmax - xmin) * scale + gap + dot_d
left = (108 - total_w) / 2
base = 54 + CAP / 2                 # linha de base (y para baixo)

def path_for(sc, ox, oy):
    pen = SVGPathPen(gs)
    tp = TransformPen(pen, (sc, 0, 0, -sc, ox - xmin * sc, oy + ymin * sc))
    S.draw(tp)
    return pen.getCommands()

s_path = path_for(scale, left, base)
cx = left + (xmax - xmin) * scale + gap + dot_d / 2
cy = base - dot_d / 2
r = dot_d / 2
dot_path = f"M{cx - r:.3f},{cy:.3f}a{r:.3f},{r:.3f} 0 1,0 {2*r:.3f},0a{r:.3f},{r:.3f} 0 1,0 {-2*r:.3f},0z"

def vector(body):
    return f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Gerado por tools/gen_launcher_icon.py — não editar à mão. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
{body}
</vector>
'''

fg = vector(f'''    <path android:fillColor="@color/sind_ink_fixed" android:pathData="{s_path}" />
    <path android:fillColor="@color/sind_highlight" android:pathData="{dot_path}" />''')
mono = vector(f'''    <path android:fillColor="#FF000000" android:pathData="{s_path}" />
    <path android:fillColor="#FF000000" android:pathData="{dot_path}" />''')

(RES / "drawable").mkdir(parents=True, exist_ok=True)
(RES / "drawable/ic_launcher_foreground.xml").write_text(fg)
(RES / "drawable/ic_launcher_monochrome.xml").write_text(mono)
print("ok", round(scale, 5), "dot", round(dot_d, 2))
