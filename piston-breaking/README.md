# Piston Breaking

A NeoForge mod for Minecraft 26.3 (NeoForge 26.3.0.102). Breaking a piston gives you its two
halves. Put them together and you have a piston again.

## Telescoping pistons

Bob's design, passed on by jes (tg 23238, 23239): pistons whose head travels along a path of
expanders, straight and bent. [EXPANDERS.md](EXPANDERS.md) holds every decision (D1–D27) and
where each lives in the code.

New since 0.3.0, after jes: "we want to be able to put piston expanders next to an unconnected
piston part and have it on the ground, once both ends are attached it assembles", and "it should
fall apart when you break it". Expanders now also place as blocks: a straight one along the face
you put it against, like a log; a bent one with one end at that block and the other toward where
you look (sneak-right-click it with an empty hand to turn that end). Right-clicking a folded
piston still installs, as before. Put a Piston Back, a line of expanders from its open face, and
a Piston Front (or Sticky Piston Front) at the end facing on, in any order, or push the last piece
in with a piston: once it all lines up it becomes a telescoping piston pushed out where it lies,
which folds in if it has no power. Breaking a telescoping piston, folded or out, by hand or by an
explosion, now makes it fall apart into a Piston Back, its Front, and every expander, all at the
base, with nothing lost to the explosion. Telescoping Piston items from 0.3.0 still place and keep
their parts, and creative pick-block still gives one. EXPANDERS.md D8 and D22 to D27 have the
details, and its "Progress" what was tested (CI run 50882484579) and seen to fail with each
feature broken (runs 50882991899, 50882997976, 50883005310).

The **Piston Expander** (planks, redstone across the middle, planks) and the **Bent Piston
Expander** (planks with an L of three redstone, any of its four turns). Right-click a folded
piston, plain or sticky, with one to add it to the end of the path; a bend turns toward where you
look. Sneak and right-click, with an empty hand or an expander in it, to take the last one back
off. A piston with expanders is a **Telescoping Piston** (or Sticky Telescoping Piston): folded,
it looks like the game's piston with a small mark. (In 0.3.0 it broke into one item that keeps
its expanders and turns them with it when placed facing another way; such items still place.) Paths that would cross
themselves or go through the base are refused, and use nothing up.

Milestone 2 is in: powered, a telescoping piston pushes its head out along the path one block
every 2 ticks, leaving a 4-pixel shaft behind it, turning at each bent expander, and pushing
blocks in front of it by the game's rules (a pushed block turns with the shaft). Unpowered, it
folds back the same way; a sticky one pulls the block in front of it all the way back. Power
changes part way reverse it from where it is. Obsidian or anything else it can't push stops it
until the way is clear. Breaking any part of it, or blowing it up, leaves no shaft behind (in
0.3.0 it gave back one item with all its expanders; it now falls apart, as above). The shaft can't be pushed by other pistons, and
nor can a folded telescoping piston (D19).

Milestone 3 is in. Look at a folded telescoping piston and its path shows as white outlines;
hold an expander while looking at a folded piston (plain, sticky or telescoping) and the part it
would add shows in green, turned the way a bent one would turn, or in red if it would be refused.
The item's tooltip lists the path with repeats run together, and the expanders' tooltips say
how to use them. The mark on a folded telescoping piston now lies the same way on all four sides.
EXPANDERS.md starts with a short "How to play".

Tested for milestone 3: unit tests for the preview (`ExpanderPreviewTest`: the path in white,
nothing for the game's piston with nothing in hand or for a piston that is out, the next part
and head in green, a bend following the look as installing does, red for a part crossing the
path or over the length limit, and the tooltip's runs); an in-game test that the parts reach
players in the block entity's update packet; CI starting the game as a client without a window
(`gradlew runData`) and checking that the preview loaded, and that the dedicated game test
server never loaded it (`tools/check_client_side.sh`); and `tools/render_preview.py` drawing the
expander items, the folded pistons and the brief's examples from the mod's real models, failing
if the models don't join up along the path or the mark lies the wrong way.

Each new gate was seen to fail on a throwaway branch since deleted, CI run 50672820823, with the
preview never showing red, the elbows' west and east swapped, the mark back as it was, and the
client side loaded on every side: `aPartThatWouldCrossThePathIsRed` and
`aPartOverTheLengthLimitIsRed` ("expected: <[PATH, PATH, REFUSED, REFUSED]> but was: <[PATH,
PATH, NEXT, NEXT]>"); "FAIL: example2-up-then-left block 1 (elbow, ... 'front': 'west' ...): rods
reach ['down', 'east'], the path goes through ['down', 'west']" (and the self-test, "the join
check didn't catch an elbow turned the wrong way"); "FAIL: telescoping_mark east face: 6 pixels
along the piston, not 4"; and "The dedicated server loaded the client side". All pass on the
work branch, run 50672817042: 36 unit tests and 38 in-game tests.

Not checked for milestone 3: nobody has seen the outlines in a game window, so whether they show,
their colours and their thickness are not verified; the client run only shows that the client
side loads without crashing. The pictures come from the repository's own simple renderer, not
the game's.

Tested: unit tests for the path (`ExpanderPathTest`: straight, the four bends from a horizontal
facing, bends from a vertical one, several bends, a 30-part winding 3D path, crossing itself and
passing through the base refused, the length limit, turning a path, and choosing a bend from
where you look). In-game tests for milestone 1: installing and using up, taking one off and
getting it back, taking the last one off, refusals using nothing up, breaking and placing again
facing another way, and the recipes. Those were seen to fail on a throwaway branch since deleted,
CI run 50667082146, with the crossing and base checks and the using-up switched off:
`aPathThatCrossesItselfIsRefused` ("expected: <CROSSES_ITSELF> but was: <null>"),
`aPathThroughTheBaseIsRefused`, and three in-game tests, e.g. "Installing a straight expander in
survival left 2 of 2, not 1" and "A bend that would cross the path: the parts are [...]".

In-game tests for milestone 2, each checking where it makes sense that nothing was dropped and
that no shaft, elbow, head or moving block is left once folded: eight straight expanders out and
back, about 2 ticks a step (the brief's example 1); bends north, south, east and west; bends up
and down, a turn from a piston facing up (example 2) and from one facing down; forward 3, up,
forward 2, right, onward (example 3); a 16-part path winding in all three axes; a pushed block
turning with the shaft; obsidian stopping the head, which carries on once it is gone; power taken
away part way out, and given back part way in; breaking a part of a piston still going out, the
head and the base of ones all the way out, an explosion, and `/setblock` on the base (one item
holding all the parts, nothing else, nothing left); saving and loading the block entity part
way out, and loading one whose shaft lost a block without telling anything; pistons from the
game failing to push the shaft, the head, the base or a folded telescoping piston; the head
splitting an open piston from the side as 0.2.0 does; a sticky one pulling a block back round a
bend, beside a plain one that leaves it; and sneaking to take parts off with an expander in hand.
All passed in CI run 50670992244: the 37 in-game tests (these 14 and the 23 before them) and 25
unit tests, among them a new check that the unfolded blocks name only the game's piston pictures
and have no drops of their own.

Each was seen to fail with its feature broken on purpose, on throwaway branches since deleted:
CI run 50670066687 (each step in leaving a block of shaft behind, and parts with no piston
staying: 13 movement tests failed, e.g. "Eight straight expanders, unpowered: beyond the head,
path[1] at 2, 1, 7 is pistonbreaking:expander_shaft[axis=x]"); run 50670070961 (an expander
dropped for each block of shaft taken away: "Breaking the shaft of a piston going out dropped [1
pistonbreaking:telescoping_piston, 1 pistonbreaking:piston_expander, ...], not one telescoping
piston"); run 50670075370 (the head ignoring what is in its way: 5 failed, e.g. "Still up against
obsidian, 20 ticks later: the piston at 1, 1, 4 is 7 out, not 3" and "The pushed block isn't one
past the head, at 4, 1, 0: there is minecraft:air"); run 50670079601 (other pistons allowed to
push the shaft: "A piston from the game pushing a telescoping piston: at 3, 1, 5 there is
pistonbreaking:piston_back[facing=north], not a piston"); run 50670700124 (no check on loading:
"The piston loaded with a hole in its shaft didn't fold within 10 ticks: it stayed 3 out"); and
run 50670087911 (sneaking with an expander in hand installing it, as in milestone 1: "A sneaking
click holding an expander: the parts are [three straight], not [one]"). The loading test at
first passed with its check switched off (runs 50670084442 and 50670520382): the parts' own
checks, still running after the head arrived, found the hole first. It now waits for those
before making the hole.

Not checked: nobody has seen the expanders, the mark, the tooltip, the shaft, the bent head or
the movement in a game window, so how the parts look and whether they slide smoothly is not
verified; the last step back, into the base, isn't drawn moving (D12). Not tried: real
multiplayer (it changes blocks only on the server, which the game sends to players), a real
server restart (the tests write the block entity out and read it back in place), paths running
into chunks that aren't loaded, and pistons from other mods. It hasn't been played with by a real
player rather than the game's stand-in.

## What jes asked for

- tg 23201: "would we be able to make a mod that breaks a piston into two parts: piston front and
  piston back (or sticky piston front for sticky pistons)"
- tg 23204: "B, does nothing alone, normal push, it's own mod called "Piston Breaking", release to
  github when ready"

"B" was the choice that the halves can be placed as blocks, and that a front put on a back makes
a real piston.

For 0.2.0:

- tg 23214: "we want an open piston that gets pushed from the side by another piston to snap the
  open piston into the two parts and move the half"
- tg 23217: "and they should automatically connect/reconnect if they are placed as they were
  before"
- tg 23218: "yeah start now but don't cut a new release until at least midnight Portland time"
- tg 23220: "I think we agree with all of the defaults": a sticky piston pulling from the side
  splits too; pushed end-on an open piston stays unmovable; a piston moving in or out is
  unchanged; halves moved together on slime arrive lined up and join again.

For 0.3.0:

- tg 23233: "minecraft: can we make the detatched texture match the original textures more
  closely"

## New in 0.3.0

- The halves now look like the pieces of the game's own piston. Their models name the game's
  pictures (`minecraft:block/piston_side`, `piston_bottom`, `piston_inner`, `piston_top` and
  `piston_top_sticky`) and cut them the way the game's piston base and head do; the rod uses the
  wooden strip of `piston_side`, turned to run along it, as the game's arm does. The mod's own
  drawn pictures and `tools/make_textures.py` are gone; no picture of the game's is in the
  repository or the jar.
- `tools/render_preview.py` draws the old halves, the new halves and the game's pistons side by
  side from the game's client jar. CI runs it on every push (job `piston-breaking-preview`,
  pictures in the artifact `piston-breaking-preview`, uploaded only on a run started by hand), and it fails if a picture the halves name
  isn't in the game. It was seen to fail on a throwaway branch since deleted: CI run 50660345148,
  with `piston_bottom` misspelled, failed with "FAIL: piston_back: missing textures
  minecraft:block/piston_botom" (and `AssetsTest` failed the build too); and seen to pass on main,
  run 50660340695, whose pictures show the new halves matching the game's piston pieces.

## New in 0.2.0

- An open (pushed-out) piston that another piston pushes from the side splits. If the push hits
  its body, the body moves on as a Piston Back and the head stays where it was as a Piston Front
  (a Sticky Piston Front for a sticky piston). If the push hits the head, the head moves on as a
  front and the body stays as a back. Nothing is dropped, and nothing is made from nothing.
- A sticky piston pulling either half of an open piston from the side splits it the same way;
  the pulled half comes with it (confirmed by jes, tg 23220).
- Pushed end-on, into its head or from behind its body, an open piston stays whole and can't be
  moved, as in the game without this mod (confirmed by jes, tg 23220). A closed piston is still
  pushed whole, like any block. A piston in the middle of moving in or out is unchanged
  (confirmed by jes, tg 23220).
- Halves that come back to where they were join again however they get there: placed by hand,
  pushed in, pulled in by a sticky piston, or carried on slime. Two halves carried together on
  slime arrive lined up and join (confirmed by jes, tg 23220).
- This is done by a small change to the game's own piston code: when it asks whether an open
  piston can move, side-on, it now gets the answer for the half alone; and just before the move,
  the piston is split into its halves, so only the half moves.

## What it does

- Three new blocks, each with an item: **Piston Back**, **Piston Front** and **Sticky Piston
  Front**. They are placed the way a piston is: facing away from you.
- Breaking a piston, sticky or not, pulled in or pushed out, by its base or by its head, gives
  one Piston Back and one Piston Front (or Sticky Piston Front). It no longer gives a piston.
- A back on its own does nothing, even when powered ("does nothing alone").
- A front on its own is pushed and pulled by pistons like any other block ("normal push").
- When a front sits on a back's open face and both point the same way, the two become a real
  piston from the game, pushed out. From then on everything is the game's own: with no power it
  pulls itself in on the next ticks, and a sticky one pulls the block in front of it back with
  it. It works whichever half is placed second, and when a front is pushed onto a back by
  another piston.

## Chosen without jes (assumed)

- Crafting: Piston Back + Piston Front makes a Piston; Piston Back + Sticky Piston Front makes a
  Sticky Piston; Piston Front + slime ball makes a Sticky Piston Front. All shapeless. The
  game's own piston recipe still works.
- There is no recipe that makes a back or a front from scratch: they come from breaking pistons.
- The halves are as hard as a piston, quickest to break with a pickaxe, and each drops itself.
- A back is 12 pixels deep, the size of a pushed-out piston's base; a front is the plate and
  rod of a piston's head.
- An explosion decides separately whether each half survives, so it can leave one half.
- The halves use the game's own piston pictures, named by id in their models (see 0.3.0). None
  is copied into the mod. Once the halves join, the piston is the game's own piston.

## Tested

0.2.0 adds in-game tests for: an open piston's body pushed from the side, normal and sticky; its
head pushed from the side; a sticky piston pulling the body, and another pulling the head; the
controls (pushed into its head, pushed from behind, and a closed piston pushed from the side);
a split piston joining again when a sticky piston pulls its back home; a back pushed in under a
front; a front pulled onto a back by a sticky piston; a front carried onto a back on slime; and both
halves of an open piston carried together on slime, joining again.
Each of those checks that the right number of halves is there and that nothing was dropped.

Every new in-game test has been seen to fail with its feature broken on purpose, on throwaway
branches since deleted: CI run 50569464390 (the change to the game's piston code switched off:
the four split tests failed, e.g. "An open piston's body pushed from the side: at 4, 1, 2 is
minecraft:air, not pistonbreaking:piston_back[facing=up]"), run 50569696468 (the same, for the
slime test added after: "The slime didn't move"), and run 50569466896 (no joining, and end-on
pushes splitting too: every joining test failed, and the end-on control failed with "An open
piston pushed into its head: at 3, 1, 2 there is pistonbreaking:piston_front[facing=east], not a
piston").

0.1.0:

Unit tests check the joining rule and that every file the game reads is in the jar. In-game tests
on a real test server (`./gradlew runGameTestServer`, run in CI) check joining in four directions
and both orders, with and without power; that halves which don't fit stay apart; a player
placing the halves; breaking pistons in every way; a powered back on its own; a front pushed and
pulled; a front pushed onto a back; and the recipes.

Every in-game test has been seen to fail with its feature broken on purpose: CI runs 50566309701
(joining, the loot change and the recipes switched off, and fronts made unpushable: 7 of the 8
tests failed) and 50566154748 (halves joining whatever way they face, and a lone back acting as a
piston: the other test and the stay-apart control failed). Those throwaway branches are deleted.

## Not checked

For 0.2.0: nobody has seen a split in a game window, so whether the moving half looks right while
it slides is not verified. Not tried: a split while the world is saved and loaded, very long slime
contraptions, and pistons from other mods.

Nobody has looked at the blocks in a game window, so how the pictures and models look, and that
the models face the right way, is not verified. No real player has played with it; the tests use
the game's stand-in player.
