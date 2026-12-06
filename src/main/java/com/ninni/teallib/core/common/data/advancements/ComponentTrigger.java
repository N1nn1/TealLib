package com.ninni.teallib.core.common.data.advancements;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.ninni.teallib.core.registry.TealDataComponentTypes;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ComponentTrigger extends SimpleCriterionTrigger<ComponentTrigger.TriggerInstance> {

    @Override
    public Codec<TriggerInstance> codec() {
        return TriggerInstance.CODEC;
    }

    public void trigger(ServerPlayer player, ItemStack stack) {
        this.trigger(player, instance -> instance.matches(player, stack));
    }


    public record TriggerInstance(Optional<ContextAwarePredicate> player, ResourceLocation item, Map<ResourceLocation, JsonElement> components) implements SimpleCriterionTrigger.SimpleInstance {

        public static final Codec<TriggerInstance> CODEC = RecordCodecBuilder.create(instance ->
                instance.group(
                        EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(TriggerInstance::player),
                        ResourceLocation.CODEC.fieldOf("item").forGetter(TriggerInstance::item),
                        Codec.unboundedMap(ResourceLocation.CODEC, ExtraCodecs.JSON).optionalFieldOf("components", Map.of()).forGetter(TriggerInstance::components)
                ).apply(instance, TriggerInstance::new)
        );

        public boolean matches(ServerPlayer player, ItemStack stack) {
            if (stack == null || stack.isEmpty()) return false;
            List<ItemStack> variants = stack.get(TealDataComponentTypes.STACK_VARIANTS.get());
            if (variants == null || variants.isEmpty()) return matchesSingle(player, stack);
            return variants.stream().anyMatch(stack1 -> matchesSingle(player, stack1));
        }

        public boolean matchesSingle(ServerPlayer player, ItemStack stack) {
            if (stack.isEmpty()) return false;
            if (!BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(this.item)) return false;

            RegistryOps<JsonElement> ops = player.registryAccess().createSerializationContext(JsonOps.INSTANCE);

            for (var entry : this.components.entrySet()) {
                ResourceLocation componentId = entry.getKey();
                JsonElement expected = entry.getValue();
                DataComponentType<?> type = BuiltInRegistries.DATA_COMPONENT_TYPE.getOptional(componentId).orElse(null);

                if (type == null) return false;

                Object actualValue = stack.get(type);
                if (actualValue == null || type.codec() == null) return false;

                JsonElement actual = encodeComponent(type, actualValue, ops);
                if (actual == null || !matchesPartial(expected, actual)) return false;
            }
            return true;
        }


        @Nullable
        private static JsonElement encodeComponent(DataComponentType type, Object value, DynamicOps<JsonElement> ops) {
            Codec codec = type.codec();
            if (codec != null) return (JsonElement) codec.encodeStart(ops, value).result().orElse(null);
            return null;
        }

        private static boolean matchesPartial(JsonElement expected, JsonElement actual) {
            if (expected.isJsonObject()) {
                if (!actual.isJsonObject()) return false;

                JsonObject expectedObject = expected.getAsJsonObject();
                JsonObject actualObject = actual.getAsJsonObject();

                for (Map.Entry<String, JsonElement> entry : expectedObject.entrySet()) {
                    if (!actualObject.has(entry.getKey())) return false;
                    if (!matchesPartial(entry.getValue(), actualObject.get(entry.getKey()))) return false;
                }

                return true;
            }

            return expected.equals(actual);
        }
    }
}
