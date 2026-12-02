package com.an.character_app.calc;

import com.an.character_app.character.TestCharacters;
import com.an.character_app.character.model.PlayerCharacter;
import com.an.character_app.rules.model.*;
import com.an.character_app.rules.model.armor.ArmorCategory;
import com.an.character_app.rules.model.armor.ArmorDef;
import com.an.character_app.rules.model.skill.ProficiencyLevel;
import com.an.character_app.rules.model.skill.Skill;
import com.an.character_app.rules.model.weapon.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CharacterInputMapperTest {

    private final TestCharacters testCharacters = new TestCharacters();

    // Ability scores & class data

    @Test
    void baseScoresClassDataAndSavingThrowsAreMapped() {
        CharacterInput input = CharacterInputMapper.toInput(testCharacters.baseCharacter());

        assertThat(input.level()).isEqualTo(5);
        assertThat(input.hitDie()).isEqualTo(10);
        assertThat(input.baseAbilityScores()).isEqualTo(Map.of(
                Ability.STR, 15, Ability.DEX, 14, Ability.CON, 13,
                Ability.INT, 12, Ability.WIS, 10, Ability.CHA, 8));
        assertThat(input.savingThrowProficiencies())
                .containsExactlyInAnyOrder(Ability.STR, Ability.CON);
    }

    @Test
    void bonusesAreSummedPerAbilityAndEveryAbilityIsPresent() {
        PlayerCharacter pc = testCharacters.baseCharacter();
        pc.addAbilityScoreModifier(Ability.STR, 2, "BACKGROUND:soldier");
        pc.addAbilityScoreModifier(Ability.STR, 1, "FEAT:test");
        pc.addAbilityScoreModifier(Ability.CON, 1, "BACKGROUND:soldier");

        assertThat(CharacterInputMapper.toInput(pc).bonusAbilityScores()).isEqualTo(Map.of(
                Ability.STR, 3, Ability.DEX, 0, Ability.CON, 1,
                Ability.INT, 0, Ability.WIS, 0, Ability.CHA, 0));
    }

    // Skill proficiencies

    @ParameterizedTest
    @CsvSource({
            "PROFICIENT, PROFICIENT, PROFICIENT",
            "PROFICIENT, EXPERTISE,  EXPERTISE",
            "EXPERTISE,  PROFICIENT, EXPERTISE"
    })
    void skillGrantsFromTwoSourcesKeepTheHighestLevelWhateverTheOrder(
            ProficiencyLevel first, ProficiencyLevel second, ProficiencyLevel expected) {
        PlayerCharacter pc = testCharacters.baseCharacter();
        pc.addSkillProficiencyGrant(Skill.STEALTH, first, "BACKGROUND:criminal");
        pc.addSkillProficiencyGrant(Skill.STEALTH, second, "CLASS:rogue");
        pc.addSkillProficiencyGrant(Skill.ATHLETICS, ProficiencyLevel.PROFICIENT, "CLASS:rogue");

        assertThat(CharacterInputMapper.toInput(pc).skillProficiencies())
                .containsOnly(
                        entry(Skill.STEALTH, expected),
                        entry(Skill.ATHLETICS, ProficiencyLevel.PROFICIENT));
    }

    // Armor mapping

    @ParameterizedTest(name = "{0}")
    @MethodSource("armorFactsCases")
    void armorAndShieldAreMappedIntoArmorFacts(String description, ArmorDef armor, ArmorDef shield,
                                               ArmorFacts expected) {
        PlayerCharacter pc = testCharacters.baseCharacter();
        pc.setArmor(armor);
        pc.setShield(shield);

        assertThat(CharacterInputMapper.toInput(pc).armor()).isEqualTo(expected);
    }

    @Test
    void armorTrainingComesFromTheCharactersGrants() {
        PlayerCharacter pc = testCharacters.baseCharacter();
        pc.addArmorTrainingGrant(ArmorCategory.LIGHT, "CLASS:rogue");
        pc.addArmorTrainingGrant(ArmorCategory.SHIELD, "FEAT:test");

        assertThat(CharacterInputMapper.toInput(pc).armorTraining())
                .containsExactlyInAnyOrder(ArmorCategory.LIGHT, ArmorCategory.SHIELD);
    }

    // Weapon mapping

    @Test
    void weaponTrainingIsSortedByCategoryThenPropertyWithNullFirst() {
        Set<WeaponTrainingRule> scrambled = new LinkedHashSet<>(List.of(
                rule(WeaponCategory.MARTIAL, WeaponProperty.LIGHT),
                rule(WeaponCategory.MARTIAL, null),
                rule(WeaponCategory.SIMPLE, null),
                rule(WeaponCategory.MARTIAL, WeaponProperty.FINESSE)));

        assertThat(CharacterInputMapper.toWeaponTrainingFacts(scrambled))
                .containsExactly(
                        new WeaponTrainingRuleFacts(WeaponCategory.SIMPLE, null),
                        new WeaponTrainingRuleFacts(WeaponCategory.MARTIAL, null),
                        new WeaponTrainingRuleFacts(WeaponCategory.MARTIAL, WeaponProperty.FINESSE),
                        new WeaponTrainingRuleFacts(WeaponCategory.MARTIAL, WeaponProperty.LIGHT));
    }

    @Test
    void classWeaponTrainingIsMappedIntoTheInput() {
        PlayerCharacter pc = testCharacters.baseCharacter();
        WeaponTrainingRule simple = rule(WeaponCategory.SIMPLE, null);
        WeaponTrainingRule finesse = rule(WeaponCategory.MARTIAL, WeaponProperty.FINESSE);
        when(pc.getCharacterClass().getWeaponTraining()).thenReturn(Set.of(simple, finesse));

        assertThat(CharacterInputMapper.toInput(pc).weaponTraining())
                .containsExactlyInAnyOrder(
                        new WeaponTrainingRuleFacts(WeaponCategory.SIMPLE, null),
                        new WeaponTrainingRuleFacts(WeaponCategory.MARTIAL, WeaponProperty.FINESSE));
    }

    @Test
    void carriedWeaponsAreMappedWithTheirRowIdAndCatalogFacts() {
        PlayerCharacter pc = testCharacters.baseCharacter();
        pc.addCarriedWeapon(weaponDefWith(WeaponCategory.MARTIAL, MeleeOrRanged.MELEE, Set.of(WeaponProperty.FINESSE)));
        pc.addCarriedWeapon(weaponDefWith(WeaponCategory.SIMPLE, MeleeOrRanged.RANGED, Set.of()));

        ReflectionTestUtils.setField(pc.getCarriedWeapons().get(0), "id", 7L);
        ReflectionTestUtils.setField(pc.getCarriedWeapons().get(1), "id", 8L);

        assertThat(CharacterInputMapper.toInput(pc).carriedWeapons())
                .containsExactly(
                        new WeaponFacts(7L, WeaponCategory.MARTIAL, MeleeOrRanged.MELEE, Set.of(WeaponProperty.FINESSE)),
                        new WeaponFacts(8L, WeaponCategory.SIMPLE, MeleeOrRanged.RANGED, Set.of()));
    }

    // Mock builders & data sources (helpers)

    private static Stream<Arguments> armorFactsCases() {
        return Stream.of(
                Arguments.of("no armor and no shield",
                        null, null,
                        ArmorFacts.none()),
                Arguments.of("chain mail and a shield",
                        armorWith(ArmorCategory.HEAVY, 16, 0, 13, true),
                        armorWith(ArmorCategory.SHIELD, 2, null, null, false),
                        new ArmorFacts(ArmorCategory.HEAVY, 16, 0, 13, true, true, 2)),
                Arguments.of("light armor keeps a null DEX cap and a null requirement",
                        armorWith(ArmorCategory.LIGHT, 11, null, null, false),
                        null,
                        new ArmorFacts(ArmorCategory.LIGHT, 11, null, null, false, false, 0)),
                Arguments.of("a shield without armor",
                        null,
                        armorWith(ArmorCategory.SHIELD, 2, null, null, false),
                        new ArmorFacts(null, null, null, null, false, true, 2))
        );
    }

    private static ArmorDef armorWith(ArmorCategory category, int baseAc, Integer dexCap,
                                      Integer minStr, boolean stealth) {
        ArmorDef a = mock(ArmorDef.class);
        when(a.getCategory()).thenReturn(category);
        when(a.getBaseAc()).thenReturn(baseAc);
        when(a.getDexCap()).thenReturn(dexCap);
        when(a.getMinStrRequired()).thenReturn(minStr);
        when(a.isStealthDisadvantage()).thenReturn(stealth);
        return a;
    }

    private static WeaponTrainingRule rule(WeaponCategory category, WeaponProperty property) {
        WeaponTrainingRule r = mock(WeaponTrainingRule.class);
        when(r.getCategory()).thenReturn(category);
        when(r.getRequiredProperty()).thenReturn(property);
        return r;
    }

    private static WeaponDef weaponDefWith(WeaponCategory category, MeleeOrRanged kind, Set<WeaponProperty> properties) {
        WeaponDef w = mock(WeaponDef.class);
        when(w.getWeaponCategory()).thenReturn(category);
        when(w.getMeleeOrRanged()).thenReturn(kind);
        when(w.getWeaponProperties()).thenReturn(properties);
        return w;
    }
}