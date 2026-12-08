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
- **The Sift** is another place. A portal to the Mock can only be made there (21748).
- **The portal** is a frame of crying obsidian in the shape of the diagram. The dots may be normal obsidian (21749).
- **A new End portal** can be made in the Overworld: a ring 5 by 5 with eyes of ender along the sides and an **eye of mocker** at each corner (21761).
- **An eye of mocker** is its own item, crafted from a Mocker pearl and blaze powder in any arrangement, as an eye of ender is from an ender pearl (21770).
- **The portal stands upright**, "like a normal portal" (21771). This came straight after the End portal rules, so it is read as being about the new End portal: the ring of eyes stands up like a Nether portal. The portal to the Mock was already upright in the reading above.

## The portal frame: best reading

The diagram's rows are not all the same width, so this is a reading, not yet a rule. jes has been
asked to confirm it. Nothing checks for a portal until he does.

`C` must be crying obsidian. `o` may be obsidian or crying obsidian. `·` is the opening.

```
C C o
C · o
C · C
C o o
```

That is a frame 3 wide and 4 tall around an opening 1 wide and 2 tall: 6 blocks that must be
crying obsidian and 4 that may be either.

What is uncertain:

- The last row was typed as `0…`. The reading takes the `…` as two dots, giving a row of 3 like
  the others. If it stands for three dots, the bottom row is 4 wide and sticks out to one side.
- The spaces are read as the opening you walk through, not as "any block".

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
2. **The Sift, the portal and the Mock dimension**: waits on jes's answers.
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

12. What is the Sift: a dimension, a biome, a structure? **No default. This blocks the portal.**
13. How do you get to the Sift? **No default.**

### The portal

14. Is the frame reading above right? **Default: 3 wide, 4 tall, opening 1 wide and 2 tall.**
15. Can the frame be mirrored, so the same shape facing the other way works? **Default: yes, and it can face any of the four directions, standing upright.**
16. What lights the portal? **Default: a Mocker pearl used on the frame.**
17. Does a frame built outside the Sift do nothing at all? **Default: nothing happens.**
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
