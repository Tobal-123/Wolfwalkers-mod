package com.example.wolfwalkers.advancement;

import com.example.wolfwalkers.WolfwalkersMod;
import com.google.gson.JsonObject;
import net.minecraft.advancements.critereon.AbstractCriterionTriggerInstance;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.advancements.critereon.SerializationContext;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;
import org.jetbrains.annotations.Nullable;

/**
 * One generic criterion trigger for the mod's advancements. Each instance has its own id ("wolfwalkers:killed_wolfwalker"...),
 * and takes an optional "item" condition (used by "wolfwalkers:crafted"). Granting is left to vanilla: the advancement
 * system stores the progress in the player's data, so it survives relogging and can never be granted twice.
 */
public class WwTrigger extends SimpleCriterionTrigger<WwTrigger.Instance> {
    private final ResourceLocation id;

    public WwTrigger(String path) {
        this.id = new ResourceLocation(WolfwalkersMod.MODID, path);
    }

    @Override
    public ResourceLocation getId() {
        return this.id;
    }

    @Override
    protected Instance createInstance(JsonObject json, ContextAwarePredicate player, DeserializationContext context) {
        ResourceLocation item = json.has("item") ? new ResourceLocation(GsonHelper.getAsString(json, "item")) : null;
        return new Instance(this.id, player, item);
    }

    public void trigger(ServerPlayer player) {
        this.trigger(player, instance -> instance.matches(null));
    }

    public void trigger(ServerPlayer player, ResourceLocation item) {
        this.trigger(player, instance -> instance.matches(item));
    }

    public static class Instance extends AbstractCriterionTriggerInstance {
        @Nullable
        private final ResourceLocation item;

        Instance(ResourceLocation id, ContextAwarePredicate player, @Nullable ResourceLocation item) {
            super(id, player);
            this.item = item;
        }

        boolean matches(@Nullable ResourceLocation got) {
            return this.item == null || this.item.equals(got);
        }

        @Override
        public JsonObject serializeToJson(SerializationContext context) {
            JsonObject json = super.serializeToJson(context);
            if (this.item != null) json.addProperty("item", this.item.toString());
            return json;
        }
    }
}
