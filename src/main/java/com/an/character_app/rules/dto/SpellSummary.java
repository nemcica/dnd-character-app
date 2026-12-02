package com.an.character_app.rules.dto;

import com.an.character_app.rules.model.spell.SpellSchool;

import java.util.Set;

public record SpellSummary(
        String id,
        String name,
        int spellLevel,
        SpellSchool spellSchool,
        String castingTime,
        String spellRange,
        String duration,
        Set<String> classes
) {
}
