package io.github.jes5199.themock.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import io.github.jes5199.themock.EndPortalRing;
import io.github.jes5199.themock.TheMock;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces;

/**
 * Changes the game's own code. "this changes the way strongholds are generated" (jes, 21832):
 * after the game has built a stronghold's portal room, an empty purple frame is put at each of
 * the 4 corners of its ring of frames.
 */
@Mixin(StrongholdPieces.PortalRoom.class)
public abstract class PortalRoomMixin extends StructurePiece {
    protected PortalRoomMixin(StructurePieceType type, int depth, BoundingBox box) {
        super(type, depth, box);
    }

    @Inject(method = "postProcess", at = @At("RETURN"))
    private void themock$addCornerFrames(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
            BoundingBox chunkBox, ChunkPos chunk, BlockPos pos, CallbackInfo done) {
        for (int[] corner : EndPortalRing.CORNERS_IN_ROOM) {
            placeBlock(level, TheMock.MOCKER_PORTAL_FRAME.get().defaultBlockState(), corner[0], EndPortalRing.HEIGHT_IN_ROOM, corner[1], chunkBox);
        }
    }
}
