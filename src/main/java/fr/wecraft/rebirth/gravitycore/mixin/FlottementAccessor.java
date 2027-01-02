package fr.wecraft.rebirth.gravitycore.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.server.network.ServerGamePacketListenerImpl;

/** Compteur d'« vol interdit » du serveur : remis à zéro pour qui se tient sur un plancher mobile. */
@Mixin(ServerGamePacketListenerImpl.class)
public interface FlottementAccessor { @Accessor("aboveGroundTickCount") void rebirth$vol(int n); }
