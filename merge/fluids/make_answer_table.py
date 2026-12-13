import json

T = json.load(open(r'merge\fluids\added_fluids.json', encoding='utf-8'))
O = {e['name']: e['ordinal'] for e in json.load(open(r'merge\fluids\original_fluids.json', encoding='utf-8'))}
M = {'FT_Liquid': 'L', 'FT_Viscous': 'V', 'FT_Gaseous': 'G', 'FT_Amat': 'A', 'FT_LeadContainer': 'D',
     'FT_NoContainer': 'N', 'FT_NoID': 'I', 'FT_Plasma': 'M', 'FT_Delicious': 'Y'}
STEPS = {'HEATABLE': 'H', 'COOLABLE': 'Q', 'PWRMOD': 'W'}


def short(e):
    out = []
    for t in e['traits']:
        b = t.split(':')
        k = b[0]
        if k == 'FT_Flammable':
            out.append('F' + b[1])
        elif k == 'FT_Combustible':
            out.append('C' + b[1][0])
        elif k == 'FT_Corrosive':
            out.append('K' + b[1])
        elif k == 'FT_Poison':
            out.append('P')
        elif k == 'FT_VentRadiation':
            out.append('R' + b[1].rstrip('F'))
        elif k == 'FT_Polluting':
            out.append('O')
        elif k == 'FT_Pheromone':
            out.append('H' + b[1])
        else:
            out.append(M[k])
    for s in e['steps']:
        out.append(STEPS[s.split(':')[0]])
    return ','.join(out)


for e in T:
    print('| %d | %d | %s | 0x%06X | %d | %s |' % (
        e['id'], O[e['name']], e['name'], e['color'], e['temp'], short(e)))
