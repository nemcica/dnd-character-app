package com.an.character_app.character.controller;

import com.an.character_app.calc.*;
import com.an.character_app.character.dto.AbilityScoresRequest;
import com.an.character_app.character.dto.CarriedWeaponResponse;
import com.an.character_app.character.dto.CharacterSheetResponse;
import com.an.character_app.character.dto.CharacterSummary;
import com.an.character_app.character.dto.CreateCharacterRequest;
import com.an.character_app.character.service.PlayerCharacterService;
import com.an.character_app.exception.InvalidCharacterException;
import com.an.character_app.rules.dto.SpellResponse;
import com.an.character_app.rules.model.*;
import com.an.character_app.rules.model.armor.ArmorCategory;
import com.an.character_app.rules.model.skill.Skill;
import com.an.character_app.rules.model.spell.SpellSchool;
import com.an.character_app.rules.model.tool.Tool;
import com.an.character_app.rules.model.weapon.WeaponCategory;
import com.an.character_app.rules.model.weapon.WeaponMastery;
import com.an.character_app.rules.model.weapon.WeaponProperty;
import jakarta.persistence.EntityExistsException;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PlayerCharacterController.class)
class PlayerCharacterControllerTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @MockitoBean
    PlayerCharacterService playerCharacterService;

    // The API contract

    @Test
    void sheetEndpointReturnsTheDocumentedJsonShape() throws Exception {
        when(playerCharacterService.getCharacterSheet(1L)).thenReturn(sampleSheet());

        mockMvc.perform(get("/characters/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.name").value("Tom"))
                .andExpect(jsonPath("$.className").value("Fighter"))
                .andExpect(jsonPath("$.speciesName").value("Human"))
                .andExpect(jsonPath("$.backgroundName").value("Soldier"))
                .andExpect(jsonPath("$.calculatedStats.proficiencyBonus").value(3))
                .andExpect(jsonPath("$.calculatedStats.abilities.STR.modifier").value(3))
                .andExpect(jsonPath("$.calculatedStats.armorWarnings[0]").value("STEALTH_DISADVANTAGE"))
                .andExpect(jsonPath("$.toolProficiencies[0]").value("DICE"))
                .andExpect(jsonPath("$.armorTraining[0]").value("LIGHT"))
                .andExpect(jsonPath("$.weaponTraining[0].category").value("MARTIAL"))
                .andExpect(jsonPath("$.weaponTraining[0].requiredProperty").value("FINESSE"))
                .andExpect(jsonPath("$.carriedWeapons[0].name").value("Dagger"))
                .andExpect(jsonPath("$.carriedWeapons[0].hitModifier").value(7))
                .andExpect(jsonPath("$.carriedWeapons[0].damage").value("1d4"))
                .andExpect(jsonPath("$.carriedWeapons[0].damageModifier").value(3))
                .andExpect(jsonPath("$.carriedWeapons[0].damageType").value("PIERCING"))
                .andExpect(jsonPath("$.carriedWeapons[0].range").value("20/60"))
                .andExpect(jsonPath("$.carriedWeapons[0].versatileDamage").isEmpty())
                .andExpect(jsonPath("$.carriedWeapons[0].properties[0]").value("FINESSE"))
                .andExpect(jsonPath("$.carriedWeapons[0].mastery").value("NICK"))
                .andExpect(jsonPath("$.calculatedStats.spellCastingModifiers.spellAttackBonus").value(6))
                .andExpect(jsonPath("$.calculatedStats.spellCastingModifiers.spellSaveDc").value(14))
                .andExpect(jsonPath("$.preparedCantrips[0].id").value("fire-bolt"))
                .andExpect(jsonPath("$.preparedCantrips[0].name").value("Fire Bolt"))
                .andExpect(jsonPath("$.preparedCantrips[0].spellLevel").value(0))
                .andExpect(jsonPath("$.preparedCantrips[0].spellSchool").value("EVOCATION"))
                .andExpect(jsonPath("$.preparedCantrips[0].castingTime").value("Action"))
                .andExpect(jsonPath("$.preparedCantrips[0].spellRange").value("120 feet"))
                .andExpect(jsonPath("$.preparedCantrips[0].components").value("V, S"))
                .andExpect(jsonPath("$.preparedCantrips[0].duration").value("Instantaneous"))
                .andExpect(jsonPath("$.preparedCantrips[0].description").value("A mote of fire"))
                .andExpect(jsonPath("$.preparedCantrips[0].classes[0]").value("wizard"))
                .andExpect(jsonPath("$.preparedCantrips[0].source").value("PHB2024"))
                .andExpect(jsonPath("$.preparedSpells[0].name").value("Fireball"))
                .andExpect(jsonPath("$.preparedSpells[0].spellLevel").value(3));
    }

    @Test
    void creatingACharacterReturns201WithALocationHeaderAndTheSheet() throws Exception {
        when(playerCharacterService.createCharacter(any())).thenReturn(sampleSheet());

        mockMvc.perform(post("/characters")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/characters/1"))
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.name").value("Tom"));
    }

    @Test
    void listReturnsAPagedModelAndDefaultsToTwentyPerPageSortedByName() throws Exception {
        var summary = new CharacterSummary(1L, "Tom", 5, "Fighter", "Human", "Soldier");
        when(playerCharacterService.getCharacters(any()))
                .thenReturn(new PageImpl<>(List.of(summary), PageRequest.of(0, 20), 1));

        mockMvc.perform(get("/characters"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Tom"))
                .andExpect(jsonPath("$.page.totalElements").value(1));

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(playerCharacterService).getCharacters(pageable.capture());
        assertThat(pageable.getValue().getPageSize()).isEqualTo(20);
        assertThat(pageable.getValue().getSort()).isEqualTo(Sort.by("name"));
    }

    @Test
    void deleteReturns204AndDeletesTheRequestedCharacter() throws Exception {
        mockMvc.perform(delete("/characters/1"))
                .andExpect(status().isNoContent());

        verify(playerCharacterService).deleteCharacter(1L);
    }

    // Global exception handling

    @Test
    void invalidBodyReturns400WithOneErrorPerField() throws Exception {
        CreateCharacterRequest invalid = new CreateCharacterRequest(
                "", 1,
                new AbilityScoresRequest(19, 12, 14, 8, 10, 10),
                "fighter", "human", "soldier",
                Map.of(Ability.STR, 2, Ability.CON, 1),
                null, null, Set.of(Skill.ATHLETICS), null, null, null, null, null);

        mockMvc.perform(post("/characters")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors['baseAbilityScores.strength']").exists());

        verifyNoInteractions(playerCharacterService);
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @MethodSource("exceptionMappings")
    void serviceExceptionsBecomeProblemDetailResponses(RuntimeException exception, int expectedStatus)
            throws Exception {
        when(playerCharacterService.getCharacterSheet(1L)).thenThrow(exception);

        mockMvc.perform(get("/characters/1"))
                .andExpect(status().is(expectedStatus))
                .andExpect(jsonPath("$.status").value(expectedStatus))
                .andExpect(jsonPath("$.detail").value(exception.getMessage()));
    }

    // Helpers & data providers

    private static CreateCharacterRequest validRequest() {
        return new CreateCharacterRequest(
                "Tom", 1,
                new AbilityScoresRequest(15, 12, 14, 8, 10, 10),
                "fighter", "human", "soldier",
                Map.of(Ability.STR, 2, Ability.CON, 1),
                null, null,
                Set.of(Skill.ATHLETICS, Skill.INTIMIDATION),
                null, null, null, null, null);
    }

    private static CharacterSheetResponse sampleSheet() {
        CalculatedStats stats = new CalculatedStats(
                3,
                Map.of(Ability.STR, new AbilityBreakdown(15, 2, 17, 3)),
                Map.of(Skill.ATHLETICS, 6),
                Map.of(Ability.STR, 6),
                44, 16, 2, 10, 10, 10,
                Set.of(ArmorWarning.STEALTH_DISADVANTAGE),
                Map.of(2L, new WeaponModifiers(7, 3)),
                new SpellCastingModifiers(6, 14));

        List<SpellResponse> preparedCantrips = List.of(new SpellResponse(
                "fire-bolt", "Fire Bolt", 0, SpellSchool.EVOCATION, "Action", "120 feet", "V, S",
                "Instantaneous", "A mote of fire", Set.of("wizard"), "PHB2024"));
        List<SpellResponse> preparedSpells = List.of(new SpellResponse(
                "fireball", "Fireball", 3, SpellSchool.EVOCATION, "Action", "150 feet", "V, S, M",
                "Instantaneous", "An explosion of flame", Set.of("wizard"), "PHB2024"));

        return new CharacterSheetResponse(
                1L, "Tom", 5, "Human", "Fighter", "Soldier",
                stats,
                Set.of(Tool.DICE),
                Set.of(ArmorCategory.LIGHT),
                List.of(new WeaponTrainingRuleFacts(WeaponCategory.MARTIAL, WeaponProperty.FINESSE)),
                List.of(new CarriedWeaponResponse(2L, "Dagger", 7, "1d4", 3, DamageType.PIERCING,
                        "20/60", null, Set.of(WeaponProperty.FINESSE), WeaponMastery.NICK, WeaponMastery.NICK.getDescription())),
                List.of(),
                preparedCantrips,
                preparedSpells);
    }

    private static Stream<Arguments> exceptionMappings() {
        return Stream.of(
                Arguments.of(new EntityNotFoundException("Character with id: 1 does not exist."), 404),
                Arguments.of(new EntityExistsException("Character already exists."), 409),
                Arguments.of(new InvalidCharacterException("Class with id: wizardz does not exist."), 400)
        );
    }
}