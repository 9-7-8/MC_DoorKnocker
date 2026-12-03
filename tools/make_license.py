"""Assemble META-INF/LICENSE-door_knocker.txt from the AFL-3.0 text plus the
attribution and modification notice AFL section 6 asks for."""
import io, os

HERE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
afl = io.open(os.path.join(HERE, "LICENSE-AFL-3.0.txt"), encoding="utf-8").read()
assert "Academic Free License" in afl and len(afl) > 5000, "AFL text missing or truncated"

head = """Door Knocker (Horror) - original work by Apelsinpro2009
  https://modrinth.com/mod/door_knocker
  https://www.curseforge.com/minecraft/mc-mods/door-knocker-horror

Licensed under the Academic Free License version 3.0 (as declared in the
original jar's neoforge.mods.toml). The Modrinth project page lists the MIT
License; both permit modification and redistribution.

MODIFICATION NOTICE (AFL 3.0 section 6)
This jar is an UNOFFICIAL port to Minecraft 26.1.2 / NeoForge 26.1.2, made on
2026-12-03 for a private server, by decompiling the author's NeoForge 26.2
build of version 1.3 (no source was published). It is not made or endorsed by
the original author. Changes from the original:
  - neoforge.mods.toml: version 1.3-port.1, Minecraft/NeoForge ranges for
    26.1.2, description and this notice.
  - Config defaults: doors openChance 0.0 (was 0.1) and trapdoors.enabled
    false (was true), so the mod knocks but never opens a door or trapdoor
    unless a server owner turns that back on.
  - Code is otherwise the author's, recompiled against 26.1.2.
All sounds, translations and other assets are the author's, unchanged.

---------------------------------------------------------------------------

"""
out = os.path.join(HERE, "src", "main", "resources", "META-INF", "LICENSE-door_knocker.txt")
with io.open(out, "w", encoding="utf-8", newline="\n") as f:
    f.write(head + afl)
print("wrote", out, len(head + afl), "chars")
