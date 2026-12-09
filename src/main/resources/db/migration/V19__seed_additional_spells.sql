insert into spell_def (id, name, spell_level, spell_school, casting_time, spell_range, components, duration, description, source)
values
    -- Cantrips (Level 0)
    ('mage-hand', 'Mage Hand', 0, 'CONJURATION', 'Action', '30 feet', 'V, S', '1 minute', 'A spectral, floating hand appears at a point you choose within range.', 'PHB2024'),
    ('thaumaturgy', 'Thaumaturgy', 0, 'TRANSMUTATION', 'Action', '30 feet', 'V', 'Up to 1 minute', 'You manifest a minor wonder, a sign of supernatural power, within range.', 'PHB2024'),
    ('toll-the-dead', 'Toll the Dead', 0, 'NECROMANCY', 'Action', '60 feet', 'V, S', 'Instantaneous', 'You point at one creature you can see within range, and the single chime of a dolorous bell is audible within 10 feet of the target.', 'PHB2024'),

    -- Level 1
    ('shield', 'Shield', 1, 'ABJURATION', 'Reaction, which you take when you are hit by an attack roll or targeted by the Magic Missile spell', 'Self', 'V, S', '1 round', 'An imperceptible barrier of magical force appears and protects you. Until the start of your next turn, you have a +5 bonus to AC.', 'PHB2024'),
    ('bless', 'Bless', 1, 'ENCHANTMENT', 'Action', '30 feet', 'V, S, M (a Holy Symbol worth 5+ GP)', 'Concentration, up to 1 minute', 'You bless up to three creatures within range. Whenever a target makes an attack roll or a saving throw before the spell ends, the target adds 1d4 to the roll.', 'PHB2024'),
    ('healing-word', 'Healing Word', 1, 'ABJURATION', 'Bonus Action', '60 feet', 'V', 'Instantaneous', 'A creature of your choice that you can see within range regains Hit Points equal to 2d4 plus your spellcasting ability modifier.', 'PHB2024'),

    -- Level 2
    ('misty-step', 'Misty Step', 2, 'CONJURATION', 'Bonus Action', 'Self', 'V', 'Instantaneous', 'Briefly surrounded by silvery mist, you teleport up to 30 feet to an unoccupied space you can see.', 'PHB2024'),
    ('hold-person', 'Hold Person', 2, 'ENCHANTMENT', 'Action', '60 feet', 'V, S, M (a straight piece of iron)', 'Concentration, up to 1 minute', 'Choose a Humanoid that you can see within range. The target must succeed on a Wisdom saving throw or have the Paralyzed condition for the duration.', 'PHB2024'),
    ('spiritual-weapon', 'Spiritual Weapon', 2, 'EVOCATION', 'Bonus Action', '60 feet', 'V, S', 'Concentration, up to 1 minute', 'You create a floating, spectral force that resembles a weapon of your choice and lasts for the duration.', 'PHB2024'),

    -- Level 3
    ('revivify', 'Revivify', 3, 'NECROMANCY', 'Action', 'Touch', 'V, S, M (a diamond worth 300+ GP, which the spell consumes)', 'Instantaneous', 'You touch a creature that has died within the last minute. That creature revives with 1 Hit Point.', 'PHB2024'),
    ('fly', 'Fly', 3, 'TRANSMUTATION', 'Action', 'Touch', 'V, S, M (a wing feather)', 'Concentration, up to 10 minutes', 'You touch a willing creature. For the duration, the target gains a Fly Speed of 60 feet and can hover. When the spell ends, the target falls if it is still aloft unless it can stop the fall.', 'PHB2024');

insert into spell_def_classes (spell_def_id, class_def_id)
values
    -- Wizard-only
    ('mage-hand', 'wizard'),
    ('shield', 'wizard'),
    ('misty-step', 'wizard'),
    ('fly', 'wizard'),

    -- Cleric-only
    ('thaumaturgy', 'cleric'),
    ('bless', 'cleric'),
    ('healing-word', 'cleric'),
    ('spiritual-weapon', 'cleric'),
    ('revivify', 'cleric'),

    -- Shared wizard and cleric
    ('toll-the-dead', 'wizard'),
    ('toll-the-dead', 'cleric'),
    ('hold-person', 'wizard'),
    ('hold-person', 'cleric');