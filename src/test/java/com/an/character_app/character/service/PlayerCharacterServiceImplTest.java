package com.an.character_app.character.service;

import com.an.character_app.calc.WeaponTrainingRuleFacts;
import com.an.character_app.character.TestCharacters;
import com.an.character_app.character.dto.AbilityScoresRequest;
import com.an.character_app.character.dto.CarriedWeaponResponse;
import com.an.character_app.character.dto.CharacterSheetResponse;
import com.an.character_app.character.dto.CreateCharacterRequest;
import com.an.character_app.character.mapper.AbilityScoresMapper;
import com.an.character_app.character.model.*;
import com.an.character_app.character.repository.PlayerCharacterRepository;
import com.an.character_app.exception.InvalidCharacterException;
import com.an.character_app.rules.model.*;
import com.an.character_app.rules.model.armor.ArmorCategory;
import com.an.character_app.rules.model.armor.ArmorDef;
import com.an.character_app.rules.model.skill.ProficiencyLevel;
import com.an.character_app.rules.model.skill.Skill;
import com.an.character_app.rules.model.species.SpeciesDef;
import com.an.character_app.rules.model.spell.SpellCasterType;
import com.an.character_app.rules.model.tool.Tool;
import com.an.character_app.rules.model.tool.ToolCategory;
import com.an.character_app.rules.model.weapon.*;
import com.an.character_app.rules.repository.*;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PlayerCharacterServiceImplTest {

    @Mock
    PlayerCharacterRepository playerCharacterRepository;
    @Mock
    ClassDefRepository classDefRepository;
    @Mock
    SpeciesDefRepository speciesDefRepository;
    @Mock
    BackgroundDefRepository backgroundDefRepository;
    @Mock
    ArmorDefRepository armorDefRepository;
    @Mock
    WeaponDefRepository weaponDefRepository;
    @Mock
    ClassSpellProgressionRepository classSpellProgressionRepository;
    @Spy
    AbilityScoresMapper abilityScoresMapper = Mappers.getMapper(AbilityScoresMapper.class);
    @InjectMocks
    PlayerCharacterServiceImpl service;

    TestCharacters testCharacters = new TestCharacters();

    // The default rules data: a valid Fighter, Human, Soldier and a small armor catalog.
    // A default request (see request()) is valid against it, so each test changes one thing.
    private ClassDef fighter;
    private SpeciesDef human;
    private BackgroundDef soldier;
    private ArmorDef chainMail;
    private ArmorDef shield;

    @BeforeEach
    void stubDefaultRulesData() {
        fighter = mock(ClassDef.class);
        lenient().when(fighter.getId()).thenReturn("fighter");
        lenient().when(fighter.getName()).thenReturn("Fighter");
        lenient().when(fighter.getHitDie()).thenReturn(10);
        lenient().when(fighter.getSavingThrows()).thenReturn(Set.of(Ability.STR, Ability.CON));
        lenient().when(fighter.getSkillChoiceCount()).thenReturn(2);
        lenient().when(fighter.getSkillOptions())
                .thenReturn(Set.of(Skill.ACROBATICS, Skill.ATHLETICS, Skill.PERCEPTION));
        lenient().when(fighter.getSpellCasterType()).thenReturn(SpellCasterType.NONE);

        human = mock(SpeciesDef.class);
        lenient().when(human.getName()).thenReturn("Human");

        soldier = mock(BackgroundDef.class);
        lenient().when(soldier.getId()).thenReturn("soldier");
        lenient().when(soldier.getName()).thenReturn("Soldier");
        lenient().when(soldier.getSkills()).thenReturn(Set.of(Skill.ATHLETICS, Skill.INTIMIDATION));
        lenient().when(soldier.getAbilityOptions()).thenReturn(Set.of(Ability.STR, Ability.DEX, Ability.CON));
        lenient().when(soldier.getTool()).thenReturn(Tool.CALLIGRAPHERS_SUPPLIES);   // a fixed tool, so no pick is needed

        chainMail = mock(ArmorDef.class);
        lenient().when(chainMail.getCategory()).thenReturn(ArmorCategory.HEAVY);
        shield = mock(ArmorDef.class);
        lenient().when(shield.getCategory()).thenReturn(ArmorCategory.SHIELD);

        lenient().when(classDefRepository.findById("fighter")).thenReturn(Optional.of(fighter));
        lenient().when(speciesDefRepository.findById("human")).thenReturn(Optional.of(human));
        lenient().when(backgroundDefRepository.findById("soldier")).thenReturn(Optional.of(soldier));
        lenient().when(armorDefRepository.findById("chain-mail")).thenReturn(Optional.of(chainMail));
        lenient().when(armorDefRepository.findById("shield")).thenReturn(Optional.of(shield));

        // like the database, give the saved character and its weapon rows ids
        lenient().when(playerCharacterRepository.save(any(PlayerCharacter.class))).thenAnswer(inv -> {
            PlayerCharacter pc = inv.getArgument(0);
            ReflectionTestUtils.setField(pc, "id", 1L);
            long rowId = 1;
            for (CarriedWeapon row : pc.getCarriedWeapons()) {
                ReflectionTestUtils.setField(row, "id", rowId++);
            }
            when(playerCharacterRepository.findById(1L)).thenReturn(Optional.of(pc));
            return pc;
        });
    }



    // Creating a character

    @Test
    void buildsTheCharacterFromTheRequestAndTheRules() {
        lenient().when(fighter.getArmorTraining()).thenReturn(Set.of(ArmorCategory.LIGHT, ArmorCategory.SHIELD));

        CharacterSheetResponse sheet = service.createCharacter(request().armor("chain-mail", "shield").build());

        ArgumentCaptor<PlayerCharacter> captor = ArgumentCaptor.forClass(PlayerCharacter.class);
        verify(playerCharacterRepository).save(captor.capture());
        PlayerCharacter saved = captor.getValue();

        assertThat(saved.getName()).isEqualTo("Test");
        assertThat(saved.getLevel()).isEqualTo(5);
        assertThat(saved.getCharacterClass()).isSameAs(fighter);
        assertThat(saved.getSpecies()).isSameAs(human);
        assertThat(saved.getBackground()).isSameAs(soldier);
        assertThat(saved.getArmor()).isSameAs(chainMail);
        assertThat(saved.getShield()).isSameAs(shield);

        assertThat(saved.getAbilityScoreModifiers())
                .extracting(AbilityScoreModifier::getAbility, AbilityScoreModifier::getAmount,
                        AbilityScoreModifier::getSource)
                .containsExactlyInAnyOrder(
                        tuple(Ability.STR, 2, "BACKGROUND:soldier"),
                        tuple(Ability.CON, 1, "BACKGROUND:soldier"));

        assertThat(saved.getSkillProficiencyGrants())
                .extracting(SkillProficiencyGrant::getSkill, SkillProficiencyGrant::getProficiencyLevel,
                        SkillProficiencyGrant::getSource)
                .containsExactlyInAnyOrder(
                        tuple(Skill.ATHLETICS, ProficiencyLevel.PROFICIENT, "BACKGROUND:soldier"),
                        tuple(Skill.INTIMIDATION, ProficiencyLevel.PROFICIENT, "BACKGROUND:soldier"),
                        tuple(Skill.ACROBATICS, ProficiencyLevel.PROFICIENT, "CLASS:fighter"),
                        tuple(Skill.PERCEPTION, ProficiencyLevel.PROFICIENT, "CLASS:fighter"));

        assertThat(saved.getArmorTrainingGrants())
                .extracting(ArmorTrainingGrant::getArmorCategory, ArmorTrainingGrant::getSource)
                .containsExactlyInAnyOrder(
                        tuple(ArmorCategory.LIGHT, "CLASS:fighter"),
                        tuple(ArmorCategory.SHIELD, "CLASS:fighter"));

        assertThat(saved.getCarriedWeapons()).isEmpty();

        assertThat(sheet.id()).isEqualTo(1L);
        assertThat(sheet.name()).isEqualTo("Test");
    }

    @Test
    void createsToolGrantsFromClassAndBackgroundKeepingDuplicates() {
        lenient().when(soldier.getTool()).thenReturn(Tool.THIEVES_TOOLS);
        lenient().when(fighter.getFixedToolProficiencies()).thenReturn(Set.of(Tool.THIEVES_TOOLS));
        configureClassToolChoice(Set.of(ToolCategory.GAMING_SET), 1);

        PlayerCharacter saved = savedBy(request().classTools(Set.of(Tool.DICE)).build());

        assertThat(saved.getToolProficiencyGrants())
                .extracting(ToolProficiencyGrant::getTool, ToolProficiencyGrant::getSource)
                .containsExactlyInAnyOrder(
                        tuple(Tool.THIEVES_TOOLS, "BACKGROUND:soldier"),
                        tuple(Tool.THIEVES_TOOLS, "CLASS:fighter"),
                        tuple(Tool.DICE, "CLASS:fighter"));
    }

    @Test
    void backgroundToolChoiceBecomesAGrant() {
        lenient().when(soldier.getTool()).thenReturn(null);
        lenient().when(soldier.getToolCategory()).thenReturn(ToolCategory.GAMING_SET);

        PlayerCharacter saved = savedBy(request().backgroundTool(Tool.DICE).build());

        assertThat(saved.getToolProficiencyGrants())
                .extracting(ToolProficiencyGrant::getTool, ToolProficiencyGrant::getSource)
                .containsExactly(tuple(Tool.DICE, "BACKGROUND:soldier"));
    }

    @Test
    void createsCarriedWeaponRowsInRequestOrderKeepingDuplicates() {
        WeaponDef dagger = weaponDef("dagger", "Dagger", WeaponCategory.SIMPLE);
        WeaponDef longsword = weaponDef("longsword", "Longsword", WeaponCategory.MARTIAL);
        when(weaponDefRepository.findAllById(any())).thenReturn(List.of(dagger, longsword));

        PlayerCharacter saved = savedBy(request().weapons(List.of("longsword", "dagger", "dagger")).build());

        assertThat(saved.getCarriedWeapons())
                .extracting(cw -> cw.getWeapon().getId())
                .containsExactly("longsword", "dagger", "dagger");
    }

    @ParameterizedTest
    @CsvSource({
            "nope,    human, soldier",
            "fighter, nope,  soldier",
            "fighter, human, nope"
    })
    void rejectsUnknownClassSpeciesOrBackground(String classId, String speciesId, String backgroundId) {
        assertThatThrownBy(() -> service.createCharacter(request().ids(classId, speciesId, backgroundId).build()))
                .isInstanceOf(InvalidCharacterException.class)
                .hasMessageContaining("nope");
    }

    @ParameterizedTest
    @CsvSource({
            "banana,     ,           banana",
            "shield,     ,           shield as armor",
            "           , chain-mail, armor as a shield"
    })
    void rejectsUnknownArmorOrArmorInTheWrongSlot(String armorId, String shieldId, String fragment) {
        assertThatThrownBy(() -> service.createCharacter(request().armor(armorId, shieldId).build()))
                .isInstanceOf(InvalidCharacterException.class)
                .hasMessageContaining(fragment);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("backgroundBonusCases")
    void rejectsBackgroundBonusesThatBreakTheRules(String description, Map<Ability, Integer> bonuses,
                                                   String fragment) {
        assertThatThrownBy(() -> service.createCharacter(request().bonuses(bonuses).build()))
                .isInstanceOf(InvalidCharacterException.class)
                .hasMessageContaining(fragment);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("classSkillCases")
    void rejectsClassSkillChoicesThatBreakTheRules(String description, Set<Skill> picks, String fragment) {
        assertThatThrownBy(() -> service.createCharacter(request().classSkills(picks).build()))
                .isInstanceOf(InvalidCharacterException.class)
                .hasMessageContaining(fragment);
    }

    @ParameterizedTest
    @CsvSource({
            "THIEVES_TOOLS,  ,           CALLIGRAPHERS_SUPPLIES, fixed tool",
            "             ,  GAMING_SET, ,                       requires you to select",
            "             ,  GAMING_SET, THIEVES_TOOLS,          GAMING_SET"
    })
    void rejectsBackgroundToolThatBreaksTheBackgroundsRule(Tool fixedTool, ToolCategory category,
                                                           Tool requestedTool, String fragment) {
        lenient().when(soldier.getTool()).thenReturn(fixedTool);
        lenient().when(soldier.getToolCategory()).thenReturn(category);

        assertThatThrownBy(() -> service.createCharacter(request().backgroundTool(requestedTool).build()))
                .isInstanceOf(InvalidCharacterException.class)
                .hasMessageContaining(fragment);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("classToolCountCases")
    void rejectsTheWrongNumberOfClassTools(String description, Set<ToolCategory> categories, int choiceCount,
                                           Set<Tool> picks, int expectedRequired, int expectedProvided) {
        configureClassToolChoice(categories, choiceCount);

        assertThatThrownBy(() -> service.createCharacter(request().classTools(picks).build()))
                .isInstanceOf(InvalidCharacterException.class)
                .hasMessageContaining("requires " + expectedRequired)
                .hasMessageContaining(expectedProvided + " were provided");
    }

    @Test
    void rejectsClassToolFromDisallowedCategory() {
        configureClassToolChoice(Set.of(ToolCategory.GAMING_SET), 1);

        assertThatThrownBy(() -> service.createCharacter(request().classTools(Set.of(Tool.THIEVES_TOOLS)).build()))
                .isInstanceOf(InvalidCharacterException.class)
                .hasMessageContaining("THIEVES_TOOLS")
                .hasMessageContaining("GAMING_SET");
    }

    @Test
    void rejectsUnknownWeaponId() {
        WeaponDef longsword = weaponDef("longsword", "Longsword", WeaponCategory.MARTIAL);
        when(weaponDefRepository.findAllById(any())).thenReturn(List.of(longsword));

        assertThatThrownBy(() -> service.createCharacter(request().weapons(List.of("longsword", "banana")).build()))
                .isInstanceOf(InvalidCharacterException.class)
                .hasMessageContaining("banana");
    }

    // Retrieving the character sheet

    @Test
    void throwsWhenCharacterDoesNotExist() {
        when(playerCharacterRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getCharacterSheet(99L)).isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void sheetShowsNamesStatsAndEveryGrantTheCharacterHas() {
        PlayerCharacter pc = testCharacters.baseCharacter();
        pc.addToolProficiencyGrant(Tool.THIEVES_TOOLS, "CLASS:rogue");
        pc.addToolProficiencyGrant(Tool.CALLIGRAPHERS_SUPPLIES, "BACKGROUND:acolyte");
        pc.addArmorTrainingGrant(ArmorCategory.LIGHT, "CLASS:rogue");
        pc.addArmorTrainingGrant(ArmorCategory.SHIELD, "FEAT:test");
        when(playerCharacterRepository.findById(1L)).thenReturn(Optional.of(pc));
        when(pc.getCharacterClass().getSpellCasterType()).thenReturn(SpellCasterType.NONE);

        CharacterSheetResponse sheet = service.getCharacterSheet(1L);

        assertThat(sheet.className()).isEqualTo("Fighter");
        assertThat(sheet.speciesName()).isEqualTo("Human");
        assertThat(sheet.calculatedStats().proficiencyBonus()).isEqualTo(3);
        assertThat(sheet.toolProficiencies())
                .containsExactlyInAnyOrder(Tool.THIEVES_TOOLS, Tool.CALLIGRAPHERS_SUPPLIES);
        assertThat(sheet.armorTraining())
                .containsExactlyInAnyOrder(ArmorCategory.LIGHT, ArmorCategory.SHIELD);
    }

    @Test
    void sheetListsCarriedWeaponsSortedByNameWithTheirOwnModifiers() {
        PlayerCharacter pc = testCharacters.baseCharacter();
        WeaponTrainingRule simpleTraining = mock(WeaponTrainingRule.class);
        lenient().when(simpleTraining.getCategory()).thenReturn(WeaponCategory.SIMPLE);
        lenient().when(pc.getCharacterClass().getWeaponTraining()).thenReturn(Set.of(simpleTraining));
        lenient().when(pc.getCharacterClass().getSpellCasterType()).thenReturn(SpellCasterType.NONE);

        WeaponDef dagger = weaponDef("dagger", "Dagger", WeaponCategory.SIMPLE);
        WeaponDef longsword = weaponDef("longsword", "Longsword", WeaponCategory.MARTIAL);
        pc.addCarriedWeapon(longsword);
        pc.addCarriedWeapon(dagger);
        pc.addCarriedWeapon(dagger);
        ReflectionTestUtils.setField(pc.getCarriedWeapons().get(0), "id", 5L);
        ReflectionTestUtils.setField(pc.getCarriedWeapons().get(1), "id", 3L);
        ReflectionTestUtils.setField(pc.getCarriedWeapons().get(2), "id", 2L);
        when(playerCharacterRepository.findById(1L)).thenReturn(Optional.of(pc));

        CharacterSheetResponse sheet = service.getCharacterSheet(1L);

        assertThat(sheet.weaponTraining()).containsExactly(new WeaponTrainingRuleFacts(WeaponCategory.SIMPLE, null));

        assertThat(sheet.carriedWeapons())
                .extracting(CarriedWeaponResponse::name, CarriedWeaponResponse::id,
                        CarriedWeaponResponse::hitModifier, CarriedWeaponResponse::damageModifier)
                .containsExactly(
                        tuple("Dagger", 2L, 5, 2),
                        tuple("Dagger", 3L, 5, 2),
                        tuple("Longsword", 5L, 2, 2));

        CarriedWeaponResponse first = sheet.carriedWeapons().getFirst();
        assertThat(first.damage()).isEqualTo("1d6");
        assertThat(first.damageType()).isEqualTo(DamageType.SLASHING);
        assertThat(first.range()).isEqualTo("20/60");
        assertThat(first.versatileDamage()).isEqualTo("1d8");
        assertThat(first.properties()).containsExactlyInAnyOrder(WeaponProperty.FINESSE, WeaponProperty.LIGHT);
        assertThat(first.mastery()).isEqualTo(WeaponMastery.NICK);
    }

    // Deleting a character

    @Test
    void deleteThrowsWhenCharacterMissing() {
        when(playerCharacterRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.deleteCharacter(99L))
                .isInstanceOf(EntityNotFoundException.class);
        verify(playerCharacterRepository, never()).deleteById(any());
    }

    // Test helpers, mock builders & data sources

    private static RequestBuilder request() {
        return new RequestBuilder();
    }

    private static class RequestBuilder {
        private String classId = "fighter";
        private String speciesId = "human";
        private String backgroundId = "soldier";
        private Map<Ability, Integer> bonuses = Map.of(Ability.STR, 2, Ability.CON, 1);
        private String armorId;
        private String shieldId;
        private Set<Skill> classSkills = Set.of(Skill.ACROBATICS, Skill.PERCEPTION);
        private Tool backgroundTool;
        private Set<Tool> classTools;
        private List<String> carriedWeaponIds;
        private Set<String> cantrips;
        private Set<String> spells;

        RequestBuilder ids(String classId, String speciesId, String backgroundId) {
            this.classId = classId;
            this.speciesId = speciesId;
            this.backgroundId = backgroundId;
            return this;
        }

        RequestBuilder bonuses(Map<Ability, Integer> bonuses) {
            this.bonuses = bonuses;
            return this;
        }

        RequestBuilder armor(String armorId, String shieldId) {
            this.armorId = armorId;
            this.shieldId = shieldId;
            return this;
        }

        RequestBuilder classSkills(Set<Skill> classSkills) {
            this.classSkills = classSkills;
            return this;
        }

        RequestBuilder backgroundTool(Tool backgroundTool) {
            this.backgroundTool = backgroundTool;
            return this;
        }

        RequestBuilder classTools(Set<Tool> classTools) {
            this.classTools = classTools;
            return this;
        }

        RequestBuilder weapons(List<String> carriedWeaponIds) {
            this.carriedWeaponIds = carriedWeaponIds;
            return this;
        }

        RequestBuilder cantrips(Set<String> cantrips) {
            this.cantrips = cantrips;
            return this;
        }

        RequestBuilder spells(Set<String> spells) {
            this.spells = spells;
            return this;
        }

        CreateCharacterRequest build() {
            return new CreateCharacterRequest(
                    "Test", 5,
                    new AbilityScoresRequest(15, 14, 13, 12, 10, 8),
                    classId, speciesId, backgroundId,
                    bonuses, armorId, shieldId,
                    classSkills, backgroundTool, classTools, carriedWeaponIds, cantrips, spells);
        }
    }

    private PlayerCharacter savedBy(CreateCharacterRequest request) {
        service.createCharacter(request);
        ArgumentCaptor<PlayerCharacter> captor = ArgumentCaptor.forClass(PlayerCharacter.class);
        verify(playerCharacterRepository).save(captor.capture());
        return captor.getValue();
    }

    private void configureClassToolChoice(Set<ToolCategory> categories, int count) {
        lenient().when(fighter.getToolChoiceCategories()).thenReturn(categories);
        lenient().when(fighter.getToolChoiceCount()).thenReturn(count);
    }

    private WeaponDef weaponDef(String id, String name, WeaponCategory category) {
        WeaponDef w = mock(WeaponDef.class);
        lenient().when(w.getId()).thenReturn(id);
        lenient().when(w.getName()).thenReturn(name);
        lenient().when(w.getWeaponCategory()).thenReturn(category);
        lenient().when(w.getMeleeOrRanged()).thenReturn(MeleeOrRanged.MELEE);
        lenient().when(w.getDamageDice()).thenReturn("1d6");
        lenient().when(w.getDamageType()).thenReturn(DamageType.SLASHING);
        lenient().when(w.getWeaponRange()).thenReturn("20/60");
        lenient().when(w.getVersatileDamageDice()).thenReturn("1d8");
        lenient().when(w.getWeaponProperties()).thenReturn(Set.of(WeaponProperty.FINESSE, WeaponProperty.LIGHT));
        lenient().when(w.getWeaponMastery()).thenReturn(WeaponMastery.NICK);
        return w;
    }

    private static Stream<Arguments> backgroundBonusCases() {
        return Stream.of(
                Arguments.of("an ability the background does not offer",
                        Map.of(Ability.INT, 2, Ability.STR, 1), "is not a part of the provided background"),
                Arguments.of("bonuses totalling more than three",
                        Map.of(Ability.STR, 2, Ability.DEX, 2), "not correct: 4"),
                Arguments.of("bonuses totalling less than three",
                        Map.of(Ability.STR, 1, Ability.DEX, 1), "not correct: 2")
        );
    }

    private static Stream<Arguments> classSkillCases() {
        return Stream.of(
                Arguments.of("too few skills",
                        Set.of(Skill.ACROBATICS), "number of skills you can select: 2"),
                Arguments.of("too many skills",
                        Set.of(Skill.ACROBATICS, Skill.ATHLETICS, Skill.PERCEPTION), "number of skills you can select: 2"),
                Arguments.of("a skill outside the class options",
                        Set.of(Skill.ARCANA, Skill.ACROBATICS), "is not available in skill options"),
                Arguments.of("a skill the background already grants",
                        Set.of(Skill.ATHLETICS, Skill.ACROBATICS), "is already provided by background")
        );
    }

    private static Stream<Arguments> classToolCountCases() {
        return Stream.of(
                Arguments.of("class allows no choices but one is sent",
                        Set.of(), 0, Set.of(Tool.DICE), 0, 1),
                Arguments.of("class requires a choice and none is sent",
                        Set.of(ToolCategory.GAMING_SET), 1, Set.of(), 1, 0),
                Arguments.of("too few picks",
                        Set.of(ToolCategory.GAMING_SET), 2, Set.of(Tool.DICE), 2, 1),
                Arguments.of("too many picks",
                        Set.of(ToolCategory.GAMING_SET), 1, Set.of(Tool.DICE, Tool.THIEVES_TOOLS), 1, 2)
        );
    }
}