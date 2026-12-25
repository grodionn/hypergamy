"""Draws every picture of the mod. Run from the repository root: python art/make_art.py"""
import json, math, os, random
from PIL import Image, ImageDraw, ImageFont
A = 'src/main/resources/assets/hypergamy/'
PINK, BLUE, INK, PAPER = (181, 41, 121), (41, 167, 222), (24, 24, 28), (246, 242, 230)
# (woman row, man row), after the picture the mod is about
ARROWS = [(1, 0), (2, 0), (2, 1), (3, 0), (3, 1), (4, 0), (5, 0), (5, 2), (6, 1), (6, 2), (6, 3), (7, 2), (7, 3), (8, 1), (8, 3), (9, 3), (9, 4)]
W, H, S = 320, 512, 4

def person(d, x, y, h, colour, dress):
    u = h / 20
    d.ellipse([x - 2 * u, y, x + 2 * u, y + 4 * u], fill=colour)
    if dress:
        d.polygon([(x - 2.4*u, y + 4.6*u), (x + 2.4*u, y + 4.6*u), (x + 4.6*u, y + 14*u), (x - 4.6*u, y + 14*u)], fill=colour)
        for s in (-1, 1):
            d.line([(x + s*2.4*u, y + 5.4*u), (x + s*5*u, y + 11*u)], fill=colour, width=int(1.7*u))
            d.rectangle(sorted([x + s*.5*u, x + s*2.2*u])[:1] + [y + 14*u] + sorted([x + s*.5*u, x + s*2.2*u])[1:] + [y + 20*u], fill=colour)
    else:
        d.rounded_rectangle([x - 3.6*u, y + 4.6*u, x + 3.6*u, y + 12*u], int(1.4*u), fill=colour)
        for s in (-1, 1):
            d.line([(x + s*3.6*u, y + 5.6*u), (x + s*4.2*u, y + 12*u)], fill=colour, width=int(1.7*u))
            d.rectangle(sorted([x + s*.35*u, x + s*2.8*u])[:1] + [y + 11*u] + sorted([x + s*.35*u, x + s*2.8*u])[1:] + [y + 20*u], fill=colour)

def dashed(d, a, b, width, dash, gap):
    n = math.dist(a, b); ux, uy = (b[0]-a[0])/n, (b[1]-a[1])/n; t = 0
    while t < n:
        e = min(n, t + dash); d.line([(a[0]+ux*t, a[1]+uy*t), (a[0]+ux*e, a[1]+uy*e)], fill=INK, width=width); t += dash + gap
    for turn in (2.6, -2.6):
        ang = math.atan2(uy, ux) + turn; d.line([b, (b[0] + math.cos(ang)*11*S, b[1] + math.sin(ang)*11*S)], fill=INK, width=width)

def leaflet(W=W, H=H):
    im = Image.new('RGB', (W*S, H*S), PAPER); d = ImageDraw.Draw(im)
    font = ImageFont.truetype('C:/Windows/Fonts/ariblk.ttf', 40*S)
    d.text((W*S/2, 32*S), 'HYPERGAMY', font=font, fill=INK, anchor='mm')
    d.line([(20*S, 60*S), ((W-20)*S, 60*S)], fill=INK, width=3*S)
    y = lambda r: (70 + r * 43.4) * S
    for r in range(10):
        person(d, 46*S, y(r), 39*S, PINK, True); person(d, (W-46)*S, y(r), 39*S, BLUE, False)
    for f, t in ARROWS:
        dashed(d, (66*S, y(f) + 20*S), ((W-68)*S, y(t) + (16 + (f % 3) * 4)*S), int(2.2*S), 8*S, 4*S)
    d.rectangle([0, 0, W*S-1, H*S-1], outline=(196, 188, 168), width=4*S)
    return im.resize((W, H), Image.LANCZOS)

def save(im, path): os.makedirs(os.path.dirname(A + path), exist_ok=True); im.save(A + path, optimize=True)

page = leaflet()
item = Image.new('RGBA', (256, 256), PAPER + (255,)); item.paste(page.resize((160, 256), Image.LANCZOS), (0, 0)); save(item, 'textures/item/hypergamy.png')
# The icon is the picture itself, drawn square.
icon = leaflet(512, 512); icon.save('art/icon.png', optimize=True); icon.resize((256, 256), Image.LANCZOS).save('src/main/resources/icon.png', optimize=True)

# The back of the sheet: bare paper with the print showing through.
back = Image.blend(Image.new('RGB', (W, H), (232, 226, 208)), page.transpose(Image.FLIP_LEFT_RIGHT), .13)
sheet = Image.new('RGBA', (256, 256), PAPER + (255,)); sheet.paste(back.resize((160, 256), Image.LANCZOS), (0, 0)); save(sheet, 'textures/item/hypergamy_back.png')

# What the scene is made of: 4x4 cells of 16 pixels, in the order of client/Mesh.java.
random.seed(7); CELL = 16; scene = Image.new('RGBA', (64, 64))
def cell(i, colour): 
    for x in range(CELL):
        for y in range(CELL): scene.putpixel((i % 4 * CELL + x, i // 4 * CELL + y), colour(x, y))
def shade(c, k, a=255): return tuple(max(0, min(255, int(v * k))) for v in c) + (a,)
def edged(x, y): return 1.22 if y == 0 or x == 0 else .74 if y == 15 or x == 15 else 1
brush = [random.uniform(.92, 1.08) for _ in range(16)]
cell(0, lambda x, y: shade((98, 104, 116), brush[y] * edged(x, y) * (1.12 - y * .012)))                      # slide steel, brushed lengthwise
cell(1, lambda x, y: shade((44, 46, 52), random.uniform(.9, 1.1) * edged(x, y)))                              # frame
cell(2, lambda x, y: shade((132, 78, 40), (1 + .16 * math.sin(y * 1.1 + math.sin(x * .55) * 1.6)) * (.78 if (x + y) % 4 == 0 or (x - y) % 4 == 0 else 1) * edged(x, y)))  # chequered walnut
cell(3, lambda x, y: shade((226, 178, 74), (1.15 - y * .02) * edged(x, y)))                                   # brass
cell(4, lambda x, y: shade((250, 250, 246), .97 if edged(x, y) > 1 else edged(x, y) if edged(x, y) == 1 else .86)) # glove
cell(5, lambda x, y: shade((58, 152, 255), 1 + .1 * math.sin(x * .9 + y * .35) + (.12 if (x * 5 + y * 3) % 23 == 0 else 0), 205))                    # water
cell(6, lambda x, y: shade((255, 214 - abs(x - 7) * 9, 84 - abs(x - 7) * 8), 1))                              # flash
cell(7, lambda x, y: shade((186, 186, 190), random.uniform(.93, 1.05)))                                       # smoke
cell(8, lambda x, y: (255, 58, 48, 255))                                                                      # sight dot
cell(9, lambda x, y: shade((20, 20, 24), random.uniform(.9, 1.2)))                                            # ink
cell(10, lambda x, y: shade((26, 27, 32), random.uniform(.95, 1.1) * (1.6 if y == 0 else 1)))                 # dark edges
cell(11, lambda x, y: shade((176, 184, 198), brush[y] * edged(x, y)))                                         # bright steel
cell(12, lambda x, y: shade((206, 236, 255), random.uniform(.96, 1.04), 235))                               # foam
for i in range(13, 16): cell(i, lambda x, y: (255, 0, 255, 255))
save(scene, 'textures/entity/scene.png')

def box(a, b, faces):
    return {'from': a, 'to': b, 'faces': faces}

def model(name, elements, display):
    os.makedirs(A + 'models/item', exist_ok=True)
    json.dump({'gui_light': 'front', 'textures': {'0': f'hypergamy:item/{name}', '1': f'hypergamy:item/{name}_back', 'particle': f'hypergamy:item/{name}'}, 'elements': elements,
               'display': display}, open(A + f'models/item/{name}.json', 'w', newline='\n'), indent=1)

t = lambda r, m, s: {'rotation': r, 'translation': m, 'scale': [s]*3}
full = {'uv': [0, 0, 10, 16], 'texture': '#0'}; edge = {'uv': [15, 1, 16, 2], 'texture': '#0'}
model('hypergamy', [box([3, 0, 7.9], [13, 16, 8.1], {'north': {**full, 'texture': '#1'}, 'south': full, 'east': edge, 'west': edge, 'up': edge, 'down': edge})],
      {'gui': t([0, 0, 0], [0, 0, 0], 1), 'fixed': t([0, 180, 0], [0, 0, 0], 1), 'ground': t([0, 0, 0], [0, 3, 0], .6), 'head': t([0, 180, 0], [0, 13, 7], 1),
       'thirdperson_righthand': t([75, 230, 0], [0, 4, 3], .85), 'thirdperson_lefthand': t([75, 230, 0], [0, 4, 3], .85),
       'firstperson_righthand': t([0, -8, 0], [1, 3.6, 0], .55), 'firstperson_lefthand': t([0, -8, 0], [1, 3.6, 0], .55)})
page.save('art/preview.png')
