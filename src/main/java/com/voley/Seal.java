package com.voley;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Dolphin;
import net.minecraft.world.level.Level;

/** Foca: el mismo jugador que el delfín (devuelve pelotas, vuelve al agua, se enlaza con el silbato), con otra piel. */
public class Seal extends VoleyDolphin {
    public Seal(EntityType<? extends Dolphin> type, Level level) {
        super(type, level);
    }
}
