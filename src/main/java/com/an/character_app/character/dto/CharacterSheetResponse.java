package com.an.character_app.character.dto;

import com.an.character_app.calc.CalculatedStats;
import com.an.character_app.calc.WeaponTrainingRuleFacts;
import com.an.character_app.rules.dto.SpellResponse;
import com.an.character_app.rules.model.armor.ArmorCategory;
import com.an.character_app.rules.model.tool.Tool;

import java.util.List;
import java.util.Set;

public record CharacterSheetResponse(
        Long id,
        String name,
        int level,
        String speciesName,
        String className,
        String backgroundName,
        CalculatedStats calculatedStats,
        Set<Tool> toolProficiencies,
        Set<ArmorCategory> armorTraining,
        List<WeaponTrainingRuleFacts> weaponTraining,
        List<CarriedWeaponResponse> carriedWeapons,
        List<Integer> spellSlots,
        List<SpellResponse> preparedCantrips,
        List<SpellResponse> preparedSpells
) {
}
