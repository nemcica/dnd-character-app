package com.an.character_app.rules.dto;

import com.an.character_app.rules.model.*;
import com.an.character_app.rules.model.armor.ArmorCategory;
import com.an.character_app.rules.model.skill.Skill;
import com.an.character_app.rules.model.spell.SpellCasterType;
import com.an.character_app.rules.model.tool.Tool;
import com.an.character_app.rules.model.tool.ToolCategory;

import java.util.List;
import java.util.Map;
import java.util.Set;

public record ClassResponse(
        String id,
        String name,
        int hitDie,
        Set<Ability> savingThrows,
        Set<Skill> skillOptions,
        int skillChoiceCount,
        Set<Tool> fixedToolProficiencies,
        Integer toolChoiceCount,
        Set<ToolCategory> toolChoiceCategories,
        Set<ArmorCategory> armorTraining,
        Set<WeaponTrainingResponse> weaponTraining,
        Ability spellCastingAbility,
        SpellCasterType spellCasterType,
        Map<Integer, List<Integer>> spellSlotTable
) {
}
