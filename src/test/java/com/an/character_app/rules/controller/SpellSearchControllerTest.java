package com.an.character_app.rules.controller;

import com.an.character_app.rules.dto.SpellSearchRequest;
import com.an.character_app.rules.model.spell.SpellSchool;
import com.an.character_app.rules.service.RulesService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RulesController.class)
class SpellSearchControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    RulesService rulesService;

    @Test
    void everyFilterReachesTheServiceAndPagingDefaultsAreApplied() throws Exception {
        when(rulesService.searchSpells(any(), any())).thenReturn(Page.empty());

        mockMvc.perform(get("/rules/spells")
                        .param("query", "fire")
                        .param("minSpellLevel", "1")
                        .param("maxSpellLevel", "3")
                        .param("spellSchools", "EVOCATION", "ABJURATION")
                        .param("castingTime", "reaction")
                        .param("spellRange", "touch")
                        .param("classes", "wizard", "cleric")
                        .param("source", "PHB2024"))
                .andExpect(status().isOk());

        ArgumentCaptor<SpellSearchRequest> request = ArgumentCaptor.forClass(SpellSearchRequest.class);
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(rulesService).searchSpells(request.capture(), pageable.capture());

        assertThat(request.getValue()).isEqualTo(new SpellSearchRequest(
                "fire", 1, 3,
                Set.of(SpellSchool.EVOCATION, SpellSchool.ABJURATION),
                "reaction", "touch",
                Set.of("wizard", "cleric"),
                "PHB2024"));
        assertThat(pageable.getValue().getPageSize()).isEqualTo(20);
        assertThat(pageable.getValue().getSort()).isEqualTo(Sort.by("spellLevel", "name"));
    }

    // The point is that the request is validated at all, which needs @Valid on the controller parameter.
    @Test
    void invalidFilterReturns400WithoutCallingTheService() throws Exception {
        mockMvc.perform(get("/rules/spells").param("minSpellLevel", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.minSpellLevel").exists());

        verifyNoInteractions(rulesService);
    }
}