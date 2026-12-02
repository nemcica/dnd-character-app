package com.an.character_app.rules.service;

import com.an.character_app.rules.dto.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface RulesService {

    List<ClassSummary> getAllClasses();

    ClassResponse getClassById(String id);

    List<SpeciesSummary> getAllSpecies();

    SpeciesResponse getSpeciesById(String id);

    List<BackgroundSummary> getAllBackgrounds();

    BackgroundResponse getBackgroundById(String id);

    List<ArmorResponse> getAllArmor();

    List<WeaponResponse> getAllWeapons();

    Page<SpellSummary> searchSpells(SpellSearchRequest request, Pageable pageable);

    SpellResponse getSpellById(String id);
}
