package com.stupidcure;

import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public class GameEvents {
    @SubscribeEvent
    public static void onMobDrops(LivingDropsEvent event) {
        LivingEntity mob = event.getEntity();
        if (!(mob.level() instanceof ServerLevel level)
                || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) return;
        EntityType<?> type = mob.getType();
        Item item;
        double chance;
        if (type == EntityType.ZOMBIE) {
            item = ModRegistry.SLUDGE.get();
            chance = Config.SLUDGE_CHANCE.get();
        } else if (type == EntityType.BLAZE || type == EntityType.WITHER_SKELETON) {
            item = ModRegistry.ASH.get();
            chance = Config.ASH_CHANCE.get();
        } else {
            return;
        }
        if (level.random.nextDouble() < chance) {
            event.getDrops().add(new ItemEntity(level, mob.getX(), mob.getY(), mob.getZ(), new ItemStack(item)));
        }
    }

    @SubscribeEvent
    public static void onBlockDrops(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof Player)) return;
        BlockState state = event.getState();
        Item item;
        double chance;
        if (state.is(Blocks.SCULK) || state.is(Blocks.SCULK_CATALYST)) {
            item = ModRegistry.SPORES.get();
            chance = Config.SPORES_CHANCE.get();
        } else if (state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS)) {
            item = ModRegistry.HERB.get();
            chance = Config.HERB_CHANCE.get();
        } else {
            return;
        }
        // Stops silk touch / shears place-and-break farming
        boolean droppedItself = event.getDrops().stream().map(ItemEntity::getItem).anyMatch(s ->
                s.is(Items.SCULK) || s.is(Items.SCULK_CATALYST) || s.is(Items.SHORT_GRASS) || s.is(Items.TALL_GRASS));
        if (droppedItself || event.getLevel().random.nextDouble() >= chance) return;
        BlockPos pos = event.getPos();
        event.getDrops().add(new ItemEntity(event.getLevel(),
                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(item)));
    }

    @SubscribeEvent
    public static void onPlacementCheck(MobSpawnEvent.SpawnPlacementCheck event) {
        if (blocked(event.getLevel(), event.getEntityType(), event.getPos(), event.getSpawnType())) {
            event.setResult(MobSpawnEvent.SpawnPlacementCheck.Result.FAIL);
        }
    }

    @SubscribeEvent
    public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        BlockPos pos = BlockPos.containing(event.getX(), event.getY(), event.getZ());
        if (blocked(event.getLevel(), event.getEntity().getType(), pos, event.getSpawnType())) {
            event.setSpawnCancelled(true);
        }
    }

    private static boolean blocked(ServerLevelAccessor accessor, EntityType<?> type, BlockPos pos, MobSpawnType reason) {
        // The instanceof check skips worldgen threads
        if (!(accessor instanceof ServerLevel level)
                || level.dimension() != Level.OVERWORLD
                || type.getCategory() != MobCategory.MONSTER
                || reason == MobSpawnType.SPAWN_EGG
                || reason == MobSpawnType.COMMAND
                || reason == MobSpawnType.DISPENSER) return false;
        return CureData.get(level.getServer()).cured && CureLogic.isSurface(level, pos);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        CureLogic.tick(event.getServer());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) CureLogic.forget(player);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        CureLogic.shutdown();
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("stupidcure")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("status").executes(ctx -> {
                    CureData d = CureData.get(ctx.getSource().getServer());
                    String text = d.cured ? "CURED"
                            : d.running ? "Countdown: " + d.ticksLeft / 20 + "s left at " + d.pos.toShortString()
                            : "Not cured";
                    ctx.getSource().sendSuccess(() -> Component.literal(text), false);
                    return 1;
                }))
                .then(Commands.literal("reset").executes(ctx -> {
                    CureLogic.reset(ctx.getSource().getServer());
                    ctx.getSource().sendSuccess(() -> Component.literal("Cure state reset."), true);
                    return 1;
                })));
    }
}
