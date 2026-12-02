package com.an.character_app.rules.service;

import com.an.character_app.rules.dto.*;
import com.an.character_app.rules.mapper.RulesMapper;
import com.an.character_app.rules.model.*;
import com.an.character_app.rules.model.species.SpeciesDef;
import com.an.character_app.rules.model.spell.SpellDef;
import com.an.character_app.rules.model.spell.SpellSpecifications;
import com.an.character_app.rules.repository.*;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class RulesServiceImpl implements RulesService {

    private final ArmorDefRepository armorDefRepository;
    private final SpeciesDefRepository speciesDefRepository;
    private final BackgroundDefRepository backgroundDefRepository;
    private final ClassDefRepository classDefRepository;
    private final WeaponDefRepository weaponDefRepository;
    private final SpellDefRepository spellDefRepository;
    private final RulesMapper rulesMapper;

    @Override
    public List<ClassSummary> getAllClasses() {
        return classDefRepository.findAll().stream().map(rulesMapper::toSummary).toList();
    }

    @Override
    public ClassResponse getClassById(String id) {
        ClassDef foundClass = classDefRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Class with id: " + id + " does not exist."));
        return rulesMapper.toResponse(foundClass);
    }

    @Override
    public List<SpeciesSummary> getAllSpecies() {
        return speciesDefRepository.findAll().stream().map(rulesMapper::toSummary).toList();
    }

    @Override
    public SpeciesResponse getSpeciesById(String id) {
        SpeciesDef foundSpecies = speciesDefRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Species with id: " + id + " does not exist."));
        return rulesMapper.toResponse(foundSpecies);
    }

    @Override
    public List<BackgroundSummary> getAllBackgrounds() {
        return backgroundDefRepository.findAll().stream().map(rulesMapper::toSummary).toList();
    }

    @Override
    public BackgroundResponse getBackgroundById(String id) {
        BackgroundDef foundBackground = backgroundDefRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Background with id: " + id + " does not exist."));
        return rulesMapper.toResponse(foundBackground);
    }

    @Override
    public List<ArmorResponse> getAllArmor() {
        return armorDefRepository.findAll().stream().map(rulesMapper::toResponse).toList();
    }

    @Override
    public List<WeaponResponse> getAllWeapons() {
        return weaponDefRepository.findAll().stream().map(rulesMapper::toResponse).toList();
    }

    @Override
    public Page<SpellSummary> searchSpells(SpellSearchRequest request, Pageable pageable) {
        Specification<SpellDef> specification = SpellSpecifications.withFilters(request);
        return spellDefRepository.findAll(specification, pageable).map(rulesMapper::toSummary);
    }

    @Override
    public SpellResponse getSpellById(String id) {
        SpellDef foundSpell = spellDefRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Spell with id: " + id + " does not exsit."));
        return rulesMapper.toResponse(foundSpell);
    }
}
