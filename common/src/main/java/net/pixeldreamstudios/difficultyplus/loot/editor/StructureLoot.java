package net.pixeldreamstudios.difficultyplus.loot.editor;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import net.minecraft.FileUtil;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.pixeldreamstudios.difficultyplus.DifficultyPlus;

import java.io.InputStream;
import java.io.Reader;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class StructureLoot {

    public static final String LISTED_DIRECTORY = "difficultyplus_structure_loot";

    private static final FileToIdConverter TEMPLATES = new FileToIdConverter("structure", ".nbt");
    private static final FileToIdConverter LISTED = FileToIdConverter.json(LISTED_DIRECTORY);
    private static final String LOCATION = "location";
    private static final Map<ResourceLocation, List<FoundTable>> CACHE = new ConcurrentHashMap<>();

    private final ResourceManager resources;
    private final Registry<Structure> structures;
    private final Registry<StructureTemplatePool> pools;
    private final Registry<StructureProcessorList> processors;
    private final RegistryOps<JsonElement> ops;
    private final LootFinder finder;
    private final Set<ResourceLocation> visitedPools = new HashSet<>();
    private final Set<ResourceLocation> visitedTemplates = new HashSet<>();
    private final Set<ResourceLocation> visitedProcessors = new HashSet<>();

    private StructureLoot(MinecraftServer server) {
        RegistryAccess registries = server.registryAccess();
        this.resources = server.getResourceManager();
        this.structures = registries.registryOrThrow(Registries.STRUCTURE);
        this.pools = registries.registryOrThrow(Registries.TEMPLATE_POOL);
        this.processors = registries.registryOrThrow(Registries.PROCESSOR_LIST);
        this.ops = RegistryOps.create(JsonOps.INSTANCE, registries);
        this.finder = new LootFinder(server);
    }

    public static void forget() {
        CACHE.clear();
    }

    public static List<FoundTable> of(MinecraftServer server, ResourceLocation structure) {
        List<FoundTable> known = CACHE.get(structure);
        if (known == null) {
            known = new StructureLoot(server).scan(structure);
            CACHE.put(structure, known);
        }
        return known;
    }

    private List<FoundTable> scan(ResourceLocation id) {
        listed(id);
        JsonElement json = encode(structures, Structure.DIRECT_CODEC, id);
        if (json != null) {
            finder.json(json, (key, value) -> {
                pool(value);
                template(value);
            });
        }
        return finder.found();
    }

    private void listed(ResourceLocation id) {
        LISTED.listMatchingResources(resources).forEach((file, resource) -> {
            try (Reader reader = resource.openAsReader()) {
                JsonElement tables = JsonParser.parseReader(reader).getAsJsonObject().get(id.toString());
                if (tables != null) {
                    tables.getAsJsonArray().forEach(table ->
                            finder.add(ResourceLocation.tryParse(table.getAsString()), FoundIn.LISTED));
                }
            } catch (Exception e) {
                DifficultyPlus.LOGGER.warn("Could not read structure loot list {}", file, e);
            }
        });
    }

    private void pool(String text) {
        ResourceLocation id = ResourceLocation.tryParse(text);
        if (id == null || !pools.containsKey(id) || !visitedPools.add(id)) {
            return;
        }
        JsonElement json = encode(pools, StructureTemplatePool.DIRECT_CODEC, id);
        if (json != null) {
            finder.json(json, (key, value) -> {
                if (key.equals(LOCATION)) {
                    template(value);
                }
                processor(value);
                pool(value);
            });
        }
    }

    private void processor(String text) {
        ResourceLocation id = ResourceLocation.tryParse(text);
        if (id == null || !processors.containsKey(id) || !visitedProcessors.add(id)) {
            return;
        }
        JsonElement json = encode(processors, StructureProcessorType.DIRECT_CODEC, id);
        if (json != null) {
            finder.json(json, LootFinder.NOTHING_ELSE);
        }
    }

    private void template(String text) {
        ResourceLocation id = ResourceLocation.tryParse(text);
        if (id == null || !visitedTemplates.add(id)) {
            return;
        }
        ResourceLocation file = TEMPLATES.idToFile(id);
        if (FileUtil.decomposePath(file.getPath()).result().isEmpty()) {
            return;
        }
        Resource resource = resources.getResource(file).orElse(null);
        if (resource == null) {
            return;
        }
        try (InputStream stream = resource.open()) {
            CompoundTag nbt = NbtIo.readCompressed(stream, NbtAccounter.unlimitedHeap());
            finder.nbt(nbt, FoundIn.ROOM, (key, value) -> pool(value));
        } catch (Exception e) {
            DifficultyPlus.LOGGER.debug("Could not read structure file {}", id, e);
        }
    }

    private <T> JsonElement encode(Registry<T> registry, Codec<T> codec, ResourceLocation id) {
        T value = registry.get(id);
        JsonElement json = value == null ? null : codec.encodeStart(ops, value).result().orElse(null);
        return json == null ? readFile(registry.key(), id) : json;
    }

    private JsonElement readFile(ResourceKey<? extends Registry<?>> registry, ResourceLocation id) {
        FileToIdConverter files = FileToIdConverter.json(Registries.elementsDirPath(registry));
        Resource resource = resources.getResource(files.idToFile(id)).orElse(null);
        if (resource == null) {
            return null;
        }
        try (Reader reader = resource.openAsReader()) {
            return JsonParser.parseReader(reader);
        } catch (Exception e) {
            DifficultyPlus.LOGGER.debug("Could not read {}", id, e);
            return null;
        }
    }
}
