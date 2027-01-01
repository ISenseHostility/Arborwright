#!/usr/bin/env python3
"""Tries the mod on a real server, with the finished jar from dist/ in its mods folder.

    python3 scripts/smoke_test.py <fabric|forge|neoforge> <minecraft version> [--loader-version x] [--work folder]

Installs the server into the work folder (kept for next time), then types vanilla commands into its console. Needs the
right Java for that Minecraft version, in JAVA_HOME_17_X64 / _21_ / _25_ (as on GitHub's runners) or JAVA_HOME.
"""
import argparse
import json
import os
import pathlib
import queue
import re
import shutil
import socket
import subprocess
import sys
import threading
import time
import urllib.request

from publish import ROOT, mod_version

FABRIC_LOADER, FABRIC_INSTALLER = '0.20.1', '2.0.1'
LOADER_NAMES = {'fabric': 'Fabric', 'forge': 'Forge', 'neoforge': 'NeoForge'}
MOD = 'arborwright'
LEAVES, SAPLINGS = ('willow_leaves', 'red_maple_leaves', 'orange_maple_leaves', 'golden_maple_leaves'), ('willow_sapling', 'maple_sapling')
# Ours to worry about if one of these shows up next to the mod's name.
TROUBLE = re.compile(r'ERROR|WARN|Exception|Couldn.t|Failed|Unknown', re.I)


def download(url, path):
    if path.exists():
        return path
    for attempt in range(5):
        try:
            # Forge's site turns away Python's default user agent.
            request = urllib.request.Request(url, headers={'User-Agent': 'mod-smoke-test'})
            with urllib.request.urlopen(request, timeout=60) as response:
                part = path.with_suffix('.part')
                part.write_bytes(response.read())
                part.rename(path)
                return path
        except OSError as error:
            print(f'  download failed ({error}), trying again', flush=True)
            time.sleep(4 * (attempt + 1))
    raise SystemExit(f'could not download {url}')


def java_home(version):
    for home in (os.environ.get(f'JAVA_HOME_{version}_X64'), f'/usr/lib/jvm/java-{version}-openjdk-amd64', os.environ.get('JAVA_HOME')):
        if home and pathlib.Path(home, 'bin', 'java').exists():
            return pathlib.Path(home)
    raise SystemExit(f'Java {version} not found')


def install(loader, minecraft, version, work, java):
    """Returns the command that starts the server."""
    if loader == 'fabric':
        base = 'https://meta.fabricmc.net/v2/versions/loader'
        download(f'{base}/{minecraft}/{FABRIC_LOADER}/{FABRIC_INSTALLER}/server/jar', work / 'server-launch.jar')
        return [java / 'bin' / 'java', '-Xmx1500M', '-jar', 'server-launch.jar', 'nogui']
    if not (work / 'run.sh').exists():
        if loader == 'forge':
            url = f'https://maven.minecraftforge.net/net/minecraftforge/forge/{minecraft}-{version}/forge-{minecraft}-{version}-installer.jar'
        elif minecraft == '1.20.1':
            url = f'https://maven.neoforged.net/releases/net/neoforged/forge/{version}/forge-{version}-installer.jar'
        else:
            url = f'https://maven.neoforged.net/releases/net/neoforged/neoforge/{version}/neoforge-{version}-installer.jar'
        installer = download(url, work / 'installer.jar')
        for attempt in range(4):
            result = subprocess.run([java / 'bin' / 'java', '-jar', installer.name, '--installServer'], cwd=work, capture_output=True, text=True)
            if result.returncode == 0 and (work / 'run.sh').exists():
                break
            print(f'  install failed, trying again: {result.stdout[-200:]!r}', flush=True)
            time.sleep(5)
        else:
            raise SystemExit('could not install the server')
    (work / 'user_jvm_args.txt').write_text('-Xmx1500M\n')
    return ['bash', 'run.sh', 'nogui']


class Server:
    def __init__(self, command, work, java):
        env = dict(os.environ, JAVA_HOME=str(java), PATH=f'{java}/bin:{os.environ["PATH"]}')
        self.process = subprocess.Popen([str(c) for c in command], cwd=work, env=env, text=True, errors='replace', bufsize=1,
                                        stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, start_new_session=True)
        self.lines, self.fresh, self.count = [], queue.Queue(), 0
        threading.Thread(target=self.read, daemon=True).start()

    def read(self):
        for line in self.process.stdout:
            self.lines.append(line.rstrip())
            self.fresh.put(line)
        self.fresh.put(None)

    def wait_for(self, pattern, seconds):
        """Everything up to the first line that matches."""
        seen, end = [], time.time() + seconds
        while True:
            try:
                line = self.fresh.get(timeout=max(0.01, end - time.time()))
            except queue.Empty:
                raise TimeoutError(f'no {pattern!r} after {seconds} s') from None
            if line is None:
                raise TimeoutError(f'the server stopped while waiting for {pattern!r}')
            seen.append(line)
            if re.search(pattern, line):
                return seen

    def run(self, *commands):
        """Runs commands and returns what the server printed."""
        self.count += 1
        token = f'sync-{self.count}-'
        self.process.stdin.write('\n'.join(commands) + f'\nsay {token}\n')
        self.process.stdin.flush()
        return self.wait_for(token, 30)

    def check(self, condition):
        return any('yes-it-is' in line for line in self.run(f'execute {condition} run say yes-it-is'))

    def stop(self):
        if self.process.poll() is None:
            try:
                self.process.stdin.write('stop\n')
                self.process.stdin.flush()
                self.process.wait(60)
            except (OSError, subprocess.TimeoutExpired):
                self.process.kill()


class Tests:
    def __init__(self, server, loader, minecraft):
        self.server, self.loader, self.minecraft, self.failed, self.passed = server, loader, minecraft, [], 0

    def expect(self, what, *conditions, seconds=15):
        """Passes as soon as all conditions hold."""
        end = time.time() + seconds
        while not (ok := all(self.server.check(c) for c in conditions)) and time.time() < end:
            time.sleep(0.1)
        self.report(what, ok)

    def stays(self, what, *conditions, seconds=1.5):
        """Passes only if the conditions keep holding for a while."""
        end = time.time() + seconds
        ok = True
        while ok and time.time() < end:
            ok = all(self.server.check(c) for c in conditions)
        self.report(what, ok)

    def report(self, what, ok):
        print(f'  {"ok  " if ok else "FAIL"} {what}', flush=True)
        self.passed += ok
        if not ok:
            self.failed.append(what)

    @staticmethod
    def is_block(x, y, z, block):
        return f'if block {x} {y} {z} {block}'

    def mod_is_there(self):
        """The game refuses to look for a block that it doesn't know."""
        self.report('the mod is loaded', self.server.check(f'unless block 0 -60 0 {MOD}:willow_leaves'))

    def first_run(self):
        """In a new world: flat, without mobs, and ready to build in around 0 100 0."""
        s = self.server
        self.report('the server starts', True)
        s.run('forceload add 0 0 47 47')
        self.expect('the ground is there', 'if loaded 0 100 0', self.is_block(8, -61, 8, 'grass_block'))
        self.mod_is_there()
        s.run('fill 0 99 0 40 99 24 stone')
        self.expect('commands and conditions work', self.is_block(0, 99, 0, 'stone'), 'unless block 0 99 0 dirt')

        self.blocks_work()
        if self.minecraft != '1.20.1':
            self.recipes_work()
        s.run('save-all flush')

    def blocks_work(self):
        """In a row along z = 4, with air between them."""
        s, leaves, saplings = self.server, LEAVES, SAPLINGS
        s.run(*(f'setblock {2 + 2 * i} 100 4 {MOD}:{name}[persistent=true]' for i, name in enumerate(leaves)),
              *(f'setblock {12 + 2 * i} 99 4 grass_block' for i in range(len(saplings))), *(f'setblock {12 + 2 * i} 100 4 {MOD}:{name}' for i, name in enumerate(saplings)),
              'setblock 2 99 8 air', f'setblock 2 104 8 {MOD}:willow_leaves[persistent=true]', *(f'setblock 2 {103 - i} 8 {MOD}:willow_strands[tip={str(i == 2).lower()}]' for i in range(3)))
        self.expect('there are leaves and saplings', *(self.is_block(2 + 2 * i, 100, 4, f'{MOD}:{name}') for i, name in enumerate(leaves)), *(self.is_block(12 + 2 * i, 100, 4, f'{MOD}:{name}') for i, name in enumerate(saplings)))
        self.expect('the game counts them as leaves and saplings', *(self.is_block(2 + 2 * i, 100, 4, tag) for i in range(len(leaves)) for tag in ('#leaves', '#mineable/hoe')), *(self.is_block(12 + 2 * i, 100, 4, '#saplings') for i in range(len(saplings))))
        for i, name in enumerate((*leaves, 'willow_strands')):
            spot = f'{2 + 2 * i} 100 4' if name != 'willow_strands' else '2 102 8'
            s.run('setblock 20 100 4 air', 'setblock 20 100 4 chest', f'loot insert 20 100 4 mine {spot} shears')
            self.expect(f'shears get {name}', self.holds(20, 100, 4, f'{MOD}:{name}'), seconds=3)
        for i, name in enumerate(leaves):
            sapling = f'{MOD}:{"willow" if "willow" in name else "maple"}_sapling'
            s.run('setblock 20 100 4 air', 'setblock 20 100 4 chest', *[f'loot insert 20 100 4 mine {2 + 2 * i} 100 4 air'] * 150)
            self.expect(f'{name} sometimes drop their sapling', self.holds(20, 100, 4, sapling), seconds=3)
        s.run('setblock 2 103 8 air')
        self.expect('strands fall off without something to hang on', self.is_block(2, 102, 8, 'air'), self.is_block(2, 101, 8, 'air'))

    @staticmethod
    def holds(x, y, z, item):
        return f'if data block {x} {y} {z} Items[{{id:"{item}"}}]'

    def recipes_work(self):
        """A crafter makes them, which takes real items."""
        s, verdant = self.server, f'{MOD}:verdant_bone_meal'
        recipes = {
            f'{MOD}:verdant_bone_meal': ['emerald', *['bone_meal'] * 4],
            f'{MOD}:staff': [None, verdant, 'ender_eye', None, 'netherite_ingot', verdant, 'blaze_rod'],
            f'{MOD}:willow_sapling': ['oak_sapling', 'vine', 'vine'],
            f'{MOD}:maple_sapling': ['birch_sapling', 'red_dye', 'orange_dye'],
        }
        for i, (result, items) in enumerate(recipes.items()):
            x = 4 + 4 * i
            # It puts what it makes into the chest in front of it.
            s.run(f'setblock {x} 101 12 crafter[orientation=north_up]', f'setblock {x} 101 11 chest',
                  *(f'item replace block {x} 101 12 container.{slot} with {item}' for slot, item in enumerate(items) if item), f'setblock {x} 102 12 redstone_block')
            self.expect(f'there is a recipe for {result}', self.holds(x, 101, 11, result), seconds=5)

    def saplings_grow(self):
        """Without a player nearby, which older versions don't do."""
        s, rule = self.server, 'minecraft:random_tick_speed'
        s.run('fill 8 -60 24 40 -30 40 air', f'setblock 16 -60 32 {MOD}:willow_sapling', f'setblock 32 -60 32 {MOD}:maple_sapling', f'gamerule {rule} 1500')
        self.expect('planted willows and maples grow by themselves', f'unless block 16 -60 32 {MOD}:willow_sapling', f'unless block 32 -60 32 {MOD}:maple_sapling', seconds=40)
        s.run(f'gamerule {rule} 3')
        self.expect('  into trees', 'unless blocks 10 -60 26 22 -40 38 10 20 26 all', 'unless blocks 26 -60 26 38 -40 38 26 20 26 all')

    def second_run(self):
        """In the same world, after a restart."""
        self.report('the server starts again', True)
        self.expect('the world is as it was', self.is_block(0, 99, 0, 'stone'))
        self.expect('and so are our blocks', *(self.is_block(2 + 2 * i, 100, 4, f'{MOD}:{name}') for i, name in enumerate(LEAVES)), *(self.is_block(12 + 2 * i, 100, 4, f'{MOD}:{name}') for i, name in enumerate(SAPLINGS)))
        # Last, because the saplings in our row of blocks grow along.
        if self.minecraft.startswith('26.'):
            self.saplings_grow()


def complaints(log, work):
    """Lines where something went wrong with the mod. Paths don't count: the project's own folder is named after it."""
    lines = (line.replace(str(work.resolve()), '').replace(str(ROOT), '') for line in log)
    return [line for line in lines if MOD in line.lower() and TROUBLE.search(line)]


def free_port():
    with socket.socket() as s:
        s.bind(('127.0.0.1', 0))
        return s.getsockname()[1]


def prepare(loader, minecraft, version, work, properties=()):
    """Sets up a server with an empty world. Returns the command that starts it, its Java, and its port."""
    target = target_for(loader, minecraft)
    (work / 'mods').mkdir(parents=True, exist_ok=True)
    java, port = java_home(target['java']), free_port()
    jar = finished_jar(target)
    print(f'{LOADER_NAMES[loader]} {minecraft} ({version}) with {jar.name}', flush=True)
    command = install(loader, minecraft, version, work, java)

    shutil.rmtree(work / 'world', ignore_errors=True)
    for old in (work / 'mods').glob(f'{MOD}-*.jar'):
        old.unlink()
    shutil.copy(jar, work / 'mods')
    if loader == 'fabric':
        for old in (work / 'mods').glob('fabric-api-*.jar'):
            if old.name != f'fabric-api-{version}.jar':
                old.unlink()
        download(f'https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/{version}/fabric-api-{version}.jar', work / 'mods' / f'fabric-api-{version}.jar')
    # Running this script means agreeing to https://aka.ms/MinecraftEULA for the test server.
    (work / 'eula.txt').write_text('eula=true\n')
    (work / 'server.properties').write_text('\n'.join((
        'level-type=minecraft\\:flat', 'generate-structures=false', 'spawn-monsters=false',
        'online-mode=false', 'server-ip=127.0.0.1', f'server-port={port}', 'view-distance=4', 'simulation-distance=4',
        'pause-when-empty-seconds=-1', 'max-tick-time=-1', 'difficulty=normal', *properties, '')))
    return command, java, port


def target_for(loader, minecraft):
    for target in json.loads((ROOT / 'targets.json').read_text()):
        if minecraft in target['runs_on'] and LOADER_NAMES[loader] in target['loaders']:
            return target
    raise SystemExit(f'There is no jar for {LOADER_NAMES[loader]} {minecraft}')


def server_version(loader, minecraft):
    return json.loads((ROOT / 'scripts' / 'servers.json').read_text())[loader][minecraft]


def finished_jar(target):
    jar = ROOT / 'dist' / f'{MOD}-{target["loader"]}-{target["minecraft"]}-{mod_version()}.jar'
    if not jar.is_file():
        raise SystemExit(f'{jar.relative_to(ROOT)} is missing. Run ./gradlew build first.')
    return jar


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('loader', choices=LOADER_NAMES)
    parser.add_argument('minecraft')
    parser.add_argument('--loader-version', help='default: the one in servers.json')
    parser.add_argument('--work', default=str(ROOT / 'build' / 'smoke'), help='where the servers are installed (default: build/smoke)')
    args = parser.parse_args()
    version = args.loader_version or server_version(args.loader, args.minecraft)
    work = pathlib.Path(args.work) / f'{args.loader}-{args.minecraft}{"-" + version if args.loader_version else ""}'
    command, java, _ = prepare(args.loader, args.minecraft, version, work)

    log, tests = [], None
    for part in ('first_run', 'second_run'):
        server = Server(command, work, java)
        tests = tests or Tests(server, args.loader, args.minecraft)
        tests.server = server
        try:
            server.wait_for(r'Done \(', 240)
            getattr(tests, part)()
        except (TimeoutError, OSError) as error:
            tests.report(f'{part}: {error}', False)
            print('\n'.join(server.lines[-25:]))
        finally:
            server.stop()
        log += server.lines
    (work / 'smoke.log').write_text('\n'.join(log))
    trouble = complaints(log, work)
    tests.report('no complaints about the mod in the log', not trouble)
    for line in trouble[:8]:
        print('      ' + line[:220])
    print(f'{LOADER_NAMES[args.loader]} {args.minecraft}: {tests.passed} passed, {len(tests.failed)} failed', flush=True)
    sys.exit(1 if tests.failed else 0)


if __name__ == '__main__':
    main()
