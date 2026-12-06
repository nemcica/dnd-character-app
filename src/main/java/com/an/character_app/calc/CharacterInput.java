package com.an.character_app.calc;

import com.an.character_app.rules.model.Ability;
import com.an.character_app.rules.model.armor.ArmorCategory;
import com.an.character_app.rules.model.skill.ProficiencyLevel;
import com.an.character_app.rules.model.skill.Skill;

import java.util.List;
import java.util.Map;
import java.util.Set;

public record CharacterInput(
        int level,
        int hitDie,
        Map<Ability, Integer> baseAbilityScores,
        Map<Ability, Integer> bonusAbilityScores,
        Map<Skill, ProficiencyLevel> skillProficiencies,
        Set<Ability> savingThrowProficiencies,
        ArmorFacts armor,
        Set<ArmorCategory> armorTraining,
        Set<WeaponTrainingRuleFacts> weaponTraining,
        List<WeaponFacts> carriedWeapons,
        Ability spellCastingAbility
) {
}
