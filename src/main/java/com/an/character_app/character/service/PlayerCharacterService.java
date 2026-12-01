package com.an.character_app.character.service;

import com.an.character_app.character.dto.CharacterSheetResponse;
import com.an.character_app.character.dto.CharacterSummary;
import com.an.character_app.character.dto.CreateCharacterRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface PlayerCharacterService {
    CharacterSheetResponse createCharacter(CreateCharacterRequest request);

    Page<CharacterSummary> getCharacters(Pageable pageable);

    CharacterSheetResponse getCharacterSheet(Long id);

    void deleteCharacter(Long id);

    void addCarriedWeapon(Long characterId, String weaponId);

    void deleteCarriedWeapon(Long characterId, Long carriedWeaponId);
}
