create table spell_def (
    id              varchar(100)    primary key,
    name            varchar(100)    not null,
    spell_level     int             not null,
    spell_school    varchar(20)     not null,
    casting_time    text            not null,
    spell_range     varchar(30)     not null,
    components      text            not null,
    duration        varchar(100)    not null,
    description     text            not null,
    source          varchar(20)     not null,
    constraint chk_spell_level_range check (spell_level BETWEEN 0 AND 9)
);

create table spell_def_classes (
    spell_def_id    varchar(100)    not null references spell_def(id),
    class_def_id    varchar(50)     not null references class_def(id),
    primary key (spell_def_id, class_def_id)
);

create index idx_spell_classes_class_id on spell_def_classes(class_def_id);

-- Seed spells
insert into spell_def (id, name, spell_level, spell_school, casting_time, spell_range, components, duration, description, source)
values
    ('fire-bolt', 'Fire Bolt', 0, 'EVOCATION', 'Action', '120 feet', 'V, S', 'Instantaneous', 'You hurl a mote of fire at a creature or object within range.', 'PHB2024'),
    ('sacred-flame', 'Sacred Flame', 0, 'EVOCATION', 'Action', '60 feet', 'V, S', 'Instantaneous', 'Flame-like radiance descends on a creature that you can see within range.', 'PHB2024'),
    ('light', 'Light', 0, 'EVOCATION', 'Action', 'Touch', 'V, M (a firefly or phosphorescent moss)', '1 hour', 'You touch one Large or smaller object that isn''t being worn or carried by someone else. Until the spell ends, the object sheds Bright Light.', 'PHB2024'),
    ('detect-magic', 'Detect Magic', 1, 'DIVINATION', 'Action', 'Self', 'V, S', 'Concentration, up to 10 minutes', 'For the duration, you sense the presence of magic within 30 feet of you.', 'PHB2024'),
    ('mage-armor', 'Mage Armor', 1, 'ABJURATION', 'Action', 'Touch', 'V, S, M (a piece of cured leather)', '8 hours', 'You touch a willing creature who isn''t wearing armor, and a protective magical force surrounds it until the spell ends.', 'PHB2024'),
    ('cure-wounds', 'Cure Wounds', 1, 'ABJURATION', 'Action', 'Touch', 'V, S', 'Instantaneous', 'A creature you touch regains a number of Hit Points equal to 2d8 plus your spellcasting ability modifier.', 'PHB2024'),
    ('guiding-bolt', 'Guiding Bolt', 1, 'EVOCATION', 'Action', '120 feet', 'V, S', '1 round', 'A flash of light streaks toward a creature of your choice within range, dealing Radiant damage and granting Advantage on the next attack roll.', 'PHB2024'),
    ('fireball', 'Fireball', 3, 'EVOCATION', 'Action', '150 feet', 'V, S, M (a tiny ball of bat guano and sulfur)', 'Instantaneous', 'A bright streak flashes from your pointing finger to a point you choose within range and then blossoms with a low roar into an explosion of flame.', 'PHB2024'),
    ('counterspell', 'Counterspell', 3, 'ABJURATION', 'Reaction, which you take when you see a creature within 60 feet of you casting a spell', '60 feet', 'S', 'Instantaneous', 'You attempt to interrupt a creature in the process of casting a spell.', 'PHB2024'),
    ('spirit-guardians', 'Spirit Guardians', 3, 'CONJURATION', 'Action', 'Self', 'V, S, M (a Holy Symbol)', 'Concentration, up to 10 minutes', 'Protective spirits flit around you in a 15-foot Emanation for the duration.', 'PHB2024'),
    ('dispel-magic', 'Dispel Magic', 3, 'ABJURATION', 'Action', '120 feet', 'V, S', 'Instantaneous', 'Choose one creature, object, or magical effect within range. Any ongoing spell of level 3 or lower on the target ends.', 'PHB2024'),
    ('prayer-of-healing', 'Prayer of Healing', 2, 'ABJURATION', '10 minutes', '30 feet', 'V', 'Instantaneous', 'Up to five creatures of your choice that remain within range for the spell''s entire casting gain the benefits of a Short Rest and also regain 2d8 Hit Points. A creature can''t be affected by this spell again until that creature finishes a Long Rest.', 'PHB2024');

insert into spell_def_classes (spell_def_id, class_def_id)
values
-- Wizard-only
    ('fire-bolt', 'wizard'),
    ('mage-armor', 'wizard'),
    ('fireball', 'wizard'),
    ('counterspell', 'wizard'),

-- Cleric-only
    ('sacred-flame', 'cleric'),
    ('cure-wounds', 'cleric'),
    ('guiding-bolt', 'cleric'),
    ('spirit-guardians', 'cleric'),
    ('prayer-of-healing', 'cleric'),

-- Shared wizard and cleric
    ('light', 'wizard'),
    ('light', 'cleric'),
    ('detect-magic', 'wizard'),
    ('detect-magic', 'cleric'),
    ('dispel-magic', 'wizard'),
    ('dispel-magic', 'cleric');