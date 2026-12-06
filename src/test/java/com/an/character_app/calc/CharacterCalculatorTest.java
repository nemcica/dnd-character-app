package com.an.character_app.calc;

import com.an.character_app.rules.model.*;
import com.an.character_app.rules.model.armor.ArmorCategory;
import com.an.character_app.rules.model.skill.ProficiencyLevel;
import com.an.character_app.rules.model.skill.Skill;
import com.an.character_app.rules.model.weapon.MeleeOrRanged;
import com.an.character_app.rules.model.weapon.WeaponCategory;
import com.an.character_app.rules.model.weapon.WeaponProperty;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.*;
import java.util.stream.Stream;

import static com.an.character_app.calc.CharacterCalculator.*;
import static org.assertj.core.api.Assertions.assertThat;

class CharacterCalculatorTest {

    private static final ArmorFacts SHIELD_ONLY = new ArmorFacts(null, null, null, null, false, true, 2);
    private static final ArmorFacts CHAIN_MAIL = new ArmorFacts(ArmorCategory.HEAVY, 16, 0, 13, true, false, 0);

    private static final Set<WeaponTrainingRuleFacts> FIGHTER_RULES = Set.of(
            new WeaponTrainingRuleFacts(WeaponCategory.SIMPLE, null),
            new WeaponTrainingRuleFacts(WeaponCategory.MARTIAL, null));

    private static final Set<WeaponTrainingRuleFacts> WIZARD_RULES = Set.of(
            new WeaponTrainingRuleFacts(WeaponCategory.SIMPLE, null));

    private static final Set<WeaponTrainingRuleFacts> ROGUE_RULES = Set.of(
            new WeaponTrainingRuleFacts(WeaponCategory.SIMPLE, null),
            new WeaponTrainingRuleFacts(WeaponCategory.MARTIAL, WeaponProperty.FINESSE),
            new WeaponTrainingRuleFacts(WeaponCategory.MARTIAL, WeaponProperty.LIGHT));

    // Basic formulas

    @ParameterizedTest
    @CsvSource({
            "1, 2", "4, 2", "5, 3", "8, 3", "9, 4",
            "12, 4", "13, 5", "16, 5", "17, 6", "20, 6"
    })
    void proficiencyBonusByLevel(int level, int expected) {
        assertThat(proficiencyBonus(level)).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({
            "1, -5", "8, -1", "9, -1", "10, 0",
            "11, 0", "12, 1", "15, 2", "20, 5"
    })
    void abilityModifierFromScore(int score, int expected) {
        assertThat(abilityModifier(score)).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({"15, 2, 17", "19, 3, 20", "20, 0, 20"})
    void totalAbilityScoreAddsBonusAndCapsAtTwenty(int base, int bonus, int expected) {
        assertThat(totalAbilityScore(base, bonus)).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({
            "3,  2, NONE,       3",
            "3,  2, PROFICIENT, 5",
            "3,  2, EXPERTISE,  7",
            "-1, 2, NONE,      -1",
            "-1, 2, PROFICIENT, 1",
            "-1, 3, EXPERTISE,  5",
            "4,  0, EXPERTISE,  4"
    })
    void skillModifierByProficiencyLevel(int abilityMod, int profBonus, ProficiencyLevel level, int expected) {
        assertThat(skillModifier(abilityMod, profBonus, level)).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({
            "3,  2, false, 3",
            "3,  2, true,  5",
            "-1, 2, false, -1",
            "-1, 2, true,  1",
            "0,  0, false, 0"
    })
    void savingThrowModifierByProficiency(int abilityModifier, int proficiencyBonus, boolean isProficient, int expected) {
        assertThat(savingThrowModifier(abilityModifier, proficiencyBonus, isProficient)).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({
            "8,  1,  2, 10",   // level 1: full hit die plus CON
            "10, 5,  2, 44",   // 12 at level 1, then 4 levels of (5 + 1 + 2)
            "6,  2, -4,  3"    // a later level is floored at 1 HP: 2 + 1
    })
    void maxHpByLevelAndConstitution(int hitDie, int level, int conModifier, int expected) {
        assertThat(maxHp(hitDie, Collections.nCopies(level - 1, hitDie), conModifier)).isEqualTo(expected);
    }

    // Armor class and armor warnings

    @ParameterizedTest
    @CsvSource({
            "3,      ,    ,  , 0, 13",   // unarmored
            "3, LIGHT,  11,  , 0, 14",   // light armor takes the full DEX modifier
            "-1, LIGHT, 11,  , 0, 10",   // ...including a penalty
            "3, MEDIUM, 14, 2, 0, 16",   // medium armor caps DEX
            "1, MEDIUM, 14, 2, 0, 15",   // ...but only when DEX is above the cap
            "3, MEDIUM, 14,  , 0, 16",   // a missing cap defaults to 2
            "3, HEAVY,  16, 0, 0, 16",   // heavy armor ignores DEX
            "-1, HEAVY, 16, 0, 0, 16",   // ...including a penalty
            "2, LIGHT,  11,  , 2, 15"    // shield bonus on top
    })
    void armorClassByArmorCategory(int dexModifier, ArmorCategory category, Integer baseAc, Integer dexCap, int shieldBonus, int expected) {
        assertThat(armorClass(dexModifier, category, baseAc, dexCap, shieldBonus)).isEqualTo(expected);
    }

    @Test
    void effectiveShieldBonusAppliesOnlyWhenTrained() {
        assertThat(effectiveShieldBonus(Set.of(ArmorCategory.SHIELD), 2)).isEqualTo(2);
        assertThat(effectiveShieldBonus(Set.of(ArmorCategory.SHIELD), 0)).isZero();
        assertThat(effectiveShieldBonus(Set.of(ArmorCategory.LIGHT, ArmorCategory.HEAVY), 2)).isZero();
        assertThat(effectiveShieldBonus(Set.of(), 2)).isZero();
    }

    static Stream<Arguments> armorWarningCases() {
        return Stream.of(
                Arguments.of("unarmored, no shield",
                        ArmorFacts.none(), Set.of(), 8, EnumSet.noneOf(ArmorWarning.class)),
                Arguments.of("trained light armor with no requirement, very low STR",
                        armor(ArmorCategory.LIGHT, null, false, false), Set.of(ArmorCategory.LIGHT), 3,
                        EnumSet.noneOf(ArmorWarning.class)),
                Arguments.of("untrained light armor",
                        armor(ArmorCategory.LIGHT, null, false, false), Set.of(), 10,
                        EnumSet.of(ArmorWarning.UNTRAINED_ARMOR)),
                Arguments.of("untrained medium armor",
                        armor(ArmorCategory.MEDIUM, null, false, false), Set.of(), 10,
                        EnumSet.of(ArmorWarning.UNTRAINED_ARMOR)),
                Arguments.of("heavy armor with only light and medium training",
                        armor(ArmorCategory.HEAVY, null, false, false),
                        Set.of(ArmorCategory.LIGHT, ArmorCategory.MEDIUM), 10,
                        EnumSet.of(ArmorWarning.UNTRAINED_ARMOR)),
                Arguments.of("STR exactly at the requirement",
                        armor(ArmorCategory.HEAVY, 13, true, false), Set.of(ArmorCategory.HEAVY), 13,
                        EnumSet.of(ArmorWarning.STEALTH_DISADVANTAGE)),
                Arguments.of("STR one below the requirement",
                        armor(ArmorCategory.HEAVY, 13, true, false), Set.of(ArmorCategory.HEAVY), 12,
                        EnumSet.of(ArmorWarning.STR_REQUIREMENT, ArmorWarning.STEALTH_DISADVANTAGE)),
                Arguments.of("stealth disadvantage is independent of training and STR",
                        armor(ArmorCategory.MEDIUM, null, true, false), Set.of(ArmorCategory.MEDIUM), 10,
                        EnumSet.of(ArmorWarning.STEALTH_DISADVANTAGE)),
                Arguments.of("untrained shield without armor",
                        armor(null, null, false, true), Set.of(), 10,
                        EnumSet.of(ArmorWarning.UNTRAINED_SHIELD)),
                Arguments.of("trained shield",
                        armor(null, null, false, true), Set.of(ArmorCategory.SHIELD), 10,
                        EnumSet.noneOf(ArmorWarning.class)),
                Arguments.of("trained armor with an untrained shield",
                        armor(ArmorCategory.LIGHT, null, false, true), Set.of(ArmorCategory.LIGHT), 10,
                        EnumSet.of(ArmorWarning.UNTRAINED_SHIELD)),
                Arguments.of("everything wrong at once",
                        armor(ArmorCategory.HEAVY, 15, true, true), Set.of(), 8,
                        EnumSet.allOf(ArmorWarning.class))
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("armorWarningCases")
    void armorWarningsFollowTrainingStrengthAndStealth(String description, ArmorFacts armor,
                                                       Set<ArmorCategory> training, int totalStrength,
                                                       Set<ArmorWarning> expected) {
        assertThat(armorWarnings(armor, training, totalStrength))
                .containsExactlyInAnyOrderElementsOf(expected);
    }

    // Weapon rules

    @ParameterizedTest
    @CsvSource({
            "FIGHTER, SIMPLE,  ,           true",
            "FIGHTER, MARTIAL, HEAVY,      true",
            "WIZARD,  SIMPLE,  ,           true",
            "WIZARD,  MARTIAL, FINESSE,    false",
            "ROGUE,   SIMPLE,  TWO_HANDED, true",
            "ROGUE,   MARTIAL, FINESSE,    true",
            "ROGUE,   MARTIAL, LIGHT,      true",
            "ROGUE,   MARTIAL, VERSATILE,  false",
            "NONE,    SIMPLE,  ,           false"
    })
    void weaponProficiencyFollowsClassTrainingRules(String className, WeaponCategory category,
                                                    WeaponProperty property, boolean expected) {
        WeaponFacts testWeapon = property == null
                ? weapon(category, MeleeOrRanged.MELEE)
                : weapon(category, MeleeOrRanged.MELEE, property);

        assertThat(isWeaponProficient(rulesFor(className), testWeapon)).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({
            "MELEE,  FINESSE,    1,  4,  4",   // Finesse picks the better modifier...
            "MELEE,  FINESSE,    4,  1,  4",
            "MELEE,  FINESSE,    2,  2,  2",
            "MELEE,  FINESSE,   -1, -2, -1",
            "MELEE,  ,           1,  4,  1",   // melee without Finesse uses STR even when DEX is higher
            "MELEE,  THROWN,     3,  1,  3",   // a thrown melee weapon keeps the melee ability
            "RANGED, AMMUNITION, 4,  1,  1",   // ranged uses DEX even when STR is higher
            "RANGED, FINESSE,    4,  1,  4"    // ...unless it has Finesse (the dart)
    })
    void weaponAbilityFollowsMeleeRangedAndFinesseRules(MeleeOrRanged kind, WeaponProperty property,
                                                        int str, int dex, int expected) {
        WeaponFacts testWeapon = property == null
                ? weapon(WeaponCategory.MARTIAL, kind)
                : weapon(WeaponCategory.MARTIAL, kind, property);

        assertThat(abilityModifierForWeaponCalc(testWeapon, str, dex)).isEqualTo(expected);
    }

    @Test
    void hitModifierIncludesProficiencyAndDamageModifierDoesNot() {
        WeaponFacts rapier = weapon(WeaponCategory.MARTIAL, MeleeOrRanged.MELEE, WeaponProperty.FINESSE);
        WeaponFacts longsword = weapon(WeaponCategory.MARTIAL, MeleeOrRanged.MELEE, WeaponProperty.VERSATILE);

        assertThat(weaponHitModifier(rapier, 0, 3, 2, ROGUE_RULES)).isEqualTo(5);      // DEX 3 + proficiency 2
        assertThat(weaponDamageModifier(rapier, 0, 3)).isEqualTo(3);                   // DEX 3, no proficiency
        assertThat(weaponHitModifier(longsword, 2, 0, 3, WIZARD_RULES)).isEqualTo(2);  // untrained: STR 2 only
    }

    // Facade: calculate(...)

    @Test
    void calculatesFullSheetForLevelFiveFighter() {
        CharacterInput characterInput = new CharacterInput(
                5,
                10,
                Map.of(Ability.STR, 15, Ability.DEX, 14, Ability.CON, 13,
                        Ability.INT, 12, Ability.WIS, 10, Ability.CHA, 8),
                Map.of(Ability.STR, 2, Ability.CON, 1),
                Map.of(Skill.ATHLETICS, ProficiencyLevel.PROFICIENT,
                        Skill.PERCEPTION, ProficiencyLevel.EXPERTISE),
                Set.of(Ability.STR, Ability.CON),
                new ArmorFacts(ArmorCategory.HEAVY, 16, 0, 13, true, true, 2),
                Set.of(ArmorCategory.LIGHT, ArmorCategory.MEDIUM, ArmorCategory.HEAVY, ArmorCategory.SHIELD),
                Set.of(), List.of(), null);

        CalculatedStats stats = calculate(characterInput);

        assertThat(stats.proficiencyBonus()).isEqualTo(3);
        assertThat(stats.abilities().get(Ability.STR).total()).isEqualTo(17);
        assertThat(stats.abilities().get(Ability.STR).modifier()).isEqualTo(3);
        assertThat(stats.skills().get(Skill.ATHLETICS)).isEqualTo(6);
        assertThat(stats.skills().get(Skill.PERCEPTION)).isEqualTo(6);
        assertThat(stats.skills().get(Skill.STEALTH)).isEqualTo(2);
        assertThat(stats.savingThrows().get(Ability.STR)).isEqualTo(6);
        assertThat(stats.savingThrows().get(Ability.CON)).isEqualTo(5);
        assertThat(stats.savingThrows().get(Ability.DEX)).isEqualTo(2);
        assertThat(stats.maxHp()).isEqualTo(44);
        assertThat(stats.armorClass()).isEqualTo(18);
        assertThat(stats.armorWarnings()).containsExactly(ArmorWarning.STEALTH_DISADVANTAGE);
        assertThat(stats.initiative()).isEqualTo(2);
        assertThat(stats.passivePerception()).isEqualTo(16);
        assertThat(stats.passiveInsight()).isEqualTo(10);
        assertThat(stats.passiveInvestigation()).isEqualTo(11);
    }

    @Test
    void calculatesUnarmoredLevelOneCharacterWithNoProficiencies() {
        CharacterInput input = new CharacterInput(
                1, 8,
                Map.of(Ability.STR, 10, Ability.DEX, 16, Ability.CON, 14,
                        Ability.INT, 10, Ability.WIS, 10, Ability.CHA, 10),
                Map.of(),
                Map.of(),
                Set.of(),
                ArmorFacts.none(),
                Set.of(), Set.of(), List.of(), null);

        CalculatedStats stats = calculate(input);

        assertThat(stats.proficiencyBonus()).isEqualTo(2);
        assertThat(stats.maxHp()).isEqualTo(10);
        assertThat(stats.armorClass()).isEqualTo(13);
        assertThat(stats.skills()).hasSize(Skill.values().length);
        assertThat(stats.skills().get(Skill.STEALTH)).isEqualTo(3);
        assertThat(stats.passivePerception()).isEqualTo(10);
        assertThat(stats.armorWarnings()).isEmpty();
        assertThat(stats.carriedWeaponModifiers()).isEmpty();
    }

    @Test
    void untrainedShieldGivesNoAcBonusAndAWarning() {
        CalculatedStats stats = calculate(input(SHIELD_ONLY, Set.of(), 10, 14, Map.of()));

        assertThat(stats.armorClass()).isEqualTo(12);   // 10 + DEX 2, the shield does not count
        assertThat(stats.armorWarnings()).containsExactly(ArmorWarning.UNTRAINED_SHIELD);
    }

    @Test
    void strengthWarningUsesTheTotalScoreIncludingBonuses() {
        Set<ArmorCategory> heavy = Set.of(ArmorCategory.HEAVY);

        // base 12 is below chain mail's 13, a +1 bonus makes the total exactly 13
        assertThat(calculate(input(CHAIN_MAIL, heavy, 12, 10, Map.of())).armorWarnings())
                .contains(ArmorWarning.STR_REQUIREMENT);
        assertThat(calculate(input(CHAIN_MAIL, heavy, 12, 10, Map.of(Ability.STR, 1))).armorWarnings())
                .doesNotContain(ArmorWarning.STR_REQUIREMENT);
    }

    @Test
    void calculatesHitAndDamageModifiersForEachCarriedWeapon() {
        List<WeaponFacts> weapons = List.of(
                weaponWithId(10L, WeaponCategory.MARTIAL, MeleeOrRanged.MELEE, WeaponProperty.VERSATILE),    // longsword
                weaponWithId(11L, WeaponCategory.MARTIAL, MeleeOrRanged.MELEE, WeaponProperty.FINESSE),      // rapier
                weaponWithId(12L, WeaponCategory.SIMPLE, MeleeOrRanged.RANGED, WeaponProperty.AMMUNITION),   // shortbow
                weaponWithId(13L, WeaponCategory.MARTIAL, MeleeOrRanged.MELEE, WeaponProperty.FINESSE));     // a second rapier

        CalculatedStats stats = calculate(inputWithWeapons(10, 16, FIGHTER_RULES, weapons));

        // level 5: proficiency +3, STR +0, DEX +3, and the Fighter is trained in everything
        assertThat(stats.carriedWeaponModifiers()).containsOnlyKeys(10L, 11L, 12L, 13L);
        assertThat(stats.carriedWeaponModifiers().get(10L)).isEqualTo(new WeaponModifiers(3, 0));   // STR
        assertThat(stats.carriedWeaponModifiers().get(11L)).isEqualTo(new WeaponModifiers(6, 3));   // Finesse picks DEX
        assertThat(stats.carriedWeaponModifiers().get(12L)).isEqualTo(new WeaponModifiers(6, 3));   // ranged uses DEX
        assertThat(stats.carriedWeaponModifiers().get(13L)).isEqualTo(new WeaponModifiers(6, 3));   // copies are kept apart by row id
    }

    @Test
    void untrainedCarriedWeaponGetsNoProficiencyBonus() {
        List<WeaponFacts> weapons = List.of(
                weaponWithId(20L, WeaponCategory.MARTIAL, MeleeOrRanged.MELEE, WeaponProperty.VERSATILE));

        // Wizard, STR 14 (+2), not trained in martial weapons
        CalculatedStats stats = calculate(inputWithWeapons(14, 10, WIZARD_RULES, weapons));

        assertThat(stats.carriedWeaponModifiers().get(20L)).isEqualTo(new WeaponModifiers(2, 2));
    }

    @Test
    void noSpellCastingAbilityReturnsNull() {
        CalculatedStats stats = calculate(inputWithSpellCastingAbility(5, 12, 18, null));

        assertThat(stats.spellCastingModifiers()).isEqualTo(null);
    }

    @ParameterizedTest
    @CsvSource({
            "4, 10, 8, INT, 1, 9",
            "1, 14, 10, WIS, 4, 12",
            "5, 10, 16, INT, 6, 14",
            "9, 8, 8, WIS, 3, 11",
            "17, 20, 10, WIS, 11, 19",
            "20, 10, 20, INT, 11, 19",
            "13, 10, 15, INT, 7, 15"
    })
    void spellCastingModifiersAreCalculatedCorrectly(int level, int intScore, int wisScore, Ability spellAbility, int expectedSpellAttack, int expectedSpellSave) {
        CalculatedStats stats = calculate(inputWithSpellCastingAbility(level, wisScore, intScore, spellAbility));

        assertThat(stats.spellCastingModifiers().spellAttackBonus()).isEqualTo(expectedSpellAttack);
        assertThat(stats.spellCastingModifiers().spellSaveDc()).isEqualTo(expectedSpellSave);
    }

    // Helpers

    private static ArmorFacts armor(ArmorCategory category, Integer minStrRequired,
                                    boolean stealthDisadvantage, boolean shieldEquipped) {
        return new ArmorFacts(category, 12, null, minStrRequired, stealthDisadvantage,
                shieldEquipped, shieldEquipped ? 2 : 0);
    }

    private static Set<WeaponTrainingRuleFacts> rulesFor(String className) {
        return switch (className) {
            case "FIGHTER" -> FIGHTER_RULES;
            case "WIZARD" -> WIZARD_RULES;
            case "ROGUE" -> ROGUE_RULES;
            default -> Set.of();
        };
    }

    private static Set<WeaponProperty> props(WeaponProperty... properties) {
        Set<WeaponProperty> set = EnumSet.noneOf(WeaponProperty.class);
        set.addAll(Arrays.asList(properties));
        return set;
    }

    private static WeaponFacts weapon(WeaponCategory category, MeleeOrRanged kind, WeaponProperty... properties) {
        return new WeaponFacts(1L, category, kind, props(properties));
    }

    private static WeaponFacts weaponWithId(Long rowId, WeaponCategory category, MeleeOrRanged kind,
                                            WeaponProperty... properties) {
        return new WeaponFacts(rowId, category, kind, props(properties));
    }

    private static Map<Ability, Integer> scores(int str, int dex) {
        Map<Ability, Integer> base = new EnumMap<>(Ability.class);
        for (Ability a : Ability.values()) {
            base.put(a, 10);
        }
        base.put(Ability.STR, str);
        base.put(Ability.DEX, dex);
        return base;
    }

    private static CharacterInput input(ArmorFacts armor, Set<ArmorCategory> training, int str, int dex,
                                        Map<Ability, Integer> bonuses) {
        return new CharacterInput(1, 8, scores(str, dex), bonuses, Map.of(), Set.of(),
                armor, training, Set.of(), List.of(), null);
    }

    private static CharacterInput inputWithWeapons(int str, int dex, Set<WeaponTrainingRuleFacts> rules,
                                                   List<WeaponFacts> weapons) {
        return new CharacterInput(5, 10, scores(str, dex), Map.of(), Map.of(), Set.of(),
                ArmorFacts.none(), Set.of(), rules, weapons, null);
    }

    private static CharacterInput inputWithSpellCastingAbility(int level, int intScore, int wisScore, Ability spellCastingAbility) {
        Map<Ability, Integer> abilities = new EnumMap<>(Ability.class);
        for (Ability a : Ability.values()) {
            abilities.put(a, 10);
        }
        abilities.put(Ability.INT, intScore);
        abilities.put(Ability.WIS, wisScore);

        return new CharacterInput(level, 8, abilities, Map.of(), Map.of(), Set.of(),
                ArmorFacts.none(), Set.of(), Set.of(), List.of(), spellCastingAbility);
    }
}