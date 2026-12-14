import json, pathlib, re, sys
root = pathlib.Path(__file__).resolve().parents[2]
recipes = root / 'src/main/resources/data/hbm/recipes'
lang = json.loads((root/'src/main/resources/assets/hbm/lang/en_us.json').read_text(encoding='utf-8'))
item_keys = {k[len('item.hbm.'):] for k in lang if k.startswith('item.hbm.')}
fluid_txt = (root/'src/main/java/com/hbm/port/api/fluid/HbmFluids.java').read_text(encoding='utf-8')
fluids = set(re.findall(r'public static final HbmFluid ([A-Z0-9_]+)', fluid_txt))
def chk_item(name):
    if name.startswith('hbm:'):
        assert name[4:] in item_keys, f'missing item {name}'
    assert name.startswith(('hbm:', 'minecraft:', 'forge:'))
def chk_fluid(name):
    assert name in fluids, f'missing fluid {name}'
def ing_item(name):
    chk_item(name); return {'item': name}
def ing_tag(tag):
    return {'tag': tag}
def grp(entries):
    out = []
    for ing, cnt in entries:
        out.append({'ingredient': ing, 'count': cnt})
    return out
def soldering(fname, toppings, pcb, solder, fluid, output, duration, consumption):
    obj = {'type': 'hbm:soldering', 'toppings': grp(toppings), 'pcb': grp(pcb), 'solder': grp(solder)}
    if fluid:
        chk_fluid(fluid[0]); obj['fluid'] = {'fluid': fluid[0], 'amount': fluid[1]}
    chk_item(output)
    obj['output'] = {'item': output, 'count': 1}
    obj['duration'] = duration; obj['consumption'] = consumption
    write(recipes/'soldering'/fname, obj)
def mixer(fname, output, out_amt, duration, in1=None, in2=None, solid=None, solid_count=1):
    chk_fluid(output)
    obj = {'type': 'hbm:mixer', 'output': {'fluid': output, 'amount': out_amt}, 'duration': duration}
    if in1:
        chk_fluid(in1[0]); obj['input1'] = {'fluid': in1[0], 'amount': in1[1]}
    if in2:
        chk_fluid(in2[0]); obj['input2'] = {'fluid': in2[0], 'amount': in2[1]}
    if solid is not None:
        obj['solid'] = solid; obj['solid_count'] = solid_count
    write(recipes/'mixer'/fname, obj)
def write(path, obj):
    assert not path.exists(), f'exists {path}'
    path.write_text(json.dumps(obj, indent=2) + '\n', encoding='utf-8')
    print('wrote', path.relative_to(root))
I = ing_item; T = ing_tag
WIRE = I('hbm:wire_fine_lead')
RUBBER = I('hbm:ingot_rubber')
HARDPLASTIC = T('hbm:any_hardplastic_ingot')
PLASTIC = T('hbm:any_plastic_ingot')
def c(suffix): return I(f'hbm:circuit_{suffix}')
# --- soldering: defaults lbsm=false (enableLBSM=false), no528=true (enable528=false)
soldering('circuit_advanced.json',
    [(c('chip'),16),(c('capacitor'),4)],
    [(c('pcb'),8),(RUBBER,2)],
    [(WIRE,8)], ('SULFURIC_ACID',1000), 'hbm:circuit_advanced', 300, 1000)
soldering('circuit_bismoid.json',
    [(c('chip_bismoid'),4),(c('chip'),16),(c('capacitor'),24)],
    [(c('pcb'),12),(HARDPLASTIC,2)],
    [(WIRE,12)], ('SOLVENT',1000), 'hbm:circuit_bismoid', 400, 10000)
soldering('circuit_quantum.json',
    [(c('chip_quantum'),4),(c('chip_bismoid'),16),(c('atomic_clock'),4)],
    [(c('pcb'),16),(HARDPLASTIC,4)],
    [(WIRE,16)], ('HELIUM4',1000), 'hbm:circuit_quantum', 400, 100000)
soldering('circuit_controller.json',
    [(c('chip'),32),(c('capacitor'),32),(c('capacitor_tantalium'),16)],
    [(c('controller_chassis'),1),(RUBBER,4)],
    [(WIRE,16)], ('PERFLUOROMETHYL',1000), 'hbm:circuit_controller', 400, 15000)
soldering('circuit_controller_advanced.json',
    [(c('chip_bismoid'),16),(c('capacitor_tantalium'),48),(c('atomic_clock'),1)],
    [(c('controller_chassis'),1),(HARDPLASTIC,4)],
    [(WIRE,24)], ('PERFLUOROMETHYL',4000), 'hbm:circuit_controller_advanced', 600, 25000)
soldering('circuit_controller_quantum.json',
    [(c('chip_quantum'),16),(c('chip_bismoid'),48),(c('atomic_clock'),8)],
    [(c('controller_advanced'),2),(I('hbm:upgrade_speed_3'),1)],
    [(WIRE,32)], ('PERFLUOROMETHYL_COLD',6000), 'hbm:circuit_controller_quantum', 600, 250000)
soldering('sat_chip.json',
    [(c('chip'),8),(c('capacitor'),2)],
    [(c('pcb'),2)],
    [(WIRE,4)], None, 'hbm:sat_chip', 100, 100)
for name, dust in [('upgrade_effect_1','hbm:powder_emerald'), ('upgrade_afterburn_1','hbm:powder_tungsten')]:
    soldering(f'{name}.json',
        [(c('vacuum_tube'),4),(c('capacitor'),1)],
        [(I('hbm:upgrade_template'),1),(I(dust),4)],
        [], None, f'hbm:{name}', 200, 1000)
for lower, higher in [('speed_1','speed_2'),('effect_1','effect_2'),('power_1','power_2'),('afterburn_1','afterburn_2')]:
    soldering(f'upgrade_{higher}.json',
        [(c('chip'),8),(c('capacitor'),4)],
        [(I(f'hbm:upgrade_{lower}'),1),(PLASTIC,4)],
        [], None, f'hbm:upgrade_{higher}', 300, 10000)
for lower, higher in [('speed_2','speed_3'),('effect_2','effect_3'),('power_2','power_3'),('afterburn_2','afterburn_3')]:
    soldering(f'upgrade_{higher}.json',
        [(c('chip'),16),(c('capacitor'),16)],
        [(I(f'hbm:upgrade_{lower}'),1),(RUBBER,4)],
        [], ('SOLVENT',500), f'hbm:upgrade_{higher}', 400, 25000)
# --- mixer
SULFUR = T('forge:dusts/sulfur'); SALTPETER = T('forge:dusts/saltpeter')
FLUORITE = T('forge:dusts/fluorite'); THORIUM = T('forge:dusts/thorium')
mixer('cryogel.json','CRYOGEL',2000,50,('COOLANT',1800),None,I('hbm:powder_ice'))
mixer('nitan.json','NITAN',1000,50,('KEROSENE',600),('MERCURY',200),I('hbm:powder_nitan_mix'))
mixer('fracksol_sulfuric_acid.json','FRACKSOL',1000,20,('SULFURIC_ACID',900),('PETROLEUM',100))
mixer('enderjuice.json','ENDERJUICE',100,100,('XPJUICE',500),None,I('hbm:powder_diamond'))
mixer('salient.json','SALIENT',1000,20,('SEEDSLURRY',500),('BLOOD',500))
mixer('colloid.json','COLLOID',500,20,('WATER',500),None,I('hbm:dust'))
mixer('phosgene.json','PHOSGENE',1000,20,('UNSATURATEDS',500),('CHLORINE',500))
mixer('mustardgas.json','MUSTARDGAS',1000,20,('REFORMGAS',750),('CHLORINE',250),SULFUR)
mixer('iongel.json','IONGEL',1000,50,('WATER',1000),('HYDROGEN',200),I('hbm:pellet_charged'))
mixer('egg.json','EGG',1000,50,('RADIOSOLVENT',500),None,I('minecraft:egg'))
mixer('fishoil.json','FISHOIL',100,50,None,None,[I('minecraft:cod'),I('minecraft:salmon'),I('minecraft:tropical_fish'),I('minecraft:pufferfish')])
mixer('sunfloweroil.json','SUNFLOWEROIL',100,50,None,None,I('minecraft:sunflower'))
mixer('fullerene.json','FULLERENE',250,50,('RADIOSOLVENT',500),None,I('hbm:ash_soot'))
mixer('solvent_from_naphtha.json','SOLVENT',1000,50,('NAPHTHA',500),('AROMATICS',500))
mixer('solvent_from_naphtha_crack.json','SOLVENT',1000,50,('NAPHTHA_CRACK',500),('AROMATICS',500))
mixer('solvent_from_naphtha_ds.json','SOLVENT',1000,50,('NAPHTHA_DS',500),('AROMATICS',500))
mixer('solvent_from_naphtha_coker.json','SOLVENT',1000,50,('NAPHTHA_COKER',500),('AROMATICS',500))
mixer('sulfuric_acid.json','SULFURIC_ACID',500,50,('PEROXIDE',800),None,SULFUR)
mixer('nitric_acid.json','NITRIC_ACID',1000,50,('SULFURIC_ACID',500),None,SALTPETER)
mixer('radiosolvent.json','RADIOSOLVENT',1000,50,('REFORMGAS',750),('CHLORINE',250))
mixer('schrabidic.json','SCHRABIDIC',16000,100,('SAS3',8000),('PEROXIDE',6000),I('hbm:pellet_charged'))
mixer('petroil.json','PETROIL',1000,30,('RECLAIMED',800),('LUBRICANT',200))
mixer('lubricant_from_heatingoil.json','LUBRICANT',1000,20,('HEATINGOIL',500),('UNSATURATEDS',500))
mixer('lubricant_from_fishoil.json','LUBRICANT',1000,20,('FISHOIL',800),('ETHANOL',200))
mixer('lubricant_from_sunfloweroil.json','LUBRICANT',1000,20,('SUNFLOWEROIL',800),('ETHANOL',200))
mixer('biofuel_from_fishoil.json','BIOFUEL',250,20,('FISHOIL',500),('WOODOIL',500))
mixer('biofuel_from_sunfloweroil.json','BIOFUEL',200,20,('SUNFLOWEROIL',500),('WOODOIL',500))
mixer('nitroglycerin_from_petroleum.json','NITROGLYCERIN',1000,20,('PETROLEUM',1000),('NITRIC_ACID',1000))
mixer('nitroglycerin_from_fishoil.json','NITROGLYCERIN',1000,20,('FISHOIL',500),('NITRIC_ACID',500))
mixer('thorium_salt.json','THORIUM_SALT',1000,30,('CHLORINE',1000),None,THORIUM)
mixer('syngas.json','SYNGAS',1000,50,('COALOIL',500),('STEAM',500))
mixer('oxyhydrogen_from_air.json','OXYHYDROGEN',1000,50,('HYDROGEN',500),('AIR',2000))
mixer('oxyhydrogen_from_oxygen.json','OXYHYDROGEN',1000,50,('HYDROGEN',500),('OXYGEN',500))
mixer('diesel_reform.json','DIESEL_REFORM',1000,50,('DIESEL',900),('REFORMATE',100))
mixer('diesel_crack_reform.json','DIESEL_CRACK_REFORM',1000,50,('DIESEL_CRACK',900),('REFORMATE',100))
mixer('kerosene_reform.json','KEROSENE_REFORM',1000,50,('KEROSENE',900),('REFORMATE',100))
mixer('chlorocalcite_solution.json','CHLOROCALCITE_SOLUTION',500,50,('WATER',250),('NITRIC_ACID',250),I('hbm:powder_chlorocalcite'))
mixer('chlorocalcite_mix.json','CHLOROCALCITE_MIX',1000,50,('CHLOROCALCITE_SOLUTION',500),('SULFURIC_ACID',500),I('hbm:powder_flux'))
mixer('lye.json','LYE',100,100,('WATER',100),None,I('hbm:ash_wood'))
mixer('alumina_from_fluorite.json','ALUMINA',200,40,('SODIUM_ALUMINATE',150),None,FLUORITE,3)
mixer('alumina_from_cryolite.json','ALUMINA',300,40,('SODIUM_ALUMINATE',150),None,I('hbm:chunk_cryolite'))
mixer('bitumen.json','BITUMEN',50,20,None,None,I('hbm:oil_tar'))
print('done')
