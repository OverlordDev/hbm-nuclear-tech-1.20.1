import shutil
from pathlib import Path

src = Path(r'C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-ammopress\src\main\resources\assets\hbm\textures')
dst = Path(r'C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-ammopress\port-1.20.1\src\main\resources\assets\hbm\textures')
pairs = [
    (src / 'blocks' / 'machine_autocrafter_top.png', dst / 'block' / 'machine_autocrafter_top.png'),
    (src / 'blocks' / 'machine_autocrafter_side.png', dst / 'block' / 'machine_autocrafter_side.png'),
    (src / 'blocks' / 'machine_autocrafter_bottom.png', dst / 'block' / 'machine_autocrafter_bottom.png'),
    (src / 'gui' / 'processing' / 'gui_ammo_press.png', dst / 'gui' / 'processing' / 'gui_ammo_press.png'),
    (src / 'gui' / 'processing' / 'gui_autocrafter.png', dst / 'gui' / 'processing' / 'gui_autocrafter.png'),
]
for a, b in pairs:
    b.parent.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(a, b)
    print(a.name, '->', b)
