package com.abilitydiscs;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Property;
import net.minecraft.util.Identifier;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Obsidian cages. Every replaced block's original state is stored (and persisted to disk, so a crash or
 * restart cannot leave obsidian behind). Overlapping cages share ownership of a position: the original
 * state is only written back when the last owning cage expires.
 */
public final class CageManager {
    private record Key(Identifier dim, BlockPos pos) {}

    private static final class Saved {
        final BlockState original;
        final Set<Integer> owners = new HashSet<>();
        Saved(BlockState s) { original = s; }
    }

    private static final class Cage {
        int id; int expire; List<Key> keys = new ArrayList<>();
    }

    private static final Map<Key, Saved> SAVED = new HashMap<>();
    private static final List<Cage> CAGES = new ArrayList<>();
    private static int nextId = 1;
    private static MinecraftServer server;
    private static final Gson GSON = new Gson();

    private CageManager() {}

    /** @return null on success, otherwise a player-facing error message. */
    public static String create(ServerPlayerEntity caster, ServerPlayerEntity target, ServerWorld w, MinecraftServer s) {
        server = s;
        DiscConfig c = DiscConfig.INSTANCE;
        int n = c.cageSize, half = n / 2;
        BlockPos f = target.getBlockPos();
        int minX = f.getX() - half, maxX = f.getX() + half;
        int minZ = f.getZ() - half, maxZ = f.getZ() + half;
        int minY = f.getY() - 1, maxY = minY + n - 1;

        // never trap the user
        if (caster.getEntityWorld() == w) {
            BlockPos a = caster.getBlockPos();
            BlockPos b = BlockPos.ofFloored(caster.getEyePos());
            if (inBox(a, minX, maxX, minY, maxY, minZ, maxZ) || inBox(b, minX, maxX, minY, maxY, minZ, maxZ)) {
                return "You are too close to the target - the cage would trap you.";
            }
        }

        List<BlockPos> shell = new ArrayList<>();
        for (int x = minX; x <= maxX; x++)
            for (int y = minY; y <= maxY; y++)
                for (int z = minZ; z <= maxZ; z++) {
                    boolean edge = x == minX || x == maxX || y == minY || y == maxY || z == minZ || z == maxZ;
                    if (!edge) continue;
                    BlockPos p = new BlockPos(x, y, z);
                    if (c.respectProtectedRegions && !caster.canModifyAt(w, p)) return "The target is inside a protected area.";
                    shell.add(p);
                }

        Identifier dim = w.getRegistryKey().getValue();
        Cage cage = new Cage();
        cage.id = nextId++;
        cage.expire = s.getTicks() + c.cageDurationSeconds * 20;

        for (BlockPos p : shell) {
            BlockState cur = w.getBlockState(p);
            Key k = new Key(dim, p.toImmutable());
            Saved sv = SAVED.get(k);
            if (sv == null) {
                if (cur.isOf(Blocks.OBSIDIAN) || cur.hasBlockEntity() || cur.getHardness(w, p) < 0) continue;
                sv = new Saved(cur);
                SAVED.put(k, sv);
                w.setBlockState(p, Blocks.OBSIDIAN.getDefaultState(), Block.NOTIFY_LISTENERS);
            }
            sv.owners.add(cage.id);
            cage.keys.add(k);
        }
        CAGES.add(cage);
        save();
        return null;
    }

    private static boolean inBox(BlockPos p, int x0, int x1, int y0, int y1, int z0, int z1) {
        return p.getX() >= x0 && p.getX() <= x1 && p.getY() >= y0 && p.getY() <= y1 && p.getZ() >= z0 && p.getZ() <= z1;
    }

    public static void tick(int now) {
        if (CAGES.isEmpty()) return;
        boolean changed = false;
        Iterator<Cage> it = CAGES.iterator();
        while (it.hasNext()) {
            Cage c = it.next();
            if (now < c.expire) continue;
            it.remove();
            for (Key k : c.keys) {
                Saved sv = SAVED.get(k);
                if (sv == null) continue;
                sv.owners.remove(c.id);
                if (sv.owners.isEmpty()) { restoreBlock(k, sv.original); SAVED.remove(k); }
            }
            changed = true;
        }
        if (changed) save();
    }

    private static void restoreBlock(Key k, BlockState original) {
        if (server == null) return;
        ServerWorld w = server.getWorld(RegistryKey.of(RegistryKeys.WORLD, k.dim()));
        if (w == null) return;
        BlockState cur = w.getBlockState(k.pos());
        // only overwrite our obsidian (or air if a player mined it); never clobber something a player built
        if (cur.isOf(Blocks.OBSIDIAN) || cur.isAir()) {
            w.setBlockState(k.pos(), original, Block.NOTIFY_LISTENERS);
        }
    }

    /** Called on SERVER_STOPPING: put the world back exactly as it was. */
    public static void restoreAll(MinecraftServer s) {
        server = s;
        for (Map.Entry<Key, Saved> e : SAVED.entrySet()) restoreBlock(e.getKey(), e.getValue().original);
        SAVED.clear();
        CAGES.clear();
        deleteFile();
    }

    /** Called on SERVER_STARTED: restores cages left behind by a crash or hard kill. */
    public static void recover(MinecraftServer s) {
        server = s;
        Path file = file();
        if (file == null || !Files.exists(file)) return;
        int restored = 0;
        try (Reader r = Files.newBufferedReader(file)) {
            JsonArray arr = GSON.fromJson(r, JsonArray.class);
            if (arr != null) {
                for (JsonElement el : arr) {
                    JsonObject o = el.getAsJsonObject();
                    Key k = new Key(Identifier.of(o.get("dim").getAsString()),
                            new BlockPos(o.get("x").getAsInt(), o.get("y").getAsInt(), o.get("z").getAsInt()));
                    restoreBlock(k, decode(o));
                    restored++;
                }
            }
        } catch (Exception ex) {
            AbilityDiscsMod.LOGGER.error("Failed to recover cage data from {}", file, ex);
            return; // keep the file so nothing is lost
        }
        deleteFile();
        if (restored > 0) AbilityDiscsMod.LOGGER.info("Restored {} blocks from cages left over from a previous run", restored);
    }

    // ---- persistence -------------------------------------------------------------------------------

    private static Path file() {
        return server == null ? null : server.getSavePath(WorldSavePath.ROOT).resolve("abilitydiscs_cages.json");
    }

    private static void save() {
        Path file = file();
        if (file == null) return;
        try {
            if (SAVED.isEmpty()) { Files.deleteIfExists(file); return; }
            JsonArray arr = new JsonArray();
            for (Map.Entry<Key, Saved> e : SAVED.entrySet()) arr.add(encode(e.getKey(), e.getValue().original));
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(tmp, GSON.toJson(arr));
            Files.move(tmp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception ex) {
            AbilityDiscsMod.LOGGER.error("Could not persist cage data", ex);
        }
    }

    private static void deleteFile() {
        try { Path f = file(); if (f != null) Files.deleteIfExists(f); } catch (Exception ignored) {}
    }

    private static JsonObject encode(Key k, BlockState st) {
        JsonObject o = new JsonObject();
        o.addProperty("dim", k.dim().toString());
        o.addProperty("x", k.pos().getX());
        o.addProperty("y", k.pos().getY());
        o.addProperty("z", k.pos().getZ());
        o.addProperty("block", Registries.BLOCK.getId(st.getBlock()).toString());
        JsonObject props = new JsonObject();
        for (Property<?> p : st.getProperties()) props.addProperty(p.getName(), valueName(st, p));
        o.add("props", props);
        return o;
    }

    private static BlockState decode(JsonObject o) {
        Block b = Registries.BLOCK.get(Identifier.of(o.get("block").getAsString()));
        BlockState st = b.getDefaultState();
        JsonObject props = o.getAsJsonObject("props");
        if (props != null) {
            for (Property<?> p : st.getProperties()) {
                if (props.has(p.getName())) st = apply(st, p, props.get(p.getName()).getAsString());
            }
        }
        return st;
    }

    private static <T extends Comparable<T>> String valueName(BlockState s, Property<T> p) { return p.name(s.get(p)); }

    private static <T extends Comparable<T>> BlockState apply(BlockState s, Property<T> p, String v) {
        return p.parse(v).map(x -> s.with(p, x)).orElse(s);
    }
}
