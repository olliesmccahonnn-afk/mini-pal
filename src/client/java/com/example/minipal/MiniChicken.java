package com.example.minipal;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.level.Level;

/** A client-only chicken for the petting taunt. */
public class MiniChicken extends Chicken {
    public MiniChicken(Level level) {
        super(EntityType.CHICKEN, level);
        setId(-424243);
        noPhysics = true;
        setNoGravity(true);
        setSilent(true);
    }

    @Override
    public void tick() {
        setOnGround(true); // stops the wings flapping
        super.tick();
    }

    @Override
    public boolean isPickable() { return false; }

    @Override
    public boolean isPushable() { return false; }

    @Override
    protected void doPush(Entity other) {}

    @Override
    protected void pushEntities() {}
}
