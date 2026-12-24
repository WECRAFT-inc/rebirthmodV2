package fr.wecraft.rebirth.space;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Monde spatial (point d'apparition dans le vide) et saut hyperespace. */
public class SpaceEvents {

    /** Monde vide : le jeu placerait le joueur tout en bas du monde ; on le fait apparaître à Y = 100. */
    @SubscribeEvent
    public void onCreateSpawn(LevelEvent.CreateSpawnPosition event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        if (level.getChunkSource().getGenerator() instanceof FlatLevelSource flat
                && flat.settings().getLayersInfo().isEmpty()) {
            // Construit au premier tick serveur, quand les chunks d'apparition sont prêts
            AirlockState.get(level).pending = true;
            AirlockState.get(level).setDirty();
            event.getSettings().setSpawn(SPAWN, 0.0F);
            event.setCanceled(true);
        }
    }

    /** Mémorise que le sas d'apparition reste à construire (une seule fois, à la création du monde). */
    public static class AirlockState extends net.minecraft.world.level.saveddata.SavedData {
        boolean pending;

        static AirlockState get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(new Factory<>(AirlockState::new, (tag, reg) -> {
                AirlockState st = new AirlockState();
                st.pending = tag.getBoolean("pending");
                return st;
            }, null), "rebirth_airlock");
        }

        @Override
        public net.minecraft.nbt.CompoundTag save(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
            tag.putBoolean("pending", pending);
            return tag;
        }
    }

    /** Point d'apparition, au centre du sas. */
    public static final BlockPos SPAWN = new BlockPos(0, 100, 0);

    /**
     * Sas de départ pressurisé autour du point d'apparition (l'extérieur est le vide) : intérieur 7×5×7,
     * coque en béton gris avec hublots, éclairage, et une bouche de ventilation au plafond qui crée le compartiment
     * (rempli d'air standard à sa création).
     */
    private static void buildSpawnAirlock(ServerLevel level) {
        int r = 4, y0 = SPAWN.getY() - 1, y1 = SPAWN.getY() + 5;
        for (int x = -r; x <= r; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = -r; z <= r; z++) {
                    boolean shell = Math.abs(x) == r || Math.abs(z) == r || y == y0 || y == y1;
                    net.minecraft.world.level.block.state.BlockState state;
                    if (!shell) state = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
                    else if ((Math.abs(x) == r || Math.abs(z) == r) && y == SPAWN.getY() + 2 && Math.abs(x + z) % 2 == 0
                            && Math.abs(x) != Math.abs(z)) state = net.minecraft.world.level.block.Blocks.GLASS.defaultBlockState();
                    else if (y == y1 && Math.abs(x) == r - 1 && Math.abs(z) == r - 1)
                        state = net.minecraft.world.level.block.Blocks.SEA_LANTERN.defaultBlockState();
                    else state = net.minecraft.world.level.block.Blocks.GRAY_CONCRETE.defaultBlockState();
                    level.setBlock(new BlockPos(x, y, z), state, net.minecraft.world.level.block.Block.UPDATE_ALL);
                }
            }
        }
        level.setBlock(new BlockPos(0, y1, 0), fr.wecraft.rebirth.registry.ModBlocks.VENT.get().defaultBlockState()
                .setValue(fr.wecraft.rebirth.block.VentBlock.FACING, net.minecraft.core.Direction.DOWN),
                net.minecraft.world.level.block.Block.UPDATE_ALL);
    }

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        Hyperspace.tick(event.getServer());
        if (event.getServer().getTickCount() % 20 == 0) fr.wecraft.rebirth.nav.JumpCall.tick(event.getServer());
        ServerLevel overworld = event.getServer().overworld();
        AirlockState state = AirlockState.get(overworld);
        if (state.pending) {
            buildSpawnAirlock(overworld);
            state.pending = false;
            state.setDirty();
        }
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) Hyperspace.sync(p);
    }

    @SubscribeEvent
    public void onServerStopped(ServerStoppedEvent event) {
        Hyperspace.reset();
    }
}
