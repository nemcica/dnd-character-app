package com.an.character_app.character.model;

import com.an.character_app.rules.model.weapon.WeaponDef;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "carried_weapon")
@Getter
@NoArgsConstructor
public class CarriedWeapon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "player_character_id")
    private PlayerCharacter playerCharacter;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "weapon_def_id")
    private WeaponDef weapon;

    public CarriedWeapon(PlayerCharacter playerCharacter, WeaponDef weapon) {
        this.playerCharacter = playerCharacter;
        this.weapon = weapon;
    }
}
