package com.an.character_app.character.service;

import com.an.character_app.character.TestCharacters;
import com.an.character_app.character.dto.AbilityScoresRequest;
import com.an.character_app.character.dto.CharacterSheetResponse;
import com.an.character_app.character.dto.CreateCharacterRequest;
import com.an.character_app.character.mapper.AbilityScoresMapper;
import com.an.character_app.character.model.PlayerCharacter;
import com.an.character_app.character.repository.PlayerCharacterRepository;
import com.an.character_app.exception.InvalidCharacterException;
import com.an.character_app.rules.dto.SpellResponse;
import com.an.character_app.rules.mapper.RulesMapper;
import com.an.character_app.rules.model.*;
import com.an.character_app.rules.model.skill.Skill;
import com.an.character_app.rules.model.species.SpeciesDef;
import com.an.character_app.rules.model.spell.*;
import com.an.character_app.rules.model.tool.Tool;
import com.an.character_app.rules.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

/**
 * The spell rules of creating a character, and how the sheet lists the prepared spells.
 * It has its own small fixture (a level 5 Cleric-like caster) so it does not depend on the
 * fixture of PlayerCharacterServiceImplTest.
 */
@ExtendWith(MockitoExtension.class)
class PlayerCharacterServiceSpellsTest {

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
    SpellDefRepository spellDefRepository;
    @Mock
    ClassSpellProgressionRepository classSpellProgressionRepository;
    @Mock
    RulesMapper rulesMapper;
    @Spy
    AbilityScoresMapper abilityScoresMapper = Mappers.getMapper(AbilityScoresMapper.class);
    @InjectMocks
    PlayerCharacterServiceImpl service;

    TestCharacters testCharacters = new TestCharacters();

    private static final int LEVEL = 5;   // a full caster has slots up to level 3, a half caster up to level 2

    private static final String FIRE_BOLT = "fire-bolt";               // cantrip, on the class list
    private static final String LIGHT = "light";                       // cantrip, on the class list
    private static final String PRESTIDIGITATION = "prestidigitation"; // cantrip, NOT on the class list
    private static final String CURE_WOUNDS = "cure-wounds";           // level 1, on the class list
    private static final String MAGIC_MISSILE = "magic-missile";       // level 1, NOT on the class list
    private static final String FIREBALL = "fireball";                 // level 3, on the class list
    private static final String BANISHMENT = "banishment";             // level 4, on the class list

    private ClassDef cleric;

    @BeforeEach
    void stubDefaultRulesData() {
        cleric = mock(ClassDef.class);
        lenient().when(cleric.getId()).thenReturn("cleric");
        lenient().when(cleric.getName()).thenReturn("Cleric");
        lenient().when(cleric.getHitDie()).thenReturn(8);
        lenient().when(cleric.getSavingThrows()).thenReturn(Set.of(Ability.WIS, Ability.CHA));
        lenient().when(cleric.getSkillChoiceCount()).thenReturn(2);
        lenient().when(cleric.getSkillOptions())
                .thenReturn(Set.of(Skill.HISTORY, Skill.INSIGHT, Skill.MEDICINE));
        lenient().when(cleric.getSpellCasterType()).thenReturn(SpellCasterType.FULL_CASTER);
        lenient().when(cleric.getSpellCastingAbility()).thenReturn(Ability.WIS);

        SpeciesDef human = mock(SpeciesDef.class);
        lenient().when(human.getName()).thenReturn("Human");

        BackgroundDef soldier = mock(BackgroundDef.class);
        lenient().when(soldier.getId()).thenReturn("soldier");
        lenient().when(soldier.getName()).thenReturn("Soldier");
        lenient().when(soldier.getSkills()).thenReturn(Set.of(Skill.ATHLETICS, Skill.INTIMIDATION));
        lenient().when(soldier.getAbilityOptions()).thenReturn(Set.of(Ability.STR, Ability.DEX, Ability.CON));
        lenient().when(soldier.getTool()).thenReturn(Tool.CALLIGRAPHERS_SUPPLIES);

        lenient().when(classDefRepository.findById("cleric")).thenReturn(Optional.of(cleric));
        lenient().when(speciesDefRepository.findById("human")).thenReturn(Optional.of(human));
        lenient().when(backgroundDefRepository.findById("soldier")).thenReturn(Optional.of(soldier));

        lenient().when(playerCharacterRepository.save(any(PlayerCharacter.class))).thenAnswer(inv -> {
            PlayerCharacter pc = inv.getArgument(0);
            ReflectionTestUtils.setField(pc, "id", 1L);
            when(playerCharacterRepository.findById(1L)).thenReturn(Optional.of(pc));
            return pc;
        });
    }

    // ------------------------------------------------------------------
    // Choosing cantrips and spells when creating a character
    // ------------------------------------------------------------------

    @Test
    void savesTheSelectedCantripsAndSpellsOnTheCharacter() {
        stubProgression(2, 2);   // exactly as many as selected, so the limits are inclusive
        stubDefaultSpellCatalog();

        PlayerCharacter saved = savedBy(request()
                .cantrips(Set.of(FIRE_BOLT, LIGHT))
                .spells(Set.of(CURE_WOUNDS, FIREBALL))   // level 3 is the highest slot level of a level 5 full caster
                .build());

        assertThat(saved.getPreparedSpellsAndCantrips()).extracting(SpellDef::getId)
                .containsExactlyInAnyOrder(FIRE_BOLT, LIGHT, CURE_WOUNDS, FIREBALL);
    }

    @Test
    void aCasterWhoSelectsNothingSavesNoSpells() {
        stubProgression(4, 9);

        PlayerCharacter saved = savedBy(request().build());

        assertThat(saved.getPreparedSpellsAndCantrips()).isEmpty();
    }

    @Test
    void rejectsACasterClassThatHasNoSpellProgression() {
        stubDefaultSpellCatalog();   // but no progression row for the class and level

        assertThatThrownBy(() -> service.createCharacter(request().cantrips(Set.of(FIRE_BOLT)).build()))
                .isInstanceOf(InvalidCharacterException.class)
                .hasMessageContaining("does not have spell progression");
    }

    // maximums are the cantrip and spell counts of the progression row for the class and level
    static Stream<Arguments> invalidSelections() {
        return Stream.of(
                Arguments.of("a non-caster with spells",
                        SpellCasterType.NONE, 0, 0, Set.of(), Set.of(CURE_WOUNDS), "doesn't have spells"),
                Arguments.of("a non-caster with cantrips",
                        SpellCasterType.NONE, 0, 0, Set.of(FIRE_BOLT), Set.of(), "doesn't have spells"),
                Arguments.of("a half caster with cantrips",
                        SpellCasterType.HALF_CASTER, 0, 9, Set.of(FIRE_BOLT), Set.of(), "doesn't have cantrips"),
                Arguments.of("more cantrips than the progression allows",
                        SpellCasterType.FULL_CASTER, 1, 9, Set.of(FIRE_BOLT, LIGHT), Set.of(), "Too many cantrips selected"),
                Arguments.of("more spells than the progression allows",
                        SpellCasterType.FULL_CASTER, 4, 1, Set.of(), Set.of(CURE_WOUNDS, FIREBALL), "Too many spells selected"),
                Arguments.of("an unknown cantrip id",
                        SpellCasterType.FULL_CASTER, 4, 9, Set.of("banana"), Set.of(), "banana"),
                Arguments.of("an unknown spell id",
                        SpellCasterType.FULL_CASTER, 4, 9, Set.of(), Set.of("banana"), "banana"),
                Arguments.of("a leveled spell in the cantrip list",
                        SpellCasterType.FULL_CASTER, 4, 9, Set.of(CURE_WOUNDS), Set.of(), "is not a cantrip"),
                // fails until the spell loop rejects level 0: as it is, a cantrip passes and skips the cantrip limit
                Arguments.of("a cantrip in the spell list",
                        SpellCasterType.FULL_CASTER, 4, 9, Set.of(), Set.of(FIRE_BOLT), "cantrip"),
                Arguments.of("a cantrip from another class's list",
                        SpellCasterType.FULL_CASTER, 4, 9, Set.of(PRESTIDIGITATION), Set.of(), "not available for this class"),
                Arguments.of("a spell from another class's list",
                        SpellCasterType.FULL_CASTER, 4, 9, Set.of(), Set.of(MAGIC_MISSILE), "not available for this class"),
                Arguments.of("a spell above a full caster's highest slot level",
                        SpellCasterType.FULL_CASTER, 4, 9, Set.of(), Set.of(BANISHMENT), "required level spell slot"),
                Arguments.of("a spell above a half caster's highest slot level",
                        SpellCasterType.HALF_CASTER, 0, 9, Set.of(), Set.of(FIREBALL), "required level spell slot")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidSelections")
    void rejectsSelectionsThatBreakTheSpellRules(String description, SpellCasterType casterType,
                                                 int maxCantrips, int maxSpells,
                                                 Set<String> cantrips, Set<String> spells, String fragment) {
        lenient().when(cleric.getSpellCasterType()).thenReturn(casterType);
        stubProgression(maxCantrips, maxSpells);
        stubDefaultSpellCatalog();

        assertThatThrownBy(() -> service.createCharacter(request().cantrips(cantrips).spells(spells).build()))
                .isInstanceOf(InvalidCharacterException.class)
                .hasMessageContaining(fragment);
    }

    // ------------------------------------------------------------------
    // How the sheet lists the prepared spells
    // ------------------------------------------------------------------

    @Test
    void sheetSplitsPreparedSpellsIntoCantripsSortedByNameAndSpellsSortedByLevelThenName() {
        PlayerCharacter pc = testCharacters.baseCharacter();
        when(pc.getCharacterClass().getSpellCasterType()).thenReturn(SpellCasterType.FULL_CASTER);
        SpellDef light = spell("light", "Light", 0);
        SpellDef fireBolt = spell("fire-bolt", "Fire Bolt", 0);
        SpellDef bless = spell("bless", "Bless", 1);
        SpellDef cureWounds = spell("cure-wounds", "Cure Wounds", 1);
        SpellDef animateDead = spell("animate-dead", "Animate Dead", 3);   // first by name, last by level
        for (SpellDef s : List.of(animateDead, light, cureWounds, fireBolt, bless)) {   // scrambled on purpose
            pc.addPreparedSpellOrCantrip(s);
        }
        SpellResponse lightResponse = respondTo(light);
        SpellResponse fireBoltResponse = respondTo(fireBolt);
        SpellResponse blessResponse = respondTo(bless);
        SpellResponse cureWoundsResponse = respondTo(cureWounds);
        SpellResponse animateDeadResponse = respondTo(animateDead);
        when(playerCharacterRepository.findById(1L)).thenReturn(Optional.of(pc));

        CharacterSheetResponse sheet = service.getCharacterSheet(1L);

        assertThat(sheet.preparedCantrips()).containsExactly(fireBoltResponse, lightResponse);
        assertThat(sheet.preparedSpells())
                .containsExactly(blessResponse, cureWoundsResponse, animateDeadResponse);
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static RequestBuilder request() {
        return new RequestBuilder();
    }

    private static class RequestBuilder {
        private Set<String> cantrips;
        private Set<String> spells;

        RequestBuilder cantrips(Set<String> cantrips) {
            this.cantrips = cantrips;
            return this;
        }

        RequestBuilder spells(Set<String> spells) {
            this.spells = spells;
            return this;
        }

        // the two spell fields are assumed to be the last two components of the request
        CreateCharacterRequest build() {
            return new CreateCharacterRequest(
                    "Test", LEVEL,
                    new AbilityScoresRequest(15, 14, 13, 12, 10, 8),
                    "cleric", "human", "soldier",
                    Map.of(Ability.STR, 2, Ability.CON, 1),
                    null, null,
                    Set.of(Skill.HISTORY, Skill.INSIGHT),
                    null, null, null,
                    cantrips, spells);
        }
    }

    private PlayerCharacter savedBy(CreateCharacterRequest request) {
        service.createCharacter(request);
        ArgumentCaptor<PlayerCharacter> captor = ArgumentCaptor.forClass(PlayerCharacter.class);
        verify(playerCharacterRepository).save(captor.capture());
        return captor.getValue();
    }

    private void stubProgression(int maxCantrips, int maxSpells) {
        ClassSpellProgression progression = mock(ClassSpellProgression.class);
        lenient().when(progression.getCantripCount()).thenReturn(maxCantrips);
        lenient().when(progression.getSpellCount()).thenReturn(maxSpells);
        lenient().when(classSpellProgressionRepository.findById(new ClassSpellProgressionId("cleric", LEVEL)))
                .thenReturn(Optional.of(progression));
    }

    // The classes are arbitrary: only whether "cleric" is in the set matters.
    private void stubDefaultSpellCatalog() {
        stubSpellCatalog(
                spell(FIRE_BOLT, "Fire Bolt", 0, "cleric"),
                spell(LIGHT, "Light", 0, "cleric"),
                spell(PRESTIDIGITATION, "Prestidigitation", 0, "wizard"),
                spell(CURE_WOUNDS, "Cure Wounds", 1, "cleric"),
                spell(MAGIC_MISSILE, "Magic Missile", 1, "wizard"),
                spell(FIREBALL, "Fireball", 3, "cleric"),
                spell(BANISHMENT, "Banishment", 4, "cleric"));
    }

    // The service may look spells up one at a time or all at once, so both ways are stubbed
    // and a later change from one to the other does not break these tests.
    private void stubSpellCatalog(SpellDef... spells) {
        for (SpellDef s : spells) {
            lenient().when(spellDefRepository.findById(s.getId())).thenReturn(Optional.of(s));
        }
        lenient().when(spellDefRepository.findAllById(any())).thenAnswer(inv -> {
            Iterable<String> ids = inv.getArgument(0);
            List<SpellDef> found = new ArrayList<>();
            for (String id : ids) {
                for (SpellDef s : spells) {
                    if (s.getId().equals(id)) {
                        found.add(s);
                    }
                }
            }
            return found;
        });
    }

    private SpellDef spell(String id, String name, int level, String... classIds) {
        SpellDef s = mock(SpellDef.class);
        lenient().when(s.getId()).thenReturn(id);
        lenient().when(s.getName()).thenReturn(name);
        lenient().when(s.getSpellLevel()).thenReturn(level);
        lenient().when(s.getClasses()).thenReturn(Set.of(classIds));
        return s;
    }

    // a mock response per spell: the test checks which spells are listed and in what order, not the mapping
    private SpellResponse respondTo(SpellDef spell) {
        SpellResponse response = mock(SpellResponse.class);
        lenient().when(rulesMapper.toResponse(spell)).thenReturn(response);
        return response;
    }
}