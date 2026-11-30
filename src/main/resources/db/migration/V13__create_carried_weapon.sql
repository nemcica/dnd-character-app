create table carried_weapon(
    id                  bigint      generated always as identity primary key,
    player_character_id bigint      not null references player_character(id) on delete cascade,
    weapon_def_id       varchar(50) not null references weapon_def(id)
);

create index idx_carried_weapon_character on carried_weapon(player_character_id);