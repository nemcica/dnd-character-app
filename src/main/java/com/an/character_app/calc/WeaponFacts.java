package com.an.character_app.calc;

import com.an.character_app.rules.model.MeleeOrRanged;
import com.an.character_app.rules.model.WeaponCategory;
import com.an.character_app.rules.model.WeaponProperty;

import java.util.Set;

public record WeaponFacts(
        Long carriedWeaponId,
        WeaponCategory category,
        MeleeOrRanged meleeOrRanged,
        Set<WeaponProperty> properties
) {
}

