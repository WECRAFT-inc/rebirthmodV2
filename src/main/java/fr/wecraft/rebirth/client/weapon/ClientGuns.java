package fr.wecraft.rebirth.client.weapon;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.weapon.GunItem;
import fr.wecraft.rebirth.weapon.Guns;
import fr.wecraft.rebirth.weapon.WeaponItems;
import fr.wecraft.rebirth.weapon.Weapons;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

/** Côté client des armes : tir maintenu, rechargement (R), visée (accroupi), recul, compteur de munitions. */
public final class ClientGuns {
    private ClientGuns() {}

    public static final KeyMapping RELOAD_KEY = new KeyMapping("key.rebirth.reload", org.lwjgl.glfw.GLFW.GLFW_KEY_R, "key.categories.rebirth");
    private static int cooldown;
    private static boolean wasDown;

    public static void init(IEventBus modBus) {
        modBus.addListener((RegisterKeyMappingsEvent e) -> e.register(RELOAD_KEY));
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent e) -> {
            e.registerSpriteSet(fr.wecraft.rebirth.registry.ModParticles.MUZZLE_FLASH.get(), GunParticles.FlashProvider::new);
            e.registerSpriteSet(fr.wecraft.rebirth.registry.ModParticles.SHELL_CASING.get(), GunParticles.ShellProvider::new);
            e.registerSpriteSet(fr.wecraft.rebirth.registry.ModParticles.TRACER.get(), GunParticles.TracerProvider::new);
        });
        modBus.addListener((RegisterClientExtensionsEvent e) -> {
            IClientItemExtensions aim = new IClientItemExtensions() {
                @Override
                public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
                    return HumanoidModel.ArmPose.CROSSBOW_HOLD;
                }
            };
            for (var g : WeaponItems.GUNS.values()) e.registerItem(aim, g.get());
        });
        modBus.addListener((RegisterGuiLayersEvent e) -> e.registerAboveAll(RebirthMod.id("gun_hud"), (g, dt) -> hud(g)));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre e) -> tick());
        NeoForge.EVENT_BUS.addListener((InputEvent.InteractionKeyMappingTriggered e) -> {
            if (e.isUseItem() && gun() != null) { e.setCanceled(true); e.setSwingHand(false); }
        });
        // lunette : ni l'arme, ni la barre d'objets, ni les jauges
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderHandEvent e) -> { if (scoped()) e.setCanceled(true); });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderGuiLayerEvent.Pre e) -> {
            if (!scoped() || e.getName().equals(RebirthMod.id("gun_hud"))) return;
            e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((ComputeFovModifierEvent e) -> {
            Guns.Gun g = gun();
            if (g != null && e.getPlayer().isShiftKeyDown()) e.setNewFovModifier(e.getNewFovModifier() * g.zoom());
        });
    }

    /** Visée à la lunette (zoom fort, vue à la 1re personne, accroupi). */
    public static boolean scoped() {
        Minecraft mc = Minecraft.getInstance();
        Guns.Gun g = gun();
        return g != null && mc.player.isShiftKeyDown() && g.zoom() < 0.4f && mc.options.getCameraType().isFirstPerson() && mc.screen == null;
    }

    private static Guns.Gun gun() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return null;
        return p.getMainHandItem().getItem() instanceof GunItem gi ? gi.gun : null;
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (cooldown > 0) cooldown--;
        if (p == null) return;
        Guns.Gun g = gun();
        while (RELOAD_KEY.consumeClick()) if (g != null && mc.screen == null) PacketDistributor.sendToServer(new Weapons.Reload(p.isShiftKeyDown()));
        boolean down = g != null && mc.screen == null && mc.options.keyUse.isDown();
        if (down && cooldown <= 0 && !p.getCooldowns().isOnCooldown(p.getMainHandItem().getItem()) && (g.auto() || !wasDown)) {
            PacketDistributor.sendToServer(new Weapons.Fire());
            cooldown = g.interval();
        }
        wasDown = down;
    }

    public static void recoil(Weapons.Recoil r) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return;
        p.setXRot(Math.max(-90f, p.getXRot() - r.pitch()));
        p.setYRot(p.getYRot() + r.yaw());
    }

    private static void hud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.options.hideGui) return;
        ItemStack st = p.getMainHandItem();
        if (!(st.getItem() instanceof GunItem gi)) return;
        int w = g.guiWidth(), h = g.guiHeight();
        // lunette : optique ronde (≈ 70 % de la hauteur), bord noir dégradé, réticule à repères millièmes
        boolean scope = scoped();
        if (scope) {
            int cx = w / 2, cy = h / 2, r = Math.round(Math.min(w, h) * 0.36f);
            for (int y = 0; y < h; y++) {
                int dy = y - cy;
                if (Math.abs(dy) >= r) { g.fill(0, y, w, y + 1, 0xFF000000); continue; }
                int half = (int) Math.sqrt((double) r * r - (double) dy * dy);
                g.fill(0, y, cx - half, y + 1, 0xFF000000);
                g.fill(cx + half, y, w, y + 1, 0xFF000000);
                // bord intérieur assombri (épaisseur de l'optique)
                int ring = Math.max(2, r / 9);
                for (int k = 0; k < ring; k++) {
                    int a = (int) (200 * (1 - k / (float) ring) * (1 - k / (float) ring));
                    int hk = (int) Math.sqrt(Math.max(0, (double) (r - k) * (r - k) - (double) dy * dy));
                    if (hk <= 0) continue;
                    g.fill(cx - hk - 1, y, cx - hk, y + 1, a << 24);
                    g.fill(cx + hk, y, cx + hk + 1, y + 1, a << 24);
                }
            }
            g.fill(cx - r, cy - r, cx + r, cy + r, 0x10203018);                         // teinte légère du verre
            int post = r * 2 / 5, thin = 0xE0101010, thick = 0xFF080808;
            g.fill(cx - r, cy - 1, cx - post, cy + 2, thick); g.fill(cx + post, cy - 1, cx + r, cy + 2, thick);
            g.fill(cx - 1, cy + post, cx + 2, cy + r, thick); g.fill(cx - 1, cy - r, cx + 2, cy - post, thick);
            g.fill(cx - post, cy, cx + post, cy + 1, thin); g.fill(cx, cy - post, cx + 1, cy + post, thin);
            for (int k = 1; k <= 4; k++) {
                int d = k * post / 5;
                g.fill(cx - 2, cy + d, cx + 3, cy + d + 1, thin); g.fill(cx - 2, cy - d, cx + 3, cy - d + 1, thin);
                g.fill(cx + d, cy - 2, cx + d + 1, cy + 3, thin); g.fill(cx - d, cy - 2, cx - d + 1, cy + 3, thin);
            }
            g.fill(cx, cy, cx + 1, cy + 1, 0xFFE0402A);
        }
        int mag = GunItem.mag(st);
        Guns.Ammo a = Guns.ammo(GunItem.loaded(st));
        String big = mag + " / " + gi.gun.mag();
        String small = a != null ? a.label() : Guns.caliberLabel(gi.gun.caliber()) + " — R pour charger";
        int x = w - 12 - Math.max(mc.font.width(big) * 2, mc.font.width(small)), y = h - 44;
        if (scope) { g.drawCenteredString(mc.font, big + "  ·  " + small, w / 2, h / 2 + Math.round(Math.min(w, h) * 0.36f) + 6, 0xFF8FA0A6); return; }
        g.pose().pushPose();
        g.pose().translate(x, y, 0); g.pose().scale(2, 2, 1);
        g.drawString(mc.font, big, 0, 0, mag == 0 ? 0xFFFF5266 : mag <= gi.gun.mag() / 5 ? 0xFFF5A83A : 0xFFE9EDF0, true);
        g.pose().popPose();
        g.drawString(mc.font, small, x, y + 20, 0xFFB8C6CC, true);
        float cd = p.getCooldowns().getCooldownPercent(gi, 0);
        if (cd > 0) {
            int bw = 80;
            g.fill(w / 2 - bw / 2, h / 2 + 14, w / 2 + bw / 2, h / 2 + 16, 0x66000000);
            g.fill(w / 2 - bw / 2, h / 2 + 14, w / 2 - bw / 2 + Math.round(bw * (1 - cd)), h / 2 + 16, 0xFFE0B94A);
            g.drawCenteredString(mc.font, "Rechargement…", w / 2, h / 2 + 19, 0xFFE0B94A);
        }
    }
}
