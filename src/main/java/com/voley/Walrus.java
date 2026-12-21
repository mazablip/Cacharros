package com.voley;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Dolphin;
import net.minecraft.world.level.Level;

/** Morsa: juega igual que el delfín (devuelve pelotas, vuelve al agua, se enlaza con el silbato), con modelo y textura propios. */
public class Walrus extends VoleyDolphin {
    public Walrus(EntityType<? extends Dolphin> type, Level level) {
        super(type, level);
    }
}
