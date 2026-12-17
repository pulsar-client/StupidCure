package com.stupidcure;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

public class CureData extends SavedData {
    public boolean cured;
    public boolean running;
    public BlockPos pos = BlockPos.ZERO;
    public int ticksLeft;
    public int totalTicks;

    public static CureData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(CureData::new, CureData::load), "stupidcure_cure");
    }

    private static CureData load(CompoundTag tag, HolderLookup.Provider registries) {
        CureData data = new CureData();
        data.cured = tag.getBoolean("cured");
        data.running = tag.getBoolean("running");
        data.pos = BlockPos.of(tag.getLong("pos"));
        data.ticksLeft = tag.getInt("ticksLeft");
        data.totalTicks = tag.getInt("totalTicks");
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putBoolean("cured", cured);
        tag.putBoolean("running", running);
        tag.putLong("pos", pos.asLong());
        tag.putInt("ticksLeft", ticksLeft);
        tag.putInt("totalTicks", totalTicks);
        return tag;
    }
}
