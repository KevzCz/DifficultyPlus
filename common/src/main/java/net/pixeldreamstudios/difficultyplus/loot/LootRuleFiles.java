package net.pixeldreamstudios.difficultyplus.loot;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.architectury.platform.Platform;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.pixeldreamstudios.difficultyplus.DifficultyPlus;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

public final class LootRuleFiles {

    public static final String DIRECTORY = "difficultyplus_loot_rules";
    public static final String EDITED_FOLDER = "loot_rules";

    private static final String EXTENSION = ".json";
    private static final FileToIdConverter DATAPACK = FileToIdConverter.json(DIRECTORY);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private LootRuleFiles() {}

    public static Map<ResourceLocation, LootRule> readDatapacks(ResourceManager manager) {
        Map<ResourceLocation, LootRule> rules = new TreeMap<>();
        DATAPACK.listMatchingResources(manager).forEach((file, resource) -> {
            try (Reader reader = resource.openAsReader()) {
                read(rules, DATAPACK.fileToId(file), reader);
            } catch (Exception e) {
                DifficultyPlus.LOGGER.warn("Could not read loot rule {}", file, e);
            }
        });
        return rules;
    }

    public static Map<ResourceLocation, LootRule> readEdited() {
        Map<ResourceLocation, LootRule> rules = new TreeMap<>();
        Path folder = folder();
        if (!Files.isDirectory(folder)) {
            return rules;
        }
        try (Stream<Path> files = Files.walk(folder)) {
            List<Path> found = files.filter(path -> path.toString().endsWith(EXTENSION)).toList();
            for (Path path : found) {
                ResourceLocation id = idOf(folder.relativize(path));
                if (id == null) {
                    DifficultyPlus.LOGGER.warn("Loot rule file {} has a name that can't be used as an id", path);
                    continue;
                }
                try (Reader reader = Files.newBufferedReader(path)) {
                    read(rules, id, reader);
                } catch (Exception e) {
                    DifficultyPlus.LOGGER.warn("Could not read loot rule {}", path, e);
                }
            }
        } catch (IOException e) {
            DifficultyPlus.LOGGER.warn("Could not list loot rules in {}", folder, e);
        }
        return rules;
    }

    public static boolean write(ResourceLocation id, LootRule rule) {
        Path file = fileOf(id);
        try {
            JsonElement json = LootRule.CODEC.encodeStart(JsonOps.INSTANCE, rule).getOrThrow();
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(json) + System.lineSeparator());
            return true;
        } catch (Exception e) {
            DifficultyPlus.LOGGER.warn("Could not save loot rule {}", id, e);
            return false;
        }
    }

    public static boolean delete(ResourceLocation id) {
        try {
            return Files.deleteIfExists(fileOf(id));
        } catch (IOException e) {
            DifficultyPlus.LOGGER.warn("Could not delete loot rule {}", id, e);
            return false;
        }
    }

    private static void read(Map<ResourceLocation, LootRule> rules, ResourceLocation id, Reader reader) {
        LootRule.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader))
                .ifSuccess(rule -> rules.put(id, checked(id, rule)))
                .ifError(error -> DifficultyPlus.LOGGER.warn("Loot rule {} was skipped: {}", id, error.message()));
    }

    private static LootRule checked(ResourceLocation id, LootRule rule) {
        return new LootRule(rule.enabled(), rule.priority(), checked(id, rule.items()),
                checked(id, rule.lootTables()), checked(id, rule.structures()), checked(id, rule.dimensions()),
                rule.minLevel(), rule.maxLevel(), rule.below(), rule.above(), rule.always(), rule.odds());
    }

    private static List<String> checked(ResourceLocation id, List<String> patterns) {
        for (String pattern : patterns) {
            if (!Patterns.valid(pattern)) {
                throw new IllegalArgumentException("Loot rule " + id + " has an unreadable entry: " + pattern);
            }
        }
        return patterns;
    }

    private static ResourceLocation idOf(Path relative) {
        if (relative.getNameCount() < 2) {
            return null;
        }
        String namespace = relative.getName(0).toString();
        String path = relative.subpath(1, relative.getNameCount()).toString()
                .replace(relative.getFileSystem().getSeparator(), "/");
        return ResourceLocation.tryBuild(namespace, path.substring(0, path.length() - EXTENSION.length()));
    }

    private static Path fileOf(ResourceLocation id) {
        return folder().resolve(id.getNamespace()).resolve(id.getPath() + EXTENSION);
    }

    private static Path folder() {
        return Platform.getConfigFolder().resolve(DifficultyPlus.MOD_ID).resolve(EDITED_FOLDER);
    }
}
