"""Generates textures, models, blockstates, language file and data files."""
import json
import random
from pathlib import Path

from PIL import Image, ImageDraw

PROJECT = Path('/home/claude/ccparking')
ROOT = PROJECT / 'shared/src/main/resources'
ASSETS = ROOT / 'assets/ccparking'
# Data packs differ between Minecraft versions, so each version gets its own copy.
DATA_TARGETS = {
    '1.20.1': (PROJECT / 'mc1.20.1/common/src/main/resources', False),
    '1.20.4': (PROJECT / 'mc1.20.4/common/src/main/resources', False),
    '1.21.1': (PROJECT / 'mc1.21.1/common/src/main/resources', True),
}
NS = 'ccparking'
random.seed(7)


def write(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2) + '\n')


def save(img, rel):
    p = ASSETS / rel
    p.parent.mkdir(parents=True, exist_ok=True)
    img.save(p)


# ---------------------------------------------------------------- textures
def noisy(color, amount=7):
    img = Image.new('RGBA', (16, 16))
    for x in range(16):
        for y in range(16):
            d = random.randint(-amount, amount)
            img.putpixel((x, y), tuple(max(0, min(255, c + d)) for c in color) + (255,))
    return img


def panel(color):
    img = noisy(color, 5)
    d = ImageDraw.Draw(img)
    light = tuple(min(255, c + 28) for c in color)
    dark = tuple(max(0, c - 38) for c in color)
    d.line([(0, 0), (15, 0)], fill=light)
    d.line([(0, 0), (0, 15)], fill=light)
    d.line([(0, 15), (15, 15)], fill=dark)
    d.line([(15, 0), (15, 15)], fill=dark)
    return img


def texture(name, img):
    save(img, f'textures/block/{name}.png')


texture('yellow', panel((232, 184, 36)))
texture('blue', panel((38, 98, 170)))
texture('gray', panel((92, 98, 108)))
texture('metal', panel((168, 174, 182)))
texture('dark', noisy((38, 40, 46), 4))

stripes = Image.new('RGBA', (16, 16), (240, 240, 240, 255))
d = ImageDraw.Draw(stripes)
d.rectangle([0, 0, 7, 15], fill=(204, 38, 38, 255))
texture('stripes', stripes)

for name, color in (('lamp_red', (235, 48, 48)), ('lamp_green', (50, 220, 90))):
    img = noisy(color, 6)
    ImageDraw.Draw(img).rectangle([3, 3, 7, 7], fill=tuple(min(255, c + 80) for c in color) + (255,))
    texture(name, img)


# Front-of-machine decals. Each fills a whole face.
def screen(lines_color, symbol):
    img = Image.new('RGBA', (16, 16), (14, 34, 40, 255))
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 15, 15], outline=(22, 22, 26, 255))
    symbol(d, lines_color)
    return img


def emerald_symbol(d, c):
    d.polygon([(7, 2), (11, 5), (11, 9), (7, 12), (4, 9), (4, 5)], fill=(40, 205, 95, 255))
    d.line([(6, 5), (6, 8)], fill=(190, 255, 210, 255))
    d.line([(3, 13), (12, 13)], fill=c)


def arrow_symbol(d, c):
    d.rectangle([3, 6, 9, 9], fill=c)
    d.polygon([(9, 3), (13, 7), (13, 8), (9, 12)], fill=c)


texture('screen_pay', screen((120, 230, 255, 255), emerald_symbol))
texture('screen_exit', screen((255, 190, 60, 255), arrow_symbol))

# "P" sign
sign = Image.new('RGBA', (16, 16), (28, 78, 190, 255))
d = ImageDraw.Draw(sign)
d.rectangle([0, 0, 15, 15], outline=(240, 240, 240, 255))
d.rectangle([4, 3, 6, 12], fill=(255, 255, 255, 255))
d.rectangle([7, 3, 10, 4], fill=(255, 255, 255, 255))
d.rectangle([10, 4, 11, 7], fill=(255, 255, 255, 255))
d.rectangle([7, 7, 10, 8], fill=(255, 255, 255, 255))
texture('sign_p', sign)

# keypad
keys = Image.new('RGBA', (16, 16), (60, 62, 70, 255))
d = ImageDraw.Draw(keys)
for row in range(4):
    for col in range(3):
        x, y = 1 + col * 5, 1 + row * 4
        d.rectangle([x, y, x + 3, y + 2], fill=(205, 208, 214, 255))
texture('keypad', keys)

# ticket item
ticket = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
d = ImageDraw.Draw(ticket)
d.rectangle([3, 1, 12, 14], fill=(244, 238, 214, 255), outline=(120, 104, 70, 255))
d.rectangle([4, 2, 11, 4], fill=(28, 78, 190, 255))
for y in (6, 8):
    d.line([(5, y), (10, y)], fill=(120, 120, 120, 255))
for x in (5, 7, 8, 10):
    d.line([(x, 10), (x, 12)], fill=(30, 30, 30, 255))
save(ticket, 'textures/item/parking_ticket.png')

# wrench item: open jaws top right, handle down to the bottom left
wrench = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
d = ImageDraw.Draw(wrench)
d.line([(3, 12), (10, 5)], fill=(60, 64, 72, 255), width=4)
d.ellipse([7, 1, 14, 8], fill=(60, 64, 72, 255))
d.line([(3, 12), (10, 5)], fill=(178, 184, 194, 255), width=2)
d.ellipse([8, 2, 13, 7], fill=(178, 184, 194, 255))
d.polygon([(11, 4), (13, 0), (15, 0), (15, 3)], fill=(0, 0, 0, 0))
d.line([(3, 12), (5, 10)], fill=(204, 38, 38, 255), width=2)
save(wrench, 'textures/item/parking_wrench.png')

# payment GUI (176x166 inside a 256x256 sheet)
gui = Image.new('RGBA', (256, 256), (0, 0, 0, 0))
d = ImageDraw.Draw(gui)
d.rectangle([0, 0, 175, 165], fill=(198, 198, 198, 255), outline=(0, 0, 0, 255))
d.line([(1, 1), (174, 1)], fill=(255, 255, 255, 255), width=2)
d.line([(1, 1), (1, 164)], fill=(255, 255, 255, 255), width=2)
d.line([(2, 163), (174, 163)], fill=(85, 85, 85, 255), width=2)
d.line([(173, 2), (173, 164)], fill=(85, 85, 85, 255), width=2)


def slot(x, y):
    d.rectangle([x - 1, y - 1, x + 16, y + 16], fill=(139, 139, 139, 255))
    d.line([(x - 1, y - 1), (x + 16, y - 1)], fill=(55, 55, 55, 255))
    d.line([(x - 1, y - 1), (x - 1, y + 16)], fill=(55, 55, 55, 255))
    d.line([(x - 1, y + 16), (x + 16, y + 16)], fill=(255, 255, 255, 255))
    d.line([(x + 16, y - 1), (x + 16, y + 16)], fill=(255, 255, 255, 255))


slot(22, 22)
slot(22, 50)
for row in range(3):
    for col in range(9):
        slot(8 + col * 18, 84 + row * 18)
for col in range(9):
    slot(8 + col * 18, 142)
# small hints left of the two slots: a ticket and an emerald
d.rectangle([7, 24, 15, 36], fill=(244, 238, 214, 255), outline=(90, 90, 90, 255))
d.line([(9, 28), (13, 28)], fill=(28, 78, 190, 255))
d.polygon([(11, 51), (15, 55), (15, 61), (11, 65), (7, 61), (7, 55)], fill=(40, 190, 90, 255))
save(gui, 'textures/gui/payment_station.png')

icon = sign.resize((128, 128), Image.NEAREST)
save(icon, 'icon.png')


# ---------------------------------------------------------------- models
FACES = ('north', 'south', 'east', 'west', 'up', 'down')


def box(frm, to, tex, front=None, faces=None):
    """A cuboid. `front` puts a decal over the whole north face."""
    x1, y1, z1 = frm
    x2, y2, z2 = to

    def span(a, b):
        size = min(16, b - a)
        start = max(0, min(a % 16, 16 - size))
        return start, start + size

    out = {}
    for f in faces or FACES:
        if f in ('north', 'south'):
            (u1, u2), (v1, v2) = span(x1, x2), span(16 - (y2 % 16 or 16), 16 - (y2 % 16 or 16) + (y2 - y1))
        elif f in ('east', 'west'):
            (u1, u2), (v1, v2) = span(z1, z2), span(16 - (y2 % 16 or 16), 16 - (y2 % 16 or 16) + (y2 - y1))
        else:
            (u1, u2), (v1, v2) = span(x1, x2), span(z1, z2)
        out[f] = {'texture': '#' + tex, 'uv': [u1, v1, u2, v2]}
    if front:
        out['north'] = {'texture': '#' + front, 'uv': [0, 0, 16, 16]}
    return {'from': list(frm), 'to': list(to), 'faces': out}


def model(name, elements, particle, display=None):
    used = sorted({f['texture'][1:] for e in elements for f in e['faces'].values()})
    textures = {t: f'{NS}:block/{t}' for t in used}
    textures['particle'] = f'{NS}:block/{particle}'
    m = {'parent': 'block/block', 'textures': textures, 'elements': elements}
    if display:
        m['display'] = display
    write(ASSETS / f'models/block/{name}.json', m)


# Ticket dispenser: slim yellow pillar, big green button, P sign on top.
dispenser_lower = [
    box((3, 0, 4), (13, 2, 13), 'dark'),
    box((4, 2, 5), (12, 16, 12), 'yellow'),
    box((6, 5, 4.5), (10, 10, 5), 'metal'),
]
dispenser_upper = [
    box((3, 0, 4), (13, 10, 12), 'yellow'),
    box((5, 2, 3), (11, 3, 4), 'dark'),            # ticket mouth
    box((6, 1.75, 2.5), (10, 2.25, 3), 'metal'),
    box((6, 5, 3), (10, 8, 4), 'lamp_green'),      # button
    box((4, 10, 5), (12, 11, 11), 'dark'),
    box((4, 11, 7), (12, 16, 9), 'blue', front='sign_p'),
]

# Payment station: wide blue kiosk with screen, keypad and emerald slot.
payment_lower = [
    box((1, 0, 3), (15, 2, 13), 'dark'),
    box((2, 2, 4), (14, 16, 12), 'blue'),
    box((4, 5, 3), (12, 6, 4), 'metal'),           # change tray
    box((4, 6, 3.5), (12, 9, 4), 'dark'),
    box((6, 11, 3.5), (10, 14, 4), 'metal'),
]
payment_upper = [
    box((2, 0, 4), (14, 13, 12), 'blue'),
    box((3, 6, 3), (11, 12, 4), 'metal', front='screen_pay'),
    box((3, 1, 3), (8, 5, 4), 'dark', front='keypad'),
    box((10, 2, 3), (13, 5, 4), 'metal'),
    box((11, 2.5, 2.75), (12, 4.5, 3), 'lamp_green'),   # emerald slot
    box((12, 8, 3.5), (13, 11, 4), 'dark'),
    box((1, 13, 2), (15, 15, 13), 'metal'),             # hood
    box((5, 15, 7), (11, 16, 9), 'dark'),
]

# Exit station: grey pillar with an angled-looking head and a red/orange lamp.
exit_lower = [
    box((3, 0, 4), (13, 2, 13), 'dark'),
    box((5, 2, 6), (11, 16, 11), 'metal'),
]
exit_upper = [
    box((5, 0, 6), (11, 2, 11), 'metal'),
    box((2, 2, 4), (14, 13, 12), 'gray'),
    box((4, 7, 3), (12, 12, 4), 'dark', front='screen_exit'),
    box((4, 4, 3), (12, 5.5, 4), 'dark'),          # ticket slot
    box((5, 4.5, 2.75), (11, 5, 3), 'metal'),
    box((2, 13, 3), (14, 14, 13), 'dark'),
    box((6, 14, 6), (10, 16, 10), 'lamp_red'),
]

TALL_DISPLAY = {
    'gui': {'rotation': [30, 225, 0], 'translation': [0, -2.5, 0], 'scale': [0.4, 0.4, 0.4]},
    'ground': {'translation': [0, 2, 0], 'scale': [0.2, 0.2, 0.2]},
    'fixed': {'translation': [0, -3, 0], 'scale': [0.4, 0.4, 0.4]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.28, 0.28, 0.28]},
    'firstperson_righthand': {'rotation': [0, 135, 0], 'scale': [0.3, 0.3, 0.3]},
}


def shifted(elements, dy):
    out = json.loads(json.dumps(elements))
    for e in out:
        e['from'][1] += dy
        e['to'][1] += dy
    return out


for name, lower, upper, particle in (
        ('ticket_dispenser', dispenser_lower, dispenser_upper, 'yellow'),
        ('payment_station', payment_lower, payment_upper, 'blue'),
        ('exit_station', exit_lower, exit_upper, 'gray')):
    model(f'{name}_lower', lower, particle)
    model(f'{name}_upper', upper, particle)
    model(f'{name}_item', lower + shifted(upper, 16), particle, TALL_DISPLAY)
    variants = {}
    for facing, rot in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
        for half in ('lower', 'upper'):
            v = {'model': f'{NS}:block/{name}_{half}'}
            if rot:
                v['y'] = rot
            variants[f'facing={facing},half={half}'] = v
    write(ASSETS / f'blockstates/{name}.json', {'variants': variants})
    write(ASSETS / f'models/item/{name}.json', {'parent': f'{NS}:block/{name}_item'})


# Barrier post; the lamp shows red when closed and green when open.
def post(lamp):
    return [
        box((3, 0, 3), (13, 2, 13), 'dark'),
        box((4, 2, 4), (12, 11, 12), 'yellow'),
        box((4.5, 11, 4.5), (11.5, 15, 11.5), 'dark'),
        box((4, 15, 4), (12, 16, 12), 'yellow'),
        box((6, 16, 6), (10, 18, 10), lamp),
        box((6, 6, 3.5), (10, 9, 4), lamp),
    ]


model('parking_barrier_closed', post('lamp_red'), 'yellow')
model('parking_barrier_open', post('lamp_green'), 'yellow')
variants = {}
for facing, rot in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
    for is_open in ('false', 'true'):
        v = {'model': f'{NS}:block/parking_barrier_{"open" if is_open == "true" else "closed"}'}
        if rot:
            v['y'] = rot
        variants[f'facing={facing},open={is_open}'] = v
write(ASSETS / 'blockstates/parking_barrier.json', {'variants': variants})

# One block-long piece of boom, used by the renderer.
boom = [box((0, 6.75, 6.75), (16, 9.25, 9.25), 'stripes')]
for f in boom[0]['faces']:
    boom[0]['faces'][f]['uv'] = [0, 0, 16, 3] if f not in ('east', 'west') else [0, 0, 3, 3]
model('parking_barrier_boom', boom, 'stripes')
write(ASSETS / 'blockstates/parking_barrier_arm.json', {'variants': {
    'display=true': {'model': f'{NS}:block/parking_barrier_boom'},
    'display=false': {'model': f'{NS}:block/parking_barrier_boom'},
}})

# Barrier item: post with a short lowered arm.
item_arm = box((11, 11.75, 6.75), (30, 14.25, 9.25), 'stripes')
for f in item_arm['faces']:
    item_arm['faces'][f]['uv'] = [0, 0, 16, 3] if f not in ('east', 'west') else [0, 0, 3, 3]
model('parking_barrier_item', post('lamp_red') + [item_arm], 'yellow', {
    'gui': {'rotation': [30, 225, 0], 'translation': [2.5, -1, 0], 'scale': [0.46, 0.46, 0.46]},
    'ground': {'translation': [0, 3, 0], 'scale': [0.25, 0.25, 0.25]},
    'fixed': {'scale': [0.45, 0.45, 0.45]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.3, 0.3, 0.3]},
    'firstperson_righthand': {'rotation': [0, 135, 0], 'scale': [0.35, 0.35, 0.35]},
})
write(ASSETS / 'models/item/parking_barrier.json', {'parent': f'{NS}:block/parking_barrier_item'})
write(ASSETS / 'models/item/parking_ticket.json',
      {'parent': 'item/generated', 'textures': {'layer0': f'{NS}:item/parking_ticket'}})

write(ASSETS / 'models/item/parking_wrench.json',
      {'parent': 'item/handheld', 'textures': {'layer0': f'{NS}:item/parking_wrench'}})

# ---------------------------------------------------------------- language
write(ASSETS / 'lang/en_us.json', {
    'itemGroup.ccparking': 'CC: Parking',
    'block.ccparking.parking_barrier': 'Parking Barrier',
    'block.ccparking.parking_barrier_arm': 'Parking Barrier Arm',
    'block.ccparking.ticket_dispenser': 'Parking Ticket Dispenser',
    'block.ccparking.payment_station': 'Parking Payment Station',
    'block.ccparking.exit_station': 'Parking Exit Station',
    'item.ccparking.parking_ticket': 'Parking Ticket',
    'tooltip.ccparking.blank': 'Blank ticket',
    'tooltip.ccparking.serial': 'Ticket #%s',
    'tooltip.ccparking.paid': 'Paid',
    'tooltip.ccparking.unpaid': 'Not paid',
    'message.ccparking.no_barrier': 'No parking barrier within 8 blocks',
    'message.ccparking.wait': 'Barrier is open, please wait',
    'message.ccparking.ticket_issued': 'Take your ticket. Pay before you leave.',
    'message.ccparking.hold_ticket': 'Hold your parking ticket',
    'message.ccparking.pay_first': 'Please pay %s emerald(s) at a payment station',
    'message.ccparking.goodbye': 'Thank you, drive safely',
    'message.ccparking.not_owner': 'Only the owner can collect the emeralds',
    'message.ccparking.collected': 'Collected %s emerald(s)',
    'message.ccparking.arm_length': 'Barrier arm length: %s',
    'item.ccparking.parking_wrench': 'Parking Wrench',
    'tooltip.ccparking.lot': 'Lot: %s',
    'message.ccparking.wrong_lot': 'This ticket is for a different parking lot',
    'message.ccparking.not_owner_settings': 'Only the owner can change these settings',
    'gui.ccparking.wrong_lot': 'Wrong lot',
    'gui.ccparking.wrong_lot_hint': 'Not accepted here',
    'gui.ccparking.save': 'Save',
    'gui.ccparking.lot': 'Lot name',
    'gui.ccparking.lot.hint': 'Machines with the same lot name and owner share tickets',
    'gui.ccparking.price': 'Price per minute',
    'gui.ccparking.price.hint': 'Emeralds, decimals allowed: 0.2 is 1 emerald per 5 minutes',
    'gui.ccparking.free': 'Free minutes',
    'gui.ccparking.free.hint': 'Stays up to this long cost nothing',
    'gui.ccparking.grace': 'Minutes to leave',
    'gui.ccparking.grace.hint': 'Time to reach the exit after paying (at least 1)',
    'message.ccparking.control_on': 'Computer control: ON',
    'message.ccparking.control_off': 'Computer control: OFF',
    'gui.ccparking.control.on': 'Computer control: On',
    'gui.ccparking.control.off': 'Computer control: Off',
    'gui.ccparking.control.hint': 'Off: computers can only read. On: computers can change settings.',
    'gui.ccparking.pay': 'Pay',
    'gui.ccparking.insert': 'Insert your ticket',
    'gui.ccparking.time': 'Parked: %sm %ss',
    'gui.ccparking.fee': 'Fee: %s emerald(s)',
    'gui.ccparking.paid': 'Paid',
    'gui.ccparking.take': 'Go to the exit',
    'gui.ccparking.overstayed': 'Exit time expired',
})

# ---------------------------------------------------------------- data
MACHINES = ('parking_barrier', 'ticket_dispenser', 'payment_station', 'exit_station')


def write_data(root, modern):
    """modern = 1.21 layout: singular folder names and recipe results use "id"."""
    data = root / 'data/ccparking'
    loot_dir = 'loot_table' if modern else 'loot_tables'
    recipe_dir = 'recipe' if modern else 'recipes'
    tag_dir = 'tags/block' if modern else 'tags/blocks'

    for name in MACHINES:
        pool = {
            'rolls': 1,
            'entries': [{'type': 'minecraft:item', 'name': f'{NS}:{name}'}],
            'conditions': [{'condition': 'minecraft:survives_explosion'}],
        }
        if name != 'parking_barrier':
            pool['conditions'].append({
                'condition': 'minecraft:block_state_property',
                'block': f'{NS}:{name}',
                'properties': {'half': 'lower'},
            })
        write(data / f'{loot_dir}/blocks/{name}.json', {'type': 'minecraft:block', 'pools': [pool]})

    def recipe(name, pattern, key):
        result = {'id' if modern else 'item': f'{NS}:{name}', 'count': 1}
        write(data / f'{recipe_dir}/{name}.json', {
            'type': 'minecraft:crafting_shaped',
            'category': 'redstone',
            'pattern': pattern,
            'key': {k: {'item': f'minecraft:{v}'} for k, v in key.items()},
            'result': result,
        })

    recipe('parking_barrier', ['RWR', 'IP ', 'I  '],
           {'R': 'red_dye', 'W': 'white_dye', 'I': 'iron_ingot', 'P': 'piston'})
    recipe('ticket_dispenser', ['IPI', 'IRI', 'III'],
           {'I': 'iron_ingot', 'P': 'paper', 'R': 'redstone'})
    recipe('payment_station', ['IGI', 'IEI', 'IRI'],
           {'I': 'iron_ingot', 'G': 'glass_pane', 'E': 'emerald', 'R': 'redstone'})
    recipe('parking_wrench', ['I I', ' I ', ' I '], {'I': 'iron_ingot'})
    recipe('exit_station', ['IGI', 'IPI', 'IRI'],
           {'I': 'iron_ingot', 'G': 'glass_pane', 'P': 'paper', 'R': 'redstone'})

    write(root / f'data/minecraft/{tag_dir}/mineable/pickaxe.json', {
        'replace': False,
        'values': [f'{NS}:{n}' for n in MACHINES],
    })


for version, (root, modern) in DATA_TARGETS.items():
    write_data(root, modern)
print('assets written')
