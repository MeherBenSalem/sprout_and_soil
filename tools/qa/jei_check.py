#!/usr/bin/env python3
"""Checks the JEI pages in a real game: a dev server without JEI, and a client with JEI (downloaded from Modrinth) that
joins it. Used by .github/workflows/jei-check.yml; needs Xvfb on $DISPLAY, openbox, xdotool
and ImageMagick.

  python3 tools/qa/jei_check.py --mc 26.3 --loader neoforge

Checks that JEI gets every cooking pot and cutting board recipe the server has, again after /reload, and that neither
JEI nor the mod logs an error while the pages are open. Then it photographs the pages for a person to look at.
"""
from __future__ import annotations

import argparse
import base64
import json
import os
import re
import subprocess
import sys
import time
import urllib.parse
import urllib.request
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from client import PLAYER, Session  # noqa: E402
from rcon import wait_for  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
LOGS = Path(os.environ.get('QA_LOGS', '/tmp/sas-qa'))
API = 'https://api.modrinth.com/v2'
FABRIC_API = 'P7dR8mSH'  # already in the dev runs
SHOWING = re.compile(r'Showing (\d+) cooking pot and (\d+) cutting board recipes in JEI')
FAILURES = []


def check(name, ok, detail=''):
    print(('PASS ' if ok else 'FAIL ') + name + (f'  [{detail[:600]}]' if detail else ''), flush=True)
    if not ok:
        FAILURES.append(name)


def get(path):
    request = urllib.request.Request(API + path, headers={'User-Agent': 'mod-compat-check'})
    with urllib.request.urlopen(request, timeout=60) as response:
        return json.load(response)


def resolve(project, mc, loader, found):
    """Newest version of `project` for this target, and its required dependencies, into found[project id]."""
    query = urllib.parse.urlencode({'loaders': json.dumps([loader]), 'game_versions': json.dumps([mc])})
    versions = get(f'/project/{project}/version?{query}')
    if not versions:
        sys.exit(f'{project} has no {loader} version for Minecraft {mc}')
    version = versions[0]
    if version['project_id'] in found:
        return
    found[version['project_id']] = version
    print(f"  {project}: {version['version_number']}", flush=True)
    for dependency in version['dependencies']:
        needed = dependency['project_id']
        if dependency['dependency_type'] == 'required' and needed and needed != FABRIC_API and needed not in found:
            resolve(needed, mc, loader, found)


def install(versions, run):
    mods = run / 'mods'
    mods.mkdir(parents=True, exist_ok=True)
    for version in versions.values():
        file = next((f for f in version['files'] if f['primary']), version['files'][0])
        request = urllib.request.Request(file['url'], headers={'User-Agent': 'mod-compat-check'})
        with urllib.request.urlopen(request, timeout=120) as response:
            (mods / file['filename']).write_bytes(response.read())


def start(task, mc, log):
    env = dict(os.environ)
    if 'Client' in task:
        # 26.3 opens its window through SDL3, which only finds a usable visual on Xvfb through EGL.
        env.update(LIBGL_ALWAYS_SOFTWARE='1', GALLIUM_DRIVER='llvmpipe', SDL_VIDEO_FORCE_EGL='1')
        # Newer Fabric Loom starts the client on a virtual screen of its own when CI is set; keep it on $DISPLAY.
        env.pop('CI', None)
    else:
        env.pop('DISPLAY', None)  # no server window
    return subprocess.Popen(['./gradlew', task, '--no-daemon'], cwd=ROOT / mc, env=env, stdin=subprocess.DEVNULL,
                            stdout=open(log, 'wb'), stderr=subprocess.STDOUT)


def window_manager():
    """26.3 opens its window through SDL3, which wants a window manager to map and focus it."""
    subprocess.Popen(['openbox'], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)


def read(path):
    return path.read_text(errors='replace') if path.exists() else ''


def tail(path, lines=80):
    print(f'----- last lines of {path.name} -----')
    print('\n'.join(read(path).splitlines()[-lines:]), flush=True)


def wait_until(test, seconds):
    end = time.time() + seconds
    while time.time() < end:
        if test():
            return True
        time.sleep(3)
    return False


def expected(mc):
    """How many recipes of each kind the mod ships for this version."""
    counts = {'sprout_and_soil:cooking': 0, 'sprout_and_soil:cutting': 0}
    for file in (ROOT / mc / 'common/src/generated/resources/data/sprout_and_soil/recipe').rglob('*.json'):
        kind = json.loads(file.read_text(encoding='utf-8')).get('type')
        if kind in counts:
            counts[kind] += 1
    return tuple(counts.values())


def picture(s, name):
    shot = s.shot(LOGS / f'{name}.png')
    subprocess.run(['convert', str(shot), '-resize', '1280x', '-quality', '80', str(LOGS / f'{name}.jpg')], check=True)
    colors = int(subprocess.run(['identify', '-format', '%k', str(shot)], capture_output=True, text=True, check=True).stdout)
    check(f'the picture {name} shows the game', colors > 200, f'{colors} colors')


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--mc', required=True)
    ap.add_argument('--loader', required=True)
    args = ap.parse_args()
    LOGS.mkdir(parents=True, exist_ok=True)
    runs = ROOT / args.mc / args.loader / 'runs'
    server, client = runs / 'server', runs / 'client'
    server.mkdir(parents=True, exist_ok=True)
    (client / 'config').mkdir(parents=True, exist_ok=True)

    print('Client mods:', flush=True)
    mods = {}
    resolve('jei', args.mc, args.loader, mods)
    install(mods, client)

    (server / 'eula.txt').write_text('eula=true\n')
    (server / 'server.properties').write_text(
        'enable-rcon=true\nrcon.password=qa\nrcon.port=25575\nonline-mode=false\nwhite-list=false\nlevel-type=minecraft\\:flat\n'
        'view-distance=5\nspawn-protection=0\ndifficulty=peaceful\nenforce-secure-profile=false\nmax-tick-time=-1\n')
    (client / 'options.txt').write_text(
        'onboardAccessibility:false\nskipMultiplayerWarning:true\njoinedFirstServer:true\ntutorialStep:none\n'
        'pauseOnLostFocus:false\nguiScale:3\nrenderDistance:5\nnarrator:0\nsoundCategory_master:0.0\nmaxFps:60\n')
    if args.loader == 'neoforge':
        (client / 'config/fml.toml').write_text('earlyWindowControl = false\n')
    server_log, client_log = LOGS / 'server.log', LOGS / 'client.log'

    window_manager()
    start(f':{args.loader}:runServer', args.mc, server_log)
    crashed = lambda log: 'BUILD FAILED' in read(log)
    if not wait_until(lambda: crashed(server_log) or 'RCON running' in read(server_log), 900) or crashed(server_log):
        tail(server_log, 150)
        sys.exit('The server did not start')
    rcon = wait_for(25575)
    start(f':{args.loader}:runJoinClient', args.mc, client_log)
    if not wait_until(lambda: crashed(client_log) or PLAYER in rcon.command('list'), 900) or crashed(client_log):
        tail(client_log, 200)
        sys.exit('The client did not join')
    s = Session(display=os.environ['DISPLAY'])
    c = s.cmd

    # What JEI was given. The server has no JEI, so this is the mod's own recipe sync.
    want = expected(args.mc)
    shown = lambda: [(int(a), int(b)) for a, b in SHOWING.findall(read(client_log))]
    wait_until(shown, 120)
    check('JEI shows every cooking pot and cutting board recipe', bool(shown()) and shown()[-1] == want and min(want) > 0,
          f'shown {shown()}, the mod ships {want}')
    before = len(shown())
    c('reload')
    wait_until(lambda: len(shown()) > before, 60)
    check('and again after /reload', len(shown()) > before and shown()[-1] == want, f'shown {shown()}')
    text = read(client_log)
    check('JEI has the server\'s recipes, not its fallback', 'does not have JEI installed' not in text
          and 'none were usable' not in text and 'does not provide recipes' not in text)

    # The pages: hold the item, open the inventory, point at its slot and press R (JEI's "show recipe" key).
    # GUI scale 3, and both screens are 176x166 in the middle of the window.
    width, height = s.size()
    print(f'  window {width}x{height}', flush=True)
    left, top = (width // 3 - 176) // 2, (height // 3 - 166) // 2
    at = lambda x, y: ((left + x) * 3, (top + y) * 3)
    for command in (f'gamemode survival {PLAYER}', 'time set noon', 'weather clear', f'tp {PLAYER} 0.5 -60 0.5 0 0'):
        c(command)
    time.sleep(8)
    for name, item in (('jei-cooking-pot', 'sprout_and_soil:tomato_soup'), ('jei-cutting-board', 'sprout_and_soil:minced_beef'),
                       ('jei-crafting', 'minecraft:crafting_table'), ('jei-mod-crafting', 'sprout_and_soil:cooking_pot')):
        c(f'item replace entity {PLAYER} hotbar.0 with {item}')
        time.sleep(1)
        s.key('e')
        time.sleep(1.5)
        s.move(*at(4, 160))
        s.move(*at(16, 150))
        time.sleep(1)
        s.key('r')
        time.sleep(3)
        picture(s, name)
        s.key('Escape')  # back to the inventory
        time.sleep(1)
        s.key('Escape')
        time.sleep(1)
    c(f'clear {PLAYER}')

    # The pot's own screen: its arrow opens the pages.
    c('setblock 0 -59 2 sprout_and_soil:cooking_pot')
    s.tp(0.5, -60, 0.5, facing=(0.5, -58.7, 2.5))
    time.sleep(3)
    s.click(3)
    time.sleep(3)
    picture(s, 'pot-screen')
    s.click(1, *at(89 + 12, 26 + 8))
    time.sleep(4)
    picture(s, 'pot-arrow-clicked')

    check('the client is still online', PLAYER in c('list'))
    text = read(client_log).replace(str(ROOT), '<checkout>')  # its path holds the mod's name
    errors = [line for line in text.splitlines() if re.search(r'nightbeam|sprout_and_soil', line)
              and re.search(r'ERROR|WARN|Exception|Caught|\tat ', line)]
    check('no Sprout & Soil errors on the client', not errors, '\n'.join(errors[:6]))
    for image in sorted(LOGS.glob('*.jpg')):
        print(f'----- BEGIN {image.name} -----')
        print(base64.encodebytes(image.read_bytes()).decode(), end='')
        print(f'----- END {image.name} -----', flush=True)
    if FAILURES:
        tail(server_log)
        tail(client_log, 150)
        sys.exit(f'{len(FAILURES)} check(s) failed: {FAILURES}')
    print('All JEI checks passed')


if __name__ == '__main__':
    try:
        main()
    except OSError:
        # The server went away: the logs say why.
        for log in sorted(LOGS.glob('*.log')):
            tail(log, 150)
        raise
