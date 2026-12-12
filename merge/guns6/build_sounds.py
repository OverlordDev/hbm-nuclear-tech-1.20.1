import io
import json
import os

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..', 'port-1.20.1'))
PATH = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'hbm', 'sounds.json')

with io.open(PATH, encoding='utf-8') as f:
    data = json.load(f)

entries = {
    'weapon.fire.tesla': {'category': 'player', 'sounds': [{'name': 'weapon/fire/tesla', 'stream': False}]},
    'weapon.fire.laserpistol': {'category': 'player', 'sounds': [{'name': 'weapon/fire/laserPistol', 'stream': False}]},
    'weapon.fire.laser': {'category': 'player', 'sounds': [{'name': 'weapon/fire/laser', 'stream': False}]},
    'entity.ufoblast': {'category': 'hostile', 'sounds': [{'name': 'entity/ufoblast', 'stream': False}]},
}
data.update(entries)

with io.open(PATH, 'w', encoding='utf-8', newline='\n') as f:
    json.dump(data, f, indent=2)
    f.write('\n')
print('sounds.json entries:', len(data))
