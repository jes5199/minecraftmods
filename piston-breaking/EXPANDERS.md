# Telescoping pistons: expanders

The design is Bob's, passed on by jes in tg 23238 and 23239 on 2026-12-20. The brief is quoted at the end.
This file records every decision the brief leaves open. Each one is numbered (D1, D2, …) so Bob's
playtest notes can point at it, and each says where in the code it lives, so it is easy to change.

## Parts

- **Piston Expander** (straight): one more block of shaft in the direction the head is already
  going.
- **Bent Piston Expander**: one more block of shaft, after which the head turns 90°.
- **Telescoping Piston** and **Sticky Telescoping Piston**: an ordinary piston with at least one
  expander installed. Folded up it is one block and looks like the game's piston, with a mark showing
  that it holds expanders.

## Decisions (easy to revise)

- **D1 Installing.** Right-click a folded piston (plain or sticky, or one that is already
  telescoping) with an expander to add that part to the end of its path. In survival this uses up
  one expander. The first expander turns a plain piston into a telescoping one.
- **D2 Which way a bend turns.** The bend turns toward the direction you are looking: of the four
  directions at right angles to the shaft at that point, the one closest to where you look. Up and
  down count, so a bend can turn vertically. Hold the bent expander and the preview (D4) shows the
  turn before you click.
- **D3 Removing.** Sneak and right-click a folded telescoping piston with an empty hand to take
  off the last part and get it back. Once the last expander is off, the block is an ordinary piston
  again.
- **D4 Preview.** Look at a telescoping piston, or at a plain piston while holding an expander, and
  the programmed path shows as see-through outlines. The part you are about to add shows in a
  different colour, and in red if it is not allowed (D5, D6). A shorter preview also shows in the
  hotbar tooltip of a telescoping piston item.
- **D5 Self-crossing.** A part is refused when you try to install it if the path would then
  cross itself or pass through the base. You get a message, and the item is not used up.
- **D6 Length limit.** At most 32 expanders by default (`maxExpanders` in the server config,
  1–256).
- **D7 Changes only when folded.** You cannot add or remove parts while the piston is out or
  moving.
- **D8 Breaking.** Breaking the base, or any part of the unfolded assembly, folds the whole
  assembly away at once, with no item drops for the shaft. The base drops as one Telescoping Piston
  item that keeps its expanders (you can see them in the tooltip), so nothing is lost or copied.
  Explosions are treated the same way.
- **D9 Placing a configured piston.** The path turns with the piston. It is stored relative to the
  direction the piston faced when it was configured, so placing the piston facing another way
  rotates the whole path with it.
- **D10 Pushing.** At each step the head pushes the blocks in front of it in the direction it is
  moving, using the game's own push rules (at most 12 blocks, the usual blocks that can't be moved
  or that break). This mod's own rules apply too: an open piston hit from the side splits.
- **D11 Blocked.** If the head can't move, extension stops where it is and waits. While power
  stays on it tries again every few ticks, so clearing the obstruction lets it carry on.
- **D12 Timing.** Each step takes as long as one move of an ordinary piston (2 ticks), and uses
  the game's own moving-block animation.
- **D13 Reversing.** Losing power, even while extending, starts folding it back step by step
  along the same path. Getting power back, even while folding, starts extending again from where
  it is.
- **D14 Sticky.** The head of a sticky telescoping piston pulls the block it touches back
  with it, one step at a time, all the way along the path. As with a sticky piston, it leaves that
  block behind if the block can't be pulled.
- **D15 The unfolded assembly can't be moved.** Other pistons can't push or pull any part of the
  assembly, as with the game's own extended piston. The 0.2.0 side-split does not apply to the
  assembly.
- **D16 Shapes.** The shaft is 4 pixels thick, like the game's piston arm. An elbow is two half
  shafts meeting at a cube, and the head is a 4-pixel plate on a shaft. You can only walk into or
  select what you can see.
- **D17 Recipes.** As in the brief. The bent expander takes its redstone in any of the four
  rotations of the L shape, and the items made are all the same. Its direction is set when it is
  installed (D2), not by the recipe.
- **D18 Looks.** The shaft and head use the game's piston pictures by id (`piston_side`,
  `piston_top`, `piston_top_sticky`), as the 0.3.0 halves do. The expander items and the elbow hub
  are original pictures drawn in the game's style. No picture of the game's is copied.

## From the brief

The important points, quoted verbatim: "When fully retracted, the entire assembly
occupies ONE BLOCK", "Reject paths that intersect themselves or pass through their own base",
"Extended segments belong to their originating piston and must not duplicate items or become
orphaned", "Keep path calculation separate from world mutation", "default of at least 32
segments".
