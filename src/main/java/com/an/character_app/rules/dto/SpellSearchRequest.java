package com.an.character_app.rules.dto;

import com.an.character_app.rules.model.spell.SpellSchool;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.util.Set;

public record SpellSearchRequest(
        String query,
        @Min(0)
        @Max(9)
        Integer minSpellLevel,
        @Min(0)
        @Max(9)
        Integer maxSpellLevel,
        Set<SpellSchool> spellSchools,
        String castingTime,
        String spellRange,
        Set<String> classes,
        String source
) {
}
