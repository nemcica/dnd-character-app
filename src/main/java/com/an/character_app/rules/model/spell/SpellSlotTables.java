package com.an.character_app.rules.model.spell;

import java.util.List;
import java.util.Map;

public final class SpellSlotTables {

    private static final Map<Integer, List<Integer>> FULL_CASTER_TABLE = Map.ofEntries(
            Map.entry(1, List.of(2, 0, 0, 0, 0, 0, 0, 0, 0)),
            Map.entry(2, List.of(3, 0, 0, 0, 0, 0, 0, 0, 0)),
            Map.entry(3, List.of(4, 2, 0, 0, 0, 0, 0, 0, 0)),
            Map.entry(4, List.of(4, 3, 0, 0, 0, 0, 0, 0, 0)),
            Map.entry(5, List.of(4, 3, 2, 0, 0, 0, 0, 0, 0)),
            Map.entry(6, List.of(4, 3, 3, 0, 0, 0, 0, 0, 0)),
            Map.entry(7, List.of(4, 3, 3, 1, 0, 0, 0, 0, 0)),
            Map.entry(8, List.of(4, 3, 3, 2, 0, 0, 0, 0, 0)),
            Map.entry(9, List.of(4, 3, 3, 3, 1, 0, 0, 0, 0)),
            Map.entry(10, List.of(4, 3, 3, 3, 2, 0, 0, 0, 0)),
            Map.entry(11, List.of(4, 3, 3, 3, 2, 1, 0, 0, 0)),
            Map.entry(12, List.of(4, 3, 3, 3, 2, 1, 0, 0, 0)),
            Map.entry(13, List.of(4, 3, 3, 3, 2, 1, 1, 0, 0)),
            Map.entry(14, List.of(4, 3, 3, 3, 2, 1, 1, 0, 0)),
            Map.entry(15, List.of(4, 3, 3, 3, 2, 1, 1, 1, 0)),
            Map.entry(16, List.of(4, 3, 3, 3, 2, 1, 1, 1, 0)),
            Map.entry(17, List.of(4, 3, 3, 3, 2, 1, 1, 1, 1)),
            Map.entry(18, List.of(4, 3, 3, 3, 3, 1, 1, 1, 1)),
            Map.entry(19, List.of(4, 3, 3, 3, 3, 2, 1, 1, 1)),
            Map.entry(20, List.of(4, 3, 3, 3, 3, 2, 2, 1, 1))
    );

    private static final Map<Integer, List<Integer>> HALF_CASTER_TABLE = Map.ofEntries(
            Map.entry(1,  List.of(2, 0, 0, 0, 0, 0, 0, 0, 0)),
            Map.entry(2,  List.of(2, 0, 0, 0, 0, 0, 0, 0, 0)),
            Map.entry(3,  List.of(3, 0, 0, 0, 0, 0, 0, 0, 0)),
            Map.entry(4,  List.of(3, 0, 0, 0, 0, 0, 0, 0, 0)),
            Map.entry(5,  List.of(4, 2, 0, 0, 0, 0, 0, 0, 0)),
            Map.entry(6,  List.of(4, 2, 0, 0, 0, 0, 0, 0, 0)),
            Map.entry(7,  List.of(4, 3, 0, 0, 0, 0, 0, 0, 0)),
            Map.entry(8,  List.of(4, 3, 0, 0, 0, 0, 0, 0, 0)),
            Map.entry(9,  List.of(4, 3, 2, 0, 0, 0, 0, 0, 0)),
            Map.entry(10, List.of(4, 3, 2, 0, 0, 0, 0, 0, 0)),
            Map.entry(11, List.of(4, 3, 3, 0, 0, 0, 0, 0, 0)),
            Map.entry(12, List.of(4, 3, 3, 0, 0, 0, 0, 0, 0)),
            Map.entry(13, List.of(4, 3, 3, 1, 0, 0, 0, 0, 0)),
            Map.entry(14, List.of(4, 3, 3, 1, 0, 0, 0, 0, 0)),
            Map.entry(15, List.of(4, 3, 3, 2, 0, 0, 0, 0, 0)),
            Map.entry(16, List.of(4, 3, 3, 2, 0, 0, 0, 0, 0)),
            Map.entry(17, List.of(4, 3, 3, 3, 1, 0, 0, 0, 0)),
            Map.entry(18, List.of(4, 3, 3, 3, 1, 0, 0, 0, 0)),
            Map.entry(19, List.of(4, 3, 3, 3, 2, 0, 0, 0, 0)),
            Map.entry(20, List.of(4, 3, 3, 3, 2, 0, 0, 0, 0))
    );

    private static final Map<Integer, List<Integer>> PACT_MAGIC_TABLE = Map.ofEntries(
            Map.entry(1,  List.of(1, 0, 0, 0, 0, 0, 0, 0, 0)),
            Map.entry(2,  List.of(2, 0, 0, 0, 0, 0, 0, 0, 0)),
            Map.entry(3,  List.of(0, 2, 0, 0, 0, 0, 0, 0, 0)),
            Map.entry(4,  List.of(0, 2, 0, 0, 0, 0, 0, 0, 0)),
            Map.entry(5,  List.of(0, 0, 2, 0, 0, 0, 0, 0, 0)),
            Map.entry(6,  List.of(0, 0, 2, 0, 0, 0, 0, 0, 0)),
            Map.entry(7,  List.of(0, 0, 0, 2, 0, 0, 0, 0, 0)),
            Map.entry(8,  List.of(0, 0, 0, 2, 0, 0, 0, 0, 0)),
            Map.entry(9,  List.of(0, 0, 0, 0, 2, 0, 0, 0, 0)),
            Map.entry(10, List.of(0, 0, 0, 0, 2, 0, 0, 0, 0)),
            Map.entry(11, List.of(0, 0, 0, 0, 3, 0, 0, 0, 0)),
            Map.entry(12, List.of(0, 0, 0, 0, 3, 0, 0, 0, 0)),
            Map.entry(13, List.of(0, 0, 0, 0, 3, 0, 0, 0, 0)),
            Map.entry(14, List.of(0, 0, 0, 0, 3, 0, 0, 0, 0)),
            Map.entry(15, List.of(0, 0, 0, 0, 3, 0, 0, 0, 0)),
            Map.entry(16, List.of(0, 0, 0, 0, 3, 0, 0, 0, 0)),
            Map.entry(17, List.of(0, 0, 0, 0, 4, 0, 0, 0, 0)),
            Map.entry(18, List.of(0, 0, 0, 0, 4, 0, 0, 0, 0)),
            Map.entry(19, List.of(0, 0, 0, 0, 4, 0, 0, 0, 0)),
            Map.entry(20, List.of(0, 0, 0, 0, 4, 0, 0, 0, 0))
    );

    private SpellSlotTables() {}

    public static List<Integer> getSlotsPerLevel(SpellCasterType type, int level) {
        if (level < 1 || level > 20) {
            return List.of();
        }

        return switch (type) {
            case FULL_CASTER  -> FULL_CASTER_TABLE.get(level);
            case HALF_CASTER  -> HALF_CASTER_TABLE.get(level);
            case PACT_MAGIC -> PACT_MAGIC_TABLE.get(level);
            case NONE -> List.of();
        };
    }

    public static Map<Integer, List<Integer>> getSpellSlotTable(SpellCasterType type) {
        return switch (type) {
            case FULL_CASTER -> FULL_CASTER_TABLE;
            case HALF_CASTER -> HALF_CASTER_TABLE;
            case PACT_MAGIC -> PACT_MAGIC_TABLE;
            case NONE -> Map.of();
        };
    }
}
