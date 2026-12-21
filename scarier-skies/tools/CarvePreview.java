import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import javax.imageio.ImageIO;

import io.github.jes5199.scarierskies.CellPacking;
import io.github.jes5199.scarierskies.CloudFaces;
import io.github.jes5199.scarierskies.MobFaces;
import io.github.jes5199.scarierskies.SkyCarver;

/**
 * Runs the mod's own carving code (SkyCarver, the same call the game makes through
 * CloudRendererMixin) on the game's real cloud map and skins, for the preview pictures.
 *
 *     java CarvePreview ASSETS_DIR OUT_DIR
 *
 * ASSETS_DIR is the client jar's assets/ folder. Writes OUT_DIR/clouds-carved.png (the cells left
 * standing, white) and OUT_DIR/placements.json, and prints what it carved. Fails if no face was
 * carved, or if the carved cells aren't exactly what the game would read from the carved picture.
 * The pictures are made from Mojang's textures and must not be committed.
 */
public class CarvePreview {
    public static void main(String[] args) throws IOException {
        Path textures = Path.of(args[0], "minecraft");
        Path out = Path.of(args[1]);
        Files.createDirectories(out);

        BufferedImage clouds = ImageIO.read(textures.resolve(Path.of("textures", "environment", "clouds.png")).toFile());
        int w = clouds.getWidth();
        int h = clouds.getHeight();
        int[] px = clouds.getRGB(0, 0, w, h, null, 0, w);
        long[] cells = CellPacking.fromArgb(px, w, h);

        List<CloudFaces.Face> faces = MobFaces.load(path -> {
            File f = textures.resolve(path).toFile();
            if (!f.isFile()) {
                System.out.println("skin missing: " + path);
                return null;
            }
            try {
                BufferedImage img = ImageIO.read(f);
                return new MobFaces.ArraySkin(img.getWidth(), img.getHeight(), img.getRGB(0, 0, img.getWidth(), img.getHeight(), null, 0, img.getWidth()));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });
        System.out.println("faces read: " + faces.stream().map(CloudFaces.Face::name).toList());

        SkyCarver.Carved carved = SkyCarver.carve(cells, w, h, faces);
        // The line the mod logs in the game, for comparison with the client start's.
        System.out.println("Scarier Skies: carved " + carved.placements().size() + " faces into the clouds");

        Map<Integer, Integer> bySize = new TreeMap<>();
        Map<String, Integer> byMob = new TreeMap<>();
        for (CloudFaces.Placement p : carved.placements()) {
            bySize.merge(p.square().size(), 1, Integer::sum);
            byMob.merge(p.mob(), 1, Integer::sum);
        }
        int before = 0;
        int after = 0;
        for (int i = 0; i < cells.length; i++) {
            before += cells[i] != 0 ? 1 : 0;
            after += carved.cells()[i] != 0 ? 1 : 0;
        }
        System.out.printf("map %dx%d, %d cloud cells, %d after carving (%d cut)%n", w, h, before, after, before - after);
        System.out.println("faces by size: " + bySize + "; by mob: " + byMob);

        // The carved picture: each cut cell made clear. The game, reading this picture, must pack
        // exactly the cells the mod handed it.
        int[] cut = px.clone();
        for (int i = 0; i < cut.length; i++) {
            if (carved.cells()[i] == 0 && cells[i] != 0) {
                cut[i] = 0;
            }
        }
        boolean roundTrip = Arrays.equals(CellPacking.fromArgb(cut, w, h), carved.cells());
        System.out.println("carved cells equal the game's packing of the carved picture: " + roundTrip);

        BufferedImage mask = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < cut.length; i++) {
            mask.setRGB(i % w, i / w, carved.cells()[i] != 0 ? 0xFFFFFFFF : 0);
        }
        ImageIO.write(mask, "png", out.resolve("clouds-carved.png").toFile());

        try (PrintWriter json = new PrintWriter(Files.newBufferedWriter(out.resolve("placements.json")))) {
            json.println("[");
            for (int i = 0; i < carved.placements().size(); i++) {
                CloudFaces.Placement p = carved.placements().get(i);
                json.printf("  {\"blob\": %d, \"u\": %d, \"v\": %d, \"size\": %d, \"mob\": \"%s\", \"dark\": %b}%s%n",
                        p.blob(), p.square().u(), p.square().v(), p.square().size(), p.mob(),
                        faces.stream().filter(f -> f.name().equals(p.mob())).findFirst().orElseThrow().dark(),
                        i + 1 < carved.placements().size() ? "," : "");
            }
            json.println("]");
        }

        if (carved.placements().isEmpty() || !roundTrip || faces.size() != MobFaces.SPECS.size()) {
            System.out.println("FAILED: " + (carved.placements().isEmpty() ? "no faces carved. " : "")
                    + (!roundTrip ? "the carved cells don't match the game's packing. " : "")
                    + (faces.size() != MobFaces.SPECS.size() ? "a face's skin is missing from the game. " : ""));
            System.exit(1);
        }
    }
}
