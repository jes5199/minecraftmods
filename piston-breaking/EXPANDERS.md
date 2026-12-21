# Telescoping pistons: expanders

The design is Bob's, passed on by jes in tg 23238 and 23239 on 2026-12-20. The brief is quoted at the end.
This file records every decision the brief leaves open. Each one is numbered (D1, D2, …) so Bob's
playtest notes can point at it, and each says where in the code it lives, so it is easy to change.

## How to play

1. **Craft** a Piston Expander (a row of planks, a row of redstone, a row of planks) or a
   Bent Piston Expander (planks with an L of three redstone, any of its four turns).
2. **Install**: right-click a folded piston, plain or sticky, with an expander. Each one makes
   the push one block longer; a bent one then turns toward where you look. The piston becomes a
   Telescoping Piston, with a small mark on its sides. The action bar says which expander it
   was of the most a piston can hold ("Expander 3 of 32 added"). Used on the air, an expander
   says where it goes.
3. **Or build it on the ground**: put down a Piston Back, then expanders in a line from its open
   face, then a Piston Front (or Sticky Piston Front) at the end, facing on the way the line goes.
   A straight expander lies along the face you put it against, like a log; a bent one points one
   end at the block you put it against and the other toward where you look (sneak-right-click it
   with an empty hand to turn that end). Put the pieces down in any order: when the last one
   lines up, they become a telescoping piston, pushed out, just where they lie, and with no power
   it folds in.
4. **See the path**: look at a folded telescoping piston and its path shows as white outlines.
   Hold an expander and the part it would add shows in green, or in red if it isn't allowed
   (the path would cross itself or the piston, or the piston already holds the most it can).
5. **Power it** like any piston. The head goes out along the path a block at a time, pushing
   what is in front of it, and folds back when the power goes. A sticky one pulls a block back.
6. **Take parts off**: sneak and right-click the folded piston, with an empty hand or an
   expander, to get the last part back ("Expander taken off (2 left)"). With none left it is a
   plain piston again.
7. **Break** it, or any block of its shaft, and it falls apart: a Piston Back, its Piston Front
   (or Sticky Piston Front) and every expander it held, all at the base.

## Parts

- **Piston Expander** (straight): one more block of shaft in the direction the head is already
  going.
- **Bent Piston Expander**: one more block of shaft, after which the head turns 90°.
- Either expander, put down in the world, is a loose expander block (D22) until it is part of a
  piston.
- **Telescoping Piston** and **Sticky Telescoping Piston**: an ordinary piston with at least one
  expander installed, or built from pieces on the ground (D23). Folded up it is one block and looks like the game's piston, with a mark showing
  that it holds expanders.

## Decisions (easy to revise)

- **D1 Installing.** Right-click a folded piston (plain or sticky, or one that is already
  telescoping) with an expander to add that part to the end of its path. In survival this uses up
  one expander. The first expander turns a plain piston into a telescoping one, facing the same
  way. This is a plain right-click: sneaking takes a part off instead (D3). The action bar, seen
  only by that player, says "Expander 3 of 32 added; sneak-use to take it off" (the most is D6's
  setting), and the piston gives a short click (the game's piston sound, quiet and high). An
  expander used on the air isn't used up and says where expanders go (until D22 it said so on
  any block that wasn't a piston; on a block it is now placed instead); on any part of a piston
  that is out or moving it says D7's "Fold the piston in before changing its expanders". It says so only when nothing
  else took the click, so a chest, door or crafting table still opens with an expander in hand.
  In the off hand it says so only when the main hand is empty. The tooltips say "Right-click a
  piston to add", "Sneak-right-click a piston to take one off" and (D22) "Or place it between a
  Piston Back and a Piston Front", and the bent one adds "Turns toward where you look" and
  "Placed: sneak-right-click with an empty hand to turn it". (Changed after milestone 3: a playtester asked "we can't place the
  piston expander blocks?", since a click anywhere else did nothing at all.)
- **D2 Which way a bend turns.** The bend turns toward the direction you are looking: of the four
  directions at right angles to the shaft at that point, the one closest to where you look. Up and
  down count, so a bend can turn vertically. Hold the bent expander and the preview (D4) shows the
  turn before you click. If two directions are equally close, the first in the game's order
  (down, up, north, south, west, east) wins.
- **D3 Removing.** Sneak and right-click a folded telescoping piston, with an empty hand or with
  an expander in it, to take off the last part and get it back. Once the last expander is off,
  the block is an ordinary piston again. In creative nothing is used up when installing, so
  nothing is given back either. If the inventory is full, the part drops in front of the piston.
  The action bar says "Expander taken off (2 left)", with a lower click. Sneaking with an
  expander on a piston of the game's says it has no expanders to take off.
  (Changed in milestone 2. At first only an empty hand took parts off, and sneaking with an
  expander installed it; but the part given back lands in the empty hand, so the next sneaking
  click put it straight back on.)
- **D4 Preview.** Look at a folded telescoping piston, or at a folded plain or sticky piston while
  holding an expander, and the path shows as outlines a little smaller than a block, one for each
  block beyond the base: white for the path it has. Holding an expander adds the part it would
  install and the head beyond it, in green, or in red if installing would be refused (D5, D6: the
  limit is the synced config's, so the server's). A bent one shows the turn it would make (D2).
  The hand that counts is the main hand, or the off hand if the main hand is empty. Nothing shows
  while a piston is out (D7). The outlines are drawn alongside the game's own outline of the
  piston, so they show only while you look at it. A shorter preview is in the tooltip of a
  telescoping piston item: the parts in order, with repeats run together ("Straight ×3, Bend up").
- **D5 Self-crossing.** A part is refused when you try to install it if the path would then
  cross itself or pass through the base. You get a message, and the item is not used up.
- **D6 Length limit.** At most 32 expanders by default (`maxExpanders` in the server config,
  1–256). This NeoForge has no "server" config type any more; its replacement is the "synced"
  config, `config/pistonbreaking-synced.toml`, which a world's `syncedconfig` folder can
  override and which is sent to players who join.
- **D7 Changes only when folded.** You cannot add or remove parts while the piston is out or
  moving. That includes a pushed-out plain piston: fold it first.
- **D8 Breaking.** (Revised after 0.3.0. jes: "it should fall apart when you break it". It used to
  drop one Telescoping Piston item keeping its expanders.) Breaking a telescoping piston, folded
  or out, by hand or by an explosion, by its base or by any part of its shaft, drops exactly one
  Piston Back, one Piston Front (a Sticky Piston Front if it was sticky), one Piston Expander for
  each straight part and one Bent Piston Expander for each bent one, all at the base. The shaft,
  elbows and head it had out go with no drops of their own, so nothing is lost or copied. An
  explosion takes none of it (no decay), and silk touch makes no difference. In a creative
  player's hands nothing drops, as with any block; creative pick-block gives the one
  Telescoping Piston item, holding its parts (D27). The drops come from one place only,
  `TelescopingPistonBlock.getDrops`, and the block has no loot table, since a loot table can't
  count the parts without a function of its own. Each part knows its piston only by following
  the shaft back to the base: a head along
  its rod, a straight block along its axis, an elbow out by its other end; the base must then
  have that very block out at that point. A part that leads back to no piston takes itself away,
  without drops, a moment after anything next to it changes. A base taken away by any means
  takes its shaft with it; one replaced by `/setblock` leaves that to the parts, since the command
  skips the base's own clean-up, and they go one after another as each finds the one before it
  gone. (`/setblock` in strict mode tells nothing at all: those parts go when the game next
  ticks them at random.) On loading, a base checks that its shaft is all there as far as it was
  out; if not, it folds what is left away and, if powered, goes out again.
- **D9 Placing a configured piston.** The path turns with the piston. It is stored relative to the
  direction the piston faced when it was configured, so placing the piston facing another way
  rotates the whole path with it. The turn that takes the old facing to the new one: between two
  horizontal facings it is about the vertical, so a bend up stays up and a bend to the right stays
  to the right; otherwise it is the quarter turn about the axis at right angles to both facings;
  from up to down (or back) it is the half turn about the east-west axis. The item stores the
  facing it was set up with alongside the parts.
- **D10 Pushing.** At each step the head pushes the blocks in front of it in the direction it is
  moving, using the game's own push rules (at most 12 blocks, the usual blocks that can't be moved
  or that break). This mod's own rules apply too: an open piston hit from the side splits. Where
  the shaft bends, the head moving into the elbow's block pushes what was there the elbow's new
  way, so a block pushed along the shaft turns with it and stays just in front of the head.
- **D11 Blocked.** If the head can't move, extension stops where it is and waits. While power
  stays on it tries again every few ticks, so clearing the obstruction lets it carry on.
- **D12 Timing.** Each step takes as long as one move of an ordinary piston (2 ticks), and uses
  the game's own moving-block animation. The very last step back, into the base, is not drawn
  moving: the head just goes. (The game draws its own piston's last step by making the base a
  moving block for a moment, which would lose what a telescoping piston's base holds.)
- **D13 Reversing.** Losing power, even while extending, starts folding it back step by step
  along the same path. Getting power back, even while folding, starts extending again from where
  it is.
- **D14 Sticky.** The head of a sticky telescoping piston pulls the block it touches back
  with it, one step at a time, all the way along the path. As with a sticky piston, it leaves that
  block behind if the block can't be pulled. The block it touches is the one in front of its
  plate, which faces the way the shaft goes on, so the block follows the shaft back round its
  bends and ends just in front of the base.
- **D15 The unfolded assembly can't be moved.** Other pistons can't push or pull any part of the
  assembly, as with the game's own extended piston. The 0.2.0 side-split does not apply to the
  assembly. (The parts' push reaction is the game's `IMMOVEABLE`, its name in 26.3 for what
  older versions called `BLOCK`.)
- **D16 Shapes.** The shaft is 4 pixels thick, like the game's piston arm. An elbow is two half
  shafts meeting at a cube, and the head is a 4-pixel plate on a shaft. You can only walk into or
  select what you can see. A head that stops on an elbow's block is bent like the elbow: its plate
  faces the elbow's new way, and its rod goes back the old way through a cube. So the head block
  has two directions, the way it faces and the way back, not just a facing.
- **D17 Recipes.** As in the brief. The bent expander takes its redstone in any of the four
  rotations of the L shape, and the items made are all the same. Its direction is set when it is
  installed (D2), not by the recipe.
- **D18 Looks.** The shaft and head use the game's piston pictures by id (`piston_side`,
  `piston_top`, `piston_top_sticky`), as the 0.3.0 halves do. The expander items are original
  pictures drawn in the game's style. The elbow's cube uses the game's `piston_bottom` by id,
  so it needs no picture of its own. No picture of the game's is copied. While any of it is out,
  the base looks like the game's pushed-out piston base (its `piston_base` model) with the mark.
  The mark lies the same way on all four sides, its long side across the piston, as on the item.
  (Changed in milestone 3: on the sides it lay along the piston.)
- **D19 A folded telescoping piston can't be pushed.** The game's pistons don't move blocks that
  have a block entity, and a telescoping piston keeps its expanders in one, folded or not. So
  unlike the game's own folded piston, other pistons can't push it, and slime doesn't carry it.
  Accepted: making it movable would mean carrying its expanders through the move by hand.
- **D20 Power.** A telescoping piston is powered just when the game's own piston in its place would
  be: power into any side but its front, or into the block above it (the game's quasi-connected
  rule). It asks the game's own code (`PistonBaseBlock.getNeighborSignal`), so it follows any
  change to that rule.
- **D21 Carrying and pushing entities.** The moving head and the blocks it pushes push entities
  as the game's moving blocks do, with the game's own code (`PistonMovingBlockEntity`'s tick):
  what stands on a head going up rides it to the top and ends standing on the plate, and what is
  in front of it is shoved along ahead of it. A moving block pushes half a block each tick it
  ticks. A step is 2 ticks, and the game had ticked it only once when the step ended, so before
  the fix it pushed half a block a step: in a playtest a player on a piston facing up was left
  behind. Each moving block now gets its second tick before it arrives. The players' computers
  aren't sent these moving blocks (the game sends its own piston's through block events), so a
  player the server moves is teleported to where it put them. The game test
  `what_stands_on_the_head_is_carried_and_what_is_in_front_is_pushed` failed before the fix (run
  50877936551: an armor stand ended a block up of four, inside the shaft; a pig with no AI at
  the base's height; one in front, part way along inside the shaft) and passes with it (run
  50878354184, on main at d70d3b0).

- **D22 Placing expanders.** jes: "we want to be able to put piston expanders next to an
  unconnected piston part and have it on the ground, once both ends are attached it
  assembles". The expander items keep their ids and are now block items: used on anything but a
  piston, they place a loose expander block (`loose_expander`, `loose_bent_expander`).
  Right-clicking a folded piston still installs (D1), and that comes first. On a piston that is
  out, or sneaking on a piston of the game's, an expander still says why it does nothing (D1,
  D7) and isn't placed; on the air, or where it can't be placed, it says where it goes ("Piston
  Expanders go into a folded piston, or on the ground between a Piston Back and a Piston
  Front"). A straight one lies along the axis of the face it is put against, like a log. A bent
  one has one end pointing at the block it was put against, and the other toward where the
  player looks: of the four ways at right angles to the first end, the nearest (D2's rule,
  `ExpanderPath.bendToward`). Sneak-right-click a loose bent one with an empty hand to turn
  that second end to the next way at right angles to the first, in the game's order (down, up,
  north, south, west, east, round again). They look like the shaft and the elbow (the same
  models, so the game's piston pictures by id, D18), but are fatter to click and to bump into:
  8 pixels across, where the rod is 4. They are ordinary blocks: pistons push and pull them,
  slime carries them, an explosion may destroy them as it does any block, and each drops its own
  item. They are quickest to break with an axe.
- **D23 Building on the ground.** A lone Piston Back, loose expanders and a lone Piston Front or
  Sticky Piston Front, lined up, are a telescoping piston in pieces. With no expanders between
  them a Back and a Front are a piston of the game's, as in 0.1.0.
- **D24 Lining up.** The chain is walked from the Back at P facing F, starting at P+F. Each block
  must have an end back toward the block the walk came from: a straight one lies along the way
  the walk is going, and the walk goes on; a bent one has one of its ends toward the walk, and the
  walk turns to its other end (either end may be the one it comes in by). The walk must end at
  a Front facing the way the walk is going as it arrives there. Zero expanders is the 0.1.0
  snap, unchanged. Anything else, a gap, an expander turned the wrong way or lying across, or
  a Front facing another way, and nothing happens: the pieces just lie there. More expanders
  than the limit (D6, the synced config's `maxExpanders`) and nothing happens either, but players
  within 16 blocks are told on the action bar ("That piston would have 33 expanders; it can't
  hold more than 32").
- **D25 When it is checked.** Whenever a Back, a Front or a loose expander is placed, set by a
  command, pushed into place or pulled into place, in any order, it looks for a whole chain
  through it on the next tick, as a lone half did in 0.1.0 (the same hook). From that block the
  chain is followed back to a Back: behind a Front, out of either end of an expander. Then it is
  walked forward from the Back (D24). Turning a loose bent expander (D22) checks too, though
  only placing, pushing and pulling were asked for: a chain one turn from lining up should
  complete when it is turned.
- **D26 What it makes.** The chain becomes a telescoping piston pushed all the way out, just
  where it was built: the Back is its base (sticky if the Front was), holding the chain's parts
  as installed parts are held, and all the way out; each expander becomes the block of shaft or
  elbow the piston would have put there, and the Front its head. Every block is replaced in place
  and only then are the neighbours told, so nothing drops and no item is made or lost. It stays
  all the way out for the tick it is made in, and from the next follows its power: with none it
  folds in, step by step as usual (D12); with power it stays out.
- **D27 Telescoping Piston items from 0.3.0.** They still place, keeping their parts and turning
  them with the piston (D9), and work as before. Nothing makes new ones: there is no recipe, and
  breaking drops the pieces (D8). Creative pick-block still gives one, holding the parts.

## Where it lives

- The path (D2, D5, D6's check, D9's turn): `ExpanderPath`, which has no game classes and is unit
  tested in `ExpanderPathTest`. `ExpanderPath.unfold(facing, parts)` gives the blocks from base
  to head; `check` says what is wrong with a path; `rotate` turns it; `bendToward` picks a bend.
- Installing and taking off (D1, D3, D5, D7) and the length limit's config (D6):
  `Expanders`. It listens for NeoForge's `PlayerInteractEvent.RightClickBlock`, since the game's
  piston has no hook for using an item on it, and cancels the click only on a piston. What the
  action bar says is chosen there too (`installedMessage`, `takenOffMessage`,
  `missedUseMessage`) and sent by `Expanders.tell`. A click that nothing else took reaches the
  item, `ExpanderItem` (`useOn` for a block, `use` for the air), which says the hint; the game asks
  the item only after the block clicked has passed, which is why chests and doors still open.
  The words are in `lang/en_us.json`; `AssetsTest` checks every message the code names is there.
- What a telescoping piston holds, and its movement (D10–D14, D20, D21): `TelescopingPistonBlockEntity`.
  It keeps the parts and the progress, how many blocks of the path beyond the base are taken (0
  folded, parts + 1 all the way out), and ticks on the server: a step every 2 ticks toward all the
  way out when powered and toward folded when not. Its `moveBlocks` is the game's
  `PistonBaseBlock.moveBlocks` for a resolver already resolved; the game's
  `PistonStructureResolver` finds what to push or pull. The block is `TelescopingPistonBlock`
  (with `extended` for the look). The power rule is read through `mixin/PistonBaseBlockAccess`.
- Loose expanders (D22): `LooseExpanderBlock` (`loose_expander`) and `LooseBentExpanderBlock`
  (`loose_bent_expander`), placed by `ExpanderItem` (now a `BlockItem`), which first leaves the
  click to `Expanders` on a folded piston and says `Expanders.refusedUseMessage` on one that is
  out. Their blockstates name the shaft's and elbow's models; their loot tables
  `data/pistonbreaking/loot_table/blocks/loose_*expander.json` drop the items.
- Building on the ground (D23 to D26): the rule is `ChainRule`, which has no game classes and is
  unit tested in `ChainRuleTest`. Its input is a lookup from a position to what is there (a back
  and its facing, a front, its facing and whether sticky, a straight expander and its axis, a bent
  one and its two ends, or anything else); `walk` gives the chain's parts or why there are none,
  and `backsFor` finds the Backs a chain through a block could start at. `Assembly` reads the
  world for it, is called from the scheduled tick of `PistonHalf`, `LooseExpanderBlock` and
  `LooseBentExpanderBlock`, and makes the piston (`Assembly.build`, with
  `TelescopingPistonBlockEntity.assembled`). With no expanders it calls `PistonHalf.snapPair`,
  the 0.1.0 snap.
- Falling apart (D8): `TelescopingPistonBlock.getDrops` and `fallApart`; creative pick-block:
  `TelescopingPistonBlock.getCloneItemStack`.
- The unfolded blocks (D8, D15, D16): `TelescopingHeadBlock` (`telescoping_head`,
  `sticky_telescoping_head`), `ExpanderShaftBlock` (`expander_shaft`) and `ExpanderElbowBlock`
  (`expander_elbow`), all `ExpanderPartBlock`s, which check that they still belong to a piston and
  break their piston when broken. `Telescope.owner` follows a part back to its base. Their
  models are `models/block/expander_*.json` and `*telescoping_head_plate.json` (`expander_base_rod`
  fills the pushed-out base's open face), all naming the
  game's piston pictures; `tools/render_preview.py` checks those pictures exist in the game and
  draws a short assembly.
- What the item carries (D9, D27): the `pistonbreaking:expanders` component, `ExpanderParts`.
  Pick-block puts it on; `TelescopingPistonItem` lists it in the tooltip. The 0.3.0 loot tables
  that copied it onto the drop are gone (D8).
- Recipes (D17): `data/pistonbreaking/recipe/*piston_expander*.json`.
- Pictures (D18): `tools/make_expander_textures.py` draws the expanders and the mark. The
  folded piston names the game's `block/piston` and `block/sticky_piston` models and adds the mark;
  pushed out, it names `block/piston_base`.
- The preview (D4): `ExpanderPreview` decides which outlines and what colours, with no game
  classes, and is unit tested in `ExpanderPreviewTest`; it also runs the tooltip's repeats
  together. The client-only `client/PistonBreakingClient` (an `@Mod` for the client dist only)
  and `client/ExpanderPreviewRenderer` draw them through NeoForge's
  `ExtractBlockOutlineRenderStateEvent`. Nothing else refers to the `client` package, so a
  dedicated server never loads it. The parts reach the client in the block entity's update tag.
- Tooltips: `ExpanderItem` (how to use an expander, D1–D3) and `TelescopingPistonItem` (its
  parts).
- Pictures for checking by eye: `tools/ExpanderExamples.java` lays out the brief's examples with
  `ExpanderPath.unfold`; `tools/render_preview.py` draws them from two sides with the mod's real
  models and blockstates, and fails if the models don't join up along the path or the mark lies
  the wrong way. CI uploads them in the `piston-breaking-preview` artifact, only on a run started by hand.
- In-game tests: `GameTests.java`. The movement tests run in a 16-block space,
  `structure/gametest_big.nbt`, written by `tools/make_empty_structure.py`. The tests of what
  the action bar says use `GameTests.WatchedPlayer`, a fake player that keeps what it is told
  and counts the screens it is shown.

## Progress

Milestone 1 (done): the path model, the expander items and recipes, installing and taking off,
the telescoping piston blocks and what they keep, the drop and placing it again.

Milestone 2 (done): the movement (D10–D14, D20), the unfolded blocks and their shapes (D15,
D16), breaking any of it and explosions (D8), no orphaned shaft, saving and loading part way
out, and sneaking to take a part off with an expander in hand (D3).

Milestone 3 (done): the preview (D4) and the tooltip's shorter one, tooltips on the expanders,
the mark lying the same way on every side, and pictures of the expanders, the folded pistons and
the brief's examples drawn from the mod's models in CI.

After 0.3.0 (done): placing expanders as loose blocks (D22), building a telescoping piston on the
ground (D23 to D26), falling apart when broken (D8, revised), and the 0.3.0 items (D27). The rule
is unit tested in `ChainRuleTest` (15 tests: no expanders, straight, a bend either end in, a
vertical bend, a Front facing the wrong way, a straight lying across, a bend turned away, gaps,
the length limit, a loop of bends, and finding the Back from every block of a chain). In-game
tests: three chains put down in different orders (Back first and the Front last, straight; the
Front first and an expander last, with a bend across; the expanders first and the Back last,
with a bend up), none assembling before its last piece, each seen all the way out where it was
built and then folding with no power, and one broken into exactly its pieces; a plain and a
sticky chain assembled with power, staying out, the sticky one pulling a block back; a bend
turned away, a gap, a straight lying across and a wrong-way Front staying as they lie, beside a
control that assembles; a chain as long as the limit assembling beside one a part longer that
doesn't; a loose expander pushed into a gap by a piston of the game's completing a chain;
breaking loose expanders; placing straight ones against three faces and bent ones from the
face and the look, and turning one with a sneaking empty hand; creative pick-block; a 0.3.0
item placed, powered, folded and broken; and every drop counted exactly by item, at the base,
for a folded piston, a sticky one, a shaft, a head, a base and an explosion. All passed in CI
run 50882484579: 53 unit tests and 51 in-game tests. Each gate was seen to fail with its
feature broken on purpose, on throwaway branches since deleted: run 50882991899 (the walk
ignoring how the pieces line up: `aStraightExpanderLyingAcrossTheChainDoesNotFit`, "expected:
<MISALIGNED> but was: <null>", and "chains_that_do_not_line_up_stay_apart: A chain that doesn't
line up changed: at 1, 1, 9 is pistonbreaking:telescoping_piston[...], not the piece
pistonbreaking:piston_back[facing=east]"); run 50882997976 (falling apart one item short, no
Back: 4 tests, e.g. "Breaking a piston built from pieces dropped {piston_front=1,
piston_expander=2, bent_piston_expander=1}, not {piston_back=1, ...}"); and run 50883005310 (no
check after a push or pull: 7 tests, among them "a_pushed_expander_completes_a_chain: After the
expander was pushed in: at 3, 1, 4 is pistonbreaking:piston_back[facing=east], not a
telescoping piston" and the 0.1.0 and 0.2.0 tests of halves pushed, pulled and carried on slime).

Not tested after 0.3.0: the action bar line for a chain over the limit (the game's stand-in
player isn't among a world's players, so it is never told), how the loose expanders look and
how easy they are to click in a game window, and pulling a loose expander into place (it runs
the same hook as pushing, which is tested, and as a pulled Front, which is tested for 0.2.0).

Not seen in a game window: a real player carried up (D21: the tests carry an armor stand and a pig, not a player), the preview outlines (the client side is only seen to load, in a
client run with no window), how the moving parts and the bent head look, whether the
animation runs smoothly, and the action bar messages and the install click (the tests see the
messages a fake player is sent, not a screen, and don't hear the sound). The pictures are drawn by the repository's own simple renderer, not the
game's: no lighting beyond a shade per side, and the items flat. Not tried: real multiplayer, a real server
restart (the tests save and load the block entity in place instead), a path running into chunks
that aren't loaded, and pistons from other mods.

## From the brief

The important points, quoted verbatim: "When fully retracted, the entire assembly
occupies ONE BLOCK", "Reject paths that intersect themselves or pass through their own base",
"Extended segments belong to their originating piston and must not duplicate items or become
orphaned", "Keep path calculation separate from world mutation", "default of at least 32
segments".
