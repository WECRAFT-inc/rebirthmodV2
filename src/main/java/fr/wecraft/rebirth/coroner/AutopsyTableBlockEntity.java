package fr.wecraft.rebirth.coroner;

import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Une housse sur la table ; l'autopsie dure 45 s, le médecin doit rester à côté. */
public class AutopsyTableBlockEntity extends BlockEntity {
    private static final int DURATION = 900;
    private ItemStack bag = ItemStack.EMPTY;
    private UUID doctor;
    private int progress;

    public AutopsyTableBlockEntity(BlockPos pos, BlockState state) { super(fr.wecraft.rebirth.registry.ModBlockEntities.AUTOPSY_TABLE.get(), pos, state); }

    ItemStack bag() { return bag; }

    private void occupied(boolean v) {
        if (level != null && getBlockState().getValue(AutopsyTableBlock.OCCUPIED) != v) {
            level.setBlock(worldPosition, getBlockState().setValue(AutopsyTableBlock.OCCUPIED, v), Block.UPDATE_ALL);
            BlockPos foot = worldPosition.relative(getBlockState().getValue(AutopsyTableBlock.FACING).getOpposite());
            BlockState fs = level.getBlockState(foot);
            if (fs.getBlock() instanceof AutopsyTableBlock && fs.getValue(AutopsyTableBlock.PART) == net.minecraft.world.level.block.state.properties.BedPart.FOOT)
                level.setBlock(foot, fs.setValue(AutopsyTableBlock.OCCUPIED, v), Block.UPDATE_ALL);
        }
    }

    void place(Player p, ItemStack stack) {
        if (!bag.isEmpty()) { p.displayClientMessage(Component.literal("La table est déjà occupée.").withStyle(ChatFormatting.GRAY), true); return; }
        bag = stack.split(1);
        progress = 0; doctor = null;
        occupied(true); setChanged();
        level.playSound(null, worldPosition, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.BLOCKS, .8f, .7f);
        p.displayClientMessage(Component.literal("Corps de " + BodyBagItem.name(bag) + " sur la table. Main vide : commencer l'autopsie.").withStyle(ChatFormatting.AQUA), true);
    }

    void use(Player p) {
        if (bag.isEmpty()) { p.displayClientMessage(Component.literal("Posez une housse mortuaire pleine sur la table.").withStyle(ChatFormatting.GRAY), true); return; }
        if (p.isShiftKeyDown()) {
            if (!p.getInventory().add(bag)) p.drop(bag, false);
            bag = ItemStack.EMPTY; doctor = null; progress = 0;
            occupied(false); setChanged();
            return;
        }
        CompoundTag t = BodyBagItem.data(bag);
        if (t.getBoolean("autopsied")) { p.displayClientMessage(Component.literal("Autopsie déjà pratiquée sur ce corps.").withStyle(ChatFormatting.GRAY), true); return; }
        if (doctor != null && !doctor.equals(p.getUUID())) { p.displayClientMessage(Component.literal("Un autre médecin pratique déjà l'autopsie.").withStyle(ChatFormatting.GRAY), true); return; }
        doctor = p.getUUID();
        p.displayClientMessage(Component.literal("Autopsie de " + BodyBagItem.name(bag) + " commencée : restez à côté de la table.").withStyle(ChatFormatting.AQUA), true);
    }

    void serverTick() {
        if (doctor == null || bag.isEmpty() || !(level instanceof ServerLevel sl)) return;
        ServerPlayer p = sl.getServer().getPlayerList().getPlayer(doctor);
        if (p == null || p.level() != level || p.distanceToSqr(worldPosition.getCenter()) > 16) {
            if (p != null) p.displayClientMessage(Component.literal("Autopsie interrompue : vous vous êtes éloigné.").withStyle(ChatFormatting.RED), true);
            doctor = null; return;
        }
        progress++;
        if (progress % 20 == 0) {
            String step = progress < DURATION / 3 ? "examen externe" : progress < DURATION * 2 / 3 ? "examen interne" : "prélèvements et analyses";
            p.displayClientMessage(Component.literal(String.format("Autopsie · %s : %d %%", step, progress * 100 / DURATION)).withStyle(ChatFormatting.AQUA), true);
        }
        if (progress % 40 == 0) level.playSound(null, worldPosition, progress < DURATION / 3 ? SoundEvents.BOOK_PAGE_TURN : SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, .4f, 1.2f);
        if (progress % 60 == 0 && progress > DURATION / 3) sl.sendParticles(ParticleTypes.DAMAGE_INDICATOR, worldPosition.getX() + .5, worldPosition.getY() + 1, worldPosition.getZ() + .5, 1, .2, .05, .2, 0);
        if (progress < DURATION) return;
        CompoundTag t = BodyBagItem.data(bag);
        ItemStack rep = Autopsy.report(t, bag.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY), fr.wecraft.rebirth.identity.Identity.shipName(p));
        if (!p.getInventory().add(rep)) p.drop(rep, false);
        t.putBoolean("autopsied", true);
        bag.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        doctor = null; progress = 0; setChanged();
        level.playSound(null, worldPosition, SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.BLOCKS, .8f, 1f);
        p.displayClientMessage(Component.literal("Autopsie terminée : rapport remis.").withStyle(ChatFormatting.GREEN), true);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider r) {
        super.saveAdditional(tag, r);
        if (!bag.isEmpty()) tag.put("bag", bag.save(r));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider r) {
        super.loadAdditional(tag, r);
        bag = tag.contains("bag") ? ItemStack.parse(r, tag.getCompound("bag")).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
    }
}
