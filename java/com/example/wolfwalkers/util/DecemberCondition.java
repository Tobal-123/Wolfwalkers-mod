package com.example.wolfwalkers.util;

import com.example.wolfwalkers.WolfwalkersMod;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.crafting.conditions.ICondition;
import net.minecraftforge.common.crafting.conditions.IConditionSerializer;

/**
 * Recipe condition {"type": "wolfwalkers:december"}: the recipe exists only while {@link Season#isChristmas()}.
 * It is evaluated whenever recipes are (re)loaded, i.e. when a world or server starts and on /reload.
 */
public class DecemberCondition implements ICondition {
    public static final ResourceLocation ID = new ResourceLocation(WolfwalkersMod.MODID, "december");
    public static final DecemberCondition INSTANCE = new DecemberCondition();

    @Override
    public ResourceLocation getID() {
        return ID;
    }

    @Override
    public boolean test(IContext context) {
        return Season.isChristmas();
    }

    @Override
    public String toString() {
        return "december";
    }

    public static class Serializer implements IConditionSerializer<DecemberCondition> {
        public static final Serializer INSTANCE = new Serializer();

        @Override
        public void write(JsonObject json, DecemberCondition value) {
        }

        @Override
        public DecemberCondition read(JsonObject json) {
            return DecemberCondition.INSTANCE;
        }

        @Override
        public ResourceLocation getID() {
            return DecemberCondition.ID;
        }
    }
}
