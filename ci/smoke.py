"""Запускает сервер с модом и проверяет поляну, биом, босса и лут через RCON."""
import os, re, socket, struct, subprocess, sys, time

os.makedirs('run', exist_ok=True)
open('run/eula.txt', 'w').write('eula=true\n')
open('run/server.properties', 'w').write(
    'enable-rcon=true\nrcon.password=test\nrcon.port=25575\nonline-mode=false\nlevel-seed=12345\nmax-tick-time=-1\n')
log = open('server.log', 'w')
server = subprocess.Popen(['gradle', 'runServer'], stdout=log, stderr=subprocess.STDOUT)

def connect():
    for _ in range(300):
        try:
            s = socket.create_connection(('127.0.0.1', 25575), timeout=300)
            send(s, 3, 'test')
            return s
        except OSError:
            if server.poll() is not None:
                break
            time.sleep(2)
    raise SystemExit('server did not start')

def read(s, n):
    data = b''
    while len(data) < n:
        chunk = s.recv(n - len(data))
        if not chunk:
            raise OSError('closed')
        data += chunk
    return data

def send(s, kind, text):
    body = struct.pack('<ii', 1, kind) + text.encode() + b'\0\0'
    s.sendall(struct.pack('<i', len(body)) + body)
    size = struct.unpack('<i', read(s, 4))[0]
    return read(s, size)[8:-2].decode(errors='replace')

failed = []
def check(name, ok, detail=''):
    print(('OK   ' if ok else 'FAIL ') + name, detail, flush=True)
    if not ok:
        failed.append(name)

try:
    s = connect()
    run = lambda c: send(s, 2, c)
    found = run('locate structure junglepatron:glade')
    m = re.search(r'\[(-?\d+), [~\-\d]+, (-?\d+)\]', found)
    check('locate glade', bool(m), found)
    if m:
        x, z = int(m[1]), int(m[2])
        cx, cz = (x // 16) * 16 + 8, (z // 16) * 16 + 8
        run(f'forceload add {cx - 16} {cz - 16} {cx + 16} {cz + 16}')
        time.sleep(25)
        y = next((y for y in range(60, 200)
                  if 'passed' in run(f'execute if block {cx} {y} {cz} junglepatron:snake_altar')), None)
        check('altar generated', y is not None, f'{cx} {y} {cz}')
        if y is not None:
            check('glade biome', 'passed' in run(f'execute if biome {cx} {y} {cz} junglepatron:glade'))
            r = run(f'summon junglepatron:jungle_patron {cx} {y + 1} {cz - 4}')
            check('summon boss', 'Summoned' in r, r)
            time.sleep(10)
            r = run('data get entity @e[type=junglepatron:jungle_patron,limit=1] Health')
            check('boss alive', '300' in r, r)
            r = run('kill @e[type=junglepatron:jungle_patron]')
            time.sleep(3)
            for item in ('scale', 'patron_fang'):
                r = run(f'execute if entity @e[type=item,nbt={{Item:{{id:"junglepatron:{item}"}}}}]')
                check('drop ' + item, 'passed' in r, r)
    run('forceload add -16 -16 16 16')
    time.sleep(8)
    for mob in ('sun_ghoul', 'sun_knight', 'sun_hopper'):
        r = run(f'summon junglepatron:{mob} 0 200 0')
        check('summon ' + mob, 'Summoned' in r, r)
    for table in ('entities/sun_ghoul', 'entities/sun_knight', 'entities/sun_hopper'):
        r = run(f'loot spawn 0 200 0 loot junglepatron:{table}')
        check('loot ' + table, 'Dropped' in r, r)
    run('time set 2000')
    r = run('zhara start')
    check('heat start', 'начался' in r, r)
    r = run('zhara stop')
    check('heat stop', 'остановлен' in r, r)
    for item in ('scale_sword', 'scale_chestplate', 'venom_blade', 'sun_sword', 'golden_staff', 'sun_charm',
                 'solar_amulet', 'hopper_charm', 'sun_particle'):
        r = run(f'summon item 0 200 0 {{Item:{{id:"junglepatron:{item}",count:1}}}}')
        check('item ' + item, 'Summoned' in r, r)
    run('stop')
    server.wait(timeout=120)
finally:
    server.kill()
    log.close()
    text = open('server.log', errors='replace').read()
    bad = [l for l in text.splitlines() if re.search(r'ERROR|Exception|Parsing error|Couldn.t (load|parse)', l)]
    check('no errors in server log', not bad, '\n' + '\n'.join(bad[:30]))
    if failed:
        print(text[-6000:])
sys.exit(1 if failed else 0)
