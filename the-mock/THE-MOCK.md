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
- **The portal stands upright**, "like a normal portal" (21771). This came straight after the End portal rules, so it is read as being about the new End portal: the ring of eyes stands up like a Nether portal. The portal to the Mock was already upright in the reading above.

## The portal frame: confirmed by jes

The size took three steps. The first reading took the diagram at its own size, 3 wide and 4 tall.
jes said that was too small: "it should be 5x6" (21774). Drawn at 5 wide and 6 tall, he said "now
it's too big by one in each direction" (21777). So the frame is 4 wide and 5 tall, the size of a
Nether portal. The diagram shows the pattern, not the size.

jes gave the pattern in words (21775): the bottom row may be obsidian except its leftmost block,
and the right wall may be obsidian except the block second from the bottom. The grid below
follows that rule at the corrected size, and jes said "yes" to it (21779). His yes covers the
grid only. The portal is being built in slice 2. What lights it is still an assumption.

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

That is 12 eyes of ender and 4 eyes of mocker. The game's own End portal is the same ring without
the corners, lying flat. This one stands upright (21771), so the diagram is the view from the front.
What is uncertain is in the open questions: mainly what an eye is when it is placed.

## Slices

1. **The Mockerman** (built, see below): the mob, its spawn egg, and the Mocker pearl.
2. **The portal and the Mock dimension**: in progress, see below. The portal works from the Overworld until the Sift exists.
3. **The Mocker Dragon**: after the dimension.
4. **The new End portal**: the eye of mocker is built. The portal itself waits on how eyes are placed.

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
- The pearl is only an item. It can't be thrown or used. Nor can the eye of mocker, yet.
- Everything else is the Enderman's: 20 hearts, 3.5 hearts of damage, angry if you look at its face
  (a carved pumpkin on your head stops that), picks up and puts down blocks, hurt by water and rain,
  hates endermites, the Enderman's sounds.
- Arrows hurt it. An Enderman only escapes arrows by teleporting, and a Mockerman can't.
- It doesn't spawn on its own anywhere. It only comes from the spawn egg.
- No ender pearl drop.

## Slice 2: in progress

This is the plan. None of it is built or tested yet.

- **The portal.** The confirmed frame, 4 wide and 5 tall, built in the Overworld. Using a Mocker
  pearl on any block of the frame lights it and uses up the pearl. That a pearl lights it is
  assumed, not jes's rule (question 16). The frame may face either way, and its mirror image
  works too, since a standing frame seen from behind is its own mirror image.
- **The Mock.** A new dimension: floating islands of a new purple block, Mock Stone, under a
  purple sky. Mockermen spawn there.
- **Arriving and getting back.** Going through builds a return portal on a small platform where
  you arrive, unless one is already nearby.
- **Later.** The Mocker Dragon and the new End portal are not part of this slice.

## Open questions for jes

Each has the default that is built or planned until jes says otherwise.

### The Mockerman

1. When does a Mockerman "give you" a pearl? **Default: it drops one when it dies, 1 time in 10.**
2. Does anything raise the chance, like Looting? **Default: no, always 1 in 10.**
3. What does a Mocker pearl do? **Default: nothing yet. It's an item you can hold.** (Maybe it opens the portal?)
4. Does it get angry when you look at it? **Default: yes, like an Enderman.**
5. Does it pick up blocks? **Default: yes, like an Enderman.**
6. Does water hurt it? **Default: yes, like an Enderman. Since it can't teleport away, rain will kill one left outside.**
7. Can arrows hurt it? **Default: yes, because it can't dodge them.**
8. Where does it spawn? **Default: nowhere yet, spawn egg only. Planned: in the Mock.**
9. Should it sound different from an Enderman? **Default: same sounds.**
10. What colour are its eyes? **Default: glowing pale cyan.**
11. Does it also drop ender pearls? **Default: no.**

### The Sift

12. What is the Sift, and what should the mod do until it exists? **Answered by jes (21787): the Sift doesn't exist yet, so you get to the Mock from the Overworld. The portal works in the Overworld until the Sift is released. One constant, `MockPortalRules.PORTAL_WORKS_IN`, switches it later.**
13. How do you get to the Sift? **No default. If it is in the unmodded game, the game decides.**

### The portal

14. Is the frame reading above right? **Answered by jes (21779): yes, to the grid above, 4 wide and 5 tall.**
15. Can the frame be mirrored, so the same shape facing the other way works? **Default: yes. It can face either way, standing upright, and the mirror image works, since a standing frame seen from behind is its mirror image.**
16. What lights the portal? **Assumed, not from jes: a Mocker pearl used on any block of the frame, which uses up the pearl.**
17. Does a frame built outside the Sift do nothing at all? **Answered by jes (21782): "Mocker portal should only work in the Sift".**
18. How do you get back from the Mock? **Default: a portal appears where you arrive, as with the Nether.**

### The Mock

19. What is the land like? **Default: floating islands like the End, made of purple blocks, under a purple sky.**
20. Do Mockermen spawn there? **Default: yes, it's their home.**
21. What else lives or grows there? **No default.**

### The Mocker Dragon

22. Is it in the Mock, and is there only one? **Default: one, in the middle of the Mock, like the Ender Dragon.**
23. Does it come back, and do you get pearls every time? **Default: it can be summoned again, and pays out every time.**
24. Is it an Ender Dragon recoloured, or its own shape? **Default: the Ender Dragon's shape, blue and purple.**
25. Do the pearls drop on the ground or go to the player who won? **Default: they drop where it dies.**

### The new End portal

26. Does it stand upright or lie flat? **Answered by jes (21771): upright, "like a normal portal". Assumed to be about this portal.**
27. Are the eyes placed as blocks, or put into frame blocks? **Default: placed as blocks, each on top of or against the last, to build the ring standing up. Frame blocks can't be got in survival. Using an eye of ender on a block places it, and using it in the air still throws it.**
28. Is an eye of mocker the same thing as a Mocker pearl? **Answered by jes (21770): no. It is crafted like an eye of ender, with a Mocker pearl in place of the ender pearl.**
29. What happens when the ring is complete? **Default: the middle 3 by 3 fills with End portal, and it takes you to the End as usual.**
30. Does it only work in the Overworld? **Default: yes.**
31. Does an eye of mocker do anything when you use it in the air, the way an eye of ender flies toward a stronghold? **Default: nothing yet.**

## Not checked by a person

Seven game tests run on a real server in CI and cover the rules, each beside the game's own
version of the same thing: speed, no teleporting, staying put in water, arrows, the pearl's 1 in
10, the spawn egg, and the eye of mocker's recipe. Nobody has yet looked at a Mockerman in
a game window, so its looks are unverified.
