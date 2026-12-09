# The Mock: design notes

A running record of what jes has decided about this mod, what is still open, and what is built.
Every rule is quoted exactly as jes wrote it, with the id of the Telegram message it came from.

The same notes, with diagrams and pictures, are a page at https://claude.ai/artifact/9TjqkXcG5fZ2ypS8R8FacH
(private to jes). `tools/make_design_page.py` builds it. Keep the two in step.

## Rules from jes

| Id | Rule, in jes's words |
|----|----------------------|
| tg 21742 | "minecraft mods: we want to start a new mod called "The Mock". things we know: Mockermen are like Endermen, but they're blue, they don't teleport, and move twice as fast as an Enderman." |
| tg 21744 | "there's a one in ten chance that a Mockerman gives you an eye" |
| tg 21745 | ""the Mock" is a new dimension that is mostly purple" |
| tg 21746 | "they're called Mocker pearls, not Mocker eyes" |
| tg 21747 | "if you beat the Mocker Dragon you get two pearls, or a 10% chance to get three" |
| tg 21748 | "you have to be in the Sift to make a portal to the Mock" |
| tg 21749 | "the portal must be made of crying obsidian like so:" (diagram below) "dots can be normal obsidian but the 0s must be crying obsidian" |
| tg 21750 | "I want a claude artifact with decisions and diagrams and images about this mod" |
| tg 21761 | "new portal to the End from the Overworld is this shape:" (diagram below) "where o is eye of ender and * is eye of mocker" |

The portal diagram from tg 21749, exactly as typed:

```
00.
0 .
0 0
0…
```
| tg 21770 | "you craft an eye of mocker the same way you craft an eye of ender but with a mocker pearl not an ender pearl" |
| tg 21771 | "and the portal stands up like a normal portal" |
| tg 21774 | "the mock portal is too small, it should be 5x6" |
| tg 21775 | "the rule for the mock portal is that the whole bottom row is allowed to be obsidian except the leftmost. the right wall can be all obsidian except the second from the bottom" |
| tg 21777 | "correction. now it's too big by one in each direction" |
| tg 21779 | "yes" (to the Mock portal grid below, sent to him as 4 wide, 5 tall, opening 2 by 3) |
| tg 21781 | ""the Sift" is a recent addition to unmodded minecraft" |
| tg 21782 | "Mocker portal should only work in the Sift" |
| tg 21787 | "since the Sift doesn't exist yet, we should be able to get to the Mock from the overworld" |
| tg 21808 | "you place the eyes on other blocks on end portal frames" |
| tg 21823 | "they're in the cave structure" |
| tg 21825 | "the existing stronghold" |
| tg 21826 | "and yes to mocker dragon" |
| tg 21828 | "you shouldn't have to mine them - you should be able to use the eyes on the existing franes" (his spelling; franes means frames) |
| tg 21832 | "the corners are purple frames that hold eyes of mocker. this changes the way strongholds are generated" |
| tg 21833 | "correct: you must go through the Mock to reach the End" |
| tg 21834 | "there should be two new crafting recipes: 1. obsidian slabs 2. crying obsidian from 3 obsidian slabs on top of each other" |
| tg 21838 | "the eye of mocker is displayed with a weird aspect ratio in the artifact" (about the page, not the mod; fixed, see below) |
| tg 21852 | "in creative mode should we be able to make a portal and activate it with a flint and steel" (a question from jes; boss-clod asked back whether flint and steel should light it in place of the pearl or as well) |
| tg 21855 | "yes we should allow flint and steel as well" |
| tg 21860 | "minecraft: we should add mockerite versions of netherite weapons" (not built; questions 45 to 48 are with jes first) |
| tg 22092 | "okay. we want to make an animated version and we want it tile better so it looks like one big pattern" (about the lit portal's surface; built, see "The portal's surface") |
| tg 22096 | "also we want horizontal portals to work! (thanks for your help it's amazing, I have a well-entertained 8 year old)" (built, see "Portals lying flat") |

The End portal diagram from tg 21761, exactly as typed:

```
*ooo*
o   o
o   o
o   o
*ooo*
```

## What each rule means for the mod

- **The Mock** is the mod's name and also a dimension, "mostly purple" (21742, 21745).
- **Mockermen** are like Endermen, but blue. They never teleport. They move twice as fast as an Enderman (21742).
- **Mocker pearls** are a new item. A Mockerman gives one 1 time in 10 (21744, 21746).
- **The Mocker Dragon** is a boss. Beating it gives 2 Mocker pearls, or 3 pearls 1 time in 10 (21747).
- **The Sift** is another place. A portal to the Mock can only be made there, and only works there (21748, 21782). jes says it is part of the unmodded game (21781). It is not in the version this mod is built for: see below.
- **Until the Sift exists**, you get to the Mock from the Overworld (21787).
- **The portal** is a frame of crying obsidian in the shape of the diagram. The dots may be normal obsidian (21749).
- **A new End portal** in the Overworld: a ring 5 by 5 with eyes of ender along the sides and an **eye of mocker** at each corner (21761). It is the stronghold's own portal with 4 new corner frames (21825, 21832).
- **An eye of mocker** is its own item, crafted from a Mocker pearl and blaze powder in any arrangement, as an eye of ender is from an ender pearl (21770).
- **"The portal stands up like a normal portal"** (21771). This came straight after the End portal rules, so it was first read as being about the new End portal. It is about the portal to the Mock, which stands upright. The End portal is the stronghold's, which lies flat.
- **"You place the eyes on other blocks on end portal frames"** (21808), and **"the corners are purple frames that hold eyes of mocker. this changes the way strongholds are generated"** (21832). The new End portal is the stronghold's own portal, lying flat. Its 12 frames take Eyes of Ender as always. The mod adds a new block, a purple frame that holds an eye of mocker, and strongholds are generated with one at each of the 4 corners. That makes a ring of 16 frames.
- **"You must go through the Mock to reach the End"** (21833). All 16 eyes are needed to open the portal. 12 Eyes of Ender alone no longer open it. Confirmed by jes.
- **Obsidian slabs** (21834): two new crafting recipes, "obsidian slabs" and "crying obsidian from 3 obsidian slabs on top of each other". Assumed to belong to this mod. See "Obsidian slabs" below.
- **The frames are "in the cave structure"** (21823), which is **"the existing stronghold"** (21825). You don't mine them: "you should be able to use the eyes on the existing franes" (21828). This answers question 33.
- **Yes to the Mocker Dragon** (21826): slice 3 has jes's go.

## The portal frame: confirmed by jes

The size took three steps. The first reading took the diagram at its own size, 3 wide and 4 tall.
jes said that was too small: "it should be 5x6" (21774). Drawn at 5 wide and 6 tall, he said "now
it's too big by one in each direction" (21777). So the frame is 4 wide and 5 tall, the size of a
Nether portal. The diagram shows the pattern, not the size.

jes gave the pattern in words (21775): the bottom row may be obsidian except its leftmost block,
and the right wall may be obsidian except the block second from the bottom. The grid below
follows that rule at the corrected size, and jes said "yes" to it (21779). His yes covers the
grid only. The portal is built, in slice 2. What lights it is still an assumption.

`C` must be crying obsidian. `o` may be obsidian or crying obsidian. `·` is the opening.

```
C C C o
C · · o
C · · o
C · · C
C o o o
```

That is a frame 4 wide and 5 tall around an opening 2 wide and 3 tall: 8 blocks that must be
crying obsidian and 6 that may be either. As in the diagram, the whole left side and the top are
crying obsidian except the top right corner, and the right side has one crying block, second from
the bottom.

Settled by his yes: the frame is 4 wide and 5 tall, the top right corner may be obsidian, and the
spaces are the opening you walk through.

## The Sift: not in Minecraft 26.3

jes says the Sift is "a recent addition to unmodded minecraft" (21781). This mod is built for
Minecraft 26.3 (the game's own `version.json`: id 26.3, built 2026-09-15, data pack format 121),
and nothing in that version is called the Sift. Searched on 2026-12-08, in the game jar that the
build uses (`minecraft_26.3_client.jar`, 34,227 files), without regard to upper or lower case:

| Searched | Matches for "sift" | The same search for "nether", to show it works |
|----------|--------------------|-----------------------------------------------|
| File names, all 34,227 | 0 | 451 |
| English names of everything (`assets/minecraft/lang/en_us.json`) | 0 | 116 lines |
| Contents of every data file (10,449 under `data/`) | 0 | 262 files |
| Text inside every compiled class (11,383) | 0 | 183 classes |

The dimension types in 26.3 are `overworld`, `overworld_caves`, `the_nether` and `the_end`. Its 66
biomes and 51 structures were listed too, and none has a name like it.

Why: the Sift has been announced but not released. This part was looked up by boss-clod, not
checked against the game. The fan wiki page https://minecraft.wiki/w/The_Sift, as edited on
2026-12-07, says it is an upcoming dimension for the unmodded game, revealed with Minecraft
Dungeons II and "scheduled to release in 2027", and that it "has not appeared in any development
versions yet". It describes mostly salmon or orange land and a new mob called the blub. It gives
no name the game's files would use and no way of getting there.

So no version of the game can yet tell the mod that a player is in the Sift. jes was asked what to
do until it exists, and answered (21787): "since the Sift doesn't exist yet, we should be able to
get to the Mock from the overworld".

So for now the portal to the Mock works in the Overworld. Where it works is one constant in the
code, `MockPortalRules.PORTAL_WORKS_IN`. When the Sift is released, changing that one line moves
the portal to the Sift, as jes's rule says (21748, 21782).

## The new End portal: settled by jes

This diagram is regular, so the shape is not in doubt: a ring 5 by 5 around a middle 3 by 3.
`M` is an eye of mocker, `e` is an eye of ender, `·` is the middle.

```
M e e e M
e · · · e
e · · · e
e · · · e
M e e e M
```

That is 12 eyes of ender and 4 eyes of mocker. The stronghold's portal in the game is the same
ring without the corners, lying flat: 12 frames, which match the 12 `e` places exactly. The frames
are the stronghold's own (21825), used where they stand (21828).

Settled by jes (21808, 21825, 21828, 21832, 21833): the new End portal is the stronghold's
portal, lying flat, so the diagram is the view from above. Eyes of Ender go in its 12 frames as
always. The mod adds a new block, a purple frame that holds an eye of mocker. Strongholds are
generated with one purple frame at each of the 4 corners, which makes a ring of 16. All 16 eyes
are needed to open the portal: "you must go through the Mock to reach the End" (21833).

This is built, in slice 4 and in version 0.2.0 of the mod. See "Slice 4 as built" below.

**In a world whose stronghold was generated before version 0.2.0, the End can no longer be
reached.** Such a stronghold has no purple frames, and all 16 eyes are needed. This is question
43, and it is waiting for jes.

## Slices

1. **The Mockerman** (built, see below): the mob, its spawn egg, and the Mocker pearl.
2. **The portal and the Mock dimension** (built, see below): the portal works from the Overworld until the Sift exists. Natural spawning and looks are unverified.
3. **The Mocker Dragon** (built, see below), on the defaults of questions 22 to 25. Nobody has seen it in a game window.
4. **The new End portal** (built, see below): purple frames at the corners of the stronghold's portal, and all 16 eyes needed. Nobody has seen it in a game window. Old strongholds are question 43.

Also built, between slices 3 and 4: **obsidian slabs**, the slab and its two recipes (21834).

All of these are built. Nothing further is planned until jes says. The mod's version is now 0.2.0.
Release 0.1.0 does not contain the new End portal.

## Slice 1 as built

From jes:

- Blue, on the Enderman's body shape. The texture is drawn by `tools/make_textures.py`, not taken from the game's files.
- Never teleports, whatever the cause: daylight, water, being hit, being stared at, arrows.
- Twice an Enderman's speed: 0.6 against 0.3 when calm, 0.9 against 0.45 when chasing.
- Drops a Mocker pearl 1 time in 10.
- A spawn egg, in the Spawn Eggs tab of the creative inventory. The pearl is in the Ingredients tab.
- The eye of mocker and its recipe: a Mocker pearl and blaze powder, anywhere in the grid, make one eye.

Chosen without jes, each one an open question below:

- The pearl is a death drop, 1 in 10 whatever killed the Mockerman, and Looting doesn't change it.
- The pearl can't be thrown. Since slice 2 it lights the portal to the Mock. Since slice 4 the eye of mocker goes into the purple frames of the End portal.
- Everything else is the Enderman's: 20 hearts, 3.5 hearts of damage, angry if you look at its face
  (a carved pumpkin on your head stops that), picks up and puts down blocks, hurt by water and rain,
  hates endermites, the Enderman's sounds.
- Arrows hurt it. An Enderman only escapes arrows by teleporting, and a Mockerman can't.
- It didn't spawn on its own anywhere in slice 1. Since slice 2 the Mock asks for Mockermen.
- No ender pearl drop.

## Slice 2 as built

27 unit tests and 13 game tests pass in CI (run 47982436292). Five of the six new game tests have been seen to fail with their rule broken on purpose (run 47982636048). The sixth, that a correct frame lights, has not been seen to fail.

From jes:

- The frame is 4 wide and 5 tall, with crying obsidian where jes drew it: 8 blocks that must be crying obsidian and 6 that may be either (21749, 21775, 21777, 21779).
- The portal works from the Overworld until the Sift exists (21787). Where it works is one line, `MockPortalRules.PORTAL_WORKS_IN`.
- It works nowhere else (21782), except in the Mock itself, so that there is a way home.
- The Mock is mostly purple (21745).

Chosen without jes. Every one of these is ASSUMED, and changes if jes says otherwise:

- Using a Mocker pearl on any block of a finished frame lights it, and the pearl is used up (question 16). A pearl used on a frame that doesn't light is kept.
- The frame may face any of the four ways, and its mirror image works too (question 15).
- The opening must be empty for the frame to light. Breaking a frame block next to the portal puts the whole portal out, as with a Nether portal.
- A player stands in the portal for 4 seconds before going, as in a Nether portal. In creative mode there is no wait. After arriving you can't go straight back in.
- You arrive at the same x and z you left from. If a Mock portal stands within 8 blocks to each side, at any height, you come out of that one. If not, a new lit frame is built on a floor 6 blocks by 5: Mock Stone in the Mock, obsidian in the Overworld. It stands on the ground if there is any, and otherwise at the height you left from (question 18).
- The Mock is floating islands of one new block, Mock Stone, with no water, plants or structures. Mock Stone drops itself and needs a pickaxe. The sky, fog and clouds are purple, and day and night pass as in the Overworld. Mockermen are the only mob that spawns there (questions 19 to 21).
- Mock Stone is in the Natural Blocks tab of the creative inventory.

Tested in CI on a real server, each with a control:

- A correct frame lights and uses up the pearl. Three frames are tried: one with plain obsidian wherever it is allowed, one all crying obsidian facing the other way, and one turned a quarter turn. Each fills with 6 portal blocks. Control: nothing was lit before the pearl was used, and a pearl used on a frame already lit, or on stone, is kept.
- Plain obsidian where crying is required doesn't light. Each of the 8 places is tried in turn. A frame with a stone in its opening doesn't light either, nor one with a block missing. Control: the same frame put right does light.
- The portal goes out when a frame block is broken. Control: it was lit, with 6 portal blocks, before the block was broken.
- The same frame in the Nether doesn't light. Control: the frame built there is checked to be a correct one, and the same frame lights in the Overworld.
- The Mock's land near its middle is Mock Stone and air and nothing else, with more air than stone. Its biome asks for Mockermen and no other monster. Control: the Overworld's biome at the test site doesn't ask for Mockermen.
- A pig makes the round trip through the portal. It arrives in the Mock at the same x and z, inside a portal of 6 blocks built for it on a floor of Mock Stone. Sent through that one, it comes back out of the portal it first went into.

NOT verified:

- Nobody has looked at any of this in a game window. How Mock Stone looks, the portal's swirl and whether you can see through it, and the purple sky are all unverified.
- The test server has natural spawning switched off, so no Mockerman has been seen to spawn on its own in the Mock. The test reads what the biome asks for.
- The test server makes its world from a fixed list of dimensions, so the Mock is added to it by a test-only file (in `src/gametest`, not in the jar). A unit test keeps that file's copy of the Mock identical to the real one. A normal new world getting the Mock has not been run.
- No real player has walked through. A pig stands in, so the 4 second wait and the wait before going back are untested.
- Not tried on a world that existed before the mod was added.

The Mocker Dragon and the new End portal are not part of this slice.

## Slice 3 as built: the Mocker Dragon

33 unit tests and 16 game tests pass in CI (run 47992122289).

From jes:

- Beating the Mocker Dragon gives 2 Mocker pearls, or 3 pearls 1 time in 10 (21747).
- jes said go on the dragon (21826).

Chosen without jes. Every one of these is ASSUMED, and changes if jes says otherwise:

- It is an Ender Dragon in every way but its colours and what it leaves: the same shape, 200 health, flying, attacks, and the same 200 ticks of dying (question 24).
- There is one dragon, over the middle of the Mock (x 0, z 0). It appears 40 blocks over the ground when someone first comes near. If the middle has no land, a round floor of Mock Stone 17 blocks across is built there at height 96 (question 22).
- The pearls drop where the dragon finishes dying. If there is nothing but air beneath, the pearls hang in the air there and don't fall out of the world (question 25).
- After it is beaten no other dragon comes by itself. Using a Mocker pearl on Mock Stone within 8 blocks of the middle calls it back, and uses up the pearl. It pays out every time. A pearl used while the dragon lives, or farther from the middle, does nothing and is kept (question 23).
- The /kill command removes the dragon with no pearls, and counts as the fight ended.
- Dragons can't break Mock Stone or the portal to the Mock.
- Its skin is its own picture, 256 by 256, drawn by the script: blue hide, purple wings and belly, pale spines, glowing eyes.

Found and fixed on the way. In this version of the game a block only counts as land, for the game's record of how high the ground is, if it is listed in a tag. Mock Stone wasn't listed, so the game thought the Mock had no ground: the record said -64 where the land topped out at 188. A dragon steers by that record, so it would have flown to the bottom of the world to land and to die. Fixed by adding Mock Stone to the tag, and a test now checks that the record agrees with the blocks. This also affected slice 2: a portal built on arrival now finds the ground by reading the blocks themselves.

Tested in CI on a real server, each with a control:

- 300 dragons die over a floor. Every one leaves 2 pearls, and between 27 and 35 of them left a third in the runs so far (the test accepts 10 to 55; one in ten would be 30). Control: no pearls lie there before, none drop before a dragon has finished dying, and the pearls fall to the floor.
- A dragon dies with nothing under it. It leaves one pile of 2 or 3 pearls hanging at the height it died. Control: over a floor, in the test above, the pearls fall.
- The Mock's own dragon. None is there before the middle of the Mock wakes. Then exactly one appears over it. A pearl used in the middle while it lives is kept. A player's blow to the head puts it in its dying phase with health left, and it pays nothing until it has finished dying. Then it leaves 2 or 3 pearls, and 5 seconds later no second dragon has come. A pearl used 17 blocks from the middle doesn't call it. A pearl used in the middle does, and is used up. A second pearl is kept. Exactly one new dragon comes. Removed with /kill, it leaves no pearls and the fight is over.
- The game's record of heights agrees with the blocks in the middle of the Mock, and the game counts Mock Stone as land and as a block dragons can't break. Control: it doesn't count the portal's surface as land, and dragons can break plain stone.

Seen to fail (run 47991571858, on a throwaway branch since deleted): with three rules broken on purpose, "always 2 pearls", "the dragon returns uncalled" and "there is always ground below", all three in-game tests and two unit tests failed. The check on the record of heights has not itself been seen to fail as a test, but the same lookup was logged returning -64 before the fix.

NOT verified:

- Nobody has seen the dragon in a game window: its skin, where its eyes sit, or whether it draws at all.
- It has no boss bar and no music.
- As it dies it does not dissolve or throw rays of light as the Ender Dragon does. It just vanishes.
- No real fight has been played. The test stands the dragon still for its death, where a real one flies to the middle first.
- Its flying over floating islands has never been watched. It steers by the height of the land.
- Where the fight has got to is saved with the world, but saving and loading again has not been tested.

## The portal's surface: moving, and one big pattern

jes (22092): "okay. we want to make an animated version and we want it tile better so it looks like one big pattern".

Built: the lit surface is now one picture 2 blocks wide and 3 tall, the size of the opening, and each of the six portal blocks shows its own piece of it. It moves: 32 frames, 2 game ticks each, 3.2 seconds for one round, blended between frames, in the same blues and purples. It has no middle and no seams, and the last frame runs into the first. A block's piece comes from where it stands in the world, so two portals side by side would also fit together. Tests check that there are no seams, that the film loops, and that a lit portal's six blocks show six different pieces. A portal lit with an older version shows the same piece on every block until it is lit again. Seen only as pictures drawn by the same script, not in a game window.

How it is done: the block has two more settings, column (0 or 1) and row (0 to 2), that change nothing but the look. There are six pictures, `mock_portal_<column>_<row>.png`, each 16 by 512 with a `.mcmeta` file beside it, all drawn by `tools/make_textures.py`. Chosen without jes: the speed, the size of the pattern (the opening's own size), and the look of the bands and glints.

## Portals lying flat

jes (22096): "also we want horizontal portals to work!"

Built: the same frame, with crying obsidian in the same places, may lie flat. It lights the same two ways, with a Mocker pearl or flint and steel. Chosen without jes: lying flat, the top of the drawing may point any of the four ways along the ground, and the mirror image is allowed too, since a flat frame can be looked at from above or below. So "the bottom row" and "the right wall" are whichever sides they are in the drawing as it lies. The surface lies flat in the middle of the block and is still one big moving pattern, whichever way the long side runs. Going through a flat portal builds a flat one on the other side, level with the ground, with ground under it; coming back brings you out of the one you went into. A flat portal goes out when its frame is broken, and not when a block is put over it. Tested in the game (CI run 48212972425: 42 unit tests, 22 in-game tests): flat frames laid two different ways light, one with a pearl and one with flint and steel; a flat frame with one wrong block doesn't; a pig goes through a flat portal to the Mock and back. With flat frames not looked for, on purpose, both new in-game tests failed (run 48213216487). Not seen in a game window. Not tried: a flat portal built in the air. A player who is not in creative mode has to stay in a portal for 4 seconds, so one who falls through a flat portal with nothing under it will not be taken anywhere.

How it is done: the portal block's "axis" setting can now be y, for flat, and a new look-only setting, "turned", says whether the long side of a flat opening runs east to west. Six more pictures, `mock_portal_turned_<column>_<row>.png`, are the first six flipped corner to corner.

## Obsidian slabs: built

jes (21834): "there should be two new crafting recipes: 1. obsidian slabs 2. crying obsidian from
3 obsidian slabs on top of each other". Everything below is ASSUMED: it is boss-clod's reading and
ours, and that the recipes belong to this mod is assumed too.

- A new block, the obsidian slab. The unmodded game has none.
- Recipe 1: 3 obsidian in a row make 6 obsidian slabs, as every other slab is made.
- Recipe 2: 3 obsidian slabs one above another, in one column of the grid, make 1 crying obsidian.
- The slab is as hard and as blast-proof as obsidian.
- The sums: 3 slabs are 1.5 obsidian, so each crying obsidian costs 1.5 obsidian. The 8 crying obsidian of the portal to the Mock cost 12 obsidian.
- Built and tested (CI run 47992753704: 34 unit tests, 17 in-game tests). The in-game test crafts both recipes, and checks that 2 obsidian, 3 obsidian in a column, 2 slabs, 3 slabs in a row and stone slabs make nothing of ours, with the game's own stone slab recipe as the control. It also checks the slab is as hard and blast-proof as obsidian, needs a diamond pickaxe, is dragon-proof and counts as land. With both recipes broken on purpose the test failed (run 47992963029).
- The slab is in the creative Building Blocks tab and uses the game's own obsidian picture. A double slab drops 2.
- Not verified: nobody has seen the slab in a game window. Whether an obsidian slab may stand in for obsidian in a portal frame was not asked; it may not.

## Slice 4 as built: the new End portal

39 unit tests and 19 game tests pass in CI (run 47994474181). This is in version 0.2.0 of the mod. Release 0.1.0 does not contain it.

**What this does to worlds from before.** A stronghold whose portal room was generated before version 0.2.0 was added has no purple frames. All 16 eyes are needed, so in such a world the End can no longer be reached at all, unless a player in creative mode places purple frames. This includes worlds made with release 0.1.0, if a stronghold's portal room was already generated there. A portal room that is generated after 0.2.0 is added gets its purple frames, in an old world too. ASSUMED, not from jes: this is accepted, and the new End portal is for new worlds only. Two other ways are offered to jes in question 43: a crafting recipe for purple frames, or purple frames that appear at the corners when a player first uses an eye on an old ring.

From jes:

- The ring is jes's drawing: Eyes of Ender along the sides and an eye of mocker at each corner (21761).
- It is the stronghold's own portal. The eyes are used on the frames where they stand, and nothing is mined (21808, 21825, 21828).
- "The corners are purple frames that hold eyes of mocker. this changes the way strongholds are generated" (21832). Built as a new block, the Mocker Portal Frame, which is purple. Every stronghold portal room the game builds from now on gets one at each of the 4 corners of its ring of 12.
- "Correct: you must go through the Mock to reach the End" (21833). The End portal opens only when all 16 eyes are in: 12 Eyes of Ender and 4 eyes of mocker. The last eye may be either kind.

How it is built:

- The Mocker Portal Frame is the game's End portal frame in every way but its colour and the eye it takes. It faces a way, holds an eye or not, can't be broken and gives no drop. Its item is creative-only, in the Functional Blocks tab.
- An eye of mocker used on an empty purple frame goes in and is used up. It does not go into the game's own frames, and an Eye of Ender does not go into a purple frame.
- Two small changes to the game's own code do the rest. One changes what a finished End portal looks like. The other changes what a portal room is built with.
- The frame's three pictures (top, side and eye) are drawn by `tools/make_textures.py`.

Chosen without jes. Every one of these is ASSUMED, and changes if jes says otherwise:

- The purple frames are generated empty. The game's own frames each have a 1 in 10 chance of starting with an eye.
- An eye of mocker can't be thrown to find a stronghold (question 31).
- Dragons can't break purple frames.
- When the ring is complete the middle 3 by 3 fills with End portal, as in the unmodded game (question 29).
- Strongholds generated before version 0.2.0 get no purple frames (question 43).

Tested in CI on a real server, each with a control:

- A ring built by hand. An Eye of Ender doesn't go into a purple frame, and an eye of mocker doesn't go into one of the game's frames. All 12 Eyes of Ender go in and the portal stays shut. It stays shut with 1, 2 and 3 eyes of mocker, and opens with the fourth: all 9 blocks of the middle. With the corners full first, the last Eye of Ender opens it, through the game's own code. Controls: with stone at the corners, as in a stronghold from before the mod, 12 Eyes of Ender open nothing. With empty purple frames at the corners they open nothing either.
- The game's own stronghold code builds a portal room, facing two different ways. Each room has the game's 12 frames and exactly 4 purple frames, at the corners of the same ring 5 by 5, and the purple frames are empty. With all 16 eyes in it opens. Control: with 15 it does not.

Seen to fail (run 47994634125, on a throwaway branch since deleted): with both changes to the game's own code switched off, both in-game tests failed, with "12 Eyes of Ender alone opened the End portal" and "A portal room facing south has 0 purple frames, not 4".

NOT verified:

- Nobody has seen a purple frame in a game window: its colour, its eye, or whether it draws at all.
- No real stronghold has been found and walked into in a real world. The test calls the game's room-building code directly.
- Nobody has gone through the opened portal to the End.
- It has only been run on the test server, not from the released jar in a normal game.
- Not tried on a world that existed before version 0.2.0. What is said above about old worlds follows from how it is built, and has not been run.

A very rare case, noted for honesty. The game itself opens a portal room's portal when the room is generated, if all 12 of its frames happen to start with eyes. That is about 1 time in a trillion. That check is the game's own and does not look at the corners, so such a portal would be open with no eyes of mocker. The mod does not change this.

## The design page

jes (21838): "the eye of mocker is displayed with a weird aspect ratio in the artifact". The
page's pictures had a fixed height and a width that followed the column, so in a wide column they
were stretched. Fixed in `tools/make_design_page.py`: every picture now keeps its own shape, with
square pixels.

## Open questions for jes

Each has the default that is built or planned until jes says otherwise.

### The Mockerman

1. When does a Mockerman "give you" a pearl? **Default: it drops one when it dies, 1 time in 10.**
2. Does anything raise the chance, like Looting? **Default: no, always 1 in 10.**
3. What does a Mocker pearl do? **Default: it lights the portal to the Mock (question 16). It can't be thrown.**
4. Does it get angry when you look at it? **Default: yes, like an Enderman.**
5. Does it pick up blocks? **Default: yes, like an Enderman.**
6. Does water hurt it? **Default: yes, like an Enderman. Since it can't teleport away, rain will kill one left outside.**
7. Can arrows hurt it? **Default: yes, because it can't dodge them.**
8. Where does it spawn? **Default: in the Mock and nowhere else. Not yet seen to happen: the test server has natural spawning off.**
9. Should it sound different from an Enderman? **Default: same sounds.**
10. What colour are its eyes? **Default: glowing pale cyan.**
11. Does it also drop ender pearls? **Default: no.**

### The Sift

12. What is the Sift, and what should the mod do until it exists? **Answered by jes (21787): the Sift doesn't exist yet, so you get to the Mock from the Overworld. The portal works in the Overworld until the Sift is released. One constant, `MockPortalRules.PORTAL_WORKS_IN`, switches it later.**
13. How do you get to the Sift? **No default. If it is in the unmodded game, the game decides.**

### The portal

14. Is the frame reading above right? **Answered by jes (21779): yes, to the grid above, 4 wide and 5 tall.**
15. Can the frame be mirrored, so the same shape facing the other way works? **Default: yes. It can face any of the four ways, standing upright, and the mirror image works, since a standing frame seen from behind is its mirror image.**
16. What lights the portal? **A Mocker pearl used on any block of the frame, which uses up the pearl: assumed at first, and accepted by jes when he added flint and steel "as well" (21855, question 44).**
17. Does a frame built outside the Sift do nothing at all? **Answered by jes (21782): "Mocker portal should only work in the Sift".**
18. How do you get back from the Mock? **Default: a lit portal is built where you arrive, as with the Nether, unless one stands within 8 blocks. Going back through it brings you out of the portal you came by.**

### The Mock

19. What is the land like? **Default: floating islands like the End, made of one purple block, Mock Stone, under a purple sky, with day and night.**
20. Do Mockermen spawn there? **Default: yes, it's their home, and no other mob spawns there.**
21. What else lives or grows there? **No default. Built so far: nothing else. No water, plants or structures.**

### The Mocker Dragon

22. Is it in the Mock, and is there only one? **Assumed, and built: one, over the middle of the Mock, like the Ender Dragon. It appears when someone first comes near.**
23. Does it come back, and do you get pearls every time? **Assumed, and built: no other comes by itself. A Mocker pearl used on Mock Stone within 8 blocks of the middle calls it back and is used up. It pays out every time.**
24. Is it an Ender Dragon recoloured, or its own shape? **Assumed, and built: the Ender Dragon's shape and behaviour, in a blue and purple skin of its own.**
25. Do the pearls drop on the ground or go to the player who won? **Assumed, and built: they drop where it finishes dying. Over empty air they hang there and don't fall out of the world.**

### The new End portal

26. Does it stand upright or lie flat? **Answered by jes (21771, 21825): it lies flat. It is the stronghold's own portal. "Stands up like a normal portal" (21771) is about the portal to the Mock.**
27. Are the eyes placed as blocks, or put into frame blocks? **Answered by jes (21808, 21832): into frames. Eyes of Ender go into the stronghold's 12 frames as always. Eyes of mocker go into 4 new purple frames at the corners.**
28. Is an eye of mocker the same thing as a Mocker pearl? **Answered by jes (21770): no. It is crafted like an eye of ender, with a Mocker pearl in place of the ender pearl.**
29. What happens when the ring is complete? **Assumed, and built: when all 16 eyes are in, the middle 3 by 3 fills with End portal, as in the unmodded game. Going through it to the End has not been tried.**
30. Does it only work in the Overworld? **Default: it works wherever a stronghold's portal is, which is the Overworld.**
31. Does an eye of mocker do anything when you use it in the air, the way an eye of ender flies toward a stronghold? **Assumed, and built: nothing. It can't be thrown to find a stronghold. It only goes into a purple frame.**

### Other ways to the Mock

32. Should worlds also have a way to the Mock with no portal, like a command? **Default: no. For operators, `/execute in themock:the_mock run tp @s ~ ~ ~` already works.**

### The End portal's frames

33. End portal frames can't be got in survival. How do you get them? **Answered by jes (21825): "the existing stronghold", and (21828) "you shouldn't have to mine them - you should be able to use the eyes on the existing franes" (franes: frames). The frames are the ones in the stronghold already in the game. You don't mine or craft them. You use the eyes on them where they stand.**
34. A frame in the unmodded game can only hold an Eye of Ender. How does a frame hold an eye of mocker? **Answered by jes (21832): "the corners are purple frames that hold eyes of mocker". The mod adds a new block, a purple frame, and strongholds are generated with one at each of the 4 corners of the portal.**
35. Frames in the unmodded game only lie flat. How do they sit in a ring that stands up? **Withdrawn. The portal lies flat (question 26), so nothing has to stand up.**
36. What do the 4 eyes of mocker change? **Answered by jes (21833): "correct: you must go through the Mock to reach the End". All 16 eyes are needed. 12 Eyes of Ender alone no longer open the portal.**
37. Strongholds generated before the mod was added have no purple frames. What happens there? **Withdrawn. The End portal is now built, and this is asked again as question 43 with what is known.**

### Obsidian slabs

38. How are obsidian slabs crafted? **Assumed: 3 obsidian in a row make 6 slabs, as every other slab is made.**
39. What does "3 obsidian slabs on top of each other" make, and how many? **Assumed: 3 slabs one above another in one column of the grid make 1 crying obsidian. That is 1.5 obsidian for each crying obsidian, and 12 obsidian for the 8 crying obsidian of the portal to the Mock.**
40. How tough is an obsidian slab? **Assumed: as hard and as blast-proof as obsidian.**
41. Do the slab recipes belong to The Mock? **Assumed: yes.**

### The Mocker Dragon's show

42. Should the dragon have a boss bar, music, and the Ender Dragon's dissolving and rays of light as it dies? **Default: none of these is built yet.**

### Worlds from before version 0.2.0

43. In a world whose stronghold was generated before version 0.2.0, there are no purple frames, so the End can no longer be reached at all. This includes worlds made with release 0.1.0, if a stronghold's portal room was already generated. Is that acceptable? **Assumed, not from jes: yes. The new End portal is for new worlds only. A player in creative mode can place purple frames. Two other ways, if jes wants one: (a) a crafting recipe for purple frames, or (b) purple frames appear at the corners when a player first uses an eye on an old ring.**

### Lighting the portal to the Mock

44. Should flint and steel light the portal to the Mock? (jes asked, 21852: in creative mode, should we be able to make a portal and activate it with a flint and steel.) **Answered by jes (21855): "yes we should allow flint and steel as well". Flint and steel lights a correct frame, in any game mode, as well as a Mocker pearl. It wears by one use and sets no fire. The same frame rules apply. A Nether portal's frame still makes a Nether portal. Assumed: that it works outside creative mode too. Built and tested in the game (CI run 47995456938: 39 unit tests, 20 in-game tests): a correct frame lights and no fire is set, a frame with one wrong block only gets a fire, and a Nether portal's frame still makes a Nether portal. With the change switched off on purpose the test failed (run 47995649061). Not seen in a game window.**

### Mockerite

jes (21860): "minecraft: we should add mockerite versions of netherite weapons". Nothing is built. These are asked first.

45. Where does mockerite come from? **Default (proposed, put to jes, waiting): mockerite ingots are made the way netherite ingots are, from a new ore found only in the Mock.**
46. How are mockerite weapons made? **Default (proposed, put to jes, waiting): on a smithing table, by upgrading a netherite weapon with a mockerite ingot, as diamond is upgraded to netherite.**
47. How good are they? **Default (proposed, put to jes, waiting): one step better than netherite: 1 more damage and more uses before breaking.**
48. Weapons only, or tools and armour too? **Default (proposed, put to jes, waiting): the sword and the axe only, for now.**

## Not checked by a person

Nineteen game tests run on a real server in CI. Seven cover slice 1, each beside the game's own
version of the same thing: speed, no teleporting, staying put in water, arrows, the pearl's 1 in
10, the spawn egg, and the eye of mocker's recipe. Six cover slice 2, three cover slice 3, one
covers the obsidian slabs and two cover slice 4. They are listed under "Slice 2 as built", "Slice
3 as built", "Obsidian slabs: built" and "Slice 4 as built", with what is not verified. Nobody has
yet looked at a Mockerman, Mock Stone, the portal, the Mock's sky, the Mocker Dragon, an obsidian
slab or a purple frame in a game window, so their looks are unverified.
