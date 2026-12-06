package com.an.character_app.calc;

import com.an.character_app.rules.model.*;
import com.an.character_app.rules.model.armor.ArmorCategory;
import com.an.character_app.rules.model.skill.ProficiencyLevel;
import com.an.character_app.rules.model.skill.Skill;
import com.an.character_app.rules.model.weapon.MeleeOrRanged;
import com.an.character_app.rules.model.weapon.WeaponProperty;

import java.util.*;

public final class CharacterCalculator {

    private CharacterCalculator() {
    }

    public static CalculatedStats calculate(CharacterInput characterInput) {
        int proficiencyBonus = proficiencyBonus(characterInput.level());

        Map<Ability, AbilityBreakdown> abilities = calculateAbilities(characterInput);

        Map<Skill, Integer> skills = calculateSkills(characterInput, abilities, proficiencyBonus);

        Map<Ability, Integer> savingThrows = calculateSavingThrows(characterInput, abilities, proficiencyBonus);

        int maxHp = maxHp(characterInput.hitDie(), Collections.nCopies(characterInput.level() - 1, characterInput.hitDie()), abilities.get(Ability.CON).modifier());

        int armorClass = armorClass(
                abilities.get(Ability.DEX).modifier(),
                characterInput.armor().category(),
                characterInput.armor().baseAc(),
                characterInput.armor().dexCap(),
                effectiveShieldBonus(
                        characterInput.armorTraining(),
                        characterInput.armor().shieldBonus()
                )
        );

        int initiative = initiative(abilities.get(Ability.DEX).modifier(), 0); //TO-DO: add initiative bonuses to char input

        int passivePerception = passiveScore(skills.get(Skill.PERCEPTION));
        int passiveInsight = passiveScore(skills.get(Skill.INSIGHT));
        int passiveInvestigation = passiveScore(skills.get(Skill.INVESTIGATION));

        Set<ArmorWarning> armorWarnings = armorWarnings(characterInput.armor(), characterInput.armorTraining(), abilities.get(Ability.STR).total());

        Map<Long, WeaponModifiers> carriedWeaponModifiers = calculateCarriedWeaponModifiers(characterInput, abilities, proficiencyBonus);

        SpellCastingModifiers spellCastingModifiers = (characterInput.spellCastingAbility() != null) ? calculateSpellCastingModifiers(abilities.get(characterInput.spellCastingAbility()).modifier(), proficiencyBonus) : null;

        return new CalculatedStats(
                proficiencyBonus,
                abilities,
                skills,
                savingThrows,
                maxHp,
                armorClass,
                initiative,
                passivePerception,
                passiveInsight,
                passiveInvestigation,
                armorWarnings,
                carriedWeaponModifiers,
                spellCastingModifiers
                );
    }

    private static Map<Ability, AbilityBreakdown> calculateAbilities(CharacterInput characterInput) {
        Map<Ability, AbilityBreakdown> abilities = new EnumMap<>(Ability.class);
        for (Map.Entry<Ability, Integer> entry : characterInput.baseAbilityScores().entrySet()) {
            Ability ability = entry.getKey();
            int baseValue = entry.getValue();
            int bonusValue = characterInput.bonusAbilityScores().getOrDefault(ability, 0);
            int total = totalAbilityScore(baseValue, bonusValue);
            int modifier = abilityModifier(total);
            abilities.put(ability, new AbilityBreakdown(baseValue, bonusValue, total, modifier));
        }
        return abilities;
    }

    private static Map<Skill, Integer> calculateSkills(CharacterInput characterInput, Map<Ability, AbilityBreakdown> abilities, int proficiencyBonus) {
        Map<Skill, Integer> skills = new EnumMap<>(Skill.class);
        for (Skill s : Skill.values()) {
            int value = skillModifier(abilities.get(s.getAbility()).modifier(), proficiencyBonus, characterInput.skillProficiencies().getOrDefault(s, ProficiencyLevel.NONE));
            skills.put(s, value);
        }
        return skills;
    }

    private static Map<Ability, Integer> calculateSavingThrows(CharacterInput characterInput, Map<Ability, AbilityBreakdown> abilities, int proficiencyBonus) {
        Map<Ability, Integer> savingThrows = new EnumMap<>(Ability.class);
        for (Ability a : Ability.values()) {
            int value = savingThrowModifier(abilities.get(a).modifier(), proficiencyBonus, characterInput.savingThrowProficiencies().contains(a));
            savingThrows.put(a, value);
        }
        return savingThrows;
    }

    private static Map<Long, WeaponModifiers> calculateCarriedWeaponModifiers(CharacterInput characterInput, Map<Ability, AbilityBreakdown> abilities, int proficiencyBonus) {
        Map<Long, WeaponModifiers> carriedWeaponModifiers = new HashMap<>();
        for (WeaponFacts w : characterInput.carriedWeapons()) {
            int hitModifier = weaponHitModifier(w, abilities.get(Ability.STR).modifier(), abilities.get(Ability.DEX).modifier(), proficiencyBonus, characterInput.weaponTraining());
            int damageModifier = weaponDamageModifier(w, abilities.get(Ability.STR).modifier(), abilities.get(Ability.DEX).modifier());
            carriedWeaponModifiers.put(w.carriedWeaponId(), new WeaponModifiers(hitModifier, damageModifier));
        }
        return carriedWeaponModifiers;
    }

    private static SpellCastingModifiers calculateSpellCastingModifiers(int spellCastingAbilityMod, int proficiencyMod) {
        int spellAttack = spellAttackBonus(spellCastingAbilityMod, proficiencyMod);
        int spellSave = spellSaveDc(spellCastingAbilityMod, proficiencyMod);
        return new SpellCastingModifiers(spellAttack, spellSave);
    }

    public static int proficiencyBonus(int level) {
        return 2 + (level - 1) / 4;
    }

    public static int totalAbilityScore(int base, int bonus) {
        return Math.min(base + bonus, 20);
    }

    public static int abilityModifier(int score) {
        return Math.floorDiv(score - 10, 2);
    }

    public static int skillModifier(int abilityModifier, int proficiencyBonus, ProficiencyLevel proficiencyLevel) {
        return switch (proficiencyLevel) {
            case NONE -> abilityModifier;
            case PROFICIENT -> abilityModifier + proficiencyBonus;
            case EXPERTISE -> abilityModifier + proficiencyBonus * 2;
        };
    }

    public static int savingThrowModifier(int abilityModifier, int proficiencyBonus, boolean isProficient) {
        return (isProficient) ? abilityModifier + proficiencyBonus : abilityModifier;
    }

    public static int passiveScore(int skillModifier) {
        return 10 + skillModifier;
    }

    public static int maxHp(int firstLevelHitDie, List<Integer> laterLevelHitDice, int conModifier) {
        int hp = firstLevelHitDie + conModifier;
        for (int die : laterLevelHitDice) {
            hp += Math.max(1, die / 2 + 1 + conModifier);
        }
        return hp;
    }

    public static int initiative(int dexModifier, int bonus) {
        return dexModifier + bonus;
    }

    public static int effectiveShieldBonus(Set<ArmorCategory> training, int bonus) {
        return training.contains(ArmorCategory.SHIELD) ? bonus : 0;
    }

    public static int armorClass(int dexModifier, ArmorCategory category, Integer baseAc, Integer dexCap, int shieldBonus) {
        int total;
        if (category == null || baseAc == null) {
            total = 10 + dexModifier;
        } else {
            total = baseAc + switch (category) {
                case LIGHT -> dexModifier;
                case MEDIUM -> Math.min(dexModifier, dexCap == null ? 2 : dexCap);
                case HEAVY, SHIELD -> 0;
            };
        }
        return total + shieldBonus;
    }

    public static Set<ArmorWarning> armorWarnings(ArmorFacts armor, Set<ArmorCategory> training, int totalStrength) {
        Set<ArmorWarning> warnings = EnumSet.noneOf(ArmorWarning.class);

        if (armor.category() != null) {
            if (!training.contains(armor.category())) {
                warnings.add(ArmorWarning.UNTRAINED_ARMOR);
            }
            if (armor.minStrRequired() != null && totalStrength < armor.minStrRequired()) {
                warnings.add(ArmorWarning.STR_REQUIREMENT);
            }
            if (armor.stealthDisadvantage()) {
                warnings.add(ArmorWarning.STEALTH_DISADVANTAGE);
            }
        }
        if (armor.shieldEquipped() && !training.contains(ArmorCategory.SHIELD)) {
            warnings.add(ArmorWarning.UNTRAINED_SHIELD);
        }
        return warnings;
    }

    public static int weaponHitModifier(WeaponFacts weapon, int strMod, int dexMod, int proficiencyBonus, Set<WeaponTrainingRuleFacts> trainingRules) {
        int hitModifier = 0;
        if (isWeaponProficient(trainingRules, weapon)) {
            hitModifier += proficiencyBonus;
        }
        return hitModifier + abilityModifierForWeaponCalc(weapon, strMod, dexMod);
    }

    public static int weaponDamageModifier(WeaponFacts weapon, int strMod, int dexMod) {
        return abilityModifierForWeaponCalc(weapon, strMod, dexMod);
    }

    public static boolean isWeaponProficient(Set<WeaponTrainingRuleFacts> rules, WeaponFacts weapon) {
        return rules.stream().anyMatch(rule ->
                rule.category() == weapon.category()
                        && (rule.requiredProperty() == null
                        || weapon.properties().contains(rule.requiredProperty())
                )
        );
    }

    public static int abilityModifierForWeaponCalc(WeaponFacts weapon, int strMod, int dexMod) {
        if (weapon.properties().contains(WeaponProperty.FINESSE)) {
            return Math.max(strMod, dexMod);
        } else if (weapon.meleeOrRanged() == MeleeOrRanged.RANGED) {
            return dexMod;
        } else {
            return strMod;
        }
    }

    public static int spellAttackBonus(int spellCastingAbilityModifier, int proficiencyModifier) {
        return spellCastingAbilityModifier + proficiencyModifier;
    }

    public static int spellSaveDc(int spellCastingAbilityModifier, int proficiencyModifier) {
        return 8 + spellCastingAbilityModifier + proficiencyModifier;
    }
}
