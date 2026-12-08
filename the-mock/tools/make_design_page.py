#!/usr/bin/env python3
"""Builds the design page for The Mock, the one published as a Claude Artifact.

    python3 tools/make_textures.py --preview ART_DIR     draws the enlarged pictures the page shows
    python3 tools/make_design_page.py ART_DIR OUT_HTML   writes the page, pictures included

The words on the page are in the lists below, not read from THE-MOCK.md. When THE-MOCK.md changes,
change the lists to match, rebuild, and publish OUT_HTML over the same artifact.
"""
import base64, html, sys
from pathlib import Path

art, out = Path(sys.argv[1]), Path(sys.argv[2])
e = html.escape
def uri(name): return "data:image/png;base64," + base64.b64encode((art / name).read_bytes()).decode()

RULES = [
 ("21742", 'minecraft mods: we want to start a new mod called "The Mock". things we know: Mockermen are like Endermen, but they\'re blue, they don\'t teleport, and move twice as fast as an Enderman.'),
 ("21744", "there's a one in ten chance that a Mockerman gives you an eye"),
 ("21745", '"the Mock" is a new dimension that is mostly purple'),
 ("21746", "they're called Mocker pearls, not Mocker eyes"),
 ("21747", "if you beat the Mocker Dragon you get two pearls, or a 10% chance to get three"),
 ("21748", "you have to be in the Sift to make a portal to the Mock"),
 ("21749", None),
 ("21750", "I want a claude artifact with decisions and diagrams and images about this mod"),
 ("21761", "END"),
 ("21770", "you craft an eye of mocker the same way you craft an eye of ender but with a mocker pearl not an ender pearl"),
 ("21771", "and the portal stands up like a normal portal"),
 ("21774", "the mock portal is too small, it should be 5x6"),
 ("21775", "the rule for the mock portal is that the whole bottom row is allowed to be obsidian except the leftmost. the right wall can be all obsidian except the second from the bottom"),
 ("21777", "correction. now it's too big by one in each direction"),
 ("21779", "YES"),
 ("21781", '"the Sift" is a recent addition to unmodded minecraft'),
 ("21782", "Mocker portal should only work in the Sift"),
 ("21787", "since the Sift doesn't exist yet, we should be able to get to the Mock from the overworld"),
 ("21808", "you place the eyes on other blocks on end portal frames"),
 ("21823", "they're in the cave structure"),
 ("21825", "the existing stronghold"),
 ("21826", "and yes to mocker dragon"),
 ("21828", "you shouldn't have to mine them - you should be able to use the eyes on the existing franes"),
]
MEANS = [
 ("The Mock", "is the mod's name and also a dimension, \"mostly purple\".", "21742, 21745"),
 ("Mockermen", "are like Endermen, but blue. They never teleport. They move twice as fast as an Enderman.", "21742"),
 ("Mocker pearls", "are a new item. A Mockerman gives one 1 time in 10.", "21744, 21746"),
 ("The Mocker Dragon", "is a boss. Beating it gives 2 Mocker pearls, or 3 pearls 1 time in 10.", "21747"),
 ("The Sift", "is another place. A portal to the Mock can only be made there, and only works there. jes says it is part of the unmodded game. It has been announced but not released, so it is not in Minecraft 26.3, the version this mod is built for.", "21748, 21781, 21782"),
 ("Until the Sift exists,", "you get to the Mock from the Overworld.", "21787"),
 ("The portal", "is a frame of crying obsidian in the pattern of the diagram, 4 wide and 5 tall. The bottom row may be obsidian except its leftmost block, and the right wall except the block second from the bottom.", "21749, 21774, 21775, 21777, 21779"),
 ("A new End portal", "can be made in the Overworld: a ring 5 by 5 with eyes of ender along the sides and an eye of mocker at each corner.", "21761"),
 ("An eye of mocker", "is its own item, crafted from a Mocker pearl and blaze powder in any arrangement, as an eye of ender is from an ender pearl.", "21770"),
 ("\"The portal stands up like a normal portal\".", "This was read as being about the new End portal. That is now doubted: it was probably about the portal to the Mock, which stands upright. Waiting for jes's yes.", "21771"),
 ("\"You place the eyes on other blocks on end portal frames\".", 'Our reading, not jes\'s words, put to him and waiting for his yes: the new End portal is the stronghold\'s own portal, lying flat. The stronghold\'s portal is 12 frames around a square 5 by 5 with no frames at the corners, which matches the 12 "o" places of his drawing exactly. Eyes of Ender go into its 12 frames as usual. An eye of mocker is placed as a block at each of the 4 empty corners: those are the "other blocks". This replaces the earlier reading, that the ring was 16 frames.', "21808"),
 ("The frames are \"in the cave structure\",", "which is \"the existing stronghold\" (21825). You don't mine them: \"you should be able to use the eyes on the existing franes\" (21828; franes means frames). This answers question 33.", "21823"),
 ("Yes to the Mocker Dragon.", "Slice 3 has jes's go.", "21826"),
]
BUILT = [
 "Blue, on the Enderman's body shape. The texture is drawn by a script in the repo (tools/make_textures.py), not taken from the game's files.",
 "Never teleports, whatever the cause: daylight, water, being hit, being stared at, arrows.",
 "Twice an Enderman's speed: 0.6 against 0.3 when calm, 0.9 against 0.45 when chasing.",
 "Drops a Mocker pearl 1 time in 10.",
 "A spawn egg, in the Spawn Eggs tab of the creative inventory. The pearl is in the Ingredients tab.",
 "The eye of mocker and its recipe: a Mocker pearl and blaze powder, anywhere in the grid, make one eye.",
]
CHOSEN = [
 "The pearl is a death drop, 1 in 10 whatever killed the Mockerman, and Looting doesn't change it.",
 "The pearl can't be thrown. Since slice 2 it lights the portal to the Mock. The eye of mocker is only an item, yet.",
 "Everything else is the Enderman's: 20 hearts, 3.5 hearts of damage, angry if you look at its face (a carved pumpkin on your head stops that), picks up and puts down blocks, hurt by water and rain, hates endermites, the Enderman's sounds.",
 "Arrows hurt it. An Enderman only escapes arrows by teleporting, and a Mockerman can't.",
 "It didn't spawn on its own anywhere in slice 1. Since slice 2 the Mock asks for Mockermen.",
 "No ender pearl drop.",
]
# Slice 2 as built. Keep these the same as the "Slice 2 as built" section of THE-MOCK.md.
S2_JES = ['The frame is 4 wide and 5 tall, with crying obsidian where jes drew it: 8 blocks that must be crying obsidian and 6 that may be either (21749, 21775, 21777, 21779).', 'The portal works from the Overworld until the Sift exists (21787). Where it works is one line, MockPortalRules.PORTAL_WORKS_IN.', 'It works nowhere else (21782), except in the Mock itself, so that there is a way home.', 'The Mock is mostly purple (21745).']
S2_ASSUMED = ["Using a Mocker pearl on any block of a finished frame lights it, and the pearl is used up (question 16). A pearl used on a frame that doesn't light is kept.", 'The frame may face any of the four ways, and its mirror image works too (question 15).', 'The opening must be empty for the frame to light. Breaking a frame block next to the portal puts the whole portal out, as with a Nether portal.', "A player stands in the portal for 4 seconds before going, as in a Nether portal. In creative mode there is no wait. After arriving you can't go straight back in.", 'You arrive at the same x and z you left from. If a Mock portal stands within 8 blocks to each side, at any height, you come out of that one. If not, a new lit frame is built on a floor 6 blocks by 5: Mock Stone in the Mock, obsidian in the Overworld. It stands on the ground if there is any, and otherwise at the height you left from (question 18).', 'The Mock is floating islands of one new block, Mock Stone, with no water, plants or structures. Mock Stone drops itself and needs a pickaxe. The sky, fog and clouds are purple, and day and night pass as in the Overworld. Mockermen are the only mob that spawns there (questions 19 to 21).', 'Mock Stone is in the Natural Blocks tab of the creative inventory.']
S2_TESTED = [('A correct frame lights and uses up the pearl.', 'Three frames are tried: one with plain obsidian wherever it is allowed, one all crying obsidian facing the other way, and one turned a quarter turn. Each fills with 6 portal blocks. Control: nothing was lit before the pearl was used, and a pearl used on a frame already lit, or on stone, is kept.'), ("Plain obsidian where crying is required doesn't light.", "Each of the 8 places is tried in turn. A frame with a stone in its opening doesn't light either, nor one with a block missing. Control: the same frame put right does light."), ('The portal goes out when a frame block is broken.', 'Control: it was lit, with 6 portal blocks, before the block was broken.'), ("The same frame in the Nether doesn't light.", 'Control: the frame built there is checked to be a correct one, and the same frame lights in the Overworld.'), ("The Mock's land near its middle is Mock Stone and air and nothing else, with more air than stone.", "Its biome asks for Mockermen and no other monster. Control: the Overworld's biome at the test site doesn't ask for Mockermen."), ('A pig makes the round trip through the portal.', 'It arrives in the Mock at the same x and z, inside a portal of 6 blocks built for it on a floor of Mock Stone. Sent through that one, it comes back out of the portal it first went into.')]
S2_NOT = ["Nobody has looked at any of this in a game window. How Mock Stone looks, the portal's swirl and whether you can see through it, and the purple sky are all unverified.", 'The test server has natural spawning switched off, so no Mockerman has been seen to spawn on its own in the Mock. The test reads what the biome asks for.', "The test server makes its world from a fixed list of dimensions, so the Mock is added to it by a test-only file (in src/gametest, not in the jar). A unit test keeps that file's copy of the Mock identical to the real one. A normal new world getting the Mock has not been run.", 'No real player has walked through. A pig stands in, so the 4 second wait and the wait before going back are untested.', 'Not tried on a world that existed before the mod was added.']
QUESTIONS = [
 ("The Mockerman", [
  ("When does a Mockerman \"give you\" a pearl?", "It drops one when it dies, 1 time in 10."),
  ("Does anything raise the chance, like Looting?", "No, always 1 in 10."),
  ("What does a Mocker pearl do?", "It lights the portal to the Mock (question 16). It can't be thrown."),
  ("Does it get angry when you look at it?", "Yes, like an Enderman."),
  ("Does it pick up blocks?", "Yes, like an Enderman."),
  ("Does water hurt it?", "Yes, like an Enderman. Since it can't teleport away, rain will kill one left outside."),
  ("Can arrows hurt it?", "Yes, because it can't dodge them."),
  ("Where does it spawn?", "In the Mock and nowhere else. Not yet seen to happen: the test server has natural spawning off."),
  ("Should it sound different from an Enderman?", "Same sounds."),
  ("What colour are its eyes?", "Glowing pale cyan."),
  ("Does it also drop ender pearls?", "No."),
 ]),
 ("The Sift", [
  ("What is the Sift, and what should the mod do until it exists?", ("21787", "the Sift doesn't exist yet, so you get to the Mock from the Overworld. The portal works in the Overworld until the Sift is released. One constant, MockPortalRules.PORTAL_WORKS_IN, switches it later.")),
  ("How do you get to the Sift?", None),
 ]),
 ("The portal", [
  ("Is the frame reading on this page right?", ("21779", "yes, to the grid on this page, 4 wide and 5 tall.")),
  ("Can the frame be mirrored, so the same shape facing the other way works?", "Yes. It can face any of the four ways, standing upright, and the mirror image works, since a standing frame seen from behind is its mirror image."),
  ("What lights the portal?", "ASSUMED:A Mocker pearl used on any block of the frame, which uses up the pearl."),
  ("Does a frame built outside the Sift do nothing at all?", ("21782", "\"Mocker portal should only work in the Sift\".")),
  ("How do you get back from the Mock?", "A lit portal is built where you arrive, as with the Nether, unless one stands within 8 blocks. Going back through it brings you out of the portal you came by."),
 ]),
 ("The Mock", [
  ("What is the land like?", "Floating islands like the End, made of one purple block, Mock Stone, under a purple sky, with day and night."),
  ("Do Mockermen spawn there?", "Yes, it's their home, and no other mob spawns there."),
  ("What else lives or grows there?", None),
 ]),
 ("The Mocker Dragon", [
  ("Is it in the Mock, and is there only one?", "One, in the middle of the Mock, like the Ender Dragon."),
  ("Does it come back, and do you get pearls every time?", "It can be summoned again, and pays out every time."),
  ("Is it an Ender Dragon recoloured, or its own shape?", "The Ender Dragon's shape, blue and purple."),
  ("Do the pearls drop on the ground or go to the player who won?", "They drop where it dies."),
 ]),
 ("The new End portal", [
  ("Does it stand upright or lie flat?", ("21771", '"like a normal portal". This was read as being about the End portal. That is now doubted: it was probably about the portal to the Mock, and the End portal probably lies flat, as the stronghold\'s does. Put to jes, waiting for his yes.')),
  ("Are the eyes placed as blocks, or put into frame blocks?", ("21808", '"you place the eyes on other blocks on end portal frames". Our reading, not jes\'s words, put to him and waiting for his yes: the new End portal is the stronghold\'s own portal, lying flat. The stronghold\'s portal is 12 frames around a square 5 by 5 with no frames at the corners, which matches the 12 "o" places of his drawing exactly. Eyes of Ender go into its 12 frames as usual. An eye of mocker is placed as a block at each of the 4 empty corners: those are the "other blocks". This replaces the earlier reading, that the ring was 16 frames.')),
  ("Is an eye of mocker the same thing as a Mocker pearl?", ("21770", "No. It is crafted like an eye of ender, with a Mocker pearl in place of the ender pearl.")),
  ("What happens when the ring is complete?", "The middle 3 by 3 fills with End portal, and it takes you to the End as usual."),
  ("Does it only work in the Overworld?", "Yes."),
  ("Does an eye of mocker do anything when you use it in the air, the way an eye of ender flies toward a stronghold?", "Nothing yet."),
 ]),
 ("Other ways to the Mock", [
  ("Should worlds also have a way to the Mock with no portal, like a command?", "No. For operators, /execute in themock:the_mock run tp @s ~ ~ ~ already works."),
 ]),
 ("The End portal's frames", [
  ("End portal frames can't be got in survival. How do you get them?", ("21825", '"the existing stronghold", and (21828) "you shouldn\'t have to mine them - you should be able to use the eyes on the existing franes" (franes: frames). The frames are the ones in the stronghold already in the game. You don\'t mine or craft them. You use the eyes on them where they stand.')),
  ('A frame in the unmodded game can only hold an Eye of Ender. How does a frame hold an eye of mocker?', 'Assumed: using an eye of mocker on an empty frame turns it into a new block from the mod, a frame holding an eye of mocker. It looks the same, with a blue eye. If jes says yes to the flat reading in question 27, this question is no longer needed.'),
  ('Frames in the unmodded game only lie flat. How do they sit in a ring that stands up?', "Assumed: they are stacked with their eyes facing up, not turned to face the opening. Turning them would need the mod's own frame. If jes says yes to the flat reading in question 27, this question is no longer needed."),
  ('What do the 4 eyes of mocker change?', "Proposed, put to jes: with the mod, the stronghold's portal needs them too. 12 Eyes of Ender alone no longer open it, so the End comes after the Mock."),
 ]),
]
NO_DEFAULT = {13: "No default. If it is in the unmodded game, the game decides.", 21: "No default. Built so far: nothing else. No water, plants or structures."}
PALETTE = [("#1c0f2e","Night ground"),("#2e1a4a","Deep shadow"),("#4a2a78","Mock stone"),("#6b3fa0","Mid purple"),
           ("#8e5cc9","Bright growth"),("#b48be6","Lilac haze"),("#dcc6f7","Mist")]
assert sum(len(q) for _, q in QUESTIONS) == 36

# The portal frame reading: C must be crying obsidian, o may be either, . is the opening.
GRID = ["CCCo", "C..o", "C..o", "C..C", "Cooo"]
assert sum(r.count("C") for r in GRID) == 8 and sum(r.count("o") for r in GRID) == 6 and sum(r.count(".") for r in GRID) == 6
S, G = 64, 6
def cell(kind, x, y):
    if kind == "C":
        tears = "".join(f'<rect x="{x+dx}" y="{y+dy}" width="5" height="{h}" fill="#b48be6"/>' for dx, dy, h in ((12,10,14),(40,22,18),(24,38,12)))
        return f'<rect x="{x}" y="{y}" width="{S}" height="{S}" fill="#2a1352" stroke="#b48be6" stroke-width="3"/>{tears}<text x="{x+S-11}" y="{y+18}" text-anchor="middle" font-size="14" font-weight="700" fill="#f3eaff">C</text>'
    if kind == "o":
        return f'<rect x="{x}" y="{y}" width="{S}" height="{S}" fill="#120a1c" stroke="#9a8fb0" stroke-width="2" stroke-dasharray="6 5"/><text x="{x+S-11}" y="{y+18}" text-anchor="middle" font-size="14" font-weight="700" fill="#cfc4e0">o</text>'
    return f'<rect x="{x}" y="{y}" width="{S}" height="{S}" fill="#8fe8ff" fill-opacity=".16" stroke="#8fe8ff" stroke-width="1.5"/>'
cells = "".join(cell(k, G + c*(S+G), G + r*(S+G)) for r, row in enumerate(GRID) for c, k in enumerate(row))
W, H = G + 4*(S+G), G + 5*(S+G)
portal_svg = f'<svg viewBox="0 0 {W} {H}" role="img" aria-label="Portal frame, 4 blocks wide and 5 tall, around an opening 2 wide and 3 tall. Left column all crying obsidian. Top row: three crying, then either at the right corner. Right column from the top: either, either, either, crying, either. Bottom row: crying at the left corner, then three either.">{cells}<text x="{W/2}" y="{G+2.5*(S+G)+2}" text-anchor="middle" font-size="15" fill="#d9f6ff">opening</text></svg>'

# The new End portal: M eye of mocker, e eye of ender, . the middle. Round eyes, so it can't be taken for the Mock's frame.
EGRID = ["MeeeM", "e...e", "e...e", "e...e", "MeeeM"]
ES, EG = 52, 5
def ecell(kind, x, y):
    cx, cy = x + ES/2, y + ES/2
    if kind == "M":
        return f'<rect x="{x}" y="{y}" width="{ES}" height="{ES}" fill="#14245e" stroke="#8fe8ff" stroke-width="3"/><circle cx="{cx}" cy="{cy}" r="15" fill="#2c54c8" stroke="#8fe8ff" stroke-width="2"/><text x="{cx}" y="{cy+5}" text-anchor="middle" font-size="14" font-weight="700" fill="#f1e9fb">M</text>'
    if kind == "e":
        return f'<rect x="{x}" y="{y}" width="{ES}" height="{ES}" fill="#1d2b22" stroke="#9fd6a8" stroke-width="2"/><circle cx="{cx}" cy="{cy}" r="13" fill="#2f6b4a" stroke="#9fd6a8" stroke-width="2"/><text x="{cx}" y="{cy+5}" text-anchor="middle" font-size="14" font-weight="700" fill="#f1e9fb">e</text>'
    return f'<rect x="{x}" y="{y}" width="{ES}" height="{ES}" fill="#05030a" stroke="#5a4a78" stroke-width="1"/>'
ecells = "".join(ecell(k, EG + c*(ES+EG), EG + r*(ES+EG)) for r, row in enumerate(EGRID) for c, k in enumerate(row))
EW = EG + 5*(ES+EG)
end_svg = f'<svg viewBox="0 0 {EW} {EW}" role="img" aria-label="The new End portal, a ring 5 by 5. An eye of mocker at each of the 4 corners, 3 eyes of ender along each side, and an empty middle 3 by 3.">{ecells}<text x="{EW/2}" y="{EW/2+5}" text-anchor="middle" font-size="14" fill="#cdbde6">middle 3 by 3</text></svg>'
END_PRE = "*ooo*\no   o\no   o\no   o\n*ooo*"

# The two recipes side by side. Blaze powder and the ender items are plain labelled tiles, not the game's art.
def tile(label, colour):
    return f'<span class="tile" style="border-color:{colour};color:{colour}">{label}</span>'
def pic(name, alt):
    return f'<img class="tile" src="{uri(name)}" width="64" height="64" alt="{alt}">'
def recipe(first, second, result, caption):
    return f'<figure class="recipe"><div class="rrow">{first}<b>+</b>{second}<b>&rarr;</b>{result}</div><figcaption>{caption}</figcaption></figure>'
recipe_html = (
    recipe(pic("mocker_pearl.png", "Mocker pearl"), tile("blaze powder", "#ffc46b"), pic("eye_of_mocker.png", "Eye of mocker"),
           "Mocker pearl + blaze powder, in any arrangement, makes 1 eye of mocker (tg 21770).")
    + recipe(tile("ender pearl", "#9fd6a8"), tile("blaze powder", "#ffc46b"), tile("eye of ender", "#9fd6a8"),
             "For comparison, the game's own recipe: ender pearl + blaze powder makes 1 eye of ender."))

rules_html = ""
for tid, text in RULES:
    if text is None:
        body = '<blockquote>the portal must be made of crying obsidian like so:</blockquote><div class="scroll"><pre aria-label="The portal diagram exactly as typed">00.\n0 .\n0 0\n0…</pre></div><blockquote>dots can be normal obsidian but the 0s must be crying obsidian</blockquote>'
    elif text == "END":
        body = '<blockquote>new portal to the End from the Overworld is this shape:</blockquote><div class="scroll"><pre aria-label="The End portal diagram exactly as typed">' + END_PRE + '</pre></div><blockquote>where o is eye of ender<br>and * is eye of mocker</blockquote>'
    elif text == "YES":
        body = '<blockquote>yes</blockquote><p class="src">To the Mock portal grid on this page, sent to him as 4 wide, 5 tall, opening 2 by 3.</p>'
    else:
        body = f"<blockquote>{e(text, quote=False)}</blockquote>"
    rules_html += f'<li id="tg-{tid}"><span class="tg">tg {tid}</span><div>{body}</div></li>'
means_html = "".join(f"<li><b>{e(a, quote=False)}</b> {e(b, quote=False)} <span class=\"src\">({c})</span></li>" for a, b, c in MEANS)
n = 0; q_html = ""
for group, qs in QUESTIONS:
    rows = ""
    for q, d in qs:
        n += 1
        if d is None:
            rows += f'<li value="{n}"><p class="q">{e(q, quote=False)}</p><p class="d none"><b>{NO_DEFAULT[n]}</b></p></li>'
        elif isinstance(d, tuple) and len(d) == 3:
            rows += f'<li value="{n}" class="answered partly"><p class="q">{e(q, quote=False)}</p><p class="d ans"><b>Partly answered (tg {d[0]}):</b> {e(d[1], quote=False)}</p><p class="d"><b>Default for the rest:</b> {e(d[2], quote=False)}</p></li>'
        elif isinstance(d, tuple):
            rows += f'<li value="{n}" class="answered"><p class="q">{e(q, quote=False)}</p><p class="d ans"><b>Answered (tg {d[0]}):</b> {e(d[1], quote=False)}</p></li>'
        elif d.startswith("ASSUMED:"):
            rows += f'<li value="{n}" class="assumed"><p class="q">{e(q, quote=False)}</p><p class="d"><b>Assumed, not from jes:</b> {e(d[8:], quote=False)}</p></li>'
        else:
            rows += f'<li value="{n}"><p class="q">{e(q, quote=False)}</p><p class="d"><b>Default:</b> {e(d, quote=False)}</p></li>'
    q_html += f'<section class="qg"><h3>{group}</h3><ol>{rows}</ol></section>'
pal_html = "".join(f'<li><span class="sw" style="background:{h}"></span><code>{h}</code><span>{name}</span></li>' for h, name in PALETTE)
li = lambda items: "".join(f"<li>{e(i, quote=False)}</li>" for i in items)
s2_jes = "".join("<li>" + e(i, quote=False).replace("MockPortalRules.PORTAL_WORKS_IN", "<code>MockPortalRules.PORTAL_WORKS_IN</code>").replace("(2", "(tg 2") + "</li>" for i in S2_JES)
s2_tested = "".join(f"<li><b>{e(a, quote=False)}</b> {e(b, quote=False)}</li>" for a, b in S2_TESTED)

page = f'''<!DOCTYPE html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>The Mock</title>
<meta name="claude:search" content="Design notes for The Mock, a Minecraft mod with blue Mockermen, Mocker pearls, a purple dimension, a crying obsidian portal, a new End portal ringed with eyes, and a Mocker Dragon. It lists each decision as quoted from its Telegram message, the open questions with their defaults, a portal frame diagram, the route from the Sift to the pearls, the mod's textures and a purple palette. A dark purple field-guide page with pixel lettering.">
<link href="https://fonts.googleapis.com/css2?family=Pixelify+Sans:wght@500;700&family=Nunito+Sans:opsz,wght@6..12,400;6..12,700&display=swap" rel="stylesheet">
<style>
/* VOICE everyday: a design record to scan, for a game being made
   IDEA the monster page of a game's field guide, printed on the Mock's own purple
   PICTURE the Mockerman standing full height beside the portal frame it comes with
   COLOUR night purple ground, mist ink, Mockerman blue, pale cyan for eyes and marks
   TYPE Pixelify Sans display + Nunito Sans text
   LAYOUT laptop: title and rules summary left, Mockerman and portal right; phone: title, pictures, text */
:root{{color-scheme:dark;--bg:#1c0f2e;--deep:#2e1a4a;--stone:#4a2a78;--ink:#f1e9fb;--soft:#cdbde6;--blue:#2c54c8;--cyan:#8fe8ff}}
*{{box-sizing:border-box;min-width:0}}
html{{scroll-padding-top:72px}}
body{{margin:0;background:var(--bg);color:var(--ink);font:16px/1.55 "Nunito Sans",system-ui,sans-serif;overflow-x:clip}}
h1,h2,h3{{font-family:"Pixelify Sans","Nunito Sans",sans-serif;line-height:1.05;margin:0;text-wrap:balance}}
h1{{font-size:clamp(44px,9vw,84px);font-weight:700}}
h2{{font-size:clamp(28px,4vw,38px);font-weight:700;margin-bottom:18px}}
h3{{font-size:22px;font-weight:500;margin-bottom:10px;color:var(--cyan)}}
p{{margin:0 0 12px}}
a{{color:var(--cyan)}}
img{{max-width:100%;image-rendering:pixelated}}
.band{{padding-block:clamp(28px,4vw,56px);padding-left:max(5vw,16px);padding-right:max(5vw,16px)}}
.in{{max-width:1240px;margin-inline:auto}}
.deep{{background:var(--deep)}}
.blue{{background:#14245e}}
.hero{{display:grid;grid-template-columns:minmax(0,1.15fr) minmax(0,1fr);gap:clamp(20px,4vw,56px);align-items:end}}
.lead{{font-size:18px;max-width:34em;color:var(--ink)}}
.means{{list-style:none;padding:0;margin:18px 0 0;display:grid;gap:8px}}
.means li{{padding:10px 12px;background:var(--deep);border-left:0;border-radius:4px}}
.src{{color:var(--soft);font-size:14px;white-space:nowrap}}
.stage{{display:grid;grid-template-columns:auto minmax(0,1fr);gap:clamp(16px,3vw,36px);align-items:end;background:var(--stone);padding:clamp(16px,3vw,28px);border-radius:6px}}
.stage img{{height:min(432px,58vh);width:auto;display:block}}
.stage figure,.pics figure,.portal figure{{margin:0}}
figcaption{{font-size:14px;color:var(--soft);margin-top:8px}}
.stage svg{{width:100%;max-width:216px;height:auto;display:block}}
svg text{{font-family:"Nunito Sans",system-ui,sans-serif}}
nav{{display:flex;gap:18px;overflow-x:auto;padding:12px max(5vw,16px);background:#150a24;font-weight:700}}
nav a{{flex:none;text-decoration:none;padding:6px 0}}
@media(min-width:900px){{nav{{position:sticky;top:0;z-index:2}}}}
.rules{{list-style:none;padding:0;margin:0;display:grid;gap:10px}}
.rules li{{display:grid;grid-template-columns:5.2em minmax(0,1fr);gap:14px;align-items:start;padding:12px 14px;background:var(--bg);border-radius:4px}}
.tg{{font-family:"Pixelify Sans",monospace;font-size:17px;color:var(--cyan);white-space:nowrap;padding-top:2px}}
blockquote{{margin:0;font-size:17px}}
pre{{font:18px/1.25 ui-monospace,Menlo,Consolas,monospace;background:#120a1c;padding:12px 16px;margin:8px 0;border-radius:4px;display:inline-block;color:var(--ink)}}
pre,.scroll{{overflow-x:auto}}
code{{font:14px ui-monospace,Menlo,Consolas,monospace;overflow-wrap:anywhere}}
.two{{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:clamp(20px,4vw,48px)}}
.portal{{display:grid;grid-template-columns:minmax(0,300px) minmax(0,1fr);gap:clamp(20px,4vw,48px);align-items:start}}
.portal svg{{width:100%;height:auto;display:block}}
.key{{list-style:none;padding:0;margin:0 0 16px;display:grid;gap:8px}}
.key li{{display:grid;grid-template-columns:28px minmax(0,1fr);gap:12px;align-items:center}}
.key i{{width:28px;height:28px;display:block}}
.kc{{background:#2a1352;border:3px solid #b48be6}}.ko{{background:#120a1c;border:2px dashed #9a8fb0}}.kh{{background:rgba(143,232,255,.16);border:1.5px solid var(--cyan)}}
.km{{background:#2c54c8;border:3px solid #8fe8ff;border-radius:50%}}.ke{{background:#2f6b4a;border:2px solid #9fd6a8;border-radius:50%}}.kmid{{background:#05030a;border:1px solid #5a4a78}}
.route{{list-style:none;padding:0;margin:0;display:grid;grid-template-columns:repeat(5,minmax(0,1fr));gap:10px;counter-reset:s}}
.route li{{background:var(--bg);border-radius:4px;padding:14px;position:relative}}
.route b{{font-family:"Pixelify Sans",sans-serif;font-size:20px;display:block;margin-bottom:6px}}
.route .how{{display:block;color:var(--cyan);font-size:14px;font-weight:700;margin-bottom:8px}}
.route .how.guess{{color:var(--soft);font-weight:400;font-style:italic}}
.route small,.side small{{font-size:14px;color:var(--soft);display:block}}
.side{{margin-top:10px;background:var(--bg);border-radius:4px;padding:14px}}
.pics{{display:grid;grid-template-columns:minmax(0,2.2fr) minmax(0,1fr) minmax(0,1fr);gap:clamp(16px,3vw,32px);align-items:start}}
.pics img{{width:100%;display:block;background:var(--stone);border-radius:4px;padding:10px}}
.pal{{list-style:none;padding:0;margin:0;display:grid;grid-template-columns:repeat(7,minmax(0,1fr));gap:8px}}
.pal li{{display:grid;gap:4px;font-size:14px}}
.sw{{display:block;height:84px;border:1px solid rgba(255,255,255,.28);border-radius:4px}}
ul.plain{{padding-left:1.2em;margin:0;display:grid;gap:8px}}
.note{{background:#14245e;padding:14px 16px;border-radius:4px;margin-top:18px}}
.qs{{columns:2;column-gap:clamp(20px,4vw,48px)}}
.qg{{break-inside:avoid;margin-bottom:22px}}
.qg ol{{margin:0;padding-left:2em;display:grid;gap:10px}}
.qg li::marker{{font-family:"Pixelify Sans",sans-serif;color:var(--cyan)}}
.q{{margin:0 0 2px;font-weight:700}}
.d{{margin:0;color:var(--soft)}}
.d b{{color:var(--ink)}}
.d.none b{{color:#ffb3c7}}
.d.ans b{{color:#9fe8b0}}
li.answered{{border-left:3px solid #9fe8b0;padding-left:8px}}
li.assumed{{border-left:3px dashed #ffd27a;padding-left:8px}}li.assumed .d b{{color:#ffd27a}}
li.partly{{border-left-style:dashed}}
.sift{{background:#3a1230;border-block:3px solid #ffb3c7}}
.sift .src{{font-size:.9em;border-left:3px solid #ffb3c7;padding-left:10px}}
.sift .wait,.sift .dflt{{display:inline-block;font-size:.72em;font-weight:700;padding:2px 8px;border-radius:999px;vertical-align:middle}}
.sift .wait{{background:#ffb3c7;color:#3a1230}}.sift .dflt{{border:1.5px solid #ffb3c7;color:#ffd9e3}}
.sift .choices{{padding-left:1.4em}}.sift .choices li{{margin:.5em 0}}.sift a{{color:#ffd9e3}}
table{{border-collapse:collapse;width:100%;background:var(--bg);border-radius:4px}}
th,td{{text-align:left;padding:10px 12px;border-bottom:1px solid rgba(255,255,255,.14);vertical-align:top}}
th{{font-family:"Pixelify Sans",sans-serif;font-weight:500;color:var(--cyan)}}
td.zero{{color:#ffb3c7;font-weight:700;font-size:20px}}
td:nth-child(n+2),th:nth-child(n+2){{white-space:nowrap;font-variant-numeric:tabular-nums}}
.recipes{{display:grid;grid-template-columns:repeat(auto-fit,minmax(260px,1fr));gap:18px;margin-top:18px}}
.recipe{{margin:0}}
.rrow{{display:flex;align-items:center;gap:10px;flex-wrap:wrap}}
.rrow b{{font-size:22px}}
.tile{{box-sizing:border-box;width:64px;height:64px;display:inline-flex;align-items:center;justify-content:center;text-align:center;font-size:11px;font-weight:700;line-height:1.15;border:2px dashed;background:rgba(0,0,0,.35);image-rendering:pixelated;padding:3px}}
img.tile{{border:2px solid #8fe8ff;padding:4px}}
@media(max-width:900px){{.route{{grid-template-columns:repeat(2,minmax(0,1fr))}}.pal{{grid-template-columns:repeat(4,minmax(0,1fr))}}}}
@media(max-width:760px){{.hero,.two,.portal{{grid-template-columns:minmax(0,1fr)}}.qs{{columns:1}}.pics{{grid-template-columns:repeat(2,minmax(0,1fr))}}.pics figure:first-child{{grid-column:1/-1}}.portal svg{{max-width:260px}}}}
@media(max-width:600px){{.rules li{{grid-template-columns:minmax(0,1fr);gap:4px}}.stage img{{height:300px}}.route{{grid-template-columns:minmax(0,1fr)}}.pal{{grid-template-columns:repeat(2,minmax(0,1fr))}}.sw{{height:56px}}}}
</style></head><body>
<header class="band"><div class="in hero">
 <div>
  <h1>The Mock</h1>
  <p class="lead" style="margin-top:16px">Design notes for a Minecraft mod: what has been decided, what is still open, and what is built. Every rule is quoted from the Telegram message it came in.</p>
  <ul class="means">{means_html}</ul>
 </div>
 <div class="stage">
  <figure><img src="{uri('mockerman_front.png')}" width="128" height="432" alt="A tall thin blue figure with pale cyan eyes, drawn in large pixels"><figcaption>The Mockerman, front view</figcaption></figure>
  <figure>{portal_svg}<figcaption>The portal to the Mock, as read. C must be crying obsidian.</figcaption></figure>
 </div>
</div></header>
<nav aria-label="Sections"><a href="#rules">Rules</a><a href="#sift">The Sift</a><a href="#portal">Mock portal</a><a href="#endportal">End portal</a><a href="#route">Route</a><a href="#built">What is built</a><a href="#slice2">Slice 2</a><a href="#pictures">Pictures</a><a href="#palette">Palette</a><a href="#questions">Open questions</a></nav>

<section class="band deep" id="rules"><div class="in">
 <h2>Twenty-three messages set the rules</h2>
 <ol class="rules">{rules_html}</ol>
</div></section>

<section class="band sift" id="sift"><div class="in">
 <h2>The Sift is not in the game yet, so the portal works from the Overworld for now</h2>
 <div class="two">
  <div>
   <p>jes says the Sift is "a recent addition to unmodded minecraft" (tg 21781). This mod is built for Minecraft 26.3 (the game's own <code>version.json</code>: id 26.3, built 2026-09-15, data pack format 121), and nothing in that version is called the Sift.</p>
   <p>Searched on 2026-12-08, in the game jar that the build uses (<code>minecraft_26.3_client.jar</code>, 34,227 files), without regard to upper or lower case. The same search for "nether" is beside each count, to show the search works.</p>
   <p>The dimension types in 26.3 are <code>overworld</code>, <code>overworld_caves</code>, <code>the_nether</code> and <code>the_end</code>. Its 66 biomes and 51 structures were listed too, and none has a name like it.</p>
   <p class="src"><b>Our own evidence:</b> the search above and the table beside it, run against the game itself.</p>
  </div>
  <div class="scroll"><table>
   <thead><tr><th>Searched</th><th>"sift"</th><th>"nether"</th></tr></thead>
   <tbody>
    <tr><td>File names, all 34,227</td><td class="zero">0</td><td>451</td></tr>
    <tr><td>English names of everything (<code>assets/minecraft/lang/en_us.json</code>)</td><td class="zero">0</td><td>116 lines</td></tr>
    <tr><td>Contents of every data file (10,449 under <code>data/</code>)</td><td class="zero">0</td><td>262 files</td></tr>
    <tr><td>Text inside every compiled class (11,383)</td><td class="zero">0</td><td>183 classes</td></tr>
   </tbody>
  </table></div>
 </div>
 <div class="two" style="margin-top:22px">
  <div>
   <h3>Why: announced, not released</h3>
   <p class="src"><b>Second-hand:</b> looked up by boss-clod, not checked against the game.</p>
   <p>The fan wiki page <a href="https://minecraft.wiki/w/The_Sift">minecraft.wiki/w/The_Sift</a>, as edited on 2026-12-07, says the Sift is an upcoming dimension for the unmodded game, revealed with Minecraft Dungeons II and "scheduled to release in 2027", and that it "has not appeared in any development versions yet".</p>
   <p>It describes mostly salmon or orange land and a new mob called the blub. It gives no name the game's files would use and no way of getting there.</p>
   <p><b>So no version of the game can yet tell the mod that a player is in the Sift.</b></p>
  </div>
  <div>
   <h3>Until it exists: from the Overworld <span class="dflt">answered by jes</span></h3>
   <p>jes was asked what to do until the Sift exists, and answered (tg 21787): "since the Sift doesn't exist yet, we should be able to get to the Mock from the overworld".</p>
   <p><b>So for now the portal to the Mock works in the Overworld.</b></p>
   <p>Where it works is one constant in the code, <code>MockPortalRules.PORTAL_WORKS_IN</code>. When the Sift is released, changing that one line moves the portal to the Sift, as jes's rule says (tg 21748, 21782).</p>
  </div>
 </div>
</div></section>

<section class="band" id="portal"><div class="in">
 <h2>The portal to the Mock: confirmed by jes</h2>
 <p style="max-width:44em">This is the portal that leads to the Mock (tg 21748, 21749, 21774, 21775, 21777, 21779). By jes's rule it only works in the Sift (tg 21782). Until the Sift exists it works in the Overworld (tg 21787). The new End portal is a different thing, further down.</p>
 <div class="portal">
  <figure>{portal_svg}<figcaption>A frame 4 wide and 5 tall around an opening 2 wide and 3 tall, the size of a Nether portal: 8 blocks that must be crying obsidian and 6 that may be either.</figcaption></figure>
  <div>
   <ul class="key">
    <li><i class="kc"></i><span><b>C</b> must be crying obsidian (the 0s in the message)</span></li>
    <li><i class="ko"></i><span><b>o</b> may be obsidian or crying obsidian (the dots)</span></li>
    <li><i class="kh"></i><span>The opening you walk through (the spaces)</span></li>
   </ul>
   <p>The first reading took the typed diagram at its own size, 3 wide and 4 tall. That was too small: "it should be 5x6" (tg 21774). Drawn at 5 wide and 6 tall, he said "now it's too big by one in each direction" (tg 21777). So the frame is 4 wide and 5 tall, the size of a Nether portal, and the typed diagram gives the pattern, not the size. jes gave the pattern in words (tg 21775): the bottom row may be obsidian except its leftmost block, and the right wall may be obsidian except the block second from the bottom. This grid follows that rule at the corrected size: the whole left side and the top are crying obsidian except the top right corner, and the right side has one crying block, second from the bottom.</p>
   <p><b>Confirmed.</b> jes said "yes" to this grid (tg 21779). Settled by his yes: the frame is 4 wide and 5 tall, the top right corner may be obsidian, and the spaces are the opening you walk through.</p>
   <p>His yes covers the grid only. The portal is built, in slice 2, and tested in CI. Nobody has yet seen it in a game window. What lights it is assumed, not jes's rule (question 16): a Mocker pearl used on any block of the frame.</p>
  </div>
 </div>
</div></section>

<section class="band blue" id="endportal"><div class="in">
 <h2>The new End portal: Overworld to the End</h2>
 <p style="max-width:44em">A second portal, separate from the one to the Mock. It is made in the Overworld and leads to the End (tg 21761). The likely reading now, waiting for jes's yes: it is the stronghold's own portal, lying flat, so the diagram is the view from above.</p>
 <div class="portal">
  <figure>{end_svg}<figcaption>A ring 5 by 5 around a middle 3 by 3: 12 eyes of ender and 4 eyes of mocker.</figcaption></figure>
  <div>
   <ul class="key">
    <li><i class="km"></i><span><b>M</b> is an eye of mocker (the * in the message), at the 4 corners</span></li>
    <li><i class="ke"></i><span><b>e</b> is an eye of ender (the o in the message), 3 along each side</span></li>
    <li><i class="kmid"></i><span>The middle 3 by 3 (the spaces)</span></li>
   </ul>
   <p>The frames are the ones in the stronghold already in the game (tg 21825), used where they stand (tg 21828): "you shouldn't have to mine them - you should be able to use the eyes on the existing franes".</p>
   <p>"You place the eyes on other blocks on end portal frames" (tg 21808). Our reading, not jes's words, put to him and waiting for his yes: the new End portal is the stronghold's own portal, lying flat. The stronghold's portal is 12 frames around a square 5 by 5 with no frames at the corners, which matches the 12 "o" places of his drawing exactly. Eyes of Ender go into its 12 frames as usual. An eye of mocker is placed as a block at each of the 4 empty corners: those are the "other blocks". This replaces the earlier reading, that the ring was 16 frames.</p>
   <h3>What is uncertain</h3>
   <ul class="plain">
    <li>Whether the flat reading is right (questions 26 and 27), and what the 4 eyes of mocker change (question 36). Both have been put to jes.</li>
    <li>What happens when the ring is complete, and whether it only works in the Overworld.</li>
    <li>"The portal stands up" (tg 21771) was read as meaning this portal. It was probably about the portal to the Mock.</li>
   </ul>
   <p style="margin-top:12px;color:var(--soft)">See questions 26 to 31 and 33 to 36. The eye of mocker and its recipe are built. Nothing of the portal itself is built.</p>
  </div>
 </div>
 <h3 style="margin-top:26px">The eye of mocker is crafted like an eye of ender</h3>
 <div class="recipes">{recipe_html}</div>
</div></section>

<section class="band deep" id="route"><div class="in">
 <h2>The route runs from the Sift to the pearls</h2>
 <ol class="route">
  <li><b>The Sift</b><span class="how guess">Not released yet: the Overworld stands in</span><small>By jes's rule the only place a portal to the Mock can be made and works (tg 21748, 21782). It is part of the unmodded game (tg 21781) and not ours to design. Until it exists, you start from the Overworld (tg 21787).</small></li>
  <li><b>The portal</b><span class="how">Build it in the Overworld, for now</span><small>A crying obsidian frame in the shape above (tg 21749, 21779). That a Mocker pearl lights it is assumed.</small></li>
  <li><b>The Mock</b><span class="how">Step through</span><small>A new dimension that is mostly purple (tg 21745).</small></li>
  <li><b>The Mocker Dragon</b><span class="how guess">Assumed to live in the Mock</span><small>A boss to beat (tg 21747). Where it lives has not been said.</small></li>
  <li><b>Mocker pearls</b><span class="how">Beat the dragon</span><small>2 pearls, or 3 pearls 1 time in 10 (tg 21747).</small></li>
 </ol>
 <div class="side"><b>The other way to a pearl:</b> a Mockerman gives one 1 time in 10 (tg 21744, 21746). <small>Steps in italics are guesses or gaps, listed under open questions. The rest come from the messages.</small></div>
 <div class="side"><b>Not on this route:</b> the new End portal goes from the Overworld to the End (tg 21761). Its corners take an eye of mocker, which is made from a Mocker pearl and blaze powder (tg 21770).</div>
</div></section>

<section class="band" id="built"><div class="in">
 <h2>Built so far: the Mockerman, its spawn egg, the pearl and the eye of mocker</h2>
 <div class="two">
  <div><h3>From the rules</h3><ul class="plain">{li(BUILT)}</ul></div>
  <div><h3>Chosen without being told</h3><ul class="plain">{li(CHOSEN)}</ul><p style="margin-top:12px;color:var(--soft)">Each of these is an open question below, and changes if the answer does.</p></div>
 </div>
 <div class="two" style="margin-top:22px">
  <div><h3>Slices</h3><ol class="plain"><li><b>The Mockerman:</b> the mob, its spawn egg and the Mocker pearl.</li><li><b>The portal and the Mock dimension:</b> built. The portal works from the Overworld until the Sift exists. Natural spawning and looks are unverified.</li><li><b>The Mocker Dragon:</b> in progress. jes said go (tg 21826). It is being built on the defaults of questions 22 to 25. Nothing of it is built yet.</li><li><b>The new End portal:</b> after the dragon. The eye of mocker is built. Nothing of the portal itself is built. It waits for jes's yes to the flat reading, and for him to say go.</li></ol></div>
  <div class="note" style="margin-top:0"><b>Slice 1: tested in CI, not checked by a person.</b> When slice 1 was finished, 7 unit tests and 7 game tests passed in CI (run 47978704235). The game tests run on a real server, each beside the game's own version of the same thing: speed, no teleporting, staying put in water, arrows, the pearl's 1 in 10, the spawn egg, and the eye of mocker's recipe. In one run 600 Mockermen dropped 65 pearls. Each game test has also been seen to fail when its rule is broken on purpose: the six Mockerman tests with every rule broken, and the recipe test with a wrong recipe (run 47978204231). Nobody has yet looked at a Mockerman in a game window, so its looks are unverified. The front view on this page is a flat picture put together from the texture, not a screenshot from the game.</div>
 </div>
</div></section>

<section class="band deep" id="slice2"><div class="in">
 <h2>Slice 2 is built: the portal and the Mock</h2>
 <p class="note" style="max-width:52em"><b>Tested in CI, not checked by a person.</b> 27 unit tests and 13 game tests pass in CI (run 47982436292). <b>Five of the six new game tests have been seen to fail with their rule broken on purpose (run 47982636048). The sixth, that a correct frame lights, has not been seen to fail.</b></p>
 <div class="two" style="margin-top:22px">
  <div><h3>From jes</h3><ul class="plain">{s2_jes}</ul></div>
  <div><h3>Chosen without jes: assumed</h3><ul class="plain">{li(S2_ASSUMED)}</ul><p style="margin-top:12px;color:var(--soft)">Every one of these is assumed, and changes if jes says otherwise.</p></div>
 </div>
 <div class="two" style="margin-top:22px">
  <div><h3>Tested in CI, each with a control</h3><ul class="plain">{s2_tested}</ul></div>
  <div><h3>Not verified</h3><ul class="plain">{li(S2_NOT)}</ul></div>
 </div>
 <p style="max-width:44em;margin-top:18px;color:var(--soft)">The Mocker Dragon and the new End portal are not part of this slice.</p>
</div></section>

<section class="band blue" id="pictures"><div class="in">
 <h2>The textures are drawn from scratch</h2>
 <div class="pics">
  <figure><img src="{uri('mockerman_texture.png')}" width="1024" height="512" alt="The Mockerman's texture sheet: blue patches for the head, body and limbs, with two pale cyan eyes on the face"><figcaption>The Mockerman's texture, 64 by 32 pixels, laid out for the Enderman's body shape. The eyes are a separate glowing layer, shown here on top.</figcaption></figure>
  <figure><img src="{uri('mocker_pearl.png')}" width="256" height="256" alt="A round blue pearl with a white highlight"><figcaption>Mocker pearl, 16 by 16</figcaption></figure>
  <figure><img src="{uri('mockerman_spawn_egg.png')}" width="256" height="256" alt="A blue egg with pale cyan spots"><figcaption>Mockerman spawn egg, 16 by 16</figcaption></figure>
  <figure><img src="{uri('eye_of_mocker.png')}" width="256" height="256" alt="A round blue eye with a pale cyan iris and a dark slit pupil"><figcaption>Eye of mocker, 16 by 16</figcaption></figure>
  <figure><img src="{uri('mock_stone.png')}" width="256" height="256" alt="A square of purple stone with darker cracks and a few pale flecks"><figcaption>Mock Stone, the Mock's ground, 16 by 16. Built in slice 2. Not yet seen in a game window.</figcaption></figure>
  <figure><img src="{uri('mock_portal.png')}" width="256" height="256" alt="A square swirl of blue turning into purple"><figcaption>The lit portal's surface, 16 by 16 and see-through. Built in slice 2. Not yet seen in a game window.</figcaption></figure>
 </div>
</div></section>

<section class="band" id="palette"><div class="in">
 <h2>A purple palette for the Mock, as a proposal</h2>
 <p style="max-width:44em">The only rule is "mostly purple" (tg 21745). These seven purples are a suggestion to react to, not a decision. Slice 2 is built on them: the Mock Stone texture is drawn around the third, #4a2a78, the sky is the fourth, the fog the fifth and the clouds the seventh.</p>
 <ul class="pal">{pal_html}</ul>
</div></section>

<section class="band deep" id="questions"><div class="in">
 <h2>36 questions: 7 answered, 29 open</h2>
 <p style="max-width:44em">Each default is what is built or planned until an answer says otherwise. Two have no default. Question 16, what lights the portal, is an assumption that slice 2 is built on. Answered questions are marked in green with the message that settled them.</p>
 <div class="qs">{q_html}</div>
</div></section>
</body></html>
'''
out.write_text(page, encoding="utf-8")
print(out, len(page), "bytes")
