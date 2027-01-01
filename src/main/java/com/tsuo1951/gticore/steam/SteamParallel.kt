package com.tsuo1951.gticore.steam

import com.gregtechceu.gtceu.api.GTValues
import com.gregtechceu.gtceu.api.recipe.GTRecipe
import com.gregtechceu.gtceu.api.recipe.RecipeHelper
import com.gregtechceu.gtceu.api.recipe.content.ContentModifier
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction
import com.gregtechceu.gtceu.api.recipe.modifier.ParallelLogic
import com.gregtechceu.gtceu.common.machine.multiblock.steam.SteamParallelMultiblockMachine
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.Tag
import kotlin.math.ceil

object SteamParallel {
    const val MAX = 32
    private const val KEY = "gticore:steam_parallel"

    @JvmStatic
    fun limit(machine: SteamParallelMultiblockMachine): Int = machine.maxParallels.coerceIn(1, MAX)

    @JvmStatic
    fun save(machine: SteamParallelMultiblockMachine, tag: CompoundTag) {
        tag.putInt(KEY, limit(machine))
    }

    @JvmStatic
    fun load(machine: SteamParallelMultiblockMachine, tag: CompoundTag) {
        // Older controllers keep the GTCEu default until the player chooses a limit.
        machine.maxParallels = if (tag.contains(KEY, Tag.TAG_INT.toInt())) tag.getInt(KEY).coerceIn(1, MAX) else limit(machine)
    }

    @JvmStatic
    fun edit(machine: SteamParallelMultiblockMachine, text: String) {
        select(machine, text.toIntOrNull() ?: return)
    }

    @JvmStatic
    fun select(machine: SteamParallelMultiblockMachine, requested: Int) {
        if (machine.isRemote() || requested !in 1..MAX || requested == machine.maxParallels) return
        machine.maxParallels = requested
        machine.markDirty()
        // GTCEu recomputes the modifier on completion. Leave already consumed inputs alone.
        val logic = machine.recipeLogic
        if (!logic.isActive()) {
            logic.markLastRecipeDirty()
            logic.updateTickSubscription()
        }
    }

    @JvmStatic
    fun modify(machine: SteamParallelMultiblockMachine, recipe: GTRecipe): ModifierFunction {
        if (RecipeHelper.getRecipeEUtTier(recipe) > GTValues.LV) return ModifierFunction.NULL
        val runs = ParallelLogic.getParallelAmount(machine, recipe, limit(machine))
        if (runs <= 0) return ModifierFunction.NULL

        val scale = ContentModifier.multiplier(runs.toDouble())
        val builder = ModifierFunction.builder()
            .inputModifier(scale)
            .outputModifier(scale)
            .durationMultiplier(1.5)
            .parallels(runs)

        // GTCEu truncates the steam voltage. Round once at 1x so each additional run
        // costs exactly the same, retaining amperage and the native steam conversion.
        val input = recipe.getInputEUt()
        if (!input.isEmpty()) {
            val single = (input.voltage() * 0.8888).toLong().coerceAtLeast(1L)
            builder.eutModifier(ContentModifier(0.0, single.toDouble() * runs))
        }
        return builder.build()
    }

    @JvmStatic
    fun running(machine: SteamParallelMultiblockMachine): Int =
        current(machine)?.parallels ?: 0

    @JvmStatic
    fun steamPerTick(machine: SteamParallelMultiblockMachine): Long {
        val recipe = current(machine) ?: return 0
        return ceil(recipe.getInputEUt().getTotalEU() * machine.conversionRate).toLong()
    }

    private fun current(machine: SteamParallelMultiblockMachine): GTRecipe? =
        if (machine.isFormed() && machine.recipeLogic.isActive()) machine.recipeLogic.lastRecipe else null
}
