# Scarier Skies

A client-only NeoForge mod for Minecraft 26.3 (NeoForge 26.3.0.102, Java 25).

jes: "every cloud that can fit it has the face of a hostile mob". He chose the carved look: the
face's eyes and mouth are cut out of the cloud as holes, so the sky shows through them.

Put the jar in a client's `mods` folder. Servers don't need it, and a client with it can join any
server: the mod sends nothing over the network. A dedicated server that has the jar builds nothing
from it (its one class is `@Mod(dist = Dist.CLIENT)` and its one mixin is in the client list).
NeoForge 26.3 has no `displayTest` setting any more; a mod with no network traffic is never asked
for by a server.

## How it works

The game draws its clouds from one picture, `textures/environment/clouds.png` (256 × 256 in the
game's own resources). Each pixel is a cloud cell 12 blocks across and 4 blocks thick; pixel u
runs east and v runs south, and the picture repeats across the sky. When the game reads the
picture (at start-up and on every resource reload), `CloudRendererMixin` takes the cells the game
packed, cuts the faces into them (`SkyCarver`, `CloudFaces`), packs them again the way the game
does (`CellPacking`), and hands them back. The skins come through the same resource manager, so a
resource pack's clouds and skins are the ones used, and a missing skin just means that mob is left
out. The game logs `Scarier Skies: carved N faces into the clouds`. With the game's own clouds,
N is 25.

The cell's colour is never used by the game when it draws, so the mod only changes which cells
exist.

## Decisions

Numbered so they can be changed one at a time. Each says where it lives.

1. **One face per blob.** A blob is a group of cloud cells joined side by side (not corner to
   corner), across the picture's edges too, since the sky repeats. The face goes at the middle of
   the blob's largest fully-cloud square (rounding toward the north-west), ties going to the
   square furthest north, then furthest west. (`CloudFaces.labelBlobs`, `faceSquares`)
2. **8 × 8 if it fits, else 6 × 6, else none.** A blob whose largest square is at least 8 cells
   across gets the whole 8 × 8 head front; one at least 6 across gets a 6 × 6 crop; a smaller blob
   gets no face. The game's own clouds have 3 blobs that fit 8 × 8 and 22 more that fit 6 × 6.
   (`CloudFaces.BIG`, `SMALL`, `faceSize`)
3. **The 6 × 6 crop is columns 1–6, rows 2–7 of the head front**: it drops the outer columns and
   the top two (forehead) rows, and keeps the eyes and mouth. (`CloudFaces.CROP_COLUMN`,
   `CROP_ROW`, `crop`)
4. **The mob is chosen by a hash of the face square's position**, so the same cloud always has
   the same face: `((u × 73856093) ^ (v × 19349663) ^ 0x5F3759DF) & 0x7FFFFFFF`, modulo the
   number of faces whose skins could be read, in the order of decision 8. (`CloudFaces.mobIndex`)
5. **Dark pixels are cut.** Each face's brightness (0.299 R + 0.587 G + 0.114 B) is measured from
   its own darkest pixel (0) to its brightest (1); a pixel below 0.4 is cut away. A face of one
   colour all over has no features and is not cut. (`CloudFaces.CARVE_DARKER_THAN`, `keepMask`)
6. **Dark faces have their bright eyes cut instead.** The spider and the enderman are mostly
   black, so their features are the bright eyes: a pixel at 0.55 or brighter is cut.
   (`CloudFaces.CARVE_BRIGHTER_THAN`, `MobFaces.SPECS`'s `dark`)
7. **The face's top row lies along the square's south edge**, its left column along the west.
   Someone facing north and looking up sees south at the top of their view and east on their
   right, so the face reads upright and unmirrored to them. Facing south it is upside down;
   facing east or west, on its side. (`CloudFaces.cellOf`)
8. **The faces**, from the head front (the 8 × 8 at (8, 8) of a 64-wide skin, with the hat layer
   at (40, 8) drawn over it where the mob has one): creeper, zombie, skeleton, spider (its face is
   at (40, 12), with `spider_eyes.png` over it), enderman (with `enderman_eyes.png`), blaze,
   wither skeleton, husk, stray (with `stray_overlay.png`) and drowned (with
   `drowned_outer_layer.png`). The piglin is left out: its head is 10 wide and reads poorly. A
   skin wider than 64 pixels (a high-resolution pack) is read at its scale. (`MobFaces.SPECS`,
   `patch`)
9. **The cells are packed again the way the game packs them.** Each cell keeps its colour; its
   four "this neighbour is empty" flags are worked out anew, so the game draws the sides of the
   holes. Like the game, east and west neighbours wrap by the picture's height (the same thing on
   a square picture). (`CellPacking.repack`)
10. **If anything goes wrong, the clouds stay as they were** and the game logs a warning.
    (`CloudRendererMixin`)

## Building and checking

CI (`.github/workflows/build.yml`) is the compiler; nothing is built locally.

- `build (scarier-skies)`: builds the jar (artifact `scarier-skies-jar`) and runs the unit tests,
  which use made-up maps and faces only (`src/test/java`).
- `scarier-skies-client`: starts the real game client under a virtual screen with software
  OpenGL (`tools/smoke_client.sh`), waits for `Scarier Skies: carved N faces into the clouds`
  with N > 0, checks it is still running 30 seconds later with no crash, and stops it. Then it
  starts the dedicated server's side without a world (`gradlew runServerData`) and checks that it
  found the mod and built nothing from it (`tools/check_server_side.sh`).
- `scarier-skies-preview`: takes `clouds.png` and the skins from Mojang's client jar, runs the
  mod's own carving code on them (`tools/CarvePreview.java`, which also checks that the carved
  cells are exactly what the game would read from the carved picture), and draws the clouds
  before and after from the ground (`tools/render_sky_preview.py`). The pictures are uploaded as
  `scarier-skies-preview` (kept one day) only on a run started by hand (workflow_dispatch). They are made from Mojang's textures: download them, then
  delete the artifact; never commit them.

## What was checked for 0.1.0

- The unit tests (30) pass. The real client started on a GitHub runner under Xvfb: the game's
  OpenGL backend found no GLX visual there and it fell back to Vulkan in software (Mesa's
  lavapipe), carved 25 faces (`Scarier Skies: carved 25 faces into the clouds`), and was still
  running 30 seconds later. The preview, with the same code on the game's own clouds, also carved
  25: 3 of 8 × 8 and 22 of 6 × 6, 326 cells cut. The dedicated server side found the mod and built
  nothing from it.
- Each gate was seen to fail on a throwaway branch since deleted, CI run 50877269645: with the
  mixin given no faces, `The client carved 0 faces: expected more than 0`; with the orientation
  test expecting the face's top-left at the north-west, `theFacesTopRowLiesAlongTheSouthEdgeAndItsLeftOnTheWest()
  FAILED ... array contents differ at index [180]`.
- Not checked: nobody has looked at the carved clouds in a game window. The client start only
  shows that the game carved its map and kept running at the title screen; the pictures come from
  the repository's own renderer, not the game's.
