package com.stupidcure;

import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

public class CureLogic {
    private static final String HORDE_TAG = "stupidcure_horde";
    private static final int[] COLORS = {0xFF5555, 0x55FF55, 0x55FFFF, 0xFFD700, 0xFF55FF, 0xFFFFFF};
    private static ServerBossEvent bar;
    private static int victoryTicks;

    public static boolean isSurface(ServerLevel level, BlockPos pos) {
        return (Config.BLOCK_SKYLIT.get() && level.getBrightness(LightLayer.SKY, pos) > 0)
                || pos.getY() >= Config.SURFACE_MIN_Y.get();
    }

    public static void tryStart(ServerPlayer player, BlockPos pos, ItemStack stack) {
        ServerLevel level = player.serverLevel();
        CureData data = CureData.get(player.server);
        String problem = level.dimension() != Level.OVERWORLD ? "wrong_dimension"
                : data.cured ? "already_cured"
                : data.running ? "already_running" : null;
        if (problem != null) {
            player.displayClientMessage(Component.translatable("message.stupidcure." + problem), true);
            return;
        }
        stack.shrink(1);
        data.running = true;
        data.pos = pos.immutable();
        data.totalTicks = Config.COUNTDOWN_SECONDS.get() * 20;
        data.ticksLeft = data.totalTicks;
        data.setDirty();
        play(level, pos, SoundEvents.BEACON_ACTIVATE, 3F, 1F);
    }

    public static void tick(MinecraftServer server) {
        ServerLevel level = server.overworld();
        CureData data = CureData.get(server);
        if (victoryTicks > 0) victoryEffects(level, data.pos);
        if (!data.running) {
            clearBar();
            return;
        }

        BlockPos pos = data.pos;
        if (level.isLoaded(pos) && !level.getBlockState(pos).is(ModRegistry.MISTIFIER.get())) {
            abort(server, data);
            return;
        }
        int left = --data.ticksLeft;
        data.setDirty();
        if (left <= 0) {
            finish(server, data);
            return;
        }

        updateBar(server, (float) left / data.totalTicks);
        if (left % 5 == 0) particles(level, pos);
        if (left % 80 == 0) play(level, pos, SoundEvents.BEACON_AMBIENT, 2F, 1F);
        if (left % 60 == 30) play(level, pos, SoundEvents.BREEZE_IDLE_GROUND, 2F, 1F);
        if (left <= 200 && left % 20 == 0) play(level, pos, SoundEvents.NOTE_BLOCK_CHIME, 3F, 2F - left / 200F);
        if (Config.FINAL_HORDE.get() && left % 200 == 0) spawnWave(level, pos);
    }

    public static void reset(MinecraftServer server) {
        CureData data = CureData.get(server);
        if (data.running) abort(server, data);
        data.cured = false;
        data.setDirty();
        victoryTicks = 0;
    }

    public static void forget(ServerPlayer player) {
        if (bar != null) bar.removePlayer(player);
    }

    public static void shutdown() {
        clearBar();
        victoryTicks = 0;
    }

    private static void updateBar(MinecraftServer server, float progress) {
        if (bar == null) {
            bar = new ServerBossEvent(Component.translatable("bossbar.stupidcure.pressurizing"),
                    BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.NOTCHED_10);
        }
        server.getPlayerList().getPlayers().forEach(bar::addPlayer);
        bar.setProgress(progress);
    }

    private static void clearBar() {
        if (bar != null) {
            bar.removeAllPlayers();
            bar = null;
        }
    }

    private static void abort(MinecraftServer server, CureData data) {
        data.running = false;
        data.setDirty();
        clearBar();
        Block.popResource(server.overworld(), data.pos, new ItemStack(ModRegistry.CURE.get()));
        server.getPlayerList().broadcastSystemMessage(Component.translatable("message.stupidcure.aborted"), false);
    }

    private static void particles(ServerLevel level, BlockPos pos) {
        double x = pos.getX() + 0.5, y = pos.getY() + 1.1, z = pos.getZ() + 0.5;
        RandomSource r = level.random;
        // A count of 0 sends one particle with a velocity, so it rises
        for (int i = 0; i < 4; i++) {
            level.sendParticles(ParticleTypes.CLOUD, x + (r.nextDouble() - 0.5) * 0.6, y,
                    z + (r.nextDouble() - 0.5) * 0.6, 0, 0, 1, 0, 0.12);
        }
        level.sendParticles(ParticleTypes.END_ROD, x, y, z, 0,
                (r.nextDouble() - 0.5) * 0.3, 1, (r.nextDouble() - 0.5) * 0.3, 0.15);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y, z, 5, 0.6, 0.6, 0.6, 0);
    }

    private static void spawnWave(ServerLevel level, BlockPos center) {
        if (level.getDifficulty() == Difficulty.PEACEFUL
                || !level.hasNearbyAlivePlayer(center.getX(), center.getY(), center.getZ(), 64)) return;
        int alive = level.getEntities(EntityType.ZOMBIE,
                zombie -> zombie.isAlive() && zombie.getTags().contains(HORDE_TAG)).size();
        int wanted = Math.min(4, 15 - alive);
        RandomSource r = level.random;
        for (int attempt = 0; attempt < 40 && wanted > 0; attempt++) {
            double angle = r.nextDouble() * Math.PI * 2;
            int dist = 8 + r.nextInt(9);
            BlockPos base = center.offset((int) (Math.cos(angle) * dist), 0, (int) (Math.sin(angle) * dist));
            if (!level.isLoaded(base)) continue;
            for (int dy = 5; dy >= -5; dy--) {
                BlockPos p = base.above(dy);
                if (level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)
                        && level.getFluidState(p).isEmpty()
                        && level.noCollision(new AABB(p).expandTowards(0, 1, 0))) {
                    Zombie zombie = EntityType.ZOMBIE.spawn(level, p, MobSpawnType.EVENT);
                    if (zombie != null) {
                        zombie.addTag(HORDE_TAG);
                        wanted--;
                    }
                    break;
                }
            }
        }
    }

    private static void finish(MinecraftServer server, CureData data) {
        ServerLevel level = server.overworld();
        data.running = false;
        data.cured = true;
        data.setDirty();
        clearBar();
        victoryTicks = 100;

        level.setWeatherParameters(12000, 0, false, false);
        level.setDayTime((level.getDayTime() / 24000 + 1) * 24000 + 1000);

        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 100, 30));
            p.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("title.stupidcure.subtitle")));
            p.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("title.stupidcure.title")));
            jingle(p, SoundEvents.TOTEM_USE);
            jingle(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE);
            jingle(p, SoundEvents.BEACON_ACTIVATE);
        }
        purge(level);
    }

    private static void purge(ServerLevel level) {
        List<Mob> doomed = new ArrayList<>();
        for (Entity e : level.getAllEntities()) {
            if (e instanceof Mob mob && mob.getType().getCategory() == MobCategory.MONSTER
                    && (mob.getTags().contains(HORDE_TAG)
                    || (!mob.isPersistenceRequired() && isSurface(level, mob.blockPosition())))) {
                doomed.add(mob);
            }
        }
        for (Mob mob : doomed) {
            level.sendParticles(ParticleTypes.CLOUD, mob.getX(), mob.getY() + 1, mob.getZ(), 12, 0.3, 0.5, 0.3, 0.02);
            mob.discard();
        }
    }

    private static void victoryEffects(ServerLevel level, BlockPos pos) {
        victoryTicks--;
        if (victoryTicks % 4 != 0) return;
        double radius = (100 - victoryTicks) / 5.0;
        int points = (int) (radius * 4) + 8;
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2 * i / points;
            level.sendParticles(i % 2 == 0 ? ParticleTypes.END_ROD : ParticleTypes.HAPPY_VILLAGER,
                    pos.getX() + 0.5 + Math.cos(a) * radius, pos.getY() + 1.2,
                    pos.getZ() + 0.5 + Math.sin(a) * radius, 1, 0, 0, 0, 0);
        }
        if (victoryTicks % 12 == 0) firework(level, pos);
    }

    private static void firework(ServerLevel level, BlockPos pos) {
        RandomSource r = level.random;
        int x = pos.getX() + r.nextInt(9) - 4;
        int z = pos.getZ() + r.nextInt(9) - 4;
        int y = Math.max(pos.getY(), level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z)) + 1;
        ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
        rocket.set(DataComponents.FIREWORKS, new Fireworks(1, List.of(new FireworkExplosion(
                FireworkExplosion.Shape.LARGE_BALL, IntList.of(COLORS[r.nextInt(COLORS.length)]),
                IntList.of(0xFFFFFF), true, true))));
        level.addFreshEntity(new FireworkRocketEntity(level, x + 0.5, y, z + 0.5, rocket));
    }

    // Two overloads because some vanilla sounds are SoundEvent and some are Holder<SoundEvent>
    private static void play(ServerLevel level, BlockPos pos, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, pos, sound, SoundSource.BLOCKS, volume, pitch);
    }

    private static void play(ServerLevel level, BlockPos pos, Holder<SoundEvent> sound, float volume, float pitch) {
        play(level, pos, sound.value(), volume, pitch);
    }

    private static void jingle(ServerPlayer player, SoundEvent sound) {
        player.playNotifySound(sound, SoundSource.MASTER, 1F, 1F);
    }
}
