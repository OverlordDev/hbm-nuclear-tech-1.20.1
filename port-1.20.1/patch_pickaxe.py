import io

path = 'src/main/resources/data/minecraft/tags/blocks/mineable/pickaxe.json'
text = io.open(path, encoding='utf-8').read()
if 'orbusprecass_mineable' not in text:
    index = text.rstrip().rfind(']')
    head = text[:index].rstrip()
    tail = text[index:]
    if not head.endswith(','):
        head += ','
    text = head + '\n    "#hbm:orbusprecass_mineable"\n  ' + tail
    io.open(path, 'w', encoding='utf-8', newline='\n').write(text)
print(text[-320:])
