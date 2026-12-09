package com.an.character_app.rules.dto;

import com.an.character_app.rules.model.spell.SpellCasterType;

public record ClassSummary(
        String id,
        String name,
        SpellCasterType spellCasterType
) {
}
