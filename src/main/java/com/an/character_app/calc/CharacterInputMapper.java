package com.an.character_app.calc;

import com.an.character_app.character.model.AbilityScoreModifier;
import com.an.character_app.character.model.ArmorTrainingGrant;
import com.an.character_app.character.model.PlayerCharacter;
import com.an.character_app.character.model.SkillProficiencyGrant;
import com.an.character_app.rules.model.*;
import com.an.character_app.rules.model.armor.ArmorCategory;
import com.an.character_app.rules.model.armor.ArmorDef;
import com.an.character_app.rules.model.skill.ProficiencyLevel;
import com.an.character_app.rules.model.skill.Skill;
import com.an.character_app.rules.model.weapon.WeaponDef;
import com.an.character_app.rules.model.weapon.WeaponProperty;
import com.an.character_app.rules.model.weapon.WeaponTrainingRule;

import java.util.*;
import java.util.stream.Collectors;

public class CharacterInputMapper {

    public static CharacterInput toInput(PlayerCharacter playerCharacter) {
        Map<Ability, Integer> baseScores = mapBaseAbilityScores(playerCharacter);
        Map<Ability, Integer> bonusScores = mapBonusAbilityScores(playerCharacter);

        Map<Skill, ProficiencyLevel> skillProficiencies = mapSkillProficiencies(playerCharacter);

        Set<Ability> savingThrowProficiencies = mapSavingThrowProficiencies(playerCharacter);

        ArmorFacts armorFacts = mapArmorFacts(playerCharacter);

        Set<ArmorCategory> armorTraining = mapArmorTraining(playerCharacter);

        Set<WeaponTrainingRuleFacts> weaponTraining = mapWeaponTraining(playerCharacter);

        List<WeaponFacts> carriedWeapons = mapCarriedWeapons(playerCharacter);

        Ability spellCastingAbility = playerCharacter.getCharacterClass().getSpellCastingAbility();

        return new CharacterInput(
                playerCharacter.getLevel(),
                playerCharacter.getCharacterClass().getHitDie(),
                baseScores,
                bonusScores,
                skillProficiencies,
                savingThrowProficiencies,
                armorFacts,
                armorTraining,
                weaponTraining,
                carriedWeapons,
                spellCastingAbility
        );
    }

    private static Map<Ability, Integer> mapBaseAbilityScores(PlayerCharacter playerCharacter) {
        Map<Ability, Integer> baseScores = new EnumMap<>(Ability.class);
        for (Ability a : Ability.values()) {
            baseScores.put(a, playerCharacter.getBaseAbilityScores().getAbility(a));
        }
        return baseScores;
    }

    private static Map<Ability, Integer> mapBonusAbilityScores(PlayerCharacter playerCharacter) {
        Map<Ability, Integer> bonusScores = new EnumMap<>(Ability.class);
        for (Ability a : Ability.values()) {
            bonusScores.put(a, 0);
        }
        for (AbilityScoreModifier asm : playerCharacter.getAbilityScoreModifiers()) {
            bonusScores.merge(asm.getAbility(), asm.getAmount(), Integer::sum);
        }
        return bonusScores;
    }

    private static Map<Skill, ProficiencyLevel> mapSkillProficiencies(PlayerCharacter playerCharacter) {
        Map<Skill, ProficiencyLevel> skillProficiencies = new EnumMap<>(Skill.class);
        for (SkillProficiencyGrant sp : playerCharacter.getSkillProficiencyGrants()) {
            skillProficiencies.merge(
                    sp.getSkill(),
                    sp.getProficiencyLevel(),
                    (a, b) -> a.compareTo(b) >= 0 ? a : b);
        }
        return skillProficiencies;
    }

    private static Set<Ability> mapSavingThrowProficiencies(PlayerCharacter playerCharacter) {
        Set<Ability> savingThrowProficiencies = EnumSet.noneOf(Ability.class);
        savingThrowProficiencies.addAll(playerCharacter.getCharacterClass().getSavingThrows());
        return savingThrowProficiencies;
    }

    private static ArmorFacts mapArmorFacts(PlayerCharacter playerCharacter) {
        ArmorDef armor = playerCharacter.getArmor();
        ArmorDef shield = playerCharacter.getShield();

        return new ArmorFacts(
                armor == null ? null : armor.getCategory(),
                armor == null ? null : armor.getBaseAc(),
                armor == null ? null : armor.getDexCap(),
                armor == null ? null : armor.getMinStrRequired(),
                armor != null && armor.isStealthDisadvantage(),
                shield != null,
                shield == null ? 0 : shield.getBaseAc()
        );
    }

    private static Set<ArmorCategory> mapArmorTraining(PlayerCharacter playerCharacter) {
        return playerCharacter.getArmorTrainingGrants().stream()
                .map(ArmorTrainingGrant::getArmorCategory)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(ArmorCategory.class)));
    }

    private static Set<WeaponTrainingRuleFacts> mapWeaponTraining(PlayerCharacter playerCharacter) {
        return playerCharacter
                .getCharacterClass()
                .getWeaponTraining()
                .stream()
                .map(r -> new WeaponTrainingRuleFacts(
                        r.getCategory(),
                        r.getRequiredProperty())
                )
                .collect(Collectors.toSet());
    }

    private static List<WeaponFacts> mapCarriedWeapons(PlayerCharacter playerCharacter) {
        return playerCharacter.getCarriedWeapons()
                .stream()
                .map(w -> {
                    WeaponDef weaponDef = w.getWeapon();

                    EnumSet<WeaponProperty> properties = EnumSet.noneOf(WeaponProperty.class);
                    if (weaponDef.getWeaponProperties() != null) {
                        properties.addAll(weaponDef.getWeaponProperties());
                    }

                    return new WeaponFacts(
                            w.getId(),
                            weaponDef.getWeaponCategory(),
                            weaponDef.getMeleeOrRanged(),
                            properties
                    );
                })
                .toList();
    }

    public static List<WeaponTrainingRuleFacts> toWeaponTrainingFacts(Set<WeaponTrainingRule> rules) {
        return rules.stream()
                .map(r -> new WeaponTrainingRuleFacts(r.getCategory(), r.getRequiredProperty()))
                .sorted(WEAPON_TRAINING_ORDER)
                .toList();
    }

    private static final Comparator<WeaponTrainingRuleFacts> WEAPON_TRAINING_ORDER =
            Comparator
                    .comparing(WeaponTrainingRuleFacts::category)
                    .thenComparing(
                            WeaponTrainingRuleFacts::requiredProperty,
                            Comparator.nullsFirst(Comparator.naturalOrder())
                    );
}