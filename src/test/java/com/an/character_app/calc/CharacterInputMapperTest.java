package com.an.character_app.calc;

import com.an.character_app.character.TestCharacters;
import com.an.character_app.character.model.PlayerCharacter;
import com.an.character_app.rules.model.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CharacterInputMapperTest {

    TestCharacters testCharacters = new TestCharacters();

    private ArmorDef armor(ArmorCategory category, int baseAc, Integer dexCap) {
        ArmorDef a = mock(ArmorDef.class);
        when(a.getCategory()).thenReturn(category);
        when(a.getBaseAc()).thenReturn(baseAc);
        when(a.getDexCap()).thenReturn(dexCap);
        return a;
    }


    @Test
    void unarmoredCharacterHasNullArmorFieldsAndNoShieldBonus() {
        PlayerCharacter pc = testCharacters.baseCharacter();

        CharacterInput input = CharacterInputMapper.toInput(pc);

        assertThat(input.armor().category()).isNull();
        assertThat(input.armor().baseAc()).isNull();
        assertThat(input.armor().dexCap()).isNull();
        assertThat(input.armor().shieldBonus()).isZero();
    }

    @Test
    void armorAndShieldAreMapped() {
        PlayerCharacter pc = testCharacters.baseCharacter();
        pc.setArmor(armor(ArmorCategory.HEAVY, 16, 0));
        pc.setShield(armor(ArmorCategory.SHIELD, 2, null));

        CharacterInput input = CharacterInputMapper.toInput(pc);

        assertThat(input.armor().category()).isEqualTo(ArmorCategory.HEAVY);
        assertThat(input.armor().baseAc()).isEqualTo(16);
        assertThat(input.armor().dexCap()).isZero();
        assertThat(input.armor().shieldBonus()).isEqualTo(2);
    }

    @Test
    void lightArmorKeepsNullDexCap() {
        PlayerCharacter pc = testCharacters.baseCharacter();
        pc.setArmor(armor(ArmorCategory.LIGHT, 11, null));

        assertThat(CharacterInputMapper.toInput(pc).armor().dexCap()).isNull();
    }

    @Test
    void baseScoresAndClassDataAreMapped() {
        CharacterInput input = CharacterInputMapper.toInput(testCharacters.baseCharacter());

        assertThat(input.level()).isEqualTo(5);
        assertThat(input.hitDie()).isEqualTo(10);
        assertThat(input.baseAbilityScores())
                .containsEntry(Ability.STR, 15)
                .containsEntry(Ability.CHA, 8);
        assertThat(input.savingThrowProficiencies())
                .containsExactlyInAnyOrder(Ability.STR, Ability.CON);
    }

    @Test
    void modifiersForTheSameAbilityAreSummed() {
        PlayerCharacter pc = testCharacters.baseCharacter();
        pc.addAbilityScoreModifier(Ability.STR, 2, "BACKGROUND:soldier");
        pc.addAbilityScoreModifier(Ability.STR, 1, "FEAT:test");

        assertThat(CharacterInputMapper.toInput(pc).bonusAbilityScores().get(Ability.STR))
                .isEqualTo(3);
    }

    @Test
    void bonusMapContainsEveryAbilityEvenWithoutModifiers() {
        Map<Ability, Integer> bonus =
                CharacterInputMapper.toInput(testCharacters.baseCharacter()).bonusAbilityScores();

        assertThat(bonus).hasSize(Ability.values().length);
        assertThat(bonus.values()).allMatch(v -> v == 0);
    }


    @Test
    void grantsAreMapped() {
        PlayerCharacter pc = testCharacters.baseCharacter();
        pc.addSkillProficiencyGrant(Skill.STEALTH, ProficiencyLevel.PROFICIENT, "CLASS:rogue");

        assertThat(CharacterInputMapper.toInput(pc).skillProficiencies())
                .containsOnly(entry(Skill.STEALTH, ProficiencyLevel.PROFICIENT));
    }

    @Test
    void sameSkillFromTwoGrantsStaysSingleProficiency() {
        PlayerCharacter pc = testCharacters.baseCharacter();
        pc.addSkillProficiencyGrant(Skill.STEALTH, ProficiencyLevel.PROFICIENT, "BACKGROUND:criminal");
        pc.addSkillProficiencyGrant(Skill.STEALTH, ProficiencyLevel.PROFICIENT, "FEAT:skilled");

        assertThat(CharacterInputMapper.toInput(pc).skillProficiencies())
                .containsOnly(entry(Skill.STEALTH, ProficiencyLevel.PROFICIENT));
    }

    @Test
    void expertiseUpgradesProficiency() {
        PlayerCharacter pc = testCharacters.baseCharacter();
        pc.addSkillProficiencyGrant(Skill.STEALTH, ProficiencyLevel.PROFICIENT, "BACKGROUND:criminal");
        pc.addSkillProficiencyGrant(Skill.STEALTH, ProficiencyLevel.EXPERTISE, "CLASS:rogue");

        assertThat(CharacterInputMapper.toInput(pc).skillProficiencies())
                .containsOnly(entry(Skill.STEALTH, ProficiencyLevel.EXPERTISE));
    }

    @Test
    void proficiencyNeverDowngradesExpertiseWhateverTheOrder() {
        PlayerCharacter expertiseFirst = testCharacters.baseCharacter();
        expertiseFirst.addSkillProficiencyGrant(Skill.STEALTH, ProficiencyLevel.EXPERTISE, "CLASS:rogue");
        expertiseFirst.addSkillProficiencyGrant(Skill.STEALTH, ProficiencyLevel.PROFICIENT, "BACKGROUND:criminal");

        PlayerCharacter proficiencyFirst = testCharacters.baseCharacter();
        proficiencyFirst.addSkillProficiencyGrant(Skill.STEALTH, ProficiencyLevel.PROFICIENT, "BACKGROUND:criminal");
        proficiencyFirst.addSkillProficiencyGrant(Skill.STEALTH, ProficiencyLevel.EXPERTISE, "CLASS:rogue");

        assertThat(CharacterInputMapper.toInput(expertiseFirst).skillProficiencies())
                .containsOnly(entry(Skill.STEALTH, ProficiencyLevel.EXPERTISE));
        assertThat(CharacterInputMapper.toInput(proficiencyFirst).skillProficiencies())
                .containsOnly(entry(Skill.STEALTH, ProficiencyLevel.EXPERTISE));
    }

    private ArmorDef armorWith(ArmorCategory category, int baseAc, Integer dexCap,
                               Integer minStr, boolean stealth) {
        ArmorDef a = mock(ArmorDef.class);
        when(a.getCategory()).thenReturn(category);
        when(a.getBaseAc()).thenReturn(baseAc);
        when(a.getDexCap()).thenReturn(dexCap);
        when(a.getMinStrRequired()).thenReturn(minStr);
        when(a.isStealthDisadvantage()).thenReturn(stealth);
        return a;
    }

    @Test
    void unarmoredCharacterMapsToNoArmorFacts() {
        CharacterInput input = CharacterInputMapper.toInput(testCharacters.baseCharacter());

        assertThat(input.armor()).isEqualTo(ArmorFacts.none());
    }

    @Test
    void chainMailAndShieldMapToFullArmorFacts() {
        PlayerCharacter pc = testCharacters.baseCharacter();
        pc.setArmor(armorWith(ArmorCategory.HEAVY, 16, 0, 13, true));
        pc.setShield(armorWith(ArmorCategory.SHIELD, 2, null, null, false));

        assertThat(CharacterInputMapper.toInput(pc).armor())
                .isEqualTo(new ArmorFacts(ArmorCategory.HEAVY, 16, 0, 13, true, true, 2));
    }

    @Test
    void lightArmorKeepsNullRequirementAndNullDexCap() {
        PlayerCharacter pc = testCharacters.baseCharacter();
        pc.setArmor(armorWith(ArmorCategory.LIGHT, 11, null, null, false));

        assertThat(CharacterInputMapper.toInput(pc).armor())
                .isEqualTo(new ArmorFacts(ArmorCategory.LIGHT, 11, null, null, false, false, 0));
    }

    @Test
    void shieldWithoutArmorIsEquippedWithNoArmorCategory() {
        PlayerCharacter pc = testCharacters.baseCharacter();
        pc.setShield(armorWith(ArmorCategory.SHIELD, 2, null, null, false));

        assertThat(CharacterInputMapper.toInput(pc).armor())
                .isEqualTo(new ArmorFacts(null, null, null, null, false, true, 2));
    }

    @Test
    void armorTrainingGrantsAreMappedAndDuplicatesCollapse() {
        PlayerCharacter pc = testCharacters.baseCharacter();
        pc.addArmorTrainingGrant(ArmorCategory.LIGHT, "CLASS:rogue");
        pc.addArmorTrainingGrant(ArmorCategory.LIGHT, "FEAT:test");
        pc.addArmorTrainingGrant(ArmorCategory.SHIELD, "FEAT:test");

        assertThat(CharacterInputMapper.toInput(pc).armorTraining())
                .containsExactlyInAnyOrder(ArmorCategory.LIGHT, ArmorCategory.SHIELD);
    }

    private WeaponTrainingRule rule(WeaponCategory category, WeaponProperty property) {
        WeaponTrainingRule r = mock(WeaponTrainingRule.class);
        when(r.getCategory()).thenReturn(category);
        when(r.getRequiredProperty()).thenReturn(property);
        return r;
    }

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
    void noWeaponTrainingGivesAnEmptyList() {
        assertThat(CharacterInputMapper.toWeaponTrainingFacts(Set.of())).isEmpty();
    }

    private WeaponDef weaponDefWith(WeaponCategory category, MeleeOrRanged kind, Set<WeaponProperty> properties) {
        WeaponDef w = mock(WeaponDef.class);
        when(w.getWeaponCategory()).thenReturn(category);
        when(w.getMeleeOrRanged()).thenReturn(kind);
        when(w.getWeaponProperties()).thenReturn(properties);
        return w;
    }

    @Test
    void carriedWeaponsAreMappedWithTheirRowIds() {
        PlayerCharacter pc = testCharacters.baseCharacter();
        pc.addCarriedWeapon(weaponDefWith(WeaponCategory.MARTIAL, MeleeOrRanged.MELEE, Set.of(WeaponProperty.FINESSE)));
        pc.addCarriedWeapon(weaponDefWith(WeaponCategory.SIMPLE, MeleeOrRanged.RANGED, Set.of(WeaponProperty.AMMUNITION)));
        ReflectionTestUtils.setField(pc.getCarriedWeapons().get(0), "id", 7L);
        ReflectionTestUtils.setField(pc.getCarriedWeapons().get(1), "id", 8L);

        List<WeaponFacts> facts = CharacterInputMapper.toInput(pc).carriedWeapons();

        assertThat(facts).extracting(WeaponFacts::carriedWeaponId).containsExactly(7L, 8L);
        assertThat(facts.get(0).category()).isEqualTo(WeaponCategory.MARTIAL);
        assertThat(facts.get(0).meleeOrRanged()).isEqualTo(MeleeOrRanged.MELEE);
        assertThat(facts.get(0).properties()).containsExactly(WeaponProperty.FINESSE);
        assertThat(facts.get(1).meleeOrRanged()).isEqualTo(MeleeOrRanged.RANGED);
    }

    @Test
    void noCarriedWeaponsMapsToAnEmptyList() {
        assertThat(CharacterInputMapper.toInput(testCharacters.baseCharacter()).carriedWeapons()).isEmpty();
    }

    @Test
    void classWeaponTrainingIsMappedIntoTheInput() {
        PlayerCharacter pc = testCharacters.baseCharacter();
        WeaponTrainingRule simple = rule(WeaponCategory.SIMPLE, null);
        WeaponTrainingRule finesse = rule(WeaponCategory.MARTIAL, WeaponProperty.FINESSE);
        ClassDef cls = pc.getCharacterClass();
        when(cls.getWeaponTraining()).thenReturn(Set.of(simple, finesse));

        assertThat(CharacterInputMapper.toInput(pc).weaponTraining())
                .containsExactlyInAnyOrder(
                        new WeaponTrainingRuleFacts(WeaponCategory.SIMPLE, null),
                        new WeaponTrainingRuleFacts(WeaponCategory.MARTIAL, WeaponProperty.FINESSE));
    }
}