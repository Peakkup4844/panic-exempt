package com.figurapanicexempt.server;

import com.figurapanicexempt.network.SyncExemptListPacket;
import com.mojang.logging.LogUtils;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.slf4j.Logger;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/** The exempt list, saved with the world in data/figurapanicexempt.dat. */
public final class ExemptSavedData extends SavedData {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String NAME = "figurapanicexempt";
    private static final String KEY = "players";
    public static final int MAX_SIZE = SyncExemptListPacket.MAX_ENTRIES;

    public enum AddResult { ADDED, ALREADY_PRESENT, FULL }

    private final Set<UUID> ids = new LinkedHashSet<>();

    public static ExemptSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(ExemptSavedData::load, ExemptSavedData::new, NAME);
    }

    // Skips bad entries instead of failing: a failed load would start an empty list that overwrites the file.
    private static ExemptSavedData load(CompoundTag tag) {
        ExemptSavedData data = new ExemptSavedData();
        if (!tag.contains(KEY))
            return data;
        if (!(tag.get(KEY) instanceof ListTag list)) {
            LOGGER.error("{}.dat: '{}' is not a list, starting with an empty exempt list", NAME, KEY);
            return data;
        }

        for (Tag entry : list) {
            if (entry instanceof IntArrayTag uuid && uuid.getAsIntArray().length == 4 && data.ids.size() < MAX_SIZE) {
                data.ids.add(UUIDUtil.uuidFromIntArray(uuid.getAsIntArray()));
            } else {
                LOGGER.warn("{}.dat: skipping invalid or extra entry {}", NAME, entry);
                data.setDirty(); // save a clean copy
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (UUID id : ids)
            list.add(NbtUtils.createUUID(id));
        tag.put(KEY, list);
        return tag;
    }

    public Set<UUID> ids() {
        return Collections.unmodifiableSet(ids);
    }

    public AddResult add(UUID id) {
        if (ids.contains(id))
            return AddResult.ALREADY_PRESENT;
        if (ids.size() >= MAX_SIZE)
            return AddResult.FULL;
        ids.add(id);
        setDirty();
        return AddResult.ADDED;
    }

    public boolean remove(UUID id) {
        boolean changed = ids.remove(id);
        if (changed)
            setDirty();
        return changed;
    }

    public int clear() {
        int count = ids.size();
        if (count > 0) {
            ids.clear();
            setDirty();
        }
        return count;
    }
}
