package com.an.character_app.character.service;


import com.an.character_app.calc.*;
import com.an.character_app.character.dto.CarriedWeaponResponse;
import com.an.character_app.character.dto.CharacterSheetResponse;
import com.an.character_app.character.dto.CharacterSummary;
import com.an.character_app.character.dto.CreateCharacterRequest;
import com.an.character_app.character.model.*;
import com.an.character_app.character.repository.PlayerCharacterRepository;
import com.an.character_app.exception.InvalidCharacterException;
import com.an.character_app.character.mapper.AbilityScoresMapper;
import com.an.character_app.rules.dto.SpellResponse;
import com.an.character_app.rules.mapper.RulesMapper;
import com.an.character_app.rules.model.*;
import com.an.character_app.rules.model.armor.ArmorCategory;
import com.an.character_app.rules.model.armor.ArmorDef;
import com.an.character_app.rules.model.skill.ProficiencyLevel;
import com.an.character_app.rules.model.skill.Skill;
import com.an.character_app.rules.model.species.SpeciesDef;
import com.an.character_app.rules.model.spell.*;
import com.an.character_app.rules.model.tool.Tool;
import com.an.character_app.rules.model.tool.ToolCategory;
import com.an.character_app.rules.model.weapon.WeaponDef;
import com.an.character_app.rules.model.weapon.WeaponProperty;
import com.an.character_app.rules.repository.*;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;


@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class PlayerCharacterServiceImpl implements PlayerCharacterService {

    private final PlayerCharacterRepository playerCharacterRepository;
    private final ClassDefRepository classDefRepository;
    private final SpeciesDefRepository speciesDefRepository;
    private final BackgroundDefRepository backgroundDefRepository;
    private final ArmorDefRepository armorDefRepository;
    private final WeaponDefRepository weaponDefRepository;
    private final SpellDefRepository spellDefRepository;
    private final ClassSpellProgressionRepository classSpellProgressionRepository;
    private final AbilityScoresMapper abilityScoresMapper;
    private final RulesMapper rulesMapper;

    @Override
    @Transactional
    public CharacterSheetResponse createCharacter(CreateCharacterRequest request) {
        PlayerCharacter createdCharacter = new PlayerCharacter();

        ClassDef playerClass = classDefRepository.findById(request.classId()).orElseThrow(() -> new InvalidCharacterException("Class with id: " + request.classId() + " does not exist."));
        SpeciesDef playerSpecies = speciesDefRepository.findById(request.speciesId()).orElseThrow(() -> new InvalidCharacterException("Species with id: " + request.speciesId() + " does not exist."));
        BackgroundDef playerBackground = backgroundDefRepository.findById(request.backgroundId()).orElseThrow(() -> new InvalidCharacterException("Background with id: " + request.backgroundId() + " does not exist."));
        AbilityScores baseAbilityScores = abilityScoresMapper.toEntity(request.baseAbilityScores());

        ArmorDef playerArmor = resolveArmor(request.armorId());
        ArmorDef playerShield = resolveShield(request.shieldId());

        validateBackgroundAbilityBonuses(request, playerBackground);
        validateClassSkillChoices(request, playerClass, playerBackground);
        validateBackgroundToolChoices(request, playerBackground);
        Set<Tool> classTools = request.classTools() == null ? Set.of() : request.classTools();
        validateClassToolChoices(playerClass, classTools);
        List<WeaponDef> carriedWeapons = resolveAndValidateWeapons(request.carriedWeaponIds());
        validateCantripsAndSpells(request, playerClass);

        createdCharacter.setName(request.name());
        createdCharacter.setLevel(request.level());
        createdCharacter.setCharacterClass(playerClass);
        createdCharacter.setSpecies(playerSpecies);
        createdCharacter.setBackground(playerBackground);
        createdCharacter.setArmor(playerArmor);
        createdCharacter.setShield(playerShield);
        createdCharacter.setBaseAbilityScores(baseAbilityScores);

        applyBackgroundAbilityBonuses(request, createdCharacter, playerBackground);
        applyBackgroundSkillProficiencies(createdCharacter, playerBackground);
        applyClassSkillProficiencies(request, createdCharacter, playerClass);
        applyBackgroundAndClassToolProficiencies(request, createdCharacter, playerBackground, playerClass, classTools);
        applyClassArmorTraining(createdCharacter, playerClass);
        carriedWeapons.forEach(createdCharacter::addCarriedWeapon);
        applyPreparedSpellsAndCantrips(createdCharacter, request);

        Long savedCharacterId = playerCharacterRepository.save(createdCharacter).getId();

        return getCharacterSheet(savedCharacterId);
    }

    private ArmorDef resolveArmor(String armorId) {
        if (armorId == null) {
            return null;
        }

        ArmorDef armor = findArmor(armorId, "Armor");
        if (armor.getCategory() == ArmorCategory.SHIELD) {
            throw new InvalidCharacterException("You cannot equip a shield as armor.");
        }
        return armor;
    }

    private ArmorDef resolveShield(String shieldId) {
        if (shieldId == null) {
            return null;
        }

        ArmorDef shield = findArmor(shieldId, "Shield");
        if (shield.getCategory() != ArmorCategory.SHIELD) {
            throw new InvalidCharacterException("You cannot equip armor as a shield.");
        }
        return shield;
    }

    private ArmorDef findArmor(String id, String itemType) {
        return armorDefRepository.findById(id)
                .orElseThrow(() -> new InvalidCharacterException(
                        itemType + " with id: " + id + " does not exist."));
    }

    private void validateBackgroundAbilityBonuses(CreateCharacterRequest request, BackgroundDef playerBackground) {
        int backgroundBonusValidation = 0;
        for (Ability a : request.backgroundAbilityBonuses().keySet()) {
            if (!playerBackground.getAbilityOptions().contains(a)) {
                throw new InvalidCharacterException("The ability: " + a + " is not a part of the provided background.");
            }
            backgroundBonusValidation += request.backgroundAbilityBonuses().get(a);
        }
        if (backgroundBonusValidation != 3) {
            throw new InvalidCharacterException("Total of provided ability bonuses is not correct: " + backgroundBonusValidation);
        }
    }

    private void validateClassSkillChoices(CreateCharacterRequest request, ClassDef playerClass, BackgroundDef playerBackground) {
        if (request.classSkills().size() != playerClass.getSkillChoiceCount())
            throw new InvalidCharacterException("Number of selected class skills: "
                    + request.classSkills().size()
                    + " does not match the number of skills you can select: "
                    + playerClass.getSkillChoiceCount());

        for (Skill skill : request.classSkills()) {
            if (!playerClass.getSkillOptions().contains(skill)) {
                throw new InvalidCharacterException("The skill: "
                        + skill.name()
                        + " is not available in skill options of: "
                        + playerClass.getName());
            }
            if (playerBackground.getSkills().contains(skill)) {
                throw new InvalidCharacterException("The skill: "
                        + skill.name()
                        + " is already provided by background: "
                        + playerBackground.getName());
            }
        }
    }

    private void validateBackgroundToolChoices(CreateCharacterRequest request, BackgroundDef playerBackground) {
        if (playerBackground.getTool() != null && request.backgroundTool() != null) {
            throw new InvalidCharacterException("Background "
                    + playerBackground.getName()
                    + " has a fixed tool proficiency and you cannot provide one.");
        }
        if (playerBackground.getToolCategory() != null && request.backgroundTool() == null) {
            throw new InvalidCharacterException("Background "
                    + playerBackground.getName()
                    + " requires you to select an appropriate tool proficiency.");
        }
        if (playerBackground.getToolCategory() != null && request.backgroundTool().getToolCategory() != playerBackground.getToolCategory()) {
            throw new InvalidCharacterException("You have to select a tool from: "
                    + playerBackground.getToolCategory()
                    + ", but you selected one from: "
                    + request.backgroundTool().getToolCategory());
        }
    }

    private void validateClassToolChoices(ClassDef playerClass, Set<Tool> classTools) {
        Set<ToolCategory> allowedCategories = playerClass.getToolChoiceCategories();
        int requiredClassTools = allowedCategories.isEmpty() ? 0 : playerClass.getToolChoiceCount();

        if (classTools.size() != requiredClassTools) {
            throw new InvalidCharacterException(
                    "Class " + playerClass.getName() + " requires " + requiredClassTools
                            + " tool proficiency choice(s), but " + classTools.size() + " were provided.");
        }
        for (Tool tool : classTools) {
            if (!allowedCategories.contains(tool.getToolCategory())) {
                throw new InvalidCharacterException(
                        "Tool " + tool + " is not in an allowed category for class " + playerClass.getName()
                                + ". Allowed: " + allowedCategories);
            }
        }
    }

    private List<WeaponDef> resolveAndValidateWeapons(List<String> weaponIds) {
        if (weaponIds == null || weaponIds.isEmpty()) {
            return List.of();
        }

        Map<String, WeaponDef> weaponMap = weaponDefRepository.findAllById(weaponIds).stream()
                .collect(Collectors.toMap(WeaponDef::getId, Function.identity()));

        for (String id : weaponIds) {
            if (!weaponMap.containsKey(id)) {
                throw new InvalidCharacterException("Weapon with id: " + id + " does not exist.");
            }
        }

        return weaponIds.stream().map(weaponMap::get).toList();
    }

    private void validateCantripsAndSpells(CreateCharacterRequest request, ClassDef playerClass) {

        Set<String> requestCantrips = request.cantrips() != null ? request.cantrips() : Set.of();
        Set<String> requestSpells = request.spells() != null ? request.spells() : Set.of();

        if(playerClass.getSpellCasterType() == SpellCasterType.NONE && (!requestCantrips.isEmpty() || !requestSpells.isEmpty())) {
            throw new InvalidCharacterException("The class: " + playerClass.getName() + " doesn't have spells.");
        }
        if(playerClass.getSpellCasterType() == SpellCasterType.HALF_CASTER && !requestCantrips.isEmpty()) {
            throw new InvalidCharacterException("The class: " + playerClass.getName() + " doesn't have cantrips.");
        }

        if(playerClass.getSpellCasterType() == SpellCasterType.NONE) {
            return;
        }

        ClassSpellProgression classSpellProgression = classSpellProgressionRepository.findById(new ClassSpellProgressionId(playerClass.getId(), request.level()))
                .orElseThrow(()->new InvalidCharacterException("This class: " + playerClass.getName() + " does not have spell progression."));

        if(requestCantrips.size() > classSpellProgression.getCantripCount()) {
            throw new InvalidCharacterException("Too many cantrips selected. You selected: " + requestCantrips.size() + ", but maximum available is: " + classSpellProgression.getCantripCount());
        }
        if(requestSpells.size() > classSpellProgression.getSpellCount()) {
            throw new InvalidCharacterException("Too many spells selected. You selected: " + requestSpells.size() + ", but maximum available is: " + classSpellProgression.getSpellCount());
        }

        for(String cantripId : requestCantrips) {
            SpellDef cantrip = spellDefRepository.findById(cantripId).orElseThrow(()->new InvalidCharacterException("Spell with id: " + cantripId + " does not exist."));
            if(cantrip.getSpellLevel() != 0) {
                throw new InvalidCharacterException("Selected spell: " + cantrip.getName() + " is not a cantrip.");
            }
            if(!cantrip.getClasses().contains(playerClass.getId())) {
                throw new InvalidCharacterException("Selected spell: " + cantrip.getName() + " is not available for this class.");
            }
        }

        List<Integer> spellSlots = SpellSlotTables.getSlotsPerLevel(playerClass.getSpellCasterType(), request.level());
        int maxSpellLevel = 0;
        for(int i = 0; i < spellSlots.size(); i++) {
            if(spellSlots.get(i) != 0) {
                maxSpellLevel = i + 1;
            }
        }
        for(String spellId : requestSpells) {
            SpellDef spell = spellDefRepository.findById(spellId).orElseThrow(()->new InvalidCharacterException("Spell with id: " + spellId + " does not exist."));
            if(spell.getSpellLevel() > maxSpellLevel) {
                throw new InvalidCharacterException("You cannot select this spell: " + spell.getName() + " since you do not have the required level spell slot.");
            }
            if(spell.getSpellLevel() == 0) {
                throw new InvalidCharacterException("The selected spell: " + spell.getName() + " is a cantrip.");
            }
            if(!spell.getClasses().contains(playerClass.getId())) {
                throw new InvalidCharacterException("Selected spell: " + spell.getName() + " is not available for this class.");
            }
        }
    }

    private void applyBackgroundAbilityBonuses(CreateCharacterRequest request, PlayerCharacter createdCharacter, BackgroundDef playerBackground) {
        for (Map.Entry<Ability, Integer> e : request.backgroundAbilityBonuses().entrySet()) {
            createdCharacter.addAbilityScoreModifier(e.getKey(), e.getValue(), "BACKGROUND:" + playerBackground.getId());
        }
    }

    private void applyBackgroundSkillProficiencies(PlayerCharacter createdCharacter, BackgroundDef playerBackground) {
        for (Skill skill : playerBackground.getSkills()) {
            createdCharacter.addSkillProficiencyGrant(skill, ProficiencyLevel.PROFICIENT, "BACKGROUND:" + playerBackground.getId());
        }
    }

    private void applyClassSkillProficiencies(CreateCharacterRequest request, PlayerCharacter createdCharacter, ClassDef playerClass) {
        for (Skill skill : request.classSkills()) {
            createdCharacter.addSkillProficiencyGrant(skill, ProficiencyLevel.PROFICIENT, "CLASS:" + playerClass.getId());
        }
    }

    private void applyBackgroundAndClassToolProficiencies(CreateCharacterRequest request, PlayerCharacter createdCharacter, BackgroundDef playerBackground, ClassDef playerClass, Set<Tool> classTools) {
        createdCharacter.addToolProficiencyGrant(request.backgroundTool() == null ? playerBackground.getTool() : request.backgroundTool(), "BACKGROUND:" + playerBackground.getId());

        for (Tool t : playerClass.getFixedToolProficiencies()) {
            createdCharacter.addToolProficiencyGrant(t, "CLASS:" + playerClass.getId());
        }

        if (!classTools.isEmpty()) {
            for (Tool t : classTools) {
                createdCharacter.addToolProficiencyGrant(t, "CLASS:" + playerClass.getId());
            }
        }
    }

    private void applyClassArmorTraining(PlayerCharacter createdCharacter, ClassDef playerClass) {
        for (ArmorCategory ac : playerClass.getArmorTraining()) {
            createdCharacter.addArmorTrainingGrant(ac, "CLASS:" + playerClass.getId());
        }
    }

    private void applyPreparedSpellsAndCantrips(PlayerCharacter createdCharacter, CreateCharacterRequest request) {
        if(request.cantrips() != null) {
            for(SpellDef cantrip : spellDefRepository.findAllById(request.cantrips())) {
                createdCharacter.addPreparedSpellOrCantrip(cantrip);
            }
        }
        if(request.spells() != null) {
            for(SpellDef spell : spellDefRepository.findAllById(request.spells())) {
                createdCharacter.addPreparedSpellOrCantrip(spell);
            }
        }
    }

    @Override
    public CharacterSheetResponse getCharacterSheet(Long id) {
        PlayerCharacter foundCharacter = playerCharacterRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Character with id: " + id + " does not exist."));
        CharacterInput input = CharacterInputMapper.toInput(foundCharacter);
        CalculatedStats stats = CharacterCalculator.calculate(input);
        Set<Tool> toolProficiencies = collectToolProficiencies(foundCharacter);
        Set<ArmorCategory> armorTraining = collectArmorTraining(foundCharacter);
        List<WeaponTrainingRuleFacts> weaponTraining = CharacterInputMapper.toWeaponTrainingFacts(foundCharacter.getCharacterClass().getWeaponTraining());
        List<CarriedWeaponResponse> carriedWeapons = collectCarriedWeapons(foundCharacter, stats);
        List<Integer> spellSlots = SpellSlotTables.getSlotsPerLevel(foundCharacter.getCharacterClass().getSpellCasterType(), foundCharacter.getLevel());

        List<SpellResponse> preparedCantrips = collectPreparedCantrips(foundCharacter);
        List<SpellResponse> preparedSpells = collectPreparedSpells(foundCharacter);

        return new CharacterSheetResponse(
                foundCharacter.getId(),
                foundCharacter.getName(),
                foundCharacter.getLevel(),
                foundCharacter.getSpecies().getName(),
                foundCharacter.getCharacterClass().getName(),
                foundCharacter.getBackground().getName(),
                stats,
                toolProficiencies,
                armorTraining,
                weaponTraining,
                carriedWeapons,
                spellSlots,
                preparedCantrips,
                preparedSpells
        );
    }

    private Set<Tool> collectToolProficiencies(PlayerCharacter foundCharacter) {
        return foundCharacter.getToolProficiencyGrants().stream()
                .map(ToolProficiencyGrant::getTool)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(Tool.class)));
    }

    private Set<ArmorCategory> collectArmorTraining(PlayerCharacter foundCharacter) {
        return foundCharacter.getArmorTrainingGrants().stream()
                .map(ArmorTrainingGrant::getArmorCategory)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(ArmorCategory.class)));
    }

    private List<CarriedWeaponResponse> collectCarriedWeapons(PlayerCharacter foundCharacter, CalculatedStats stats) {
        List<CarriedWeapon> sortedWeapons = foundCharacter
                .getCarriedWeapons()
                .stream()
                .sorted(Comparator.comparing((CarriedWeapon cw) -> cw.getWeapon().getName())
                        .thenComparing(CarriedWeapon::getId, Comparator.nullsFirst(Comparator.naturalOrder())))
                .toList();

        List<CarriedWeaponResponse> carriedWeapons = new ArrayList<>();
        for (CarriedWeapon cw : sortedWeapons) {
            WeaponModifiers weaponModifiers = stats.carriedWeaponModifiers().get(cw.getId());

            Set<WeaponProperty> properties = EnumSet.noneOf(WeaponProperty.class);
            properties.addAll(cw.getWeapon().getWeaponProperties());

            carriedWeapons.add(new CarriedWeaponResponse(
                    cw.getId(), cw.getWeapon().getName(),
                    weaponModifiers.hitModifier(),
                    cw.getWeapon().getDamageDice(),
                    weaponModifiers.damageModifier(),
                    cw.getWeapon().getDamageType(), cw.getWeapon().getWeaponRange(),
                    cw.getWeapon().getVersatileDamageDice(), properties,
                    cw.getWeapon().getWeaponMastery(),
                    cw.getWeapon().getWeaponMastery().getDescription()
            ));
        }
        return carriedWeapons;
    }

    private List<SpellResponse> collectPreparedCantrips(PlayerCharacter foundCharacter) {
        List<SpellDef> sortedCantrips = foundCharacter
                .getPreparedSpellsAndCantrips()
                .stream()
                .filter(spell -> spell.getSpellLevel() == 0)
                .sorted(Comparator.comparing(SpellDef::getName)
                        .thenComparing(SpellDef::getId, Comparator.nullsFirst(Comparator.naturalOrder())))
                .toList();

        List<SpellResponse> preparedCantrips = new ArrayList<>();
        for (SpellDef spell : sortedCantrips) {
            preparedCantrips.add(rulesMapper.toResponse(spell));
        }
        return preparedCantrips;
    }

    private List<SpellResponse> collectPreparedSpells(PlayerCharacter foundCharacter) {
        List<SpellDef> sortedSpells = foundCharacter
                .getPreparedSpellsAndCantrips()
                .stream()
                .filter(spell -> spell.getSpellLevel() > 0)
                .sorted(Comparator.comparingInt(SpellDef::getSpellLevel)
                        .thenComparing(SpellDef::getName)
                        .thenComparing(SpellDef::getId, Comparator.nullsFirst(Comparator.naturalOrder())))
                .toList();

        List<SpellResponse> preparedSpells = new ArrayList<>();
        for (SpellDef spell : sortedSpells) {
            preparedSpells.add(rulesMapper.toResponse(spell));
        }
        return preparedSpells;
    }

    @Override
    public Page<CharacterSummary> getCharacters(Pageable pageable) {
        return playerCharacterRepository.findAll(pageable)
                .map(c -> new CharacterSummary(
                        c.getId(), c.getName(), c.getLevel(),
                        c.getCharacterClass().getName(),
                        c.getSpecies().getName(),
                        c.getBackground().getName()));
    }

    @Override
    @Transactional
    public void deleteCharacter(Long id) {
        if (!playerCharacterRepository.existsById(id)) {
            throw new EntityNotFoundException("Character with id: " + id + " does not exist.");
        }
        playerCharacterRepository.deleteById(id);
    }

    @Override
    @Transactional
    public void addCarriedWeapon(Long characterId, String weaponId) {
        PlayerCharacter foundCharacter = playerCharacterRepository.findById(characterId).orElseThrow(() -> new InvalidCharacterException("The character with id: " + characterId + " does not exist."));
        WeaponDef foundWeapon = weaponDefRepository.findById(weaponId).orElseThrow(() -> new InvalidCharacterException("The weapon you want to add: " + weaponId + " does not exist."));
        foundCharacter.addCarriedWeapon(foundWeapon);
    }

    @Override
    @Transactional
    public void deleteCarriedWeapon(Long characterId, Long carriedWeaponId) {
        PlayerCharacter foundCharacter = playerCharacterRepository.findById(characterId).orElseThrow(() -> new InvalidCharacterException("The character with id: " + characterId + " does not exist."));
        boolean removed = foundCharacter.getCarriedWeapons().removeIf(w -> w.getId().equals(carriedWeaponId));

        if (!removed) {
            throw new InvalidCharacterException("The weapon with id: " + carriedWeaponId + " does not exist.");
        }
    }
}
