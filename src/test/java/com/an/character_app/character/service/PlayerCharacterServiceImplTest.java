package com.an.character_app.character.service;

import com.an.character_app.calc.CalculatedStats;
import com.an.character_app.character.TestCharacters;
import com.an.character_app.character.dto.AbilityScoresRequest;
import com.an.character_app.character.dto.CarriedWeaponResponse;
import com.an.character_app.character.dto.CharacterSheetResponse;
import com.an.character_app.character.dto.CreateCharacterRequest;
import com.an.character_app.character.model.*;
import com.an.character_app.character.repository.PlayerCharacterRepository;
import com.an.character_app.exception.InvalidCharacterException;
import com.an.character_app.character.mapper.AbilityScoresMapper;
import com.an.character_app.rules.model.*;
import com.an.character_app.rules.repository.*;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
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
    @Spy
    AbilityScoresMapper abilityScoresMapper = Mappers.getMapper(AbilityScoresMapper.class);
    @InjectMocks
    PlayerCharacterServiceImpl service;

    TestCharacters testCharacters = new TestCharacters();

    private CreateCharacterRequest request(String classId, String speciesId, String backgroundId) {
        return new CreateCharacterRequest(
                "Test", 1,
                new AbilityScoresRequest(15, 14, 13, 12, 10, 8),
                classId, speciesId, backgroundId,
                Map.of(Ability.STR, 2, Ability.CON, 1),
                null, null, null, null, null, null);
    }

    private void stubValidClassSpeciesBackground() {
        when(classDefRepository.findById("fighter"))
                .thenReturn(Optional.of(mock(ClassDef.class)));
        when(speciesDefRepository.findById("human"))
                .thenReturn(Optional.of(mock(SpeciesDef.class)));
        when(backgroundDefRepository.findById("soldier"))
                .thenReturn(Optional.of(mock(BackgroundDef.class)));
    }

    private CreateCharacterRequest requestWithArmor(String armorId, String shieldId) {
        return new CreateCharacterRequest(
                "Test", 1,
                new AbilityScoresRequest(15, 14, 13, 12, 10, 8),
                "fighter", "human", "soldier",
                Map.of(Ability.STR, 2, Ability.CON, 1),
                armorId, shieldId, null, null, null, null);
    }

    private void stubLookupsWithBackgroundOptions(Ability... options) {
        BackgroundDef background = mock(BackgroundDef.class);
        when(background.getAbilityOptions()).thenReturn(Set.of(options));
        when(classDefRepository.findById("fighter")).thenReturn(Optional.of(mock(ClassDef.class)));
        when(speciesDefRepository.findById("human")).thenReturn(Optional.of(mock(SpeciesDef.class)));
        when(backgroundDefRepository.findById("soldier")).thenReturn(Optional.of(background));
    }

    private void stubLookupsWithClassSkillOptions(int numOfSkills, Skill... options) {
        ClassDef dndClass = mock(ClassDef.class);

        BackgroundDef soldier = mock(BackgroundDef.class);
        when(soldier.getAbilityOptions()).thenReturn(Set.of(Ability.STR, Ability.DEX, Ability.CON));
        lenient().when(soldier.getSkills()).thenReturn(Set.of(Skill.ATHLETICS, Skill.INTIMIDATION));

        lenient().when(dndClass.getSkillOptions()).thenReturn(Set.of(options));
        when(dndClass.getSkillChoiceCount()).thenReturn(numOfSkills);
        when(backgroundDefRepository.findById("soldier")).thenReturn(Optional.of(soldier));
        when(speciesDefRepository.findById("human")).thenReturn(Optional.of(mock(SpeciesDef.class)));
        when(classDefRepository.findById("fighter")).thenReturn(Optional.of(dndClass));
    }

    private CreateCharacterRequest requestWithClassSkills(Set<Skill> classSKills) {
        return new CreateCharacterRequest(
                "Test", 1,
                new AbilityScoresRequest(15, 14, 13, 12, 10, 8),
                "fighter", "human", "soldier",
                Map.of(Ability.STR, 2, Ability.CON, 1),
                null, null, classSKills, null, null, null);
    }

    private CreateCharacterRequest requestWithBonuses(Map<Ability, Integer> bonuses) {
        return new CreateCharacterRequest(
                "Test", 1,
                new AbilityScoresRequest(15, 14, 13, 12, 10, 8),
                "fighter", "human", "soldier",
                bonuses, null, null, null, null, null, null);
    }

    private void stubSavePersistsWithId(Long id) {
        when(playerCharacterRepository.save(any(PlayerCharacter.class))).thenAnswer(inv -> {
            PlayerCharacter pc = inv.getArgument(0);
            ReflectionTestUtils.setField(pc, "id", id);
            when(playerCharacterRepository.findById(id)).thenReturn(Optional.of(pc));
            return pc;
        });
    }

    @Test
    void returnsSheetWithCalculatedStats() {
        PlayerCharacter pc = testCharacters.baseCharacter();
        when(playerCharacterRepository.findById(1L)).thenReturn(Optional.of(pc));

        CharacterSheetResponse sheet = service.getCharacterSheet(1L);

        assertThat(sheet.className()).isEqualTo("Fighter");
        assertThat(sheet.speciesName()).isEqualTo("Human");
        assertThat(sheet.calculatedStats().proficiencyBonus()).isEqualTo(3);
    }

    @Test
    void throwsWhenCharacterDoesNotExist() {
        when(playerCharacterRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getCharacterSheet(99L)).isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void rejectsUnknownClass() {
        when(classDefRepository.findById("nope")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createCharacter(request("nope", "human", "soldier")))
                .isInstanceOf(InvalidCharacterException.class)
                .hasMessageContaining("nope");
    }

    @Test
    void rejectsUnknownSpecies() {
        when(classDefRepository.findById("fighter")).thenReturn(Optional.of(mock(ClassDef.class)));
        when(speciesDefRepository.findById("nope")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createCharacter(request("fighter", "nope", "soldier")))
                .isInstanceOf(InvalidCharacterException.class)
                .hasMessageContaining("nope");
    }

    @Test
    void rejectsUnknownBackground() {
        when(classDefRepository.findById("fighter")).thenReturn(Optional.of(mock(ClassDef.class)));
        when(speciesDefRepository.findById("human")).thenReturn(Optional.of(mock(SpeciesDef.class)));
        when(backgroundDefRepository.findById("nope")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createCharacter(request("fighter", "human", "nope")))
                .isInstanceOf(InvalidCharacterException.class)
                .hasMessageContaining("nope");
    }

    @Test
    void rejectUnknownArmorId() {
        stubValidClassSpeciesBackground();
        when(armorDefRepository.findById("banana")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createCharacter(requestWithArmor("banana", null)))
                .isInstanceOf(InvalidCharacterException.class)
                .hasMessageContaining("banana");
    }

    @Test
    void rejectShieldInArmorSlot() {
        stubValidClassSpeciesBackground();
        ArmorDef shield = mock(ArmorDef.class);
        when(shield.getCategory()).thenReturn(ArmorCategory.SHIELD);
        when(armorDefRepository.findById("shield")).thenReturn(Optional.of(shield));

        assertThatThrownBy(() -> service.createCharacter(requestWithArmor("shield", null)))
                .isInstanceOf(InvalidCharacterException.class)
                .hasMessageContaining("shield as armor");

    }

    @Test
    void rejectArmorInShieldSlot() {
        stubValidClassSpeciesBackground();
        ArmorDef armor = mock(ArmorDef.class);
        when(armor.getCategory()).thenReturn(ArmorCategory.MEDIUM);
        when(armorDefRepository.findById("studded")).thenReturn(Optional.of(armor));

        assertThatThrownBy(() -> service.createCharacter(requestWithArmor(null, "studded")))
                .isInstanceOf(InvalidCharacterException.class)
                .hasMessageContaining("armor as a shield");
    }

    @Test
    void rejectsAbilityNotOfferedByBackground() {
        stubLookupsWithBackgroundOptions(Ability.STR, Ability.DEX, Ability.CON);

        assertThatThrownBy(() -> service.createCharacter(
                requestWithBonuses(Map.of(Ability.INT, 2, Ability.STR, 1))))
                .isInstanceOf(InvalidCharacterException.class)
                .hasMessageContaining("INT");
    }

    @Test
    void rejectsBonusesThatTotalMoreThanThree() {
        stubLookupsWithBackgroundOptions(Ability.STR, Ability.DEX, Ability.CON);

        assertThatThrownBy(() -> service.createCharacter(
                requestWithBonuses(Map.of(Ability.STR, 2, Ability.DEX, 2))))
                .isInstanceOf(InvalidCharacterException.class)
                .hasMessageContaining("4");
    }

    @Test
    void rejectsBonusesThatTotalLessThanThree() {
        stubLookupsWithBackgroundOptions(Ability.STR, Ability.DEX, Ability.CON);

        assertThatThrownBy(() -> service.createCharacter(
                requestWithBonuses(Map.of(Ability.STR, 1, Ability.DEX, 1))))
                .isInstanceOf(InvalidCharacterException.class)
                .hasMessageContaining("2");
    }

    @Test
    void createsCharacterWithBackgroundBonusesAndClassSkills() {
        ClassDef fighter = mock(ClassDef.class);
        when(fighter.getId()).thenReturn("fighter");
        when(fighter.getName()).thenReturn("Fighter");
        when(fighter.getHitDie()).thenReturn(10);
        when(fighter.getSavingThrows()).thenReturn(Set.of(Ability.STR, Ability.CON));
        when(fighter.getSkillOptions()).thenReturn(Set.of(Skill.ATHLETICS, Skill.ACROBATICS, Skill.ANIMAL_HANDLING));
        when(fighter.getSkillChoiceCount()).thenReturn(2);

        SpeciesDef human = mock(SpeciesDef.class);
        when(human.getName()).thenReturn("Human");

        BackgroundDef soldier = mock(BackgroundDef.class);
        when(soldier.getId()).thenReturn("soldier");
        when(soldier.getName()).thenReturn("Soldier");
        when(soldier.getSkills()).thenReturn(Set.of(Skill.ATHLETICS));
        when(soldier.getAbilityOptions()).thenReturn(Set.of(Ability.STR, Ability.DEX, Ability.CON));
        when(soldier.getToolCategory()).thenReturn(ToolCategory.GAMING_SET);

        when(classDefRepository.findById("fighter")).thenReturn(Optional.of(fighter));
        when(speciesDefRepository.findById("human")).thenReturn(Optional.of(human));
        when(backgroundDefRepository.findById("soldier")).thenReturn(Optional.of(soldier));
        stubSavePersistsWithId(1L);

        CreateCharacterRequest request = new CreateCharacterRequest(
                "Test", 5,
                new AbilityScoresRequest(15, 14, 13, 12, 10, 8),
                "fighter", "human", "soldier",
                Map.of(Ability.STR, 2, Ability.CON, 1),
                null, null, Set.of(Skill.ANIMAL_HANDLING, Skill.ACROBATICS), Tool.DICE, null, null);

        CharacterSheetResponse sheet = service.createCharacter(request);

        ArgumentCaptor<PlayerCharacter> captor = ArgumentCaptor.forClass(PlayerCharacter.class);
        verify(playerCharacterRepository).save(captor.capture());
        PlayerCharacter saved = captor.getValue();

        assertThat(saved.getAbilityScoreModifiers())
                .extracting(AbilityScoreModifier::getAbility, AbilityScoreModifier::getAmount,
                        AbilityScoreModifier::getSource)
                .containsExactlyInAnyOrder(
                        tuple(Ability.STR, 2, "BACKGROUND:soldier"),
                        tuple(Ability.CON, 1, "BACKGROUND:soldier"));
        assertThat(saved.getSkillProficiencyGrants())
                .extracting(SkillProficiencyGrant::getSkill, SkillProficiencyGrant::getSource)
                .containsExactlyInAnyOrder(tuple(Skill.ANIMAL_HANDLING, "CLASS:fighter"), tuple(Skill.ACROBATICS, "CLASS:fighter"), tuple(Skill.ATHLETICS, "BACKGROUND:soldier"));

        assertThat(sheet.name()).isEqualTo("Test");
        assertThat(sheet.className()).isEqualTo("Fighter");
        assertThat(sheet.calculatedStats().abilities().get(Ability.STR).total()).isEqualTo(17);
        assertThat(sheet.calculatedStats().skills().get(Skill.ATHLETICS)).isEqualTo(6);
        assertThat(sheet.calculatedStats().skills().get(Skill.ACROBATICS)).isEqualTo(5);
    }

    @ParameterizedTest(name = "allowed={0}, selected={1}")
    @CsvSource({
            "2, 1",
            "2, 3"
    })
    void rejectsInvalidNumberOfClassSkills(int skillChoiceCount, int selected) {
        List<Skill> availableOptions = List.of(Skill.ACROBATICS, Skill.ATHLETICS, Skill.ANIMAL_HANDLING);
        stubLookupsWithClassSkillOptions(skillChoiceCount, availableOptions.toArray(Skill[]::new));

        Set<Skill> chosenSkills = Set.copyOf(availableOptions.subList(0, selected));

        assertThatThrownBy(() -> service.createCharacter(requestWithClassSkills(chosenSkills)))
                .isInstanceOf(InvalidCharacterException.class)
                .hasMessageContaining("number of skills you can select: " + skillChoiceCount);
    }

    @Test
    void rejectsInvalidClassSkill() {
        stubLookupsWithClassSkillOptions(2, Skill.ACROBATICS, Skill.ATHLETICS, Skill.ANIMAL_HANDLING);

        assertThatThrownBy(() -> service.createCharacter(requestWithClassSkills(Set.of(Skill.ARCANA, Skill.ACROBATICS))))
                .isInstanceOf(InvalidCharacterException.class)
                .hasMessageContaining("ARCANA");
    }

    @Test
    void rejectsOverlappingClassBackgroundSkills() {
        stubLookupsWithClassSkillOptions(2, Skill.ATHLETICS, Skill.PERCEPTION, Skill.ACROBATICS);
        assertThatThrownBy(() -> service.createCharacter(requestWithClassSkills(Set.of(Skill.ATHLETICS, Skill.ACROBATICS))))
                .isInstanceOf(InvalidCharacterException.class)
                .hasMessageContaining("ATHLETICS");
    }

    @Test
    void deleteThrowsWhenCharacterMissing() {
        when(playerCharacterRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.deleteCharacter(99L))
                .isInstanceOf(EntityNotFoundException.class);
        verify(playerCharacterRepository, never()).deleteById(any());
    }

    @Test
    void deleteRemovesExistingCharacter() {
        when(playerCharacterRepository.existsById(1L)).thenReturn(true);

        service.deleteCharacter(1L);

        verify(playerCharacterRepository).deleteById(1L);
    }

    @Test
    void createsGrantsForBackgroundSkillsAndClassSkills() {
        ClassDef fighter = mock(ClassDef.class);
        when(fighter.getId()).thenReturn("fighter");
        when(fighter.getName()).thenReturn("Fighter");
        when(fighter.getHitDie()).thenReturn(10);
        when(fighter.getSavingThrows()).thenReturn(Set.of(Ability.STR, Ability.CON));
        when(fighter.getSkillChoiceCount()).thenReturn(2);
        when(fighter.getSkillOptions()).thenReturn(
                Set.of(Skill.ACROBATICS, Skill.ATHLETICS, Skill.PERCEPTION));

        SpeciesDef human = mock(SpeciesDef.class);
        when(human.getName()).thenReturn("Human");

        BackgroundDef soldier = mock(BackgroundDef.class);
        when(soldier.getId()).thenReturn("soldier");
        when(soldier.getName()).thenReturn("Soldier");
        when(soldier.getSkills()).thenReturn(Set.of(Skill.ATHLETICS, Skill.INTIMIDATION));
        when(soldier.getAbilityOptions()).thenReturn(Set.of(Ability.STR, Ability.DEX, Ability.CON));
        when(soldier.getToolCategory()).thenReturn(ToolCategory.GAMING_SET);

        when(classDefRepository.findById("fighter")).thenReturn(Optional.of(fighter));
        when(speciesDefRepository.findById("human")).thenReturn(Optional.of(human));
        when(backgroundDefRepository.findById("soldier")).thenReturn(Optional.of(soldier));
        stubSavePersistsWithId(1L);

        CreateCharacterRequest request = new CreateCharacterRequest(
                "Test", 5,
                new AbilityScoresRequest(15, 14, 13, 12, 10, 8),
                "fighter", "human", "soldier",
                Map.of(Ability.STR, 2, Ability.CON, 1),
                null, null,
                Set.of(Skill.PERCEPTION, Skill.ACROBATICS), Tool.DICE, null, null);

        service.createCharacter(request);

        ArgumentCaptor<PlayerCharacter> captor = ArgumentCaptor.forClass(PlayerCharacter.class);
        verify(playerCharacterRepository).save(captor.capture());

        assertThat(captor.getValue().getSkillProficiencyGrants())
                .extracting(SkillProficiencyGrant::getSkill,
                        SkillProficiencyGrant::getProficiencyLevel,
                        SkillProficiencyGrant::getSource)
                .containsExactlyInAnyOrder(
                        tuple(Skill.ATHLETICS, ProficiencyLevel.PROFICIENT, "BACKGROUND:soldier"),
                        tuple(Skill.INTIMIDATION, ProficiencyLevel.PROFICIENT, "BACKGROUND:soldier"),
                        tuple(Skill.PERCEPTION, ProficiencyLevel.PROFICIENT, "CLASS:fighter"),
                        tuple(Skill.ACROBATICS, ProficiencyLevel.PROFICIENT, "CLASS:fighter"));
    }

    private void stubLookupsWithBackgroundTool(Tool fixedTool, ToolCategory toolCategory) {
        ClassDef fighter = mock(ClassDef.class);
        lenient().when(fighter.getId()).thenReturn("fighter");
        lenient().when(fighter.getName()).thenReturn("Fighter");
        lenient().when(fighter.getHitDie()).thenReturn(10);
        lenient().when(fighter.getSavingThrows()).thenReturn(Set.of(Ability.STR, Ability.CON));
        lenient().when(fighter.getSkillChoiceCount()).thenReturn(2);
        lenient().when(fighter.getSkillOptions())
                .thenReturn(Set.of(Skill.ACROBATICS, Skill.ATHLETICS, Skill.PERCEPTION));

        SpeciesDef human = mock(SpeciesDef.class);
        lenient().when(human.getName()).thenReturn("Human");

        BackgroundDef background = mock(BackgroundDef.class);
        lenient().when(background.getId()).thenReturn("soldier");
        lenient().when(background.getName()).thenReturn("Soldier");
        lenient().when(background.getSkills()).thenReturn(Set.of());     // no overlap with the class picks
        lenient().when(background.getAbilityOptions())
                .thenReturn(Set.of(Ability.STR, Ability.DEX, Ability.CON));
        lenient().when(background.getTool()).thenReturn(fixedTool);
        lenient().when(background.getToolCategory()).thenReturn(toolCategory);

        lenient().when(classDefRepository.findById("fighter")).thenReturn(Optional.of(fighter));
        lenient().when(speciesDefRepository.findById("human")).thenReturn(Optional.of(human));
        lenient().when(backgroundDefRepository.findById("soldier")).thenReturn(Optional.of(background));
    }

    private CreateCharacterRequest requestWithBackgroundTool(Tool backgroundTool) {
        return new CreateCharacterRequest(
                "Test", 5,
                new AbilityScoresRequest(15, 14, 13, 12, 10, 8),
                "fighter", "human", "soldier",
                Map.of(Ability.STR, 2, Ability.CON, 1),
                null, null,
                Set.of(Skill.ACROBATICS, Skill.PERCEPTION),
                backgroundTool, null, null);
    }

    @Test
    void rejectsRequestToolWhenBackgroundToolIsFixed() {
        stubLookupsWithBackgroundTool(Tool.THIEVES_TOOLS, null);

        assertThatThrownBy(() -> service.createCharacter(
                requestWithBackgroundTool(Tool.CALLIGRAPHERS_SUPPLIES)))
                .isInstanceOf(InvalidCharacterException.class)
                .hasMessageContaining("fixed tool");
    }

    @Test
    void rejectsMissingToolWhenBackgroundHasToolCategory() {
        stubLookupsWithBackgroundTool(null, ToolCategory.GAMING_SET);

        assertThatThrownBy(() -> service.createCharacter(requestWithBackgroundTool(null)))
                .isInstanceOf(InvalidCharacterException.class)
                .hasMessageContaining("requires you to select");
    }

    @Test
    void rejectsToolFromWrongCategory() {
        stubLookupsWithBackgroundTool(null, ToolCategory.GAMING_SET);

        assertThatThrownBy(() -> service.createCharacter(
                requestWithBackgroundTool(Tool.THIEVES_TOOLS)))
                .isInstanceOf(InvalidCharacterException.class)
                .hasMessageContaining("GAMING_SET");
    }

    @Test
    void createsGrantFromBackgroundsFixedTool() {
        stubLookupsWithBackgroundTool(Tool.CALLIGRAPHERS_SUPPLIES, null);
        stubSavePersistsWithId(1L);

        CharacterSheetResponse sheet = service.createCharacter(requestWithBackgroundTool(null));

        ArgumentCaptor<PlayerCharacter> captor = ArgumentCaptor.forClass(PlayerCharacter.class);
        verify(playerCharacterRepository).save(captor.capture());

        assertThat(captor.getValue().getToolProficiencyGrants())
                .extracting(ToolProficiencyGrant::getTool, ToolProficiencyGrant::getSource)
                .containsExactly(tuple(Tool.CALLIGRAPHERS_SUPPLIES, "BACKGROUND:soldier"));
        assertThat(sheet.toolProficiencies()).containsExactly(Tool.CALLIGRAPHERS_SUPPLIES);
    }

    @Test
    void createsGrantFromChosenToolWhenBackgroundHasToolCategory() {
        stubLookupsWithBackgroundTool(null, ToolCategory.GAMING_SET);
        stubSavePersistsWithId(1L);

        CharacterSheetResponse sheet = service.createCharacter(
                requestWithBackgroundTool(Tool.DICE));

        ArgumentCaptor<PlayerCharacter> captor = ArgumentCaptor.forClass(PlayerCharacter.class);
        verify(playerCharacterRepository).save(captor.capture());

        assertThat(captor.getValue().getToolProficiencyGrants())
                .extracting(ToolProficiencyGrant::getTool, ToolProficiencyGrant::getSource)
                .containsExactly(tuple(Tool.DICE, "BACKGROUND:soldier"));
        assertThat(sheet.toolProficiencies()).containsExactly(Tool.DICE);
    }

    private void stubLookupsWithClassTools(Tool backgroundFixedTool, Set<Tool> classFixedTools,
                                           Set<ToolCategory> classToolCategories, int classToolChoiceCount) {
        ClassDef fighter = mock(ClassDef.class);
        lenient().when(fighter.getId()).thenReturn("fighter");
        lenient().when(fighter.getName()).thenReturn("Fighter");
        lenient().when(fighter.getHitDie()).thenReturn(10);
        lenient().when(fighter.getSavingThrows()).thenReturn(Set.of(Ability.STR, Ability.CON));
        lenient().when(fighter.getSkillChoiceCount()).thenReturn(2);
        lenient().when(fighter.getSkillOptions())
                .thenReturn(Set.of(Skill.ACROBATICS, Skill.ATHLETICS, Skill.PERCEPTION));
        lenient().when(fighter.getFixedToolProficiencies()).thenReturn(classFixedTools);
        lenient().when(fighter.getToolChoiceCategories()).thenReturn(classToolCategories);
        lenient().when(fighter.getToolChoiceCount()).thenReturn(classToolChoiceCount);

        SpeciesDef human = mock(SpeciesDef.class);
        lenient().when(human.getName()).thenReturn("Human");

        BackgroundDef background = mock(BackgroundDef.class);
        lenient().when(background.getId()).thenReturn("soldier");
        lenient().when(background.getName()).thenReturn("Soldier");
        lenient().when(background.getSkills()).thenReturn(Set.of());
        lenient().when(background.getAbilityOptions())
                .thenReturn(Set.of(Ability.STR, Ability.DEX, Ability.CON));
        lenient().when(background.getTool()).thenReturn(backgroundFixedTool);
        lenient().when(background.getToolCategory()).thenReturn(null);

        lenient().when(classDefRepository.findById("fighter")).thenReturn(Optional.of(fighter));
        lenient().when(speciesDefRepository.findById("human")).thenReturn(Optional.of(human));
        lenient().when(backgroundDefRepository.findById("soldier")).thenReturn(Optional.of(background));
    }

    private CreateCharacterRequest requestWithClassTools(Set<Tool> classTools) {
        return new CreateCharacterRequest(
                "Test", 5,
                new AbilityScoresRequest(15, 14, 13, 12, 10, 8),
                "fighter", "human", "soldier",
                Map.of(Ability.STR, 2, Ability.CON, 1),
                null, null,
                Set.of(Skill.ACROBATICS, Skill.PERCEPTION),
                null,
                classTools, null);
    }

    private WeaponDef weaponMock(String id) {
        WeaponDef w = mock(WeaponDef.class);
        lenient().when(w.getId()).thenReturn(id);
        lenient().when(w.getName()).thenReturn(id);
        lenient().when(w.getDamageDice()).thenReturn("1d4");
        lenient().when(w.getDamageType()).thenReturn(DamageType.PIERCING);
        lenient().when(w.getWeaponCategory()).thenReturn(WeaponCategory.SIMPLE);
        lenient().when(w.getMeleeOrRanged()).thenReturn(MeleeOrRanged.MELEE);
        lenient().when(w.getWeaponProperties()).thenReturn(Set.of());
        lenient().when(w.getWeaponMastery()).thenReturn(WeaponMastery.NICK);
        return w;
    }

    private CreateCharacterRequest requestWithWeapons(List<String> weapons) {
        return new CreateCharacterRequest(
                "Test", 5,
                new AbilityScoresRequest(15, 14, 13, 12, 10, 8),
                "fighter", "human", "soldier",
                Map.of(Ability.STR, 2, Ability.CON, 1),
                null, null,
                Set.of(Skill.ACROBATICS, Skill.PERCEPTION),
                null,
                null,
                weapons);
    }

    @Test
    void rejectsClassToolsWhenClassAllowsNoChoices() {
        stubLookupsWithClassTools(Tool.CALLIGRAPHERS_SUPPLIES, Set.of(), Set.of(), 0);

        assertThatThrownBy(() -> service.createCharacter(requestWithClassTools(Set.of(Tool.DICE))))
                .isInstanceOf(InvalidCharacterException.class)
                .hasMessageContaining("requires 0")
                .hasMessageContaining("1 were provided");
    }

    @Test
    void rejectsMissingClassToolsWhenClassRequiresChoices() {
        stubLookupsWithClassTools(Tool.CALLIGRAPHERS_SUPPLIES, Set.of(), Set.of(ToolCategory.GAMING_SET), 1);

        assertThatThrownBy(() -> service.createCharacter(requestWithClassTools(Set.of())))
                .isInstanceOf(InvalidCharacterException.class)
                .hasMessageContaining("requires 1")
                .hasMessageContaining("0 were provided");
    }

    @Test
    void rejectsTooFewClassTools() {
        stubLookupsWithClassTools(Tool.CALLIGRAPHERS_SUPPLIES, Set.of(), Set.of(ToolCategory.GAMING_SET), 2);

        assertThatThrownBy(() -> service.createCharacter(requestWithClassTools(Set.of(Tool.DICE))))
                .isInstanceOf(InvalidCharacterException.class)
                .hasMessageContaining("requires 2")
                .hasMessageContaining("1 were provided");
    }

    @Test
    void rejectsTooManyClassTools() {
        stubLookupsWithClassTools(Tool.CALLIGRAPHERS_SUPPLIES, Set.of(), Set.of(ToolCategory.GAMING_SET), 1);

        assertThatThrownBy(() -> service.createCharacter(
                requestWithClassTools(Set.of(Tool.DICE, Tool.THIEVES_TOOLS))))
                .isInstanceOf(InvalidCharacterException.class)
                .hasMessageContaining("requires 1")
                .hasMessageContaining("2 were provided");
    }

    @Test
    void rejectsClassToolFromDisallowedCategory() {
        stubLookupsWithClassTools(Tool.CALLIGRAPHERS_SUPPLIES, Set.of(), Set.of(ToolCategory.GAMING_SET), 1);

        assertThatThrownBy(() -> service.createCharacter(
                requestWithClassTools(Set.of(Tool.THIEVES_TOOLS))))
                .isInstanceOf(InvalidCharacterException.class)
                .hasMessageContaining("THIEVES_TOOLS")
                .hasMessageContaining("GAMING_SET");
    }

    @Test
    void createsGrantsForClassFixedTools() {
        stubLookupsWithClassTools(Tool.CALLIGRAPHERS_SUPPLIES, Set.of(Tool.THIEVES_TOOLS), Set.of(), 0);
        stubSavePersistsWithId(1L);

        CharacterSheetResponse sheet = service.createCharacter(requestWithClassTools(Set.of()));

        ArgumentCaptor<PlayerCharacter> captor = ArgumentCaptor.forClass(PlayerCharacter.class);
        verify(playerCharacterRepository).save(captor.capture());

        assertThat(captor.getValue().getToolProficiencyGrants())
                .extracting(ToolProficiencyGrant::getTool, ToolProficiencyGrant::getSource)
                .containsExactlyInAnyOrder(
                        tuple(Tool.THIEVES_TOOLS, "CLASS:fighter"),
                        tuple(Tool.CALLIGRAPHERS_SUPPLIES, "BACKGROUND:soldier"));
        assertThat(sheet.toolProficiencies())
                .containsExactlyInAnyOrder(Tool.THIEVES_TOOLS, Tool.CALLIGRAPHERS_SUPPLIES);
    }

    @Test
    void createsGrantsForChosenClassTools() {
        stubLookupsWithClassTools(Tool.CALLIGRAPHERS_SUPPLIES, Set.of(), Set.of(ToolCategory.GAMING_SET), 1);
        stubSavePersistsWithId(1L);

        CharacterSheetResponse sheet = service.createCharacter(requestWithClassTools(Set.of(Tool.DICE)));

        ArgumentCaptor<PlayerCharacter> captor = ArgumentCaptor.forClass(PlayerCharacter.class);
        verify(playerCharacterRepository).save(captor.capture());

        assertThat(captor.getValue().getToolProficiencyGrants())
                .extracting(ToolProficiencyGrant::getTool, ToolProficiencyGrant::getSource)
                .containsExactlyInAnyOrder(
                        tuple(Tool.DICE, "CLASS:fighter"),
                        tuple(Tool.CALLIGRAPHERS_SUPPLIES, "BACKGROUND:soldier"));
        assertThat(sheet.toolProficiencies())
                .containsExactlyInAnyOrder(Tool.DICE, Tool.CALLIGRAPHERS_SUPPLIES);
    }

    @Test
    void sameToolFromClassAndBackgroundIsStoredTwiceButListedOnce() {
        stubLookupsWithClassTools(Tool.THIEVES_TOOLS, Set.of(Tool.THIEVES_TOOLS), Set.of(), 0);
        stubSavePersistsWithId(1L);

        CharacterSheetResponse sheet = service.createCharacter(requestWithClassTools(Set.of()));

        ArgumentCaptor<PlayerCharacter> captor = ArgumentCaptor.forClass(PlayerCharacter.class);
        verify(playerCharacterRepository).save(captor.capture());

        assertThat(captor.getValue().getToolProficiencyGrants())
                .extracting(ToolProficiencyGrant::getSource)
                .containsExactlyInAnyOrder("CLASS:fighter", "BACKGROUND:soldier");
        assertThat(sheet.toolProficiencies()).containsExactly(Tool.THIEVES_TOOLS);
    }

    private void stubLookupsWithArmorTraining(Set<ArmorCategory> armorTraining) {
        ClassDef fighter = mock(ClassDef.class);
        lenient().when(fighter.getId()).thenReturn("fighter");
        lenient().when(fighter.getName()).thenReturn("Fighter");
        lenient().when(fighter.getHitDie()).thenReturn(10);
        lenient().when(fighter.getSavingThrows()).thenReturn(Set.of(Ability.STR, Ability.CON));
        lenient().when(fighter.getSkillChoiceCount()).thenReturn(2);
        lenient().when(fighter.getSkillOptions())
                .thenReturn(Set.of(Skill.ACROBATICS, Skill.ATHLETICS, Skill.PERCEPTION));
        lenient().when(fighter.getArmorTraining()).thenReturn(armorTraining);

        SpeciesDef human = mock(SpeciesDef.class);
        lenient().when(human.getName()).thenReturn("Human");

        BackgroundDef background = mock(BackgroundDef.class);
        lenient().when(background.getId()).thenReturn("soldier");
        lenient().when(background.getName()).thenReturn("Soldier");
        lenient().when(background.getSkills()).thenReturn(Set.of());
        lenient().when(background.getAbilityOptions())
                .thenReturn(Set.of(Ability.STR, Ability.DEX, Ability.CON));
        lenient().when(background.getTool()).thenReturn(Tool.CALLIGRAPHERS_SUPPLIES);

        lenient().when(classDefRepository.findById("fighter")).thenReturn(Optional.of(fighter));
        lenient().when(speciesDefRepository.findById("human")).thenReturn(Optional.of(human));
        lenient().when(backgroundDefRepository.findById("soldier")).thenReturn(Optional.of(background));
    }

    @Test
    void createsArmorTrainingGrantsFromClass() {
        stubLookupsWithArmorTraining(Set.of(ArmorCategory.LIGHT, ArmorCategory.SHIELD));
        stubSavePersistsWithId(1L);

        CharacterSheetResponse sheet = service.createCharacter(requestWithClassTools(Set.of()));

        ArgumentCaptor<PlayerCharacter> captor = ArgumentCaptor.forClass(PlayerCharacter.class);
        verify(playerCharacterRepository).save(captor.capture());

        assertThat(captor.getValue().getArmorTrainingGrants())
                .extracting(ArmorTrainingGrant::getArmorCategory, ArmorTrainingGrant::getSource)
                .containsExactlyInAnyOrder(
                        tuple(ArmorCategory.LIGHT, "CLASS:fighter"),
                        tuple(ArmorCategory.SHIELD, "CLASS:fighter"));
        assertThat(sheet.armorTraining())
                .containsExactlyInAnyOrder(ArmorCategory.LIGHT, ArmorCategory.SHIELD);
    }

    @Test
    void createsNoArmorTrainingGrantsForClassWithoutTraining() {
        stubLookupsWithArmorTraining(Set.of());
        stubSavePersistsWithId(1L);

        CharacterSheetResponse sheet = service.createCharacter(requestWithClassTools(Set.of()));

        ArgumentCaptor<PlayerCharacter> captor = ArgumentCaptor.forClass(PlayerCharacter.class);
        verify(playerCharacterRepository).save(captor.capture());

        assertThat(captor.getValue().getArmorTrainingGrants()).isEmpty();
        assertThat(sheet.armorTraining()).isEmpty();
    }

    @Test
    void rejectsUnknownWeaponId() {
        stubLookupsWithBackgroundTool(Tool.CALLIGRAPHERS_SUPPLIES, null);
        WeaponDef longsword = weaponMock("longsword");
        when(weaponDefRepository.findAllById(List.of("longsword", "banana")))
                .thenReturn(List.of(longsword));

        assertThatThrownBy(() -> service.createCharacter(
                requestWithWeapons(List.of("longsword", "banana"))))
                .isInstanceOf(InvalidCharacterException.class)
                .hasMessageContaining("banana");
    }

    @Test
    void createsNoCarriedWeaponsWhenNoneAreRequested() {
        stubLookupsWithBackgroundTool(Tool.CALLIGRAPHERS_SUPPLIES, null);
        stubSavePersistsWithId(1L);

        service.createCharacter(requestWithWeapons(null));

        ArgumentCaptor<PlayerCharacter> captor = ArgumentCaptor.forClass(PlayerCharacter.class);
        verify(playerCharacterRepository).save(captor.capture());
        assertThat(captor.getValue().getCarriedWeapons()).isEmpty();
    }

    @Test
    void keepsDuplicateWeaponsAsSeparateRows() {
        stubLookupsWithBackgroundTool(Tool.CALLIGRAPHERS_SUPPLIES, null);
        stubSavePersistsWithId(1L);
        WeaponDef dagger = weaponMock("dagger");
        when(weaponDefRepository.findAllById(List.of("dagger", "dagger")))
                .thenReturn(List.of(dagger));

        service.createCharacter(requestWithWeapons(List.of("dagger", "dagger")));

        ArgumentCaptor<PlayerCharacter> captor = ArgumentCaptor.forClass(PlayerCharacter.class);
        verify(playerCharacterRepository).save(captor.capture());
        assertThat(captor.getValue().getCarriedWeapons())
                .extracting(cw -> cw.getWeapon().getId())
                .containsExactly("dagger", "dagger");
    }

    @Test
    void createsCarriedWeaponsInTheRequestedOrder() {
        stubLookupsWithBackgroundTool(Tool.CALLIGRAPHERS_SUPPLIES, null);
        stubSavePersistsWithId(1L);
        WeaponDef dagger = weaponMock("dagger");
        WeaponDef longsword = weaponMock("longsword");
        when(weaponDefRepository.findAllById(List.of("longsword", "dagger")))
                .thenReturn(List.of(dagger, longsword));

        service.createCharacter(requestWithWeapons(List.of("longsword", "dagger")));

        ArgumentCaptor<PlayerCharacter> captor = ArgumentCaptor.forClass(PlayerCharacter.class);
        verify(playerCharacterRepository).save(captor.capture());
        assertThat(captor.getValue().getCarriedWeapons())
                .extracting(cw -> cw.getWeapon().getId())
                .containsExactly("longsword", "dagger");
    }

    private WeaponDef namedWeapon(String name, WeaponCategory category, MeleeOrRanged kind) {
        WeaponDef w = mock(WeaponDef.class);
        lenient().when(w.getName()).thenReturn(name);
        lenient().when(w.getDamageDice()).thenReturn("1d6");
        lenient().when(w.getDamageType()).thenReturn(DamageType.SLASHING);
        lenient().when(w.getWeaponCategory()).thenReturn(category);
        lenient().when(w.getMeleeOrRanged()).thenReturn(kind);
        lenient().when(w.getWeaponProperties()).thenReturn(Set.of());
        lenient().when(w.getWeaponMastery()).thenReturn(WeaponMastery.NICK);
        return w;
    }

    private PlayerCharacter characterWithWeaponTraining() {
        PlayerCharacter pc = testCharacters.baseCharacter();

        WeaponTrainingRule simpleTraining = mock(WeaponTrainingRule.class);
        lenient().when(simpleTraining.getCategory()).thenReturn(WeaponCategory.SIMPLE);

        WeaponTrainingRule martialTraining = mock(WeaponTrainingRule.class);
        lenient().when(martialTraining.getCategory()).thenReturn(WeaponCategory.MARTIAL);

        lenient().when(pc.getCharacterClass().getWeaponTraining()).thenReturn(Set.of(simpleTraining, martialTraining));
        return pc;
    }

    @Test
    void sheetListsCarriedWeaponsSortedByNameThenId() {
        PlayerCharacter pc = characterWithWeaponTraining();
        WeaponDef dagger = namedWeapon("Dagger", WeaponCategory.SIMPLE, MeleeOrRanged.MELEE);
        WeaponDef longsword = namedWeapon("Longsword", WeaponCategory.MARTIAL, MeleeOrRanged.MELEE);
        pc.addCarriedWeapon(longsword);
        pc.addCarriedWeapon(dagger);
        pc.addCarriedWeapon(dagger);
        ReflectionTestUtils.setField(pc.getCarriedWeapons().get(0), "id", 5L);
        ReflectionTestUtils.setField(pc.getCarriedWeapons().get(1), "id", 3L);
        ReflectionTestUtils.setField(pc.getCarriedWeapons().get(2), "id", 2L);
        when(playerCharacterRepository.findById(1L)).thenReturn(Optional.of(pc));

        CharacterSheetResponse sheet = service.getCharacterSheet(1L);

        assertThat(sheet.carriedWeapons())
                .extracting(CarriedWeaponResponse::name, CarriedWeaponResponse::id)
                .containsExactly(tuple("Dagger", 2L), tuple("Dagger", 3L), tuple("Longsword", 5L));
    }

    @Test
    void sheetCombinesCatalogDataWithCalculatedModifiers() {
        PlayerCharacter pc = characterWithWeaponTraining();
        WeaponDef longsword = namedWeapon("Longsword", WeaponCategory.MARTIAL, MeleeOrRanged.MELEE);
        pc.addCarriedWeapon(longsword);
        ReflectionTestUtils.setField(pc.getCarriedWeapons().get(0), "id", 9L);
        when(playerCharacterRepository.findById(1L)).thenReturn(Optional.of(pc));

        CharacterSheetResponse sheet = service.getCharacterSheet(1L);
        CarriedWeaponResponse entry = sheet.carriedWeapons().get(0);
        CalculatedStats stats = sheet.calculatedStats();

        assertThat(entry.hitModifier()).isEqualTo(stats.carriedWeaponModifiers().get(9L).hitModifier());
        assertThat(entry.damageModifier()).isEqualTo(stats.carriedWeaponModifiers().get(9L).damageModifier());
        assertThat(entry.damage()).isEqualTo("1d6");
        assertThat(entry.damageType()).isEqualTo(DamageType.SLASHING);
    }

    @Test
    void sheetHasAnEmptyWeaponListWhenNoneAreCarried() {
        PlayerCharacter pc = characterWithWeaponTraining();
        when(playerCharacterRepository.findById(1L)).thenReturn(Optional.of(pc));

        assertThat(service.getCharacterSheet(1L).carriedWeapons()).isEmpty();
    }
}