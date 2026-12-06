package com.an.character_app.rules.controller;

import com.an.character_app.rules.dto.*;
import com.an.character_app.rules.service.RulesService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Rules", description = "View static dnd rules (classes, species, etc.)")
@RestController
@RequestMapping("/rules")
@RequiredArgsConstructor
public class RulesController {

    private final RulesService rulesService;

    @Operation(summary = "Get a list of classes.")
    @GetMapping("/classes")
    public List<ClassSummary> getAllClasses() {
        return rulesService.getAllClasses();
    }

    @Operation(summary = "Get a class by id.")
    @GetMapping("/classes/{id}")
    public ResponseEntity<ClassResponse> getClassById(@PathVariable String id) {
        ClassResponse foundClass = rulesService.getClassById(id);
        return  ResponseEntity.ok(foundClass);
    }

    @Operation(summary = "Get a list of species.")
    @GetMapping("/species")
    public List<SpeciesSummary> getAllSpecies() {
        return rulesService.getAllSpecies();
    }

    @Operation(summary = "Get species by id.")
    @GetMapping("/species/{id}")
    public ResponseEntity<SpeciesResponse> getSpeciesById(@PathVariable String id) {
        SpeciesResponse foundSpecies = rulesService.getSpeciesById(id);
        return  ResponseEntity.ok(foundSpecies);
    }

    @Operation(summary = "Get a list of backgrounds.")
    @GetMapping("/backgrounds")
    public List<BackgroundSummary> getAllBackgrounds() {
        return rulesService.getAllBackgrounds();
    }

    @Operation(summary = "Get a background by id.")
    @GetMapping("/backgrounds/{id}")
    public ResponseEntity<BackgroundResponse> getBackgroundById(@PathVariable String id) {
        BackgroundResponse foundBackground = rulesService.getBackgroundById(id);
        return  ResponseEntity.ok(foundBackground);
    }

    @Operation(summary = "Get a list of armor.")
    @GetMapping("/armor")
    public List<ArmorResponse> getAllArmor() {
        return rulesService.getAllArmor();
    }

    @Operation(summary = "Get a list of weapons.")
    @GetMapping("/weapons")
    public List<WeaponResponse> getAllWeapons() {
        return rulesService.getAllWeapons();
    }

    @Operation(summary = "Get a paged list of spells (with filtering and sorting).")
    @GetMapping("/spells")
    public PagedModel<SpellSummary> searchSpells(@Valid @ParameterObject SpellSearchRequest request, @ParameterObject @PageableDefault(size = 20, sort = {"spellLevel", "name"})Pageable pageable) {
        return new PagedModel<>(rulesService.searchSpells(request, pageable));
    }

    @Operation(summary = "Get a spell by id.")
    @GetMapping("/spells/{id}")
    public ResponseEntity<SpellResponse> getSpellById(@PathVariable String id) {
        SpellResponse foundSpell = rulesService.getSpellById(id);
        return  ResponseEntity.ok(foundSpell);
    }
}
