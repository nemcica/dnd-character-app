package com.an.character_app.calc;

import com.an.character_app.rules.model.weapon.MeleeOrRanged;
import com.an.character_app.rules.model.weapon.WeaponCategory;
import com.an.character_app.rules.model.weapon.WeaponProperty;

import java.util.Set;

public record WeaponFacts(
        Long carriedWeaponId,
        WeaponCategory category,
        MeleeOrRanged meleeOrRanged,
        Set<WeaponProperty> properties
) {
}

