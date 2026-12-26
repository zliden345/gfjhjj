"""Настоящий клиент заходит на сервер: Зной, мобы, аксессуары и скриншоты в лог (base64)."""
import base64, os, re, subprocess, sys, time
exec(open('ci/smoke.py').read().split('failed = []')[0].split('log = open')[0])
exec('def connect' + open('ci/smoke.py').read().split('def connect')[1].split('failed = []')[0])

open('run/options.txt', 'w').write('onboardAccessibility:false\nskipMultiplayerWarning:true\ntutorialStep:none\n'
    'narrator:0\nrenderDistance:5\nguiScale:2\npauseOnLostFocus:false\njoinedFirstServer:true\n')
slog, clog = open('play-server.log', 'w'), open('play-client.log', 'w')
server = subprocess.Popen(['gradle', 'runServer'], stdout=slog, stderr=subprocess.STDOUT)
client = None
def shot(name):
    subprocess.run(f'import -window root -resize 640x360 -quality 55 {name}.jpg', shell=True)
    if os.path.exists(name + '.jpg'):
        data = base64.b64encode(open(name + '.jpg', 'rb').read()).decode()
        for i in range(0, len(data), 4000):
            print(f'SHOT {name} {data[i:i + 4000]}', flush=True)
def key(k):
    subprocess.run(['xdotool', 'key', k]); time.sleep(2)
ok = False
try:
    s = connect()
    run = lambda c: print('>', c, '->', send(s, 2, c), flush=True) 
    client = subprocess.Popen(['gradle', 'runClient', '--args=--quickPlayMultiplayer localhost:25565'],
                              stdout=clog, stderr=subprocess.STDOUT)
    for _ in range(150):
        time.sleep(2)
        if 'joined the game' in open('play-server.log', errors='replace').read():
            break
    else:
        raise SystemExit('client did not join')
    time.sleep(15)
    for c in ('time set 2000', 'op @a', 'gamemode creative @a', 'execute as @p at @s run tp @s ~ ~ ~ 0 5',
              'execute at @p run fill ~-8 ~-1 ~-3 ~8 ~-1 ~14 minecraft:sandstone',
              'execute at @p run fill ~-8 ~ ~-3 ~8 ~6 ~14 minecraft:air'):
        run(c)
    for item, mode in (('solar_amulet', 'a'), ('hopper_charm', 'b')):
        run(f'item replace entity @p weapon.mainhand with junglepatron:{item}')
        run('execute as @p run zhara equip')
    run('item replace entity @p weapon.mainhand with junglepatron:golden_staff')
    run('execute as @p run zhara start')
    for i, mob in enumerate(('sun_ghoul', 'sun_knight', 'sun_hopper')):
        run(f'execute at @p run summon junglepatron:{mob} ~{3 - i * 3} ~ ~6 {{NoAI:1b,Rotation:[180f,0f]}}')
    time.sleep(8)
    shot('mobs')
    key('F5'); key('F5'); shot('worn'); key('F5')
    run('gamemode survival @a'); run('effect give @a minecraft:resistance 60 4')
    key('e'); shot('inventory'); key('Escape')
    # атаки и смерть: проверяем, что ничего не падает с ошибкой
    run('execute at @p run summon junglepatron:sun_hopper ~ ~ ~4')
    run('execute at @p run summon junglepatron:sun_ghoul ~2 ~ ~5')
    time.sleep(6)
    run('kill @e[type=!player]')
    time.sleep(2)
    run('kill @a')
    time.sleep(3)
    run('zhara stop')
    ok = client.poll() is None
    run('stop')
    server.wait(timeout=120)
finally:
    server.kill()
    if client:
        client.kill()
    for name in ('play-server.log', 'play-client.log'):
        text = open(name, errors='replace').read()
        bad = [l for l in text.splitlines() if re.search(
            r'ERROR\]|/ERROR|Exception|Parsing error|Couldn.t (load|parse)|Mixin apply|Missing', l)]
        print(f'--- {name}: {len(bad)} suspicious lines')
        print('\n'.join(bad[:30]))
        if not ok:
            print(text[-5000:])
sys.exit(0 if ok else 1)
