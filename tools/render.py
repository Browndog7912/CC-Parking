"""Small isometric renderer for the generated block models, to check they look right."""
import json
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont

ASSETS = Path('/home/claude/ccparking/src/main/resources/assets/ccparking')


def load(name):
    return json.loads((ASSETS / f'models/block/{name}.json').read_text())


def tex(ref, textures):
    path = textures[ref[1:]].split(':')[1]
    return np.array(Image.open(ASSETS / f'textures/{path}.png').convert('RGBA'))


def corners(f, a, b):
    x1, y1, z1 = a
    x2, y2, z2 = b
    # top-left, top-right, bottom-left as seen from outside the face
    return {
        'north': ((x2, y2, z1), (x1, y2, z1), (x2, y1, z1)),
        'south': ((x1, y2, z2), (x2, y2, z2), (x1, y1, z2)),
        'west': ((x1, y2, z1), (x1, y2, z2), (x1, y1, z1)),
        'east': ((x2, y2, z2), (x2, y2, z1), (x2, y1, z2)),
        'up': ((x1, y2, z1), (x2, y2, z1), (x1, y2, z2)),
    }[f]


# camera looks from the front (north), slightly to the west and above
YAW, PITCH = np.radians(35), np.radians(28)
FWD = np.array([np.sin(YAW) * np.cos(PITCH), -np.sin(PITCH), np.cos(YAW) * np.cos(PITCH)])
RIGHT = np.array([-np.cos(YAW), 0, np.sin(YAW)])
UP = np.cross(RIGHT, FWD)
if UP[1] < 0:
    UP = -UP
SHADE = {'north': 0.9, 'west': 0.7, 'east': 0.7, 'south': 0.8, 'up': 1.0}


def render(parts, size=(420, 460), scale=9.0, center=(8, 16, 8)):
    w, h = size
    img = np.zeros((h, w, 4), np.uint8)
    img[:] = (232, 236, 240, 255)
    depth = np.full((h, w), 1e9)
    for model, offset in parts:
        for e in model['elements']:
            a = np.add(e['from'], offset)
            b = np.add(e['to'], offset)
            for f, face in e['faces'].items():
                if f == 'down':
                    continue
                tl, tr, bl = (np.array(p, float) - center for p in corners(f, a, b))
                normal = np.cross(bl - tl, tr - tl)
                if np.dot(normal, FWD) >= -1e-6:
                    continue
                proj = lambda p: np.array([w / 2 + np.dot(p, RIGHT) * scale, h / 2 - np.dot(p, UP) * scale])
                o, pu, pv = proj(tl), proj(tr) - proj(tl), proj(bl) - proj(tl)
                matrix = np.column_stack([pu, pv])
                if abs(np.linalg.det(matrix)) < 1e-6:
                    continue
                inv = np.linalg.inv(matrix)
                pts = np.array([o, o + pu, o + pv, o + pu + pv])
                lo = np.maximum(np.floor(pts.min(0)).astype(int), 0)
                hi = np.minimum(np.ceil(pts.max(0)).astype(int), [w - 1, h - 1])
                t = tex(face['texture'], model['textures'])
                u1, v1, u2, v2 = face['uv']
                d0, du, dv = np.dot(tl, FWD), np.dot(tr - tl, FWD), np.dot(bl - tl, FWD)
                for y in range(lo[1], hi[1] + 1):
                    for x in range(lo[0], hi[0] + 1):
                        s, r = inv @ (np.array([x + .5, y + .5]) - o)
                        if not (0 <= s <= 1 and 0 <= r <= 1):
                            continue
                        z = d0 + du * s + dv * r
                        if z >= depth[y, x]:
                            continue
                        tx = min(15, int(u1 + (u2 - u1) * min(s, .999)))
                        ty = min(15, int(v1 + (v2 - v1) * min(r, .999)))
                        c = t[ty, tx]
                        if c[3] == 0:
                            continue
                        depth[y, x] = z
                        img[y, x, :3] = (c[:3] * SHADE[f]).astype(np.uint8)
    return Image.fromarray(img)


boom = load('parking_barrier_boom')


def barrier():
    parts = [(load('parking_barrier_closed'), (0, 0, 0))]
    # The renderer draws the arm toward the barrier's right (-X on screen right here).
    for i in range(2):
        parts.append((boom, (-16 * (i + 1) - 8 + 0, 5, 0)))
    parts.append((boom, (-8, 5, 0)))
    return parts


tiles = [
    ('Parking Barrier', render(barrier(), scale=6.2, center=(-12, 12, 8))),
    ('Ticket Dispenser', render([(load('ticket_dispenser_item'), (0, 0, 0))], scale=11)),
    ('Payment Station', render([(load('payment_station_item'), (0, 0, 0))], scale=11)),
    ('Exit Station', render([(load('exit_station_item'), (0, 0, 0))], scale=11)),
]
sheet = Image.new('RGB', (840, 1000), (255, 255, 255))
draw = ImageDraw.Draw(sheet)
font = ImageFont.load_default(size=24)
for i, (label, tile) in enumerate(tiles):
    x, y = (i % 2) * 420, (i // 2) * 500
    sheet.paste(tile.convert('RGB'), (x, y + 40))
    draw.text((x + 16, y + 8), label, fill=(20, 20, 20), font=font)
sheet.save('/home/claude/ccparking-models.png')
