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
]
MEANS = [
 ("The Mock", "is the mod's name and also a dimension, \"mostly purple\".", "21742, 21745"),
 ("Mockermen", "are like Endermen, but blue. They never teleport. They move twice as fast as an Enderman.", "21742"),
 ("Mocker pearls", "are a new item. A Mockerman gives one 1 time in 10.", "21744, 21746"),
 ("The Mocker Dragon", "is a boss. Beating it gives 2 Mocker pearls, or 3 pearls 1 time in 10.", "21747"),
 ("The Sift", "is another place. A portal to the Mock can only be made there.", "21748"),
 ("The portal", "is a frame of crying obsidian in the shape of the diagram. The dots may be normal obsidian.", "21749"),
 ("A new End portal", "can be made in the Overworld: a ring 5 by 5 with eyes of ender along the sides and an eye of mocker at each corner.", "21761"),
]
BUILT = [
 "Blue, on the Enderman's body shape. The texture is drawn by a script in the repo (tools/make_textures.py), not taken from the game's files.",
 "Never teleports, whatever the cause: daylight, water, being hit, being stared at, arrows.",
 "Twice an Enderman's speed: 0.6 against 0.3 when calm, 0.9 against 0.45 when chasing.",
 "Drops a Mocker pearl 1 time in 10.",
 "A spawn egg, in the Spawn Eggs tab of the creative inventory. The pearl is in the Ingredients tab.",
]
CHOSEN = [
 "The pearl is a death drop, 1 in 10 whatever killed the Mockerman, and Looting doesn't change it.",
 "The pearl is only an item. It can't be thrown or used.",
 "Everything else is the Enderman's: 20 hearts, 3.5 hearts of damage, angry if you look at its face (a carved pumpkin on your head stops that), picks up and puts down blocks, hurt by water and rain, hates endermites, the Enderman's sounds.",
 "Arrows hurt it. An Enderman only escapes arrows by teleporting, and a Mockerman can't.",
 "It doesn't spawn on its own anywhere. It only comes from the spawn egg.",
 "No ender pearl drop.",
]
QUESTIONS = [
 ("The Mockerman", [
  ("When does a Mockerman \"give you\" a pearl?", "It drops one when it dies, 1 time in 10."),
  ("Does anything raise the chance, like Looting?", "No, always 1 in 10."),
  ("What does a Mocker pearl do?", "Nothing yet. It's an item you can hold. (Maybe it opens the portal?)"),
  ("Does it get angry when you look at it?", "Yes, like an Enderman."),
  ("Does it pick up blocks?", "Yes, like an Enderman."),
  ("Does water hurt it?", "Yes, like an Enderman. Since it can't teleport away, rain will kill one left outside."),
  ("Can arrows hurt it?", "Yes, because it can't dodge them."),
  ("Where does it spawn?", "Nowhere yet, spawn egg only. Planned: in the Mock."),
  ("Should it sound different from an Enderman?", "Same sounds."),
  ("What colour are its eyes?", "Glowing pale cyan."),
  ("Does it also drop ender pearls?", "No."),
 ]),
 ("The Sift", [
  ("What is the Sift: a dimension, a biome, a structure?", None),
  ("How do you get to the Sift?", None),
 ]),
 ("The portal", [
  ("Is the frame reading on this page right?", "3 wide, 4 tall, opening 1 wide and 2 tall."),
  ("Can the frame be mirrored, so the same shape facing the other way works?", "Yes, and it can face any of the four directions, standing upright."),
  ("What lights the portal?", "A Mocker pearl used on the frame."),
  ("Does a frame built outside the Sift do nothing at all?", "Nothing happens."),
  ("How do you get back from the Mock?", "A portal appears where you arrive, as with the Nether."),
 ]),
 ("The Mock", [
  ("What is the land like?", "Floating islands like the End, made of purple blocks, under a purple sky."),
  ("Do Mockermen spawn there?", "Yes, it's their home."),
  ("What else lives or grows there?", None),
 ]),
 ("The Mocker Dragon", [
  ("Is it in the Mock, and is there only one?", "One, in the middle of the Mock, like the Ender Dragon."),
  ("Does it come back, and do you get pearls every time?", "It can be summoned again, and pays out every time."),
  ("Is it an Ender Dragon recoloured, or its own shape?", "The Ender Dragon's shape, blue and purple."),
  ("Do the pearls drop on the ground or go to the player who won?", "They drop where it dies."),
 ]),
 ("The new End portal", [
  ("Does it stand upright or lie flat?", "Flat on the ground, like the game's own End portal."),
  ("Are the eyes placed as blocks, or put into frame blocks?", "Placed straight onto the ground as blocks. Frame blocks can't be got in survival. Using an eye of ender on the ground places it, and using it in the air still throws it."),
  ("Is an eye of mocker the same thing as a Mocker pearl?", "No. It is crafted from a Mocker pearl and blaze powder, the way an eye of ender is made from an ender pearl."),
  ("What happens when the ring is complete?", "The middle 3 by 3 fills with End portal, and it takes you to the End as usual."),
  ("Does it only work in the Overworld?", "Yes."),
 ]),
]
NO_DEFAULT = {12: "No default. This blocks the portal.", 13: "No default.", 21: "No default."}
PALETTE = [("#1c0f2e","Night ground"),("#2e1a4a","Deep shadow"),("#4a2a78","Mock stone"),("#6b3fa0","Mid purple"),
           ("#8e5cc9","Bright growth"),("#b48be6","Lilac haze"),("#dcc6f7","Mist")]
assert sum(len(q) for _, q in QUESTIONS) == 30

# The portal frame reading: C must be crying obsidian, o may be either, . is the opening.
GRID = ["CCo", "C.o", "C.C", "Coo"]
S, G = 64, 6
def cell(kind, x, y):
    if kind == "C":
        tears = "".join(f'<rect x="{x+dx}" y="{y+dy}" width="5" height="{h}" fill="#b48be6"/>' for dx, dy, h in ((12,10,14),(40,22,18),(24,38,12)))
        return f'<rect x="{x}" y="{y}" width="{S}" height="{S}" fill="#2a1352" stroke="#b48be6" stroke-width="3"/>{tears}<text x="{x+S-11}" y="{y+18}" text-anchor="middle" font-size="14" font-weight="700" fill="#f3eaff">C</text>'
    if kind == "o":
        return f'<rect x="{x}" y="{y}" width="{S}" height="{S}" fill="#120a1c" stroke="#9a8fb0" stroke-width="2" stroke-dasharray="6 5"/><text x="{x+S-11}" y="{y+18}" text-anchor="middle" font-size="14" font-weight="700" fill="#cfc4e0">o</text>'
    return f'<rect x="{x}" y="{y}" width="{S}" height="{S}" fill="#8fe8ff" fill-opacity=".16" stroke="#8fe8ff" stroke-width="1.5"/>'
cells = "".join(cell(k, G + c*(S+G), G + r*(S+G)) for r, row in enumerate(GRID) for c, k in enumerate(row))
W, H = G + 3*(S+G), G + 4*(S+G)
portal_svg = f'<svg viewBox="0 0 {W} {H}" role="img" aria-label="Portal frame, 3 blocks wide and 4 tall. Left column all crying obsidian. Top row: crying, crying, either. Second row: crying, opening, either. Third row: crying, opening, crying. Bottom row: crying, either, either.">{cells}<text x="{G+S+G+S/2}" y="{G+2*(S+G)+2}" text-anchor="middle" font-size="13" fill="#d9f6ff">opening</text></svg>'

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

rules_html = ""
for tid, text in RULES:
    if text is None:
        body = '<blockquote>the portal must be made of crying obsidian like so:</blockquote><div class="scroll"><pre aria-label="The portal diagram exactly as typed">00.\n0 .\n0 0\n0…</pre></div><blockquote>dots can be normal obsidian but the 0s must be crying obsidian</blockquote>'
    elif text == "END":
        body = '<blockquote>new portal to the End from the Overworld is this shape:</blockquote><div class="scroll"><pre aria-label="The End portal diagram exactly as typed">' + END_PRE + '</pre></div><blockquote>where o is eye of ender<br>and * is eye of mocker</blockquote>'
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
        else:
            rows += f'<li value="{n}"><p class="q">{e(q, quote=False)}</p><p class="d"><b>Default:</b> {e(d, quote=False)}</p></li>'
    q_html += f'<section class="qg"><h3>{group}</h3><ol>{rows}</ol></section>'
pal_html = "".join(f'<li><span class="sw" style="background:{h}"></span><code>{h}</code><span>{name}</span></li>' for h, name in PALETTE)
li = lambda items: "".join(f"<li>{e(i, quote=False)}</li>" for i in items)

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
<nav aria-label="Sections"><a href="#rules">Rules</a><a href="#portal">Mock portal</a><a href="#endportal">End portal</a><a href="#route">Route</a><a href="#built">What is built</a><a href="#pictures">Pictures</a><a href="#palette">Palette</a><a href="#questions">Open questions</a></nav>

<section class="band deep" id="rules"><div class="in">
 <h2>Nine messages set the rules</h2>
 <ol class="rules">{rules_html}</ol>
</div></section>

<section class="band" id="portal"><div class="in">
 <h2>The portal to the Mock: a reading, not yet a rule</h2>
 <p style="max-width:44em">This is the portal built in the Sift that leads to the Mock (tg 21748, 21749). The new End portal is a different thing, further down.</p>
 <div class="portal">
  <figure>{portal_svg}<figcaption>A frame 3 wide and 4 tall around an opening 1 wide and 2 tall: 6 blocks that must be crying obsidian and 4 that may be either.</figcaption></figure>
  <div>
   <ul class="key">
    <li><i class="kc"></i><span><b>C</b> must be crying obsidian (the 0s in the message)</span></li>
    <li><i class="ko"></i><span><b>o</b> may be obsidian or crying obsidian (the dots)</span></li>
    <li><i class="kh"></i><span>The opening you walk through (the spaces)</span></li>
   </ul>
   <p>The diagram's rows are not all the same width, so this is the best reading of it. The frame has been sent back for confirmation. Nothing in the mod checks for a portal until it is confirmed.</p>
   <h3>What is uncertain</h3>
   <ul class="plain">
    <li>The last row was typed as <code>0…</code>. The reading takes the <code>…</code> as two dots, giving a row of 3 like the others. If it stands for three dots, the bottom row is 4 wide and sticks out to one side.</li>
    <li>The spaces are read as the opening you walk through, not as "any block".</li>
   </ul>
  </div>
 </div>
</div></section>

<section class="band blue" id="endportal"><div class="in">
 <h2>The new End portal: Overworld to the End</h2>
 <p style="max-width:44em">A second portal, separate from the one to the Mock. It is made in the Overworld and leads to the End (tg 21761).</p>
 <div class="portal">
  <figure>{end_svg}<figcaption>A ring 5 by 5 around a middle 3 by 3: 12 eyes of ender and 4 eyes of mocker.</figcaption></figure>
  <div>
   <ul class="key">
    <li><i class="km"></i><span><b>M</b> is an eye of mocker (the * in the message), at the 4 corners</span></li>
    <li><i class="ke"></i><span><b>e</b> is an eye of ender (the o in the message), 3 along each side</span></li>
    <li><i class="kmid"></i><span>The middle 3 by 3 (the spaces)</span></li>
   </ul>
   <p>This diagram is regular, so the shape is not in doubt. The game's own End portal is the same ring without the corners.</p>
   <h3>What is uncertain</h3>
   <ul class="plain">
    <li>Whether it lies flat or stands upright.</li>
    <li>What an eye is when it is placed: a block of its own, or an eye put into a frame block.</li>
    <li>Whether an eye of mocker is the same thing as a Mocker pearl, or something made from one.</li>
   </ul>
   <p style="margin-top:12px;color:var(--soft)">These are open questions 26 to 30. Nothing of this portal is built.</p>
  </div>
 </div>
</div></section>

<section class="band deep" id="route"><div class="in">
 <h2>The route runs from the Sift to the pearls</h2>
 <ol class="route">
  <li><b>The Sift</b><span class="how guess">How you get here is not known</span><small>The only place a portal to the Mock can be made (tg 21748). What the Sift is has not been said.</small></li>
  <li><b>The portal</b><span class="how">Build it in the Sift</span><small>A crying obsidian frame in the shape above (tg 21749). What lights it is an open question.</small></li>
  <li><b>The Mock</b><span class="how">Step through</span><small>A new dimension that is mostly purple (tg 21745).</small></li>
  <li><b>The Mocker Dragon</b><span class="how guess">Assumed to live in the Mock</span><small>A boss to beat (tg 21747). Where it lives has not been said.</small></li>
  <li><b>Mocker pearls</b><span class="how">Beat the dragon</span><small>2 pearls, or 3 pearls 1 time in 10 (tg 21747).</small></li>
 </ol>
 <div class="side"><b>The other way to a pearl:</b> a Mockerman gives one 1 time in 10 (tg 21744, 21746). <small>Steps in italics are guesses or gaps, listed under open questions. The rest come from the messages.</small></div>
 <div class="side"><b>Not on this route:</b> the new End portal goes from the Overworld to the End (tg 21761). Its corners take an eye of mocker. <small>Whether an eye of mocker is a Mocker pearl or is made from one is open question 28.</small></div>
</div></section>

<section class="band" id="built"><div class="in">
 <h2>Slice 1 is the Mockerman, its spawn egg and the pearl</h2>
 <div class="two">
  <div><h3>From the rules</h3><ul class="plain">{li(BUILT)}</ul></div>
  <div><h3>Chosen without being told</h3><ul class="plain">{li(CHOSEN)}</ul><p style="margin-top:12px;color:var(--soft)">Each of these is an open question below, and changes if the answer does.</p></div>
 </div>
 <div class="two" style="margin-top:22px">
  <div><h3>Slices</h3><ol class="plain"><li><b>The Mockerman:</b> the mob, its spawn egg and the Mocker pearl.</li><li><b>The Sift, the portal and the Mock dimension:</b> waits on answers.</li><li><b>The Mocker Dragon:</b> after the dimension.</li><li><b>The new End portal:</b> needs the eye of mocker, and answers on how eyes are placed.</li></ol></div>
  <div class="note" style="margin-top:0"><b>Compiled and tested, not checked by a person.</b> Slice 1 builds in CI, where 6 unit tests and 6 game tests on a real server pass. The game tests cover the rules, each beside a real Enderman: speed, no teleporting, staying put in water, arrows, the pearl's 1 in 10, and the spawn egg. In one run 600 Mockermen dropped 65 pearls. Nobody has yet looked at a Mockerman in a game window, so its looks are unverified. The front view on this page is a flat picture put together from the texture, not a screenshot from the game.</div>
 </div>
</div></section>

<section class="band blue" id="pictures"><div class="in">
 <h2>The textures are drawn from scratch</h2>
 <div class="pics">
  <figure><img src="{uri('mockerman_texture.png')}" width="1024" height="512" alt="The Mockerman's texture sheet: blue patches for the head, body and limbs, with two pale cyan eyes on the face"><figcaption>The Mockerman's texture, 64 by 32 pixels, laid out for the Enderman's body shape. The eyes are a separate glowing layer, shown here on top.</figcaption></figure>
  <figure><img src="{uri('mocker_pearl.png')}" width="256" height="256" alt="A round blue pearl with a white highlight"><figcaption>Mocker pearl, 16 by 16</figcaption></figure>
  <figure><img src="{uri('mockerman_spawn_egg.png')}" width="256" height="256" alt="A blue egg with pale cyan spots"><figcaption>Mockerman spawn egg, 16 by 16</figcaption></figure>
 </div>
</div></section>

<section class="band" id="palette"><div class="in">
 <h2>A purple palette for the Mock, as a proposal</h2>
 <p style="max-width:44em">The only rule is "mostly purple" (tg 21745). These seven purples are a suggestion to react to, not a decision. Nothing in the mod uses them yet.</p>
 <ul class="pal">{pal_html}</ul>
</div></section>

<section class="band deep" id="questions"><div class="in">
 <h2>30 questions are open</h2>
 <p style="max-width:44em">Each default is what is built or planned until an answer says otherwise. Three have no default.</p>
 <div class="qs">{q_html}</div>
</div></section>
</body></html>
'''
out.write_text(page, encoding="utf-8")
print(out, len(page), "bytes")
