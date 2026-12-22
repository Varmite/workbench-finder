"""Drives a real dedicated server with the mod installed and checks the labels.

Usage: python smoke.py <server dir> <port> <java arguments that start the server...>
WARNING: replaces the world, server.properties and eula.txt in <server dir>; use a throwaway one.
"""
import pathlib, queue, re, shutil, subprocess, sys, threading, time

root, port, args = pathlib.Path(sys.argv[1]), sys.argv[2], sys.argv[3:]
shutil.rmtree(root / "smoke-world", ignore_errors=True)
(root / "eula.txt").write_text("eula=true\n")
(root / "server.properties").write_text(
    f"level-name=smoke-world\nlevel-type=minecraft\\:flat\nserver-port={port}\nserver-ip=127.0.0.1\n"
    "pause-when-empty-seconds=-1\nspawn-monsters=false\ngenerate-structures=false\ndifficulty=hard\nview-distance=4\n")


class Server:
    def __init__(self):
        self.lines = queue.Queue()
        self.log = open(root / "smoke.log", "a", encoding="utf-8")
        self.p = subprocess.Popen(["java", "-Xmx2G", *args], cwd=root, stdin=subprocess.PIPE,
                                  stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, encoding="utf-8", errors="replace")
        threading.Thread(target=self.read, daemon=True).start()
        self.expect(r"Done \(", 240)

    def read(self):
        for line in self.p.stdout:
            self.log.write(line)
            self.log.flush()
            self.lines.put(line)
        self.lines.put(None)

    def expect(self, pattern, timeout=10):
        end = time.time() + timeout
        while True:
            try:
                line = self.lines.get(timeout=max(0.01, end - time.time()))
            except queue.Empty:
                raise AssertionError(f"timed out waiting for {pattern}")
            assert line is not None, f"server exited while waiting for {pattern}"
            if m := re.search(pattern, line):
                return m

    def run(self, *commands):
        for c in commands:
            self.p.stdin.write(c + "\n")
        self.p.stdin.flush()

    def count(self, selector):
        self.run(f"execute if entity {selector}")
        m = self.expect(r"Test passed(?:, count: (\d+)|\. Count: (\d+))?|Test failed")
        return 0 if "failed" in m[0] else int(m[1] or m[2] or 1)

    def check(self, what, selector, want, timeout=30):
        end = time.time() + timeout
        while (got := self.count(selector)) != want:
            assert time.time() < end, f"{what}: wanted {want} of {selector}, got {got}"
            time.sleep(0.25)
        print("ok  ", what, flush=True)

    def check_above(self, what, height):
        """A label is this far above the villager's feet; the tolerance covers a tick of walking."""
        for _ in range(10):
            self.run(f"execute at {VILLAGER} positioned ~ ~{height} ~ if entity @e[type=text_display,distance=..0.2] run say LABEL ABOVE")
            try:
                self.expect("LABEL ABOVE", 1)
                print("ok  ", what, flush=True)
                return
            except AssertionError:
                pass  # a failed condition prints nothing
        raise AssertionError(what)

    def data(self, selector, path):
        self.run(f"data get entity {selector} {path}")
        # Before 1.21.5 text is JSON inside a string, so its backslashes are doubled
        return self.expect(r"has the following entity data: (.*)")[1].replace("\\\\", "\\")

    def stop(self):
        self.run("stop")
        self.p.wait(60)


ANY = "@e[type=text_display]"
BENCH = "@e[type=text_display,x=4,y=101,z=2,dx=0,dy=1,dz=0]"
VILLAGER = "@e[type=villager,limit=1]"
SPAWN = "summon villager 2.5 100 2.5"
LECTERN = "setblock 4 100 2 lectern"

s = Server()
try:
    # Older versions keep the chunks around the world spawn loaded, so move it away from the test
    s.run("setworldspawn 5000 100 5000", "forceload add 0 0", "execute in the_nether run forceload add 0 0")
    time.sleep(3)
    s.run("fill 0 99 0 5 103 5 glass hollow", SPAWN)
    time.sleep(2)
    s.check("no labels without a workstation", ANY, 0)

    s.run(LECTERN)
    s.check("villager and workstation labelled", ANY, 2)
    s.check("one label is over the workstation", BENCH, 1)
    s.run(f"tp {VILLAGER} 1.5 100 4.5")
    s.check_above("the other follows the villager", 2.25)
    texts = {s.data(f"@e[type=text_display,limit=1,sort={o},x=4.5,y=101.25,z=2.5]", "text") for o in ("nearest", "furthest")}
    assert len(texts) == 1 and r" 1\n4, 100, 2" in texts.pop(), texts
    print("ok   both labels have the same text")

    s.run(f'data merge entity {VILLAGER} {{CustomName:\'"Bob"\'}}')  # JSON for versions before 1.21.5, still a name after
    s.check_above("label moves above a custom name", 2.55)

    s.stop()
    s = Server()
    s.check("labels return after a restart, without duplicates", ANY, 2)

    s.run("forceload remove 0 0")
    s.check("villager chunk unloaded", "@e[type=villager]", 0, 60)
    s.check("labels unload with it", ANY, 0)
    s.run("forceload add 0 0")
    s.check("labels return with the chunk, without duplicates", ANY, 2)

    # Walled in: a label left in a chunk that is loaded but not simulated stays until the chunk is simulated again
    s.run("execute in the_nether run fill 0 99 0 5 103 5 glass hollow",
          f"execute in the_nether run tp {VILLAGER} 2.5 100 2.5")
    time.sleep(2)
    s.check("no stray label after changing dimension", ANY, 2)
    s.run(f"execute in overworld run tp {VILLAGER} 2.5 100 2.5")
    time.sleep(2)
    s.check("nor after coming back", ANY, 2)

    s.run(SPAWN, "setblock 1 100 4 lectern")
    s.check("second villager labelled", ANY, 4)
    second = s.data("@e[type=text_display,limit=1,sort=nearest,x=1.5,y=101.25,z=4.5]", "text")
    assert r" 2\n1, 100, 4" in second, second
    print("ok   second villager of the same profession is number 2")
    s.run("setblock 1 100 4 air", "kill @e[type=villager]", SPAWN)
    s.check("back to one labelled villager", ANY, 2)

    s.run("setblock 4 100 2 air")
    s.check("breaking the workstation removes both", ANY, 0, 3)
    s.run(LECTERN)
    s.check("replacing it brings them back", ANY, 2)

    s.run(f"kill {VILLAGER}")
    s.check("killing the villager removes both", ANY, 0, 5)

    s.run(SPAWN)
    s.check("a new villager is labelled", ANY, 2)
    s.run("summon zombie 2.5 100 3.5 {NoAI:1b,PersistenceRequired:1b}",
          f"damage {VILLAGER} 1000 minecraft:mob_attack by @e[type=zombie,limit=1]")
    s.check("villager became a zombie villager", "@e[type=zombie_villager]", 1)
    s.check("zombification removes both", ANY, 0, 5)
finally:
    if s.p.poll() is None:
        s.stop()  # not kill(): on Windows "java" can be a launcher whose child would live on
print("PASS")
