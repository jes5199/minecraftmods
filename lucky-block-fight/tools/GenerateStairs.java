import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Writes everything the extra stairs need, from the candidate list the mod writes when run with
 * -Dluckyblockfight.findStairBases.
 *
 * <p>Usage: java tools/GenerateStairs.java CANDIDATES MINECRAFT_CLIENT_JAR RESOURCES_DIR
 *
 * <p>Each stair takes its top, bottom and side textures from its base block's model. Blocks whose
 * look comes from code rather than a model, like shulker boxes, have no side texture and are
 * skipped. The kept bases go to luckyblockfight/extra_stair_bases.txt, which the mod registers from.
 *
 * <p>The JSON handling is deliberately small: vanilla model files are flat and regular enough
 * that pulling out "parent", "textures" and "render_type" with patterns is reliable for them.
 */
public class GenerateStairs {
    private static final String NS = "luckyblockfight";
    /**
     * Tinted blocks that still get stairs. Their top is drawn grey and coloured by the game, so their
     * stairs use stair models whose top faces take the tint, and the mod registers the colour.
     */
    private static final java.util.Set<String> TINTED_KEEP = java.util.Set.of("grass_block");

    public static void main(String[] args) throws IOException {
        List<String> candidates = Files.readAllLines(Path.of(args[0])).stream().map(String::strip).filter(s -> !s.isEmpty()).toList();
        Path resources = Path.of(args[2]);
        try (ZipFile jar = new ZipFile(args[1])) {
            String lang = read(jar, "assets/minecraft/lang/en_us.json");
            String vanillaStairs = read(jar, "assets/minecraft/blockstates/oak_stairs.json");
            writeTintedStairParents(jar, resources);
            Map<String, TreeSet<String>> toolTags = new LinkedHashMap<>();
            for (String tag : List.of("mineable/pickaxe", "mineable/axe", "mineable/shovel", "mineable/hoe",
                    "needs_stone_tool", "needs_iron_tool", "needs_diamond_tool", "needs_copper_tool")) {
                toolTags.put(tag, new TreeSet<>());
            }
            List<String> kept = new ArrayList<>();
            List<String> skipped = new ArrayList<>();
            for (String id : candidates) {
                String base = id.substring(id.indexOf(':') + 1);
                Map<String, String> textures = baseTextures(jar, base);
                String side = first(textures, "side", "all", "texture", "end", "particle");
                boolean tinted = TINTED_KEEP.contains(base);
                if (side == null || (textures.containsKey("_skip") && !tinted)) {
                    skipped.add(base);
                    continue;
                }
                // Blocks with one texture under another name, like glazed terracotta's "pattern",
                // only have a side found above, so it covers the top and bottom too.
                String top = java.util.Objects.requireNonNullElse(first(textures, "top", "end", "up", "all"), side);
                String bottom = java.util.Objects.requireNonNullElse(first(textures, "bottom", "end", "down", "all"), side);
                String renderType = textures.get("_render_type");
                String name = base + "_stairs";
                writeStairModels(resources, name, side, top, bottom, renderType, tinted ? NS + ":block/tinted_" : "minecraft:block/");
                writeBlockstate(resources, name, vanillaStairs);
                String itemTints = "";
                if (tinted) {
                    // Same tint as the base block's own item, so the stairs aren't grey in the inventory.
                    String baseItem = read(jar, "assets/minecraft/items/" + base + ".json");
                    String tints = baseItem == null ? null : arrayBody(baseItem, "tints");
                    itemTints = tints == null ? "" : ",\n    \"tints\": [" + tints + "]";
                }
                write(resources.resolve("assets/" + NS + "/items/" + name + ".json"),
                        "{\n  \"model\": {\n    \"type\": \"minecraft:model\",\n    \"model\": \"" + NS + ":block/" + name + "\"" + itemTints + "\n  }\n}\n");
                write(resources.resolve("data/" + NS + "/loot_table/blocks/" + name + ".json"), lootTable(name));
                for (Map.Entry<String, TreeSet<String>> tag : toolTags.entrySet()) {
                    if (blockTagContains(jar, tag.getKey(), base, 0)) {
                        tag.getValue().add(NS + ":" + name);
                    }
                }
                String baseName = langValue(lang, "block.minecraft." + base);
                kept.add(base + "\t" + (baseName == null ? titleCase(base) : baseName) + " Stairs");
            }

            StringBuilder list = new StringBuilder();
            Map<String, String> names = new LinkedHashMap<>();
            TreeSet<String> stairIds = new TreeSet<>();
            for (String entry : kept) {
                String[] parts = entry.split("\t");
                list.append("minecraft:").append(parts[0]).append('\n');
                names.put("block." + NS + "." + parts[0] + "_stairs", parts[1]);
                stairIds.add(NS + ":" + parts[0] + "_stairs");
            }
            write(resources.resolve(NS + "/extra_stair_bases.txt"), list.toString());
            writeLang(resources.resolve("assets/" + NS + "/lang/en_us.json"), names);
            write(resources.resolve("data/minecraft/tags/block/stairs.json"), tagJson(stairIds));
            write(resources.resolve("data/minecraft/tags/item/stairs.json"), tagJson(stairIds));
            for (Map.Entry<String, TreeSet<String>> tag : toolTags.entrySet()) {
                if (!tag.getValue().isEmpty()) {
                    write(resources.resolve("data/minecraft/tags/block/" + tag.getKey() + ".json"), tagJson(tag.getValue()));
                }
            }
            System.out.println("Kept " + kept.size() + " stairs, skipped " + skipped.size() + ": " + skipped);
        }
    }

    /** The base block's textures, following model parents, plus its render type if it sets one. */
    private static Map<String, String> baseTextures(ZipFile jar, String base) throws IOException {
        Map<String, String> textures = new LinkedHashMap<>();
        String blockstate = read(jar, "assets/minecraft/blockstates/" + base + ".json");
        if (blockstate == null) {
            textures.put("_skip", "no blockstate");
            return textures;
        }
        Matcher m = Pattern.compile("\"model\"\\s*:\\s*\"([^\"]+)\"").matcher(blockstate);
        if (!m.find()) {
            textures.put("_skip", "no model");
            return textures;
        }
        String model = m.group(1);
        for (int depth = 0; model != null && depth < 10; depth++) {
            String path = model.replace("minecraft:", "");
            String json = read(jar, "assets/minecraft/models/" + path + ".json");
            if (json == null) {
                break;
            }
            if (json.contains("\"tintindex\"")) {
                // Grass and most leaves are coloured in by the game; stairs from them would come out grey.
                textures.put("_skip", "tinted");
            }
            Matcher rt = Pattern.compile("\"render_type\"\\s*:\\s*\"([^\"]+)\"").matcher(json);
            if (rt.find() && !textures.containsKey("_render_type")) {
                textures.put("_render_type", rt.group(1));
            }
            String block = objectBody(json, "textures");
            if (block != null) {
                // A texture is either "name" or an object like {"sprite": "name", "force_translucent": true}.
                Matcher t = Pattern.compile("\"(\\w+)\"\\s*:\\s*(\"[^\"]*\"|\\{[^}]*\\})").matcher(block);
                while (t.find()) {
                    textures.putIfAbsent(t.group(1), t.group(2));
                }
            }
            Matcher parent = Pattern.compile("\"parent\"\\s*:\\s*\"([^\"]+)\"").matcher(json);
            model = parent.find() ? parent.group(1) : null;
        }
        // Resolve "#name" references between texture variables.
        for (int pass = 0; pass < 5; pass++) {
            for (Map.Entry<String, String> e : textures.entrySet()) {
                String v = e.getValue();
                if (v.startsWith("\"#")) {
                    String target = textures.get(v.substring(2, v.length() - 1));
                    if (target != null) {
                        e.setValue(target);
                    }
                }
            }
        }
        textures.entrySet().removeIf(e -> e.getValue().startsWith("\"#"));
        return textures;
    }

    private static String objectBody(String json, String key) {
        int at = json.indexOf("\"" + key + "\"");
        if (at < 0) {
            return null;
        }
        int open = json.indexOf('{', at);
        int depth = 0;
        for (int i = open; i < json.length(); i++) {
            if (json.charAt(i) == '{') depth++;
            if (json.charAt(i) == '}' && --depth == 0) {
                return json.substring(open + 1, i);
            }
        }
        return null;
    }

    private static String first(Map<String, String> textures, String... keys) {
        for (String key : keys) {
            if (textures.containsKey(key)) {
                return textures.get(key);
            }
        }
        return null;
    }

    /** Vanilla's three stair shapes with every top face set to take the block's tint. */
    private static void writeTintedStairParents(ZipFile jar, Path resources) throws IOException {
        for (String shape : List.of("stairs", "inner_stairs", "outer_stairs")) {
            String json = read(jar, "assets/minecraft/models/block/" + shape + ".json");
            json = json.replace("\"texture\": \"#top\"", "\"texture\": \"#top\", \"tintindex\": 0")
                    .replace("\"parent\": \"block/block\"", "\"parent\": \"minecraft:block/block\"");
            write(resources.resolve("assets/" + NS + "/models/block/tinted_" + shape + ".json"), json);
        }
    }

    private static String arrayBody(String json, String key) {
        int at = json.indexOf("\"" + key + "\"");
        if (at < 0) {
            return null;
        }
        int open = json.indexOf('[', at);
        int depth = 0;
        for (int i = open; i < json.length(); i++) {
            if (json.charAt(i) == '[') depth++;
            if (json.charAt(i) == ']' && --depth == 0) {
                return json.substring(open + 1, i).strip();
            }
        }
        return null;
    }

    private static void writeStairModels(Path resources, String name, String side, String top, String bottom, String renderType, String parentPrefix) throws IOException {
        String[][] variants = {{"", "stairs"}, {"_inner", "inner_stairs"}, {"_outer", "outer_stairs"}};
        for (String[] v : variants) {
            String json = "{\n  \"parent\": \"" + parentPrefix + v[1] + "\",\n"
                    + (renderType == null ? "" : "  \"render_type\": \"" + renderType + "\",\n")
                    + "  \"textures\": {\n    \"bottom\": " + bottom + ",\n    \"side\": " + side + ",\n    \"top\": " + top + "\n  }\n}\n";
            write(resources.resolve("assets/" + NS + "/models/block/" + name + v[0] + ".json"), json);
        }
    }

    /** Vanilla's oak stairs blockstate with the model names swapped, so every rotation matches vanilla. */
    private static void writeBlockstate(Path resources, String name, String vanillaStairs) throws IOException {
        String json = vanillaStairs.replace("minecraft:block/oak_stairs", NS + ":block/" + name);
        write(resources.resolve("assets/" + NS + "/blockstates/" + name + ".json"), json);
    }

    /** Keeps every name that isn't for extra stairs, then adds the stair names, sorted. */
    private static void writeLang(Path file, Map<String, String> stairNames) throws IOException {
        Map<String, String> names = new java.util.TreeMap<>();
        if (Files.exists(file)) {
            Matcher m = Pattern.compile("\"([^\"]+)\"\\s*:\\s*\"([^\"]*)\"").matcher(Files.readString(file));
            while (m.find()) {
                if (!m.group(1).endsWith("_stairs")) {
                    names.put(m.group(1), m.group(2));
                }
            }
        }
        names.putAll(stairNames);
        List<String> lines = new ArrayList<>();
        names.forEach((k, v) -> lines.add("  \"" + k + "\": \"" + v + "\""));
        write(file, "{\n" + String.join(",\n", lines) + "\n}\n");
    }

    private static String lootTable(String name) {
        return "{\n  \"type\": \"minecraft:block\",\n  \"pools\": [\n    {\n      \"condition\": {\n        \"type\": \"minecraft:survives_explosion\"\n      },\n"
                + "      \"entries\": [\n        {\n          \"type\": \"minecraft:item\",\n          \"name\": \"" + NS + ":" + name + "\"\n        }\n      ],\n"
                + "      \"rolls\": 1\n    }\n  ],\n  \"random_sequence\": \"" + NS + ":blocks/" + name + "\"\n}\n";
    }

    /** Whether a vanilla block tag holds the block, following nested #tags. */
    private static boolean blockTagContains(ZipFile jar, String tag, String block, int depth) throws IOException {
        String json = read(jar, "data/minecraft/tags/block/" + tag + ".json");
        if (json == null || depth > 6) {
            return false;
        }
        Matcher m = Pattern.compile("\"(#?)minecraft:([a-z0-9_/]+)\"").matcher(json);
        while (m.find()) {
            if (m.group(1).isEmpty() ? m.group(2).equals(block) : blockTagContains(jar, m.group(2), block, depth + 1)) {
                return true;
            }
        }
        return false;
    }

    private static String tagJson(TreeSet<String> ids) {
        return "{\n  \"replace\": false,\n  \"values\": [\n    \"" + String.join("\",\n    \"", ids) + "\"\n  ]\n}\n";
    }

    private static String langValue(String lang, String key) {
        Matcher m = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\"([^\"]*)\"").matcher(lang);
        return m.find() ? m.group(1) : null;
    }

    private static String titleCase(String id) {
        StringBuilder sb = new StringBuilder();
        for (String word : id.split("_")) {
            sb.append(sb.length() == 0 ? "" : " ").append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return sb.toString();
    }

    private static String read(ZipFile jar, String path) throws IOException {
        ZipEntry entry = jar.getEntry(path);
        if (entry == null) {
            return null;
        }
        try (InputStream in = jar.getInputStream(entry)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void write(Path file, String content) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }
}
