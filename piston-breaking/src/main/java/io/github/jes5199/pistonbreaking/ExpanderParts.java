package io.github.jes5199.pistonbreaking;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.Direction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * What a Telescoping Piston item carries (D8, D9): its expanders, and the way the piston faced
 * when they were installed. Placing it facing another way turns the bends with it.
 */
public record ExpanderParts(Direction facing, List<ExpanderPath.Part> parts) {
    public static final Codec<ExpanderPath.Part> PART_CODEC = Codec.STRING.comapFlatMap(ExpanderParts::parsePart, ExpanderPath.Part::id);
    public static final Codec<List<ExpanderPath.Part>> PARTS_CODEC = PART_CODEC.listOf();
    public static final Codec<ExpanderParts> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Direction.CODEC.fieldOf("facing").forGetter(ExpanderParts::facing),
            PARTS_CODEC.fieldOf("parts").forGetter(ExpanderParts::parts)).apply(instance, ExpanderParts::new));
    public static final StreamCodec<ByteBuf, ExpanderParts> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    public ExpanderParts {
        parts = List.copyOf(parts);
    }

    /** The parts as they are for a piston facing {@code to}. */
    public List<ExpanderPath.Part> partsFacing(Direction to) {
        return ExpanderPath.rotate(parts, dir(facing), dir(to));
    }

    private static DataResult<ExpanderPath.Part> parsePart(String id) {
        try {
            return DataResult.success(ExpanderPath.Part.byId(id));
        } catch (IllegalArgumentException e) {
            return DataResult.error(e::getMessage);
        }
    }

    public static ExpanderPath.Dir dir(Direction direction) {
        return ExpanderPath.Dir.byId(direction.getName());
    }

    public static Direction direction(ExpanderPath.Dir dir) {
        return Direction.byName(dir.id());
    }
}
