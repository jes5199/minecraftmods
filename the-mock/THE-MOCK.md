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
- **A new End portal** can be made in the Overworld: a ring 5 by 5 with eyes of ender along the sides and an **eye of mocker** at each corner (21761).
- **An eye of mocker** is its own item, crafted from a Mocker pearl and blaze powder in any arrangement, as an eye of ender is from an ender pearl (21770).
- **"The portal stands up like a normal portal"** (21771). This came straight after the End portal rules, so it was read as being about the new End portal. That is now doubted: it was probably about the portal to the Mock, which stands upright. Waiting for jes's yes.
- **"You place the eyes on other blocks on end portal frames"** (21808). Our reading, not jes's words, put to him and waiting for his yes: the new End portal is the stronghold's own portal, lying flat. The stronghold's portal is 12 frames around a square 5 by 5 with no frames at the corners, which matches the 12 "o" places of his drawing exactly. Eyes of Ender go into its 12 frames as usual. An eye of mocker is placed as a block at each of the 4 empty corners: those are the "other blocks". This replaces the earlier reading, that the ring was 16 frames.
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

## The new End portal: best reading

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

The reading now, ours and not jes's words, put to him and waiting for his yes: the new End portal
is the stronghold's portal, lying flat, so the diagram is the view from above. Eyes of Ender go in
its 12 frames as usual. An eye of mocker is placed as a block at each of the 4 empty corners
("on other blocks", 21808). The earlier reading, an upright ring of 16 frames, is set aside.
What is uncertain is in the open questions: whether this reading is right (26, 27), and what the
4 eyes of mocker change (36).

## Slices

1. **The Mockerman** (built, see below): the mob, its spawn egg, and the Mocker pearl.
2. **The portal and the Mock dimension** (built, see below): the portal works from the Overworld until the Sift exists. Natural spawning and looks are unverified.
3. **The Mocker Dragon**: in progress. jes said go (21826). It is being built on the defaults of questions 22 to 25. Nothing of it is built yet.
4. **The new End portal**: after the dragon. The eye of mocker is built. Nothing of the portal itself is built. It waits for jes's yes to the flat reading, and for him to say go.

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
- The pearl can't be thrown. Since slice 2 it lights the portal to the Mock. The eye of mocker is only an item, yet.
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
16. What lights the portal? **Assumed, not from jes: a Mocker pearl used on any block of the frame, which uses up the pearl.**
17. Does a frame built outside the Sift do nothing at all? **Answered by jes (21782): "Mocker portal should only work in the Sift".**
18. How do you get back from the Mock? **Default: a lit portal is built where you arrive, as with the Nether, unless one stands within 8 blocks. Going back through it brings you out of the portal you came by.**

### The Mock

19. What is the land like? **Default: floating islands like the End, made of one purple block, Mock Stone, under a purple sky, with day and night.**
20. Do Mockermen spawn there? **Default: yes, it's their home, and no other mob spawns there.**
21. What else lives or grows there? **No default. Built so far: nothing else. No water, plants or structures.**

### The Mocker Dragon

22. Is it in the Mock, and is there only one? **Default: one, in the middle of the Mock, like the Ender Dragon.**
23. Does it come back, and do you get pearls every time? **Default: it can be summoned again, and pays out every time.**
24. Is it an Ender Dragon recoloured, or its own shape? **Default: the Ender Dragon's shape, blue and purple.**
25. Do the pearls drop on the ground or go to the player who won? **Default: they drop where it dies.**

### The new End portal

26. Does it stand upright or lie flat? **Answered by jes (21771): "like a normal portal". This was read as being about the End portal. That is now doubted: it was probably about the portal to the Mock, and the End portal probably lies flat, as the stronghold's does. Put to jes, waiting for his yes.**
27. Are the eyes placed as blocks, or put into frame blocks? **Answered by jes (21808): "you place the eyes on other blocks on end portal frames". Our reading, not jes's words, put to him and waiting for his yes: the new End portal is the stronghold's own portal, lying flat. The stronghold's portal is 12 frames around a square 5 by 5 with no frames at the corners, which matches the 12 "o" places of his drawing exactly. Eyes of Ender go into its 12 frames as usual. An eye of mocker is placed as a block at each of the 4 empty corners: those are the "other blocks". This replaces the earlier reading, that the ring was 16 frames.**
28. Is an eye of mocker the same thing as a Mocker pearl? **Answered by jes (21770): no. It is crafted like an eye of ender, with a Mocker pearl in place of the ender pearl.**
29. What happens when the ring is complete? **Default: the middle 3 by 3 fills with End portal, and it takes you to the End as usual.**
30. Does it only work in the Overworld? **Default: yes.**
31. Does an eye of mocker do anything when you use it in the air, the way an eye of ender flies toward a stronghold? **Default: nothing yet.**

### Other ways to the Mock

32. Should worlds also have a way to the Mock with no portal, like a command? **Default: no. For operators, `/execute in themock:the_mock run tp @s ~ ~ ~` already works.**

### The End portal's frames

33. End portal frames can't be got in survival. How do you get them? **Answered by jes (21825): "the existing stronghold", and (21828) "you shouldn't have to mine them - you should be able to use the eyes on the existing franes" (franes: frames). The frames are the ones in the stronghold already in the game. You don't mine or craft them. You use the eyes on them where they stand.**
34. A frame in the unmodded game can only hold an Eye of Ender. How does a frame hold an eye of mocker? **Assumed: using an eye of mocker on an empty frame turns it into a new block from the mod, a frame holding an eye of mocker. It looks the same, with a blue eye. If jes says yes to the flat reading in question 27, this question is no longer needed.**
35. Frames in the unmodded game only lie flat. How do they sit in a ring that stands up? **Assumed: they are stacked with their eyes facing up, not turned to face the opening. Turning them would need the mod's own frame. If jes says yes to the flat reading in question 27, this question is no longer needed.**
36. What do the 4 eyes of mocker change? **Default: with the mod, the stronghold's portal needs them too. 12 Eyes of Ender alone no longer open it, so the End comes after the Mock. Proposed, put to jes, waiting for his answer.**

## Not checked by a person

Thirteen game tests run on a real server in CI. Seven cover slice 1, each beside the game's own
version of the same thing: speed, no teleporting, staying put in water, arrows, the pearl's 1 in
10, the spawn egg, and the eye of mocker's recipe. Six cover slice 2 and are listed under "Slice 2
as built", with what is not verified. Nobody has yet looked at a Mockerman, Mock Stone, the portal
or the Mock's sky in a game window, so their looks are unverified.
