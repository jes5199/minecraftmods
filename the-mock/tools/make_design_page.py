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
def uri(name): return "data:image/" + name.rsplit(".", 1)[1] + ";base64," + base64.b64encode((art / name).read_bytes()).decode()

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
 ("21832", "the corners are purple frames that hold eyes of mocker. this changes the way strongholds are generated"),
 ("21833", "correct: you must go through the Mock to reach the End"),
 ("21834", "there should be two new crafting recipes: 1. obsidian slabs 2. crying obsidian from 3 obsidian slabs on top of each other"),
 ("21838", "the eye of mocker is displayed with a weird aspect ratio in the artifact"),
 ("21852", "in creative mode should we be able to make a portal and activate it with a flint and steel"),
 ("21855", "yes we should allow flint and steel as well"),
 ("21860", "minecraft: we should add mockerite versions of netherite weapons"),
 ("22092", "okay. we want to make an animated version and we want it tile better so it looks like one big pattern"),
 ("22096", "also we want horizontal portals to work! (thanks for your help it's amazing, I have a well-entertained 8 year old)"),
]
# A line under a message, where it needs one.
RULE_NOTES = {"22096": 'Built: the same frame, with crying obsidian in the same places, may lie flat. It lights the same two ways, with a Mocker pearl or flint and steel. Chosen without jes: lying flat, the top of the drawing may point any of the four ways along the ground, and the mirror image is allowed too, since a flat frame can be looked at from above or below. So "the bottom row" and "the right wall" are whichever sides they are in the drawing as it lies. The surface lies flat in the middle of the block and is still one big moving pattern, whichever way the long side runs. Going through a flat portal builds a flat one on the other side, level with the ground, with ground under it; coming back brings you out of the one you went into. A flat portal goes out when its frame is broken, and not when a block is put over it. Tested in the game (CI run 48212972425: 42 unit tests, 22 in-game tests): flat frames laid two different ways light, one with a pearl and one with flint and steel; a flat frame with one wrong block doesn\'t; a pig goes through a flat portal to the Mock and back. With flat frames not looked for, on purpose, both new in-game tests failed (run 48213216487). Not seen in a game window. Not tried: a flat portal built in the air. A player who is not in creative mode has to stay in a portal for 4 seconds, so one who falls through a flat portal with nothing under it will not be taken anywhere.', "22092": "About the lit portal's surface. Built: the lit surface is now one picture 2 blocks wide and 3 tall, the size of the opening, and each of the six portal blocks shows its own piece of it. It moves: 32 frames, 2 game ticks each, 3.2 seconds for one round, blended between frames, in the same blues and purples. It has no middle and no seams, and the last frame runs into the first. A block's piece comes from where it stands in the world, so two portals side by side would also fit together. Tests check that there are no seams, that the film loops, and that a lit portal's six blocks show six different pieces. A portal lit with an older version shows the same piece on every block until it is lit again. Seen only as pictures drawn by the same script, not in a game window.", "21860": "Not built. Four questions are with jes first: 45 to 48.", "21852": "A question from jes. boss-clod answered that a Mocker pearl lights it as built, and asked whether flint and steel should too.", "21838": "About this page, not the mod. Fixed: every picture now keeps its own shape, with square pixels."}
MEANS = [
 ("The Mock", "is the mod's name and also a dimension, \"mostly purple\".", "21742, 21745"),
 ("Mockermen", "are like Endermen, but blue. They never teleport. They move twice as fast as an Enderman.", "21742"),
 ("Mocker pearls", "are a new item. A Mockerman gives one 1 time in 10.", "21744, 21746"),
 ("The Mocker Dragon", "is a boss. Beating it gives 2 Mocker pearls, or 3 pearls 1 time in 10.", "21747"),
 ("The Sift", "is another place. A portal to the Mock can only be made there, and only works there. jes says it is part of the unmodded game. It has been announced but not released, so it is not in Minecraft 26.3, the version this mod is built for.", "21748, 21781, 21782"),
 ("Until the Sift exists,", "you get to the Mock from the Overworld.", "21787"),
 ("The portal", "is a frame of crying obsidian in the pattern of the diagram, 4 wide and 5 tall. The bottom row may be obsidian except its leftmost block, and the right wall except the block second from the bottom.", "21749, 21774, 21775, 21777, 21779"),
 ("A new End portal", "in the Overworld: a ring 5 by 5 with eyes of ender along the sides and an eye of mocker at each corner. It is the stronghold's own portal with 4 new corner frames.", "21761, 21825, 21832"),
 ("An eye of mocker", "is its own item, crafted from a Mocker pearl and blaze powder in any arrangement, as an eye of ender is from an ender pearl.", "21770"),
 ("\"The portal stands up like a normal portal\".", "This was first read as being about the new End portal. It is about the portal to the Mock, which stands upright. The End portal is the stronghold's, which lies flat.", "21771"),
 ("\"You place the eyes on other blocks on end portal frames\",", "and \"the corners are purple frames that hold eyes of mocker. this changes the way strongholds are generated\". The new End portal is the stronghold's own portal, lying flat. Its 12 frames take Eyes of Ender as always. The mod adds a new block, a purple frame that holds an eye of mocker, and strongholds are generated with one at each of the 4 corners. That makes a ring of 16 frames.", "21808, 21832"),
 ("\"You must go through the Mock to reach the End\".", "All 16 eyes are needed to open the portal. 12 Eyes of Ender alone no longer open it. Confirmed by jes.", "21833"),
 ("Obsidian slabs:", "two new crafting recipes, \"obsidian slabs\" and \"crying obsidian from 3 obsidian slabs on top of each other\". Assumed to belong to this mod. Built.", "21834"),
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
 "The pearl can't be thrown. Since slice 2 it lights the portal to the Mock. Since slice 4 the eye of mocker goes into the purple frames of the End portal.",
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
# Slice 3 as built, and the obsidian slabs. Keep these the same as THE-MOCK.md.
S3_JES = ['Beating the Mocker Dragon gives 2 Mocker pearls, or 3 pearls 1 time in 10 (21747).', 'jes said go on the dragon (21826).']
S3_ASSUMED = ['It is an Ender Dragon in every way but its colours and what it leaves: the same shape, 200 health, flying, attacks, and the same 200 ticks of dying (question 24).', 'There is one dragon, over the middle of the Mock (x 0, z 0). It appears 40 blocks over the ground when someone first comes near. If the middle has no land, a round floor of Mock Stone 17 blocks across is built there at height 96 (question 22).', "The pearls drop where the dragon finishes dying. If there is nothing but air beneath, the pearls hang in the air there and don't fall out of the world (question 25).", 'After it is beaten no other dragon comes by itself. Using a Mocker pearl on Mock Stone within 8 blocks of the middle calls it back, and uses up the pearl. It pays out every time. A pearl used while the dragon lives, or farther from the middle, does nothing and is kept (question 23).', 'The /kill command removes the dragon with no pearls, and counts as the fight ended.', "Dragons can't break Mock Stone or the portal to the Mock.", 'Its skin is its own picture, 256 by 256, drawn by the script: blue hide, purple wings and belly, pale spines, glowing eyes.']
S3_FOUND = "In this version of the game a block only counts as land, for the game's record of how high the ground is, if it is listed in a tag. Mock Stone wasn't listed, so the game thought the Mock had no ground: the record said -64 where the land topped out at 188. A dragon steers by that record, so it would have flown to the bottom of the world to land and to die. Fixed by adding Mock Stone to the tag, and a test now checks that the record agrees with the blocks. This also affected slice 2: a portal built on arrival now finds the ground by reading the blocks themselves."
S3_TESTED = [('300 dragons die over a floor.', 'Every one leaves 2 pearls, and between 27 and 35 of them left a third in the runs so far (the test accepts 10 to 55; one in ten would be 30). Control: no pearls lie there before, none drop before a dragon has finished dying, and the pearls fall to the floor.'), ('A dragon dies with nothing under it.', 'It leaves one pile of 2 or 3 pearls hanging at the height it died. Control: over a floor, in the test above, the pearls fall.'), ("The Mock's own dragon.", "None is there before the middle of the Mock wakes. Then exactly one appears over it. A pearl used in the middle while it lives is kept. A player's blow to the head puts it in its dying phase with health left, and it pays nothing until it has finished dying. Then it leaves 2 or 3 pearls, and 5 seconds later no second dragon has come. A pearl used 17 blocks from the middle doesn't call it. A pearl used in the middle does, and is used up. A second pearl is kept. Exactly one new dragon comes. Removed with /kill, it leaves no pearls and the fight is over."), ("The game's record of heights agrees with the blocks in the middle of the Mock,", "and the game counts Mock Stone as land and as a block dragons can't break. Control: it doesn't count the portal's surface as land, and dragons can break plain stone.")]
S3_RED = 'Seen to fail (run 47991571858, on a throwaway branch since deleted): with three rules broken on purpose, "always 2 pearls", "the dragon returns uncalled" and "there is always ground below", all three in-game tests and two unit tests failed. The check on the record of heights has not itself been seen to fail as a test, but the same lookup was logged returning -64 before the fix.'
S3_NOT = ['Nobody has seen the dragon in a game window: its skin, where its eyes sit, or whether it draws at all.', 'It has no boss bar and no music.', 'As it dies it does not dissolve or throw rays of light as the Ender Dragon does. It just vanishes.', 'No real fight has been played. The test stands the dragon still for its death, where a real one flies to the middle first.', 'Its flying over floating islands has never been watched. It steers by the height of the land.', 'Where the fight has got to is saved with the world, but saving and loading again has not been tested.']
SLAB = ['A new block, the obsidian slab. The unmodded game has none.', 'Recipe 1: 3 obsidian in a row make 6 obsidian slabs, as every other slab is made.', 'Recipe 2: 3 obsidian slabs one above another, in one column of the grid, make 1 crying obsidian.', 'The slab is as hard and as blast-proof as obsidian.', 'The sums: 3 slabs are 1.5 obsidian, so each crying obsidian costs 1.5 obsidian. The 8 crying obsidian of the portal to the Mock cost 12 obsidian.']
# Slice 4 as built: the new End portal. Keep these the same as the "Slice 4 as built" section of THE-MOCK.md.
S4_OLD = "A stronghold whose portal room was generated before version 0.2.0 was added has no purple frames. All 16 eyes are needed, so in such a world the End can no longer be reached at all, unless a player in creative mode places purple frames. This includes worlds made with release 0.1.0, if a stronghold's portal room was already generated there. A portal room that is generated after 0.2.0 is added gets its purple frames, in an old world too."
S4_OLD_DEFAULT = "this is accepted, and the new End portal is for new worlds only. Two other ways are offered to jes in question 43: a crafting recipe for purple frames, or purple frames that appear at the corners when a player first uses an eye on an old ring."
S4_JES = ["The ring is jes's drawing: Eyes of Ender along the sides and an eye of mocker at each corner (21761).", "It is the stronghold's own portal. The eyes are used on the frames where they stand, and nothing is mined (21808, 21825, 21828).", '"The corners are purple frames that hold eyes of mocker. this changes the way strongholds are generated" (21832). Built as a new block, the Mocker Portal Frame, which is purple. Every stronghold portal room the game builds from now on gets one at each of the 4 corners of its ring of 12.', '"Correct: you must go through the Mock to reach the End" (21833). The End portal opens only when all 16 eyes are in: 12 Eyes of Ender and 4 eyes of mocker. The last eye may be either kind.']
S4_HOW = ["The Mocker Portal Frame is the game's End portal frame in every way but its colour and the eye it takes. It faces a way, holds an eye or not, can't be broken and gives no drop. Its item is creative-only, in the Functional Blocks tab.", "An eye of mocker used on an empty purple frame goes in and is used up. It does not go into the game's own frames, and an Eye of Ender does not go into a purple frame.", "Two small changes to the game's own code do the rest. One changes what a finished End portal looks like. The other changes what a portal room is built with.", "The frame's three pictures (top, side and eye) are drawn by tools/make_textures.py."]
S4_ASSUMED = ["The purple frames are generated empty. The game's own frames each have a 1 in 10 chance of starting with an eye.", "An eye of mocker can't be thrown to find a stronghold (question 31).", "Dragons can't break purple frames.", 'When the ring is complete the middle 3 by 3 fills with End portal, as in the unmodded game (question 29).', 'Strongholds generated before version 0.2.0 get no purple frames (question 43).']
S4_TESTED = [('A ring built by hand.', "An Eye of Ender doesn't go into a purple frame, and an eye of mocker doesn't go into one of the game's frames. All 12 Eyes of Ender go in and the portal stays shut. It stays shut with 1, 2 and 3 eyes of mocker, and opens with the fourth: all 9 blocks of the middle. With the corners full first, the last Eye of Ender opens it, through the game's own code. Controls: with stone at the corners, as in a stronghold from before the mod, 12 Eyes of Ender open nothing. With empty purple frames at the corners they open nothing either."), ("The game's own stronghold code builds a portal room, facing two different ways.", "Each room has the game's 12 frames and exactly 4 purple frames, at the corners of the same ring 5 by 5, and the purple frames are empty. With all 16 eyes in it opens. Control: with 15 it does not.")]
S4_RED = 'Seen to fail (run 47994634125, on a throwaway branch since deleted): with both changes to the game\'s own code switched off, both in-game tests failed, with "12 Eyes of Ender alone opened the End portal" and "A portal room facing south has 0 purple frames, not 4".'
S4_NOT = ['Nobody has seen a purple frame in a game window: its colour, its eye, or whether it draws at all.', "No real stronghold has been found and walked into in a real world. The test calls the game's room-building code directly.", 'Nobody has gone through the opened portal to the End.', 'It has only been run on the test server, not from the released jar in a normal game.', 'Not tried on a world that existed before version 0.2.0. What is said about old worlds follows from how it is built, and has not been run.']
S4_RARE = "The game itself opens a portal room's portal when the room is generated, if all 12 of its frames happen to start with eyes. That is about 1 time in a trillion. That check is the game's own and does not look at the corners, so such a portal would be open with no eyes of mocker. The mod does not change this."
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
  ("Is it in the Mock, and is there only one?", "ASSUMED:Built: one, over the middle of the Mock, like the Ender Dragon. It appears when someone first comes near."),
  ("Does it come back, and do you get pearls every time?", "ASSUMED:Built: no other comes by itself. A Mocker pearl used on Mock Stone within 8 blocks of the middle calls it back and is used up. It pays out every time."),
  ("Is it an Ender Dragon recoloured, or its own shape?", "ASSUMED:Built: the Ender Dragon's shape and behaviour, in a blue and purple skin of its own."),
  ("Do the pearls drop on the ground or go to the player who won?", "ASSUMED:Built: they drop where it finishes dying. Over empty air they hang there and don't fall out of the world."),
 ]),
 ("The new End portal", [
  ("Does it stand upright or lie flat?", ("21771, 21825", 'it lies flat. It is the stronghold\'s own portal. "Stands up like a normal portal" (tg 21771) is about the portal to the Mock.')),
  ("Are the eyes placed as blocks, or put into frame blocks?", ("21808, 21832", "into frames. Eyes of Ender go into the stronghold's 12 frames as always. Eyes of mocker go into 4 new purple frames at the corners.")),
  ("Is an eye of mocker the same thing as a Mocker pearl?", ("21770", "No. It is crafted like an eye of ender, with a Mocker pearl in place of the ender pearl.")),
  ("What happens when the ring is complete?", "ASSUMED:Built: when all 16 eyes are in, the middle 3 by 3 fills with End portal, as in the unmodded game. Going through it to the End has not been tried."),
  ("Does it only work in the Overworld?", "It works wherever a stronghold's portal is, which is the Overworld."),
  ("Does an eye of mocker do anything when you use it in the air, the way an eye of ender flies toward a stronghold?", "ASSUMED:Built: nothing. It can't be thrown to find a stronghold. It only goes into a purple frame."),
 ]),
 ("Other ways to the Mock", [
  ("Should worlds also have a way to the Mock with no portal, like a command?", "No. For operators, /execute in themock:the_mock run tp @s ~ ~ ~ already works."),
 ]),
 ("The End portal's frames", [
  ("End portal frames can't be got in survival. How do you get them?", ("21825", '"the existing stronghold", and (21828) "you shouldn\'t have to mine them - you should be able to use the eyes on the existing franes" (franes: frames). The frames are the ones in the stronghold already in the game. You don\'t mine or craft them. You use the eyes on them where they stand.')),
  ('A frame in the unmodded game can only hold an Eye of Ender. How does a frame hold an eye of mocker?', ("21832", '"the corners are purple frames that hold eyes of mocker". The mod adds a new block, a purple frame, and strongholds are generated with one at each of the 4 corners of the portal.')),
  ('Frames in the unmodded game only lie flat. How do they sit in a ring that stands up?', "WITHDRAWN:The portal lies flat (question 26), so nothing has to stand up."),
  ('What do the 4 eyes of mocker change?', ("21833", '"correct: you must go through the Mock to reach the End". All 16 eyes are needed. 12 Eyes of Ender alone no longer open the portal.')),
  ('Strongholds generated before the mod was added have no purple frames. What happens there?', "WITHDRAWN:The End portal is now built, and this is asked again as question 43 with what is known."),
 ]),
 ("Obsidian slabs", [
  ("How are obsidian slabs crafted?", "ASSUMED:3 obsidian in a row make 6 slabs, as every other slab is made."),
  ('What does "3 obsidian slabs on top of each other" make, and how many?', "ASSUMED:3 slabs one above another in one column of the grid make 1 crying obsidian. That is 1.5 obsidian for each crying obsidian, and 12 obsidian for the 8 crying obsidian of the portal to the Mock."),
  ("How tough is an obsidian slab?", "ASSUMED:As hard and as blast-proof as obsidian."),
  ("Do the slab recipes belong to The Mock?", "ASSUMED:Yes."),
 ]),
 ("The Mocker Dragon's show", [
  ("Should the dragon have a boss bar, music, and the Ender Dragon's dissolving and rays of light as it dies?", "None of these is built yet."),
 ]),
 ("Worlds from before version 0.2.0", [
  ("In a world whose stronghold was generated before version 0.2.0, there are no purple frames, so the End can no longer be reached at all. This includes worlds made with release 0.1.0, if a stronghold's portal room was already generated. Is that acceptable?", "ASSUMED:Yes. The new End portal is for new worlds only. A player in creative mode can place purple frames. Two other ways, if jes wants one: (a) a crafting recipe for purple frames, or (b) purple frames appear at the corners when a player first uses an eye on an old ring."),
 ]),
 ("Lighting the portal to the Mock", [
  ('Should flint and steel light the portal to the Mock? (jes asked, 21852: in creative mode, should we be able to make a portal and activate it with a flint and steel.)', ("21855", '"yes we should allow flint and steel as well". Flint and steel lights a correct frame, in any game mode, as well as a Mocker pearl. It wears by one use and sets no fire. The same frame rules apply. A Nether portal\'s frame still makes a Nether portal. Assumed: that it works outside creative mode too. Built and tested in the game (CI run 47995456938: 39 unit tests, 20 in-game tests): a correct frame lights and no fire is set, a frame with one wrong block only gets a fire, and a Nether portal\'s frame still makes a Nether portal. With the change switched off on purpose the test failed (run 47995649061). Not seen in a game window.')),
 ]),
 ("Mockerite", [
  ('Where does mockerite come from?', 'Proposed, put to jes: Mockerite ingots are made the way netherite ingots are, from a new ore found only in the Mock.'),
  ('How are mockerite weapons made?', 'Proposed, put to jes: On a smithing table, by upgrading a netherite weapon with a mockerite ingot, as diamond is upgraded to netherite.'),
  ('How good are they?', 'Proposed, put to jes: One step better than netherite: 1 more damage and more uses before breaking.'),
  ('Weapons only, or tools and armour too?', 'Proposed, put to jes: The sword and the axe only, for now.'),
 ]),
]
NO_DEFAULT = {13: "No default. If it is in the unmodded game, the game decides.", 21: "No default. Built so far: nothing else. No water, plants or structures."}
PALETTE = [("#1c0f2e","Night ground"),("#2e1a4a","Deep shadow"),("#4a2a78","Mock stone"),("#6b3fa0","Mid purple"),
           ("#8e5cc9","Bright growth"),("#b48be6","Lilac haze"),("#dcc6f7","Mist")]
assert sum(len(q) for _, q in QUESTIONS) == 48
assert len(RULES) == 32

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
        return f'<rect x="{x}" y="{y}" width="{ES}" height="{ES}" fill="#4a2a78" stroke="#b48be6" stroke-width="3"/><circle cx="{cx}" cy="{cy}" r="15" fill="#2c54c8" stroke="#8fe8ff" stroke-width="2"/><text x="{cx}" y="{cy+5}" text-anchor="middle" font-size="14" font-weight="700" fill="#f1e9fb">M</text>'
    if kind == "e":
        return f'<rect x="{x}" y="{y}" width="{ES}" height="{ES}" fill="#1d2b22" stroke="#9fd6a8" stroke-width="2"/><circle cx="{cx}" cy="{cy}" r="13" fill="#2f6b4a" stroke="#9fd6a8" stroke-width="2"/><text x="{cx}" y="{cy+5}" text-anchor="middle" font-size="14" font-weight="700" fill="#f1e9fb">e</text>'
    return f'<rect x="{x}" y="{y}" width="{ES}" height="{ES}" fill="#05030a" stroke="#5a4a78" stroke-width="1"/>'
ecells = "".join(ecell(k, EG + c*(ES+EG), EG + r*(ES+EG)) for r, row in enumerate(EGRID) for c, k in enumerate(row))
EW = EG + 5*(ES+EG)
end_svg = f'<svg viewBox="0 0 {EW} {EW}" role="img" aria-label="The new End portal seen from above, a ring 5 by 5. A purple frame holding an eye of mocker at each of the 4 corners, 3 frames holding eyes of ender along each side, and a middle 3 by 3.">{ecells}<text x="{EW/2}" y="{EW/2+5}" text-anchor="middle" font-size="14" fill="#cdbde6">middle 3 by 3</text></svg>'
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
    if tid in RULE_NOTES:
        body += f'<p class="src" style="white-space:normal">{e(RULE_NOTES[tid], quote=False)}</p>'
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
        elif d.startswith("WITHDRAWN:"):
            rows += f'<li value="{n}" class="withdrawn"><p class="q">{e(q, quote=False)}</p><p class="d"><b>Withdrawn:</b> {e(d[10:], quote=False)}</p></li>'
        elif d.startswith("ASSUMED:"):
            rows += f'<li value="{n}" class="assumed"><p class="q">{e(q, quote=False)}</p><p class="d"><b>Assumed, not from jes:</b> {e(d[8:], quote=False)}</p></li>'
        else:
            rows += f'<li value="{n}"><p class="q">{e(q, quote=False)}</p><p class="d"><b>Default:</b> {e(d, quote=False)}</p></li>'
    q_html += f'<section class="qg"><h3>{group}</h3><ol>{rows}</ol></section>'
pal_html = "".join(f'<li><span class="sw" style="background:{h}"></span><code>{h}</code><span>{name}</span></li>' for h, name in PALETTE)
li = lambda items: "".join(f"<li>{e(i, quote=False)}</li>" for i in items)
s2_jes = "".join("<li>" + e(i, quote=False).replace("MockPortalRules.PORTAL_WORKS_IN", "<code>MockPortalRules.PORTAL_WORKS_IN</code>").replace("(2", "(tg 2") + "</li>" for i in S2_JES)
s3_jes = "".join("<li>" + e(i, quote=False).replace("(2", "(tg 2") + "</li>" for i in S3_JES)
s4_jes = "".join("<li>" + e(i, quote=False).replace("(2", "(tg 2") + "</li>" for i in S4_JES)
s4_how = "".join("<li>" + e(i, quote=False).replace("tools/make_textures.py", "<code>tools/make_textures.py</code>") + "</li>" for i in S4_HOW)
s4_tested = "".join(f"<li><b>{e(a, quote=False)}</b> {e(b, quote=False)}</li>" for a, b in S4_TESTED)
s3_tested = "".join(f"<li><b>{e(a, quote=False)}</b> {e(b, quote=False)}</li>" for a, b in S3_TESTED)
s2_tested = "".join(f"<li><b>{e(a, quote=False)}</b> {e(b, quote=False)}</li>" for a, b in S2_TESTED)

page = f'''<!DOCTYPE html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>The Mock</title>
<meta name="claude:search" content="Design notes for The Mock, a Minecraft mod with blue Mockermen, Mocker pearls, a purple dimension, a crying obsidian portal, a new End portal ringed with eyes, purple portal frames in strongholds, and a Mocker Dragon. It lists each decision as quoted from its Telegram message, the open questions with their defaults, a portal frame diagram, the route from the Sift to the pearls, the mod's textures and a purple palette. A dark purple field-guide page with pixel lettering.">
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
img{{max-width:100%;height:auto;image-rendering:pixelated}}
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
.stage img{{height:min(432px,58vh);width:auto;max-width:none;object-fit:contain;display:block}}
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
.km{{background:#4a2a78;border:3px solid #b48be6}}.ke{{background:#2f6b4a;border:2px solid #9fd6a8;border-radius:50%}}.kmid{{background:#05030a;border:1px solid #5a4a78}}
.route{{list-style:none;padding:0;margin:0;display:grid;grid-template-columns:repeat(5,minmax(0,1fr));gap:10px;counter-reset:s}}
.route li{{background:var(--bg);border-radius:4px;padding:14px;position:relative}}
.route b{{font-family:"Pixelify Sans",sans-serif;font-size:20px;display:block;margin-bottom:6px}}
.route .how{{display:block;color:var(--cyan);font-size:14px;font-weight:700;margin-bottom:8px}}
.route .how.guess{{color:var(--soft);font-weight:400;font-style:italic}}
.route small,.side small{{font-size:14px;color:var(--soft);display:block}}
.side{{margin-top:10px;background:var(--bg);border-radius:4px;padding:14px}}
/* Every picture keeps its own shape: the width follows the column and the height follows the width. */
.pics{{display:grid;grid-template-columns:repeat(auto-fill,minmax(150px,1fr));gap:clamp(16px,3vw,32px);align-items:start;justify-items:start}}
.pics figure{{width:100%;max-width:256px}}
.pics figure.sheet{{grid-column:1/-1;max-width:640px}}
.pics img{{width:100%;height:auto;display:block;background:var(--stone);border-radius:4px;padding:10px}}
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
li.withdrawn{{border-left:3px solid #9a8fb0;padding-left:8px;opacity:.75}}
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
.tile{{box-sizing:border-box;flex:none;width:64px;height:64px;display:inline-flex;align-items:center;justify-content:center;text-align:center;font-size:11px;font-weight:700;line-height:1.15;border:2px dashed;background:rgba(0,0,0,.35);image-rendering:pixelated;padding:3px}}
img.tile{{border:2px solid #8fe8ff;padding:4px}}
@media(max-width:900px){{.route{{grid-template-columns:repeat(2,minmax(0,1fr))}}.pal{{grid-template-columns:repeat(4,minmax(0,1fr))}}}}
@media(max-width:760px){{.hero,.two,.portal{{grid-template-columns:minmax(0,1fr)}}.qs{{columns:1}}.portal svg{{max-width:260px}}}}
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
<nav aria-label="Sections"><a href="#rules">Rules</a><a href="#sift">The Sift</a><a href="#portal">Mock portal</a><a href="#endportal">End portal</a><a href="#route">Route</a><a href="#built">What is built</a><a href="#slice2">Slice 2</a><a href="#slice3">The dragon</a><a href="#slabs">Slabs</a><a href="#slice4">Slice 4</a><a href="#pictures">Pictures</a><a href="#palette">Palette</a><a href="#questions">Open questions</a></nav>

<section class="band deep" id="rules"><div class="in">
 <h2>Thirty-two messages from jes</h2>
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
 <p style="max-width:44em">A second portal, separate from the one to the Mock. It is in the Overworld and leads to the End (tg 21761). Settled by jes: it is the stronghold's own portal, lying flat, with 4 new purple frames at its corners. The drawing is the view from above.</p>
 <div class="portal">
  <figure>{end_svg}<figcaption>Seen from above: a ring of 16 frames around a middle 3 by 3. The stronghold's 12 frames hold eyes of ender. 4 new purple frames at the corners hold eyes of mocker.</figcaption></figure>
  <div>
   <ul class="key">
    <li><i class="km"></i><span><b>M</b> is a purple frame holding an eye of mocker (the * in the message), at the 4 corners</span></li>
    <li><i class="ke"></i><span><b>e</b> is one of the stronghold's frames holding an eye of ender (the o in the message), 3 along each side</span></li>
    <li><i class="kmid"></i><span>The middle 3 by 3 (the spaces)</span></li>
   </ul>
   <p>The frames are the ones in the stronghold already in the game (tg 21825), used where they stand (tg 21828): "you shouldn't have to mine them - you should be able to use the eyes on the existing franes".</p>
   <p>"You place the eyes on other blocks on end portal frames" (tg 21808). "The corners are purple frames that hold eyes of mocker. this changes the way strongholds are generated" (tg 21832). The stronghold's portal is 12 frames around a square 5 by 5 with no frames at the corners, which matches the 12 "o" places of his drawing exactly. The mod adds a new block, a purple frame that holds an eye of mocker, and strongholds are generated with one at each of the 4 corners.</p>
   <p><b>All 16 eyes are needed. Confirmed by jes</b> (tg 21833): "correct: you must go through the Mock to reach the End". 12 Eyes of Ender alone no longer open the portal.</p>
   <p><b>Built</b>, in slice 4 and in version 0.2.0 of the mod. See <a href="#slice4">Slice 4 is built</a>, further down, for how, what is tested and what nobody has seen.</p>
   <p class="note"><b>In a world whose stronghold was generated before version 0.2.0, the End can no longer be reached.</b> Such a stronghold has no purple frames, and all 16 eyes are needed. This is question 43, and it is waiting for jes.</p>
   <p style="margin-top:12px;color:var(--soft)">See questions 26 to 31, 33 to 37 and 43.</p>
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
  <li><b>The Mocker Dragon</b><span class="how guess">Assumed to live over the middle of the Mock</span><small>A boss to beat (tg 21747). Where it lives has not been said. Built over the middle.</small></li>
  <li><b>Mocker pearls</b><span class="how">Beat the dragon</span><small>2 pearls, or 3 pearls 1 time in 10 (tg 21747).</small></li>
 </ol>
 <div class="side"><b>The other way to a pearl:</b> a Mockerman gives one 1 time in 10 (tg 21744, 21746). <small>Steps in italics are guesses or gaps, listed under open questions. The rest come from the messages.</small></div>
 <div class="side"><b>After this route:</b> the End. The stronghold's portal needs an eye of mocker in each of its 4 corner frames (tg 21761, 21832), and an eye of mocker is made from a Mocker pearl and blaze powder (tg 21770). "You must go through the Mock to reach the End" (tg 21833).</div>
</div></section>

<section class="band" id="built"><div class="in">
 <h2>Built first: the Mockerman, its spawn egg, the pearl and the eye of mocker</h2>
 <div class="two">
  <div><h3>From the rules</h3><ul class="plain">{li(BUILT)}</ul></div>
  <div><h3>Chosen without being told</h3><ul class="plain">{li(CHOSEN)}</ul><p style="margin-top:12px;color:var(--soft)">Each of these is an open question below, and changes if the answer does.</p></div>
 </div>
 <div class="two" style="margin-top:22px">
  <div><h3>Slices</h3><ol class="plain"><li><b>The Mockerman:</b> the mob, its spawn egg and the Mocker pearl.</li><li><b>The portal and the Mock dimension:</b> built. The portal works from the Overworld until the Sift exists. Natural spawning and looks are unverified.</li><li><b>The Mocker Dragon:</b> built, on the defaults of questions 22 to 25. Nobody has seen it in a game window.</li><li><b>The new End portal:</b> built. Purple frames at the corners of the stronghold's portal, and all 16 eyes needed. Nobody has seen it in a game window. Old strongholds are question 43.</li></ol><p style="margin-top:12px">Also built, between slices 3 and 4: <b>obsidian slabs</b>, the slab and its two recipes (tg 21834).</p><p style="margin-top:12px">All of these are built. Nothing further is planned until jes says. The mod's version is now 0.2.0. Release 0.1.0 does not contain the new End portal.</p></div>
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

<section class="band" id="slice3"><div class="in">
 <h2>Slice 3 is built: the Mocker Dragon</h2>
 <p class="note" style="max-width:52em"><b>Tested in CI, not checked by a person.</b> 33 unit tests and 16 game tests pass in CI (run 47992122289). {e(S3_RED, quote=False)}</p>
 <div class="two" style="margin-top:22px">
  <div><h3>From jes</h3><ul class="plain">{s3_jes}</ul>
   <h3 style="margin-top:22px">Found and fixed on the way</h3><p>{e(S3_FOUND, quote=False)}</p></div>
  <div><h3>Chosen without jes: assumed</h3><ul class="plain">{li(S3_ASSUMED)}</ul><p style="margin-top:12px;color:var(--soft)">Every one of these is assumed, and changes if jes says otherwise.</p></div>
 </div>
 <div class="two" style="margin-top:22px">
  <div><h3>Tested in CI, each with a control</h3><ul class="plain">{s3_tested}</ul></div>
  <div><h3>Not verified</h3><ul class="plain">{li(S3_NOT)}</ul></div>
 </div>
</div></section>

<section class="band deep" id="slabs"><div class="in">
 <h2>Obsidian slabs: built</h2>
 <p style="max-width:44em">jes (tg 21834): "there should be two new crafting recipes: 1. obsidian slabs 2. crying obsidian from 3 obsidian slabs on top of each other". Everything below is assumed: it is boss-clod's reading and ours, and that the recipes belong to this mod is assumed too (questions 38 to 41).</p>
 <ul class="plain" style="max-width:44em">{li(SLAB)}</ul>
 <p style="max-width:44em"><b>Built and tested</b> (CI run 47992753704: 34 unit tests, 17 in-game tests). The in-game test crafts both recipes, and checks that 2 obsidian, 3 obsidian in a column, 2 slabs, 3 slabs in a row and stone slabs make nothing of ours, with the game's own stone slab recipe as the control. It also checks the slab is as hard and blast-proof as obsidian, needs a diamond pickaxe, is dragon-proof and counts as land. With both recipes broken on purpose the test failed (run 47992963029).</p>
 <p style="max-width:44em"><b>Not verified:</b> nobody has seen the slab in a game window. Whether an obsidian slab may stand in for obsidian in a portal frame was not asked; it may not.</p>
</div></section>

<section class="band" id="slice4"><div class="in">
 <h2>Slice 4 is built: the new End portal</h2>
 <p class="note" style="max-width:52em"><b>Tested in CI, not checked by a person.</b> 39 unit tests and 19 game tests pass in CI (run 47994474181). {e(S4_RED, quote=False)} This is in version 0.2.0 of the mod. Release 0.1.0 does not contain it.</p>
 <p class="note" style="max-width:52em"><b>What this does to worlds from before.</b> {e(S4_OLD, quote=False)} <b>Assumed, not from jes:</b> {e(S4_OLD_DEFAULT, quote=False)}</p>
 <div class="two" style="margin-top:22px">
  <div><h3>From jes</h3><ul class="plain">{s4_jes}</ul>
   <h3 style="margin-top:22px">How it is built</h3><ul class="plain">{s4_how}</ul></div>
  <div><h3>Chosen without jes: assumed</h3><ul class="plain">{li(S4_ASSUMED)}</ul><p style="margin-top:12px;color:var(--soft)">Every one of these is assumed, and changes if jes says otherwise.</p>
   <h3 style="margin-top:22px">A very rare case, noted for honesty</h3><p>{e(S4_RARE, quote=False)}</p></div>
 </div>
 <div class="two" style="margin-top:22px">
  <div><h3>Tested in CI, each with a control</h3><ul class="plain">{s4_tested}</ul></div>
  <div><h3>Not verified</h3><ul class="plain">{li(S4_NOT)}</ul></div>
 </div>
</div></section>

<section class="band blue" id="pictures"><div class="in">
 <h2>The textures are drawn from scratch</h2>
 <div class="pics">
  <figure class="sheet"><img src="{uri('mockerman_texture.png')}" width="1024" height="512" alt="The Mockerman's texture sheet: blue patches for the head, body and limbs, with two pale cyan eyes on the face"><figcaption>The Mockerman's texture, 64 by 32 pixels, laid out for the Enderman's body shape. The eyes are a separate glowing layer, shown here on top.</figcaption></figure>
  <figure><img src="{uri('mocker_pearl.png')}" width="256" height="256" alt="A round blue pearl with a white highlight"><figcaption>Mocker pearl, 16 by 16</figcaption></figure>
  <figure><img src="{uri('mockerman_spawn_egg.png')}" width="256" height="256" alt="A blue egg with pale cyan spots"><figcaption>Mockerman spawn egg, 16 by 16</figcaption></figure>
  <figure><img src="{uri('eye_of_mocker.png')}" width="256" height="256" alt="A round blue eye with a pale cyan iris and a dark slit pupil"><figcaption>Eye of mocker, 16 by 16</figcaption></figure>
  <figure><img src="{uri('mock_stone.png')}" width="256" height="256" alt="A square of purple stone with darker cracks and a few pale flecks"><figcaption>Mock Stone, the Mock's ground, 16 by 16. Built in slice 2. Not yet seen in a game window.</figcaption></figure>
  <figure><img src="{uri('mock_portal_whole_small.gif')}" width="288" height="336" alt="A standing frame of dark blocks, some with purple drips, around an opening filled with slow drifting bands of blue and purple with pale cyan glints"><figcaption>The lit portal, moving, as the script draws it: one pattern across the whole opening. The frame blocks here are plain stand-ins, not the game's obsidian. Not yet seen in a game window.</figcaption></figure>
  <figure><img src="{uri('mock_portal_flat_small.gif')}" width="336" height="288" alt="Seen from above on green ground: a frame of dark blocks lying flat, wider than it is tall, around an opening filled with drifting bands of blue and purple"><figcaption>A portal lying flat, seen from above, as the script draws it from the pictures the game would use. Not yet seen in a game window.</figcaption></figure>
  <figure><img src="{uri('mock_portal.png')}" width="256" height="384" alt="A tall rectangle of soft blue and purple bands running at a slant, with a few pale cyan glints"><figcaption>The lit portal's surface at one moment, 32 by 48 and see-through: one picture for the whole opening, cut into six pieces of 16 by 16. Not yet seen in a game window.</figcaption></figure>
  <figure><img src="{uri('mocker_portal_frame_top.png')}" width="256" height="256" alt="A purple square with a darker purple border. In it are a blue square eye with a pale cyan ring and a dark middle, and a blue and cyan bar at the top edge"><figcaption>Mocker Portal Frame from above, 16 by 16, shown with the eye picture laid on top, as when an eye of mocker is in it. Built in slice 4. Not yet seen in a game window.</figcaption></figure>
  <figure><img src="{uri('mocker_portal_frame_side.png')}" width="256" height="256" alt="A square of purple stone with a paler purple band near the top and darker streaks running down from it"><figcaption>Mocker Portal Frame, side, 16 by 16. Built in slice 4. Not yet seen in a game window.</figcaption></figure>
  <figure class="sheet"><img src="{uri('mocker_dragon_texture.png')}" width="768" height="768" alt="The Mocker Dragon's skin sheet: patches of scaly blue hide, two large purple squares for the wings, purple feet and jaw, small pale spines, and two rows of pale glowing eye pixels on the head"><figcaption>The Mocker Dragon's skin, 256 by 256 pixels, laid out for the Ender Dragon's body shape. This is the flat sheet the game wraps around the model, not how the dragon looks in the game. The eyes are a separate glowing layer, shown here on top. Built in slice 3. Not yet seen in a game window.</figcaption></figure>
 </div>
</div></section>

<section class="band" id="palette"><div class="in">
 <h2>A purple palette for the Mock, as a proposal</h2>
 <p style="max-width:44em">The only rule is "mostly purple" (tg 21745). These seven purples are a suggestion to react to, not a decision. Slice 2 is built on them: the Mock Stone texture is drawn around the third, #4a2a78, the sky is the fourth, the fog the fifth and the clouds the seventh.</p>
 <ul class="pal">{pal_html}</ul>
</div></section>

<section class="band deep" id="questions"><div class="in">
 <h2>48 questions: 10 answered, 2 withdrawn, 36 open</h2>
 <p style="max-width:44em">Each default is what is built or planned until an answer says otherwise. Two have no default. Questions marked in yellow are assumptions that something is already built on, or will be: what lights the portal (16), the dragon (22 to 25), the finished End portal (29 and 31), the slabs (38 to 41) and worlds from before version 0.2.0 (43). Answered questions are marked in green with the message that settled them: 12, 14, 17, 26, 27, 28, 33, 34 and 36. Questions 35 and 37 are withdrawn. Question 43 is new, and is the one that most needs jes: it decides whether old worlds can still reach the End.</p>
 <div class="qs">{q_html}</div>
</div></section>
</body></html>
'''
out.write_text(page, encoding="utf-8")
print(out, len(page), "bytes")
