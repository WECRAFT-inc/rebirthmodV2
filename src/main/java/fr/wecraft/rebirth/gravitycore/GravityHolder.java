package fr.wecraft.rebirth.gravitycore;

import org.jetbrains.annotations.Nullable;

/** Implémentée par toutes les entités via mixin : donne accès à leur composant de gravité. */
public interface GravityHolder {
    GravityComponent rebirth$getGravityComponent();

    /** Null tant que le monde de l'entité n'est pas assigné (début du constructeur). */
    @Nullable
    GravityComponent rebirth$getGravityComponentOrNull();
}
