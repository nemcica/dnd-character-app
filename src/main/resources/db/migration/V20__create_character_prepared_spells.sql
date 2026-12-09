create table character_prepared_spells_and_cantrips (
    player_character_id     bigint          not null references player_character(id) on delete cascade,
    spell_def_id                varchar(100)    not null references spell_def(id),
    primary key(player_character_id, spell_def_id)
);