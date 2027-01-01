#!/usr/bin/env python3
"""Plays the mod in the real game, with the mouse and the keyboard, on a server with the finished jar from dist/.

    python3 scripts/client_test.py <fabric|forge|neoforge> <minecraft version> [--all-kinds]

Gradle starts the game once, to find out how. After that the game is started directly, so that it can join the server.
Needs Linux with Xvfb, xdotool and ImageMagick. Screenshots go to the work folder.
"""
import argparse
import fcntl
import os
import pathlib
import re
import shutil
import signal
import subprocess
import sys
import tempfile
import time

import smoke_test
from smoke_test import ROOT

WIDTH, HEIGHT, GUI = 1280, 720, 2
OPTIONS = ('pauseOnLostFocus:false', 'onboardAccessibility:false', 'tutorialStep:none', 'joinedFirstServer:true',
           'skipMultiplayerWarning:true', 'rawMouseInput:false', f'guiScale:{GUI}', 'renderDistance:7', 'simulationDistance:5',
           'maxFps:60', 'soundCategory_master:0.0', 'narrator:0', 'graphicsMode:0', 'fov:0.0', 'chatVisibility:2')
# In the order of the staff's menu. Versions without one of these leave it out.
KINDS = {
    'oak': 'oak_sapling', 'spruce': 'spruce_sapling', 'birch': 'birch_sapling', 'jungle': 'jungle_sapling', 'acacia': 'acacia_sapling',
    'dark_oak': 'dark_oak_sapling', 'pale_oak': 'pale_oak_sapling', 'cherry': 'cherry_sapling', 'mangrove': 'mangrove_propagule',
    'poplar': 'poplar_sapling', 'willow': 'arborwright:willow_sapling', 'maple': 'arborwright:maple_sapling', 'azalea': 'azalea',
    'flowering_azalea': 'flowering_azalea', 'red_mushroom': 'red_mushroom', 'brown_mushroom': 'brown_mushroom',
    'crimson_fungus': 'crimson_fungus', 'warped_fungus': 'warped_fungus',
}
GROUND = {'red_mushroom': 'podzol', 'brown_mushroom': 'podzol', 'crimson_fungus': 'crimson_nylium', 'warped_fungus': 'warped_nylium'}
STAFF, MEAL = 'arborwright:staff', 'arborwright:verdant_bone_meal'
MENU = (312, 208)


def run_folder(loader, minecraft):
    base = ROOT / 'targets' / f'{loader}-{minecraft}'
    return base / ('runs/main/client' if loader == 'forge' and minecraft != '1.20.1' else 'run')


def children(pid):
    found = []
    for task in pathlib.Path(f'/proc/{pid}/task').glob('*/children'):
        for child in task.read_text().split():
            found += [int(child), *children(int(child))]
    return found


def learn_command(loader, minecraft, work):
    """Lets Gradle start the game, copies its command line and environment, and stops it again."""
    target = smoke_test.target_for(loader, minecraft)['minecraft']
    folder = run_folder(loader, target)
    environment = dict(os.environ, JAVA_HOME=str(smoke_test.java_home(25)), DISPLAY=':none', LIBGL_ALWAYS_SOFTWARE='1')
    # Two builds at once in one folder get in each other's way.
    (ROOT / 'build').mkdir(exist_ok=True)
    with open(ROOT / 'build' / 'gradle.lock', 'w') as lock:
        fcntl.flock(lock, fcntl.LOCK_EX)
        for attempt in range(5):
            with open(work / 'gradle.log', 'w') as log:
                gradle = subprocess.Popen(['./gradlew', '--no-daemon', '--console=plain', f':{loader}-{target}:runClient'],
                                          cwd=ROOT, env=environment, stdout=log, stderr=subprocess.STDOUT, start_new_session=True)
            seen = None
            try:
                while gradle.poll() is None:
                    # The game is the only Java that runs in the run folder. Some loaders start it from another Java there.
                    for pid in reversed(children(gradle.pid)):
                        try:
                            if pathlib.Path(os.readlink(f'/proc/{pid}/cwd')) != folder or 'java' not in os.readlink(f'/proc/{pid}/exe'):
                                continue
                            command = pathlib.Path(f'/proc/{pid}/cmdline').read_bytes().decode().split('\0')[:-1]
                            variables = pathlib.Path(f'/proc/{pid}/environ').read_bytes().decode().split('\0')
                        except OSError:
                            continue
                        seen = keep_argument_files(command, work), dict(v.split('=', 1) for v in variables if '=' in v)
                        return seen
                    time.sleep(0.05)
            finally:
                stop_group(gradle)
            print(f'  Gradle did not start the game, trying again: {(work / "gradle.log").read_text()[-300:]!r}', flush=True)
            time.sleep(60)
    raise SystemExit('Gradle never started the game')


def keep_argument_files(command, work):
    """Gradle throws away the files that hold long arguments when the game stops."""
    kept = []
    for i, part in enumerate(command):
        path = pathlib.Path(part[1:]) if part.startswith('@') else None
        if path and path.is_file():
            copy = work / f'arguments-{i}.txt'
            shutil.copy(path, copy)
            part = f'@{copy}'
        kept.append(part)
    return kept


def stop_group(process):
    try:
        os.killpg(process.pid, signal.SIGKILL)
    except ProcessLookupError:
        pass
    process.wait()


class Game:
    """One player: a game in a window of its own, and the hands on its mouse and keyboard."""

    def __init__(self, name, command, environment, folder, work):
        self.name, self.command, self.environment, self.folder, self.work = name, command, environment, folder, work
        self.process = self.screen = None
        self.pictures = 0

    def start(self, port):
        self.folder.mkdir(parents=True, exist_ok=True)
        (self.folder / 'options.txt').write_text('\n'.join(OPTIONS) + '\n')
        (self.folder / 'config').mkdir(exist_ok=True)
        fml = self.folder / 'config' / 'fml.toml'
        settings = re.sub(r'(?m)^earlyWindowControl.*\n?', '', fml.read_text()) if fml.exists() else ''
        fml.write_text('earlyWindowControl = false\n' + settings)

        if self.screen is None:
            read, write = os.pipe()
            self.screen = subprocess.Popen(['Xvfb', '-displayfd', str(write), '-screen', '0', f'{WIDTH}x{HEIGHT}x24', '+extension', 'GLX', '+render', '-noreset'],
                                           pass_fds=(write,), stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, start_new_session=True)
            os.close(write)
            with os.fdopen(read) as number:
                self.display = ':' + number.readline().strip()
            self.runtime = tempfile.mkdtemp(prefix='arborwright-')
        environment = dict(self.environment, DISPLAY=self.display, LIBGL_ALWAYS_SOFTWARE='1', XDG_RUNTIME_DIR=self.runtime)
        # Without this, the newest versions don't open a window on a machine without a graphics card.
        environment['JAVA_TOOL_OPTIONS'] = os.environ.get('JAVA_TOOL_OPTIONS', '') + ' -Drenderpearl.vulkan.allowcpudevice=1'
        command = [self.command[0], *(part for part in self.command[1:] if not part.startswith('-Xmx'))]
        command.insert(1, '-Xmx2G')
        if '--username' in command:
            at = command.index('--username')
            del command[at:at + 2]
        command += ['--username', self.name, '--width', str(WIDTH), '--height', str(HEIGHT), '--quickPlayMultiplayer', f'127.0.0.1:{port}']
        self.log = open(self.work / f'{self.name}.log', 'a')
        self.process = subprocess.Popen(command, cwd=self.folder, env=environment, stdout=self.log, stderr=subprocess.STDOUT, start_new_session=True)

    def alive(self):
        return self.process is not None and self.process.poll() is None

    def stop(self):
        """Pulls the plug, like a crash or a lost connection."""
        if self.process:
            stop_group(self.process)
            self.process = None

    def close(self):
        self.stop()
        if self.screen:
            stop_group(self.screen)
            shutil.rmtree(self.runtime, ignore_errors=True)

    def hands(self, *arguments):
        return subprocess.run(['xdotool', *map(str, arguments)], env=dict(os.environ, DISPLAY=self.display), capture_output=True, text=True).stdout

    def focus(self):
        """There is no window manager, so nobody else gives the window the keyboard."""
        for window in self.hands('search', '--onlyvisible', '--name', '.').split():
            self.hands('windowmove', window, 0, 0)
            self.hands('windowfocus', window)

    def tap(self, key, seconds=0.12):
        self.hands('keydown', key)
        time.sleep(seconds)
        self.hands('keyup', key)

    def click(self, button, seconds=0.12):
        self.hands('mousedown', button)
        time.sleep(seconds)
        self.hands('mouseup', button)

    def point(self, x, y, width=176, height=166):
        """Moves the mouse to a spot in an inventory screen, in the screen's own pixels."""
        left, top = (WIDTH // GUI - width) // 2, (HEIGHT // GUI - height) // 2
        self.hands('mousemove', (left + x) * GUI, (top + y) * GUI)
        time.sleep(0.25)

    def picture(self, what):
        self.pictures += 1
        path = self.work / f'{self.name}-{self.pictures:02}-{what}.png'
        subprocess.run(['import', '-window', 'root', str(path)], env=dict(os.environ, DISPLAY=self.display), capture_output=True)


class Play(smoke_test.Tests):
    def until(self, test, seconds):
        end = time.time() + seconds
        while time.time() < end:
            if test():
                return True
            time.sleep(0.1)
        return bool(test())

    def spot(self, player, axis=0):
        for line in self.server.run(f'data get entity {player.name} Pos[{axis}]'):
            if match := re.search(r'entity data: (-?[\d.]+(?:E-?\d+)?)d?\s*$', line):
                return float(match[1])
        return None

    def has(self, player, item):
        """How many the player carries. Counting them takes nothing away."""
        for line in self.server.run(f'clear {player.name} {item} 0'):
            if match := re.search(r'Found (\d+) matching', line):
                return int(match[1])
        return 0

    def staff(self, player, what):
        """What the staff in the player's hand remembers, according to the server: kind, shape or saplings."""
        text = ' '.join(self.server.run(f'data get entity {player.name} SelectedItem'))
        match = re.search(rf'arborwright_{what}"?: "([^"]*)"', text)
        return match[1] if match else ''

    def join(self, player, port):
        seen = len(self.server.lines)
        player.start(port)
        joined = self.until(lambda: not player.alive() or any(f'{player.name} joined the game' in line for line in self.server.lines[seen:]), 300)
        if not joined or not player.alive():
            player.picture('did-not-join')
            raise TimeoutError(f'{player.name} never joined')

        # The world is on the screen once a key does something.
        def awake():
            player.focus()
            before = self.spot(player, 1)
            player.hands('keydown', 'space')
            moved = self.until(lambda: before is not None and abs((self.spot(player, 1) or before) - before) > 0.2, 1.5)
            player.hands('keyup', 'space')
            return moved
        if not self.until(awake, 120):
            player.picture('does-not-listen')
            raise TimeoutError(f'{player.name} does not listen to the keyboard')
        time.sleep(1)

    def stand(self, player, x, z, yaw, pitch=0.0, y=-60.0, wait=1.0):
        self.server.run(f'tp {player.name} {x} {y} {z} {yaw} {pitch}')
        time.sleep(wait)

    def look_at_tree(self, player, x, z, what, away=34, up=11):
        """Flies off to take a picture, and lets the chunks arrive first."""
        self.server.run(f'gamemode spectator {player.name}')
        self.stand(player, x + 0.5, z + 0.5 + away, 180, 12, -60 + up, wait=3.0)
        player.picture(what)
        self.server.run(f'gamemode survival {player.name}')

    def act(self, action, condition, seconds=6):
        """Does something, and does it again if a slow machine missed it."""
        for _ in range(3):
            action()
            if self.until(condition, seconds):
                return True
        return False

    def built(self, x, z):
        """Whether something stands around this spot, compared with a place where nothing ever was."""
        return f'unless blocks {x - 5} -60 {z - 5} {x + 5} -45 {z + 5} -40 -60 -40 all'

    def earned(self, player, name, has='true'):
        return f'if entity @a[name={player.name},advancements={{arborwright:{name}={has}}}]'

    def kinds(self, player):
        """The ones that this version has."""
        found = []
        for kind, sapling in KINDS.items():
            self.server.run(f'clear {player.name}', f'give {player.name} {sapling} 1')
            if self.has(player, sapling):
                found.append(kind)
        self.server.run(f'clear {player.name}')
        return found

    def grow(self, player, kinds):
        """Early in the game: a sapling on the ground and some verdant bone meal."""
        s = self.server
        self.expect('no advancement for the bone meal yet', self.earned(player, 'verdant', 'false'))
        for i, kind in enumerate(kinds):
            x, z, sapling = 100 + 64 * (i % 6), 100 + 64 * (i // 6), KINDS[kind]
            self.stand(player, x + 2.5, z + 0.5, 90, 33)
            s.run(f'setblock {x} -61 {z} {GROUND.get(kind, "grass_block")}', f'setblock {x} -60 {z} {sapling}', f'clear {player.name}',
                  f'item replace entity {player.name} weapon.mainhand with {MEAL} 5')
            time.sleep(0.6)
            if i == 0:
                player.picture('before-the-bone-meal')
            grown = self.act(lambda: player.click(3), lambda: s.check(f'unless block {x} -60 {z} {sapling}'))
            time.sleep(0.3)
            self.report(f'{kind}: one verdant bone meal makes a tree', grown and s.check(self.built(x, z)) and self.has(player, MEAL) == 4)
            if i == 0:
                self.expect('  and gives an advancement', self.earned(player, 'verdant'))
            self.look_at_tree(player, x, z, f'grown-{kind}')

    def too_small(self, player):
        """A sapling in a cave keeps waiting, and the bone meal isn't wasted."""
        s = self.server
        s.run('fill 20 -60 20 32 -52 32 stone', 'fill 24 -60 24 28 -57 28 air', 'setblock 24 -60 26 oak_sapling', f'clear {player.name}',
              f'item replace entity {player.name} weapon.mainhand with {MEAL} 5')
        self.stand(player, 26.5, 26.5, 90, 33)
        for _ in range(3):
            player.click(3)
            time.sleep(0.5)
        player.picture('no-room')
        self.stays('without room, the sapling stays', self.is_block(24, -60, 26, 'oak_sapling'))
        self.report('  and so does the bone meal', self.has(player, MEAL) == 5)
        s.run('fill 20 -60 20 32 -52 32 air')

    def menu(self, player, x, y):
        player.point(x, y, *MENU)
        player.click(1)
        time.sleep(0.5)

    def pick(self, player, kinds, kind, shape):
        """Clicks a kind and one of its shapes in the open menu."""
        at = kinds.index(kind)
        self.menu(player, 20 + 20 * (at % 3), 36 + 20 * (at // 3))
        # The first one is picked already, and another click on it would close the menu.
        if shape:
            self.menu(player, 107 + 55 * (shape % 4), 56 + 73 * (shape // 4))

    def use_staff(self, player, kinds):
        """Late in the game: load the staff, pick a tree, look at it, and click."""
        s, x, z = self.server, 0, 200
        s.run(f'clear {player.name}', f'item replace entity {player.name} weapon.mainhand with {STAFF}', f'give {player.name} oak_sapling 20', f'give {player.name} arborwright:willow_sapling 2')
        self.stand(player, x + 0.5, z + 0.5, 180, 8)
        player.click(3)
        time.sleep(1.5)
        player.picture('menu')
        self.menu(player, 52, 190)
        self.report('the menu loads saplings into the staff', self.until(lambda: self.staff(player, 'saplings') == 'oak=20' and self.has(player, 'oak_sapling') == 0, 6))
        self.pick(player, kinds, 'willow', 0)
        self.menu(player, 52, 190)
        self.report('picking a tree in the menu reaches the server', self.until(lambda: (self.staff(player, 'kind'), self.staff(player, 'shape')) == ('willow', 'weeping'), 6))
        player.point(107 + 55, 56, *MENU)
        time.sleep(0.5)
        player.picture('menu-willow')
        self.menu(player, 264, 190)
        self.report('both kinds are in the staff', self.until(lambda: self.staff(player, 'saplings') == 'oak=20,willow=2', 6))

        # 20 blocks ahead, straight north.
        time.sleep(2)
        self.stand(player, x + 0.5, z + 0.5, 180, 4.5, wait=2)
        player.picture('hologram')
        spot = z - 20
        empty = f'if blocks {x - 12} -60 {spot - 12} {x + 12} -45 {spot + 12} -80 -60 -80 all'
        self.stays('the preview changes nothing in the world', empty)
        self.expect('  and gives no advancement', self.earned(player, 'staff', 'false'))
        player.tap('r')
        time.sleep(1)
        player.picture('hologram-turned')
        player.tap('g')
        time.sleep(1)
        player.picture('hologram-reshuffled')
        placed = self.act(lambda: player.click(3), lambda: not s.check(empty))
        self.report('a click places the tree', placed)
        self.report('  and takes one sapling out of the staff', self.until(lambda: self.staff(player, 'saplings') == 'oak=20,willow=1', 6))
        self.expect('  and gives an advancement', self.earned(player, 'staff'))
        time.sleep(2)
        player.picture('placed')
        player.click(3)
        time.sleep(2)
        self.report('a click on the new tree plants no other tree into it', self.staff(player, 'saplings') == 'oak=20,willow=1')
        self.report('taking it back removes all of it', self.act(lambda: player.tap('z'), lambda: s.check(empty)))
        self.report('  and returns the sapling', self.until(lambda: self.staff(player, 'saplings') == 'oak=20,willow=2', 6))

        player.hands('keydown', 'Shift_L')
        # On a slow computer, the game takes a moment to notice.
        time.sleep(1.5)
        player.hands('click', 5)
        time.sleep(0.4)
        player.hands('keyup', 'Shift_L')
        self.report('sneaking and scrolling picks the next shape', self.until(lambda: self.staff(player, 'shape') == 'young', 6))
        player.picture('scrolled')

        player.hands('keydown', 'Shift_L')
        # On a slow computer, the game takes a moment to notice.
        time.sleep(1.5)
        player.click(3)
        time.sleep(0.4)
        player.hands('keyup', 'Shift_L')
        time.sleep(1)
        self.pick(player, kinds, 'oak', 1)
        player.picture('menu-again')
        self.menu(player, 264, 190)
        self.report('sneaking and clicking opens the menu again', (self.staff(player, 'kind'), self.staff(player, 'shape')) == ('oak', 'great'))

        # A wall in the way shows up in red.
        s.run(f'fill {x - 3} -60 {spot - 1} {x + 3} -50 {spot + 1} stone')
        self.stand(player, x + 0.5, z + 0.5, 180, 4.5, wait=2)
        player.picture('hologram-blocked')
        s.run(f'fill {x - 3} -60 {spot - 1} {x + 3} -50 {spot + 1} air')

        s.run(f'item replace entity {player.name} weapon.mainhand with air')
        time.sleep(1)
        player.picture('hologram-gone')

    def inventory(self, player):
        """Right-click with saplings on the staff, like with a bundle. And a recipe that fits into the inventory."""
        s = self.server
        s.run(f'clear {player.name}', f'item replace entity {player.name} hotbar.0 with {STAFF}', f'item replace entity {player.name} hotbar.1 with cherry_sapling 7')
        time.sleep(1)
        player.tap('1')
        player.tap('e')
        time.sleep(1.5)
        player.point(8 + 18 + 8, 142 + 8)
        player.click(1)
        time.sleep(0.4)
        player.point(8 + 8, 142 + 8)
        player.click(3)
        time.sleep(0.6)
        player.picture('tooltip')
        player.tap('e')
        time.sleep(0.5)
        self.report('right-clicking the staff with saplings loads them', self.until(lambda: self.staff(player, 'saplings') == 'cherry=7' and self.has(player, 'cherry_sapling') == 0, 6))

        s.run(f'clear {player.name}', f'item replace entity {player.name} hotbar.0 with oak_sapling', f'item replace entity {player.name} hotbar.1 with vine 2')
        time.sleep(1)
        player.tap('e')
        time.sleep(1.5)
        for slot, button, x, y in ((0, 1, 98, 18), (1, 1, 116, 18), (1, 1, 98, 36)):
            player.point(8 + 18 * slot + 8, 142 + 8)
            if (x, y) != (98, 36):
                player.click(button)
                time.sleep(0.4)
            player.point(x + 8, y + 8)
            player.click(3)
            time.sleep(0.4)
        player.point(154 + 8, 28 + 8)
        time.sleep(0.4)
        player.picture('crafting')
        player.click(1)
        time.sleep(0.5)
        player.point(8 + 8, 142 + 8)
        player.click(1)
        time.sleep(0.5)
        player.tap('e')
        self.report('a sapling and two vines make a willow sapling', self.until(lambda: self.has(player, 'arborwright:willow_sapling') == 1 and self.has(player, 'vine') == 0, 6))
        for recipe in ('verdant_bone_meal', 'staff', 'willow_sapling', 'maple_sapling'):
            s.run(f'recipe take {player.name} arborwright:{recipe}')
            self.report(f'there is a recipe for {recipe}', any('Unlocked 1' in line for line in s.run(f'recipe give {player.name} arborwright:{recipe}')))

    def blocks(self, player):
        """Everything that the mod adds, in the hand, on the ground and broken."""
        s, x, z = self.server, 60, 20
        names = ('willow_leaves', 'red_maple_leaves', 'orange_maple_leaves', 'golden_maple_leaves', 'willow_sapling', 'maple_sapling')
        s.run(f'clear {player.name}', *(f'setblock {x + 2 * i} -60 {z} arborwright:{name}' for i, name in enumerate(names)),
              f'setblock {x + 12} -56 {z} arborwright:willow_leaves[persistent=true]', *(f'setblock {x + 12} {-57 - i} {z} arborwright:willow_strands[tip={str(i == 2).lower()}]' for i in range(3)),
              *(f'give {player.name} arborwright:{name}' for name in (*names, 'willow_strands', 'verdant_bone_meal', 'staff')))
        self.stand(player, x + 6.5, z + 7.5, 180, 8, wait=2)
        player.picture('blocks')
        player.tap('e')
        time.sleep(1.5)
        player.picture('items')
        player.tap('e')
        time.sleep(0.5)
        player.tap('l')
        time.sleep(1.5)
        player.picture('advancements')
        player.tap('l')
        time.sleep(0.5)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('loader', choices=('fabric', 'forge', 'neoforge'))
    parser.add_argument('minecraft')
    parser.add_argument('--all-kinds', action='store_true', help='grow every kind of tree, and not only a few')
    parser.add_argument('--work', default=str(ROOT / 'build' / 'client'))
    args = parser.parse_args()
    # Relative names would be looked up in the game's folder.
    base = pathlib.Path(args.work).resolve() / f'{args.loader}-{args.minecraft}'
    shutil.rmtree(base / 'pictures', ignore_errors=True)
    work = base / 'pictures'
    work.mkdir(parents=True)
    command, environment = learn_command(args.loader, args.minecraft, base)
    start, java, port = smoke_test.prepare(args.loader, args.minecraft, smoke_test.server_version(args.loader, args.minecraft), base / 'server',
                                           ('spawn-protection=0', 'view-distance=8'))
    server = smoke_test.Server(start, base / 'server', java)
    play = Play(server, args.loader, args.minecraft)
    player = Game('One', command, environment, base / 'One', work)
    try:
        server.wait_for(r'Done \(', 240)
        server.run('whitelist off', 'difficulty peaceful', 'time set 6000', 'gamerule doDaylightCycle false', 'setworldspawn 0 -60 0', 'forceload add -96 -96 47 47')
        play.join(player, port)
        server.run(f'gamemode survival {player.name}', f'effect give {player.name} minecraft:resistance 100000 4 true')
        kinds = play.kinds(player)
        print(f'  {len(kinds)} kinds of trees: {", ".join(kinds)}', flush=True)
        for part in (lambda: play.use_staff(player, kinds), lambda: play.inventory(player), lambda: play.blocks(player), lambda: play.too_small(player),
                     lambda: play.grow(player, kinds if args.all_kinds else [kind for kind in kinds if kind in ('willow', 'maple', 'spruce', 'crimson_fungus')])):
            part()
        play.report('the game is still running', player.alive())
    except (TimeoutError, OSError) as error:
        play.report(str(error), False)
        if player.screen:
            player.picture('at-the-end')
        print('\n'.join(server.lines[-15:]))
    finally:
        player.close()
        server.stop()
    (base / 'server.log').write_text('\n'.join(server.lines))
    logs = server.lines + (work / f'{player.name}.log').read_text(errors='replace').splitlines()
    trouble = smoke_test.complaints(logs, base)
    play.report('no complaints about the mod in the logs', not trouble)
    for text in trouble[:8]:
        print('      ' + text[:220])
    print(f'{args.loader} {args.minecraft} in the game: {play.passed} passed, {len(play.failed)} failed. Look at the pictures in {work}', flush=True)
    sys.exit(1 if play.failed else 0)


if __name__ == '__main__':
    main()
