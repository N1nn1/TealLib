package com.ninni.teallib.core.common.data.advancements;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.ninni.teallib.core.registry.TealDataComponentTypes;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.List;
import java.util.Optional;

public class BlockVariantTrigger extends SimpleCriterionTrigger<BlockVariantTrigger.TriggerInstance> {

    @Override
    public Codec<TriggerInstance> codec() {
        return TriggerInstance.CODEC;
    }

    public void trigger(ServerPlayer player, ItemStack stack) {
        this.trigger(player, instance -> instance.matches(stack));
    }

    public record TriggerInstance(Optional<ContextAwarePredicate> player, ItemPredicate item, ResourceLocation variant) implements SimpleCriterionTrigger.SimpleInstance {
        public static final Codec<TriggerInstance> CODEC =
                RecordCodecBuilder.create(instance -> instance.group(
                        EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(TriggerInstance::player),
                        ItemPredicate.CODEC.fieldOf("item").forGetter(TriggerInstance::item),
                        ResourceLocation.CODEC.fieldOf("variant").forGetter(TriggerInstance::variant)
                ).apply(instance, TriggerInstance::new));

        public boolean matches(ItemStack stack) {
            if (stack == null || stack.isEmpty()) return false;
            List<ItemStack> variants = stack.get(TealDataComponentTypes.STACK_VARIANTS.get());
            if (variants == null || variants.isEmpty()) return matchesSingle(stack);
            return variants.stream().anyMatch(this::matchesSingle);
        }

        private boolean matchesSingle(ItemStack stack) {
            return !stack.isEmpty() && item.test(stack) && hasBlockVariant(stack, variant);
        }
    }

    public static boolean hasBlockVariant(ItemStack stack, ResourceLocation variant) {
        CustomData blockEntityData = stack.get(DataComponents.BLOCK_ENTITY_DATA);

        if (blockEntityData == null) return false;

        CompoundTag variantTag = new CompoundTag();
        variantTag.putString("variant", variant.toString());
        CompoundTag attachments = new CompoundTag();
        attachments.put("teallib:variant", variantTag);
        CompoundTag expected = new CompoundTag();
        expected.put("neoforge:attachments", attachments);
        return blockEntityData.matchedBy(expected);
    }
}
