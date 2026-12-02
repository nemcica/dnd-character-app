package com.an.character_app.rules.dto;

import com.an.character_app.rules.model.armor.ArmorCategory;

public record ArmorResponse(
        String id,
        String name,
        ArmorCategory category,
        int baseAc,
        Integer dexCap,
        Integer minStrRequired,
        boolean stealthDisadvantage,
        String source
) {
}
