package fr.wecraft.rebirth.screen;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

import javax.annotation.Nullable;

import com.google.gson.JsonObject;

import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Relais écran : relie des écrans à un ordinateur. Le mode choisi sur l'ordinateur est conservé ici.
 * <ul>
 * <li>default : les écrans affichent le réglage de l'admin ;</li>
 * <li>mirror : recopie de la page ouverte sur l'ordinateur, au niveau d'accès de la personne qui l'utilise ;</li>
 * <li>page : une page Meridian précise, figée ;</li>
 * <li>text : un texte.</li>
 * </ul>
 */
public class ScreenRelayBlockEntity extends BlockEntity {
    public static final int MAX_SCREENS = 64;
    private String id = "";
    private final Set<BlockPos> screens = new LinkedHashSet<>();
    @Nullable
    private BlockPos computer;
    private String mode = "default", page = "overview", text = "", uuid = "";

    public ScreenRelayBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SCREEN_RELAY.get(), pos, state);
    }

    public String id() {
        return id;
    }

    public void ensureId(Level level) {
        if (id.isEmpty()) {
            id = String.format(Locale.ROOT, "REL-%04X", level.random.nextInt(0x10000));
            setChanged();
        }
    }

    @Nullable
    public BlockPos computer() {
        return computer;
    }

    public Set<BlockPos> screens() {
        return screens;
    }

    public String mode() {
        return mode;
    }

    public String page() {
        return page;
    }

    public String text() {
        return text;
    }

    public void setComputer(@Nullable BlockPos pos) {
        computer = pos == null ? null : pos.immutable();
        setChanged();
    }

    /** Ajoute ou retire un écran. Renvoie true si l'écran est maintenant relié. */
    public boolean toggleScreen(BlockPos pos) {
        pos = pos.immutable();
        if (screens.remove(pos)) {
            if (level != null && level.getBlockEntity(pos) instanceof ScreenBlockEntity s && s.relayId().equals(id)) s.setOverride("", "");
            setChanged();
            return false;
        }
        if (screens.size() >= MAX_SCREENS) return false;
        screens.add(pos);
        setChanged();
        apply();
        return true;
    }

    public void setMode(String mode, String page, String text, String uuid) {
        this.mode = switch (mode) {
            case "mirror", "page", "text" -> mode;
            default -> "default";
        };
        if (page != null && !page.isBlank()) this.page = page.length() > 24 ? page.substring(0, 24) : page;
        if (text != null) this.text = text.length() > 600 ? text.substring(0, 600) : text;
        if (uuid != null) this.uuid = uuid;
        setChanged();
        apply();
    }

    /** JSON du réglage imposé aux écrans ("" en mode par défaut). */
    public String overrideJson() {
        JsonObject o = new JsonObject();
        switch (mode) {
            case "mirror", "page" -> {
                o.addProperty("mode", "page");
                o.addProperty("page", page);
                if (!uuid.isEmpty()) o.addProperty("uuid", uuid);
                if (mode.equals("mirror") && computer != null && level != null) o.addProperty("mirror", ComputerService.mirrorKey(level, computer));
            }
            case "text" -> {
                o.addProperty("mode", "text");
                o.addProperty("text", text);
                o.addProperty("size", 3);
            }
            default -> {
                return "";
            }
        }
        return o.toString();
    }

    public void apply() {
        if (level == null || level.isClientSide) return;
        ensureId(level);
        String json = overrideJson();
        for (BlockPos p : screens) {
            if (level.isLoaded(p) && level.getBlockEntity(p) instanceof ScreenBlockEntity s) s.setOverride(json, json.isEmpty() ? "" : id);
        }
        Screens.markDirty();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ScreenRelayBlockEntity be) {
        // Réapplique de temps en temps : un écran chargé après le relais reçoit ainsi son réglage.
        if (level.getGameTime() % 100 == (pos.asLong() & 63)) be.apply();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        Screens.addRelay(this);
    }

    @Override
    public void setRemoved() {
        Screens.removeRelay(this);
        super.setRemoved();
    }

    @Override
    public void onChunkUnloaded() {
        Screens.removeRelay(this);
        super.onChunkUnloaded();
    }

    /** Relais cassé : les écrans reprennent le réglage de l'admin. */
    public void release() {
        if (level == null) return;
        for (BlockPos p : screens)
            if (level.getBlockEntity(p) instanceof ScreenBlockEntity s && s.relayId().equals(id)) s.setOverride("", "");
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("relId", id);
        ListTag l = new ListTag();
        for (BlockPos p : screens) l.add(LongTag.valueOf(p.asLong()));
        tag.put("screens", l);
        if (computer != null) tag.put("computer", NbtUtils.writeBlockPos(computer));
        tag.putString("mode", mode);
        tag.putString("page", page);
        tag.putString("text", text);
        tag.putString("uuid", uuid);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        id = tag.getString("relId");
        screens.clear();
        for (Tag t : tag.getList("screens", Tag.TAG_LONG)) screens.add(BlockPos.of(((LongTag) t).getAsLong()));
        computer = NbtUtils.readBlockPos(tag, "computer").orElse(null);
        mode = tag.getString("mode").isEmpty() ? "default" : tag.getString("mode");
        page = tag.getString("page").isEmpty() ? "overview" : tag.getString("page");
        text = tag.getString("text");
        uuid = tag.getString("uuid");
    }
}
