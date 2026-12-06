package com.ninni.teallib.core.registry;

import com.ninni.teallib.core.TealLib;
import com.ninni.teallib.core.common.data.advancements.ComponentTrigger;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class TealCriteriaTriggers {
    public static final DeferredRegister<CriterionTrigger<?>> DEF_REG = DeferredRegister.create(Registries.TRIGGER_TYPE, TealLib.MODID);

    public static final DeferredHolder<CriterionTrigger<?>, ComponentTrigger> COMPOMENT_TRIGGER = DEF_REG.register("single_component_match", ComponentTrigger::new);

}
