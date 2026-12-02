package com.an.character_app.rules.dto;

import com.an.character_app.rules.model.*;
import com.an.character_app.rules.model.weapon.MeleeOrRanged;
import com.an.character_app.rules.model.weapon.WeaponCategory;
import com.an.character_app.rules.model.weapon.WeaponMastery;
import com.an.character_app.rules.model.weapon.WeaponProperty;

import java.util.Set;

public record WeaponResponse(
        String id,
        String name,
        WeaponCategory weaponCategory,
        MeleeOrRanged meleeOrRanged,
        String damageDice,
        DamageType damageType,
        Set<WeaponProperty> weaponProperties,
        String versatileDamageDice,
        String weaponRange,
        WeaponMastery weaponMastery,
        String masteryDescription,
        String source
) {
}
