-- ============================================================================
-- KINHEARTH: Tier 5 Progression, 60-Entry Pet Matrix, Runes & 4 Hero Skills
-- ============================================================================

-- 1. Pet Ascension & Codex Ascended Discovery Flags
alter table public.pets
    add column if not exists is_ascended boolean not null default false;

alter table public.tribe_fusion_codex
    add column if not exists ascended_discovered boolean not null default false;

-- 2. Gear Rune Sockets (T3-T4: 1 socket, T5: 2 sockets)
alter table public.player_equipment
    add column if not exists socketed_runes text[] not null default '{}';

-- 3. Expand player_skills skill_key check constraint to support 4 Hero Skills
--    ('foraging', 'slaying', 'forging', 'bonding') alongside legacy keys.
do $$
declare
    v_constraint_name text;
begin
    for v_constraint_name in
        select c.conname
          from pg_constraint c
          join pg_class t on t.oid = c.conrelid
          join pg_namespace n on n.oid = t.relnamespace
         where n.nspname = 'public'
           and t.relname = 'player_skills'
           and c.contype = 'c'
           and pg_get_constraintdef(c.oid) ilike '%skill_key%'
    loop
        execute format('alter table public.player_skills drop constraint if exists %I', v_constraint_name);
    end loop;

    alter table public.player_skills
        add constraint player_skills_skill_key_check check (
            skill_key in (
                'foraging',
                'slaying',
                'forging',
                'bonding',
                'woodcutting',
                'mining',
                'herbalism',
                'combat',
                'beast_taming',
                'crafting'
            )
        );
end $$;

-- 4. Atomic RPC: Ascend an Adult Max-Bond Pet using Starlight Shards + Essence
create or replace function public.ascend_tribe_pet(
    p_tribe_id uuid,
    p_pet_id uuid,
    p_essence_key text,
    p_essence_cost int,
    p_shard_cost int,
    p_new_traits jsonb
) returns public.pets language plpgsql security definer
set search_path = public as $$
declare
    v_player_id uuid := public.current_player_id();
    v_pet public.pets;
begin
    if v_player_id is null then
        raise exception 'Not authenticated';
    end if;

    if not public.is_tribe_member(p_tribe_id) then
        raise exception 'Not a member of this tribe';
    end if;

    if p_essence_cost < 0 or p_shard_cost < 0 then
        raise exception 'Ascension costs cannot be negative';
    end if;

    select p.*
      into v_pet
      from public.pets p
      join public.pet_custody pc on pc.pet_id = p.id
     where p.id = p_pet_id
       and p.origin_tribe_id = p_tribe_id
       and pc.tribe_id = p_tribe_id
       and p.stage = 'adult'
       and p.level >= 50
       and p.is_ascended = false
     for update of p;

    if not found then
        raise exception 'Pet must be an un-ascended Adult at Lv.50 Max Bond in your tribe';
    end if;

    if p_shard_cost > 0 then
        update public.player_inventory
           set quantity = quantity - p_shard_cost
         where player_id = v_player_id
           and item_key = 'starlight_shard'
           and quantity >= p_shard_cost;
        if not found then
            raise exception 'Insufficient Starlight Shards';
        end if;
    end if;

    if p_essence_cost > 0 then
        update public.player_inventory
           set quantity = quantity - p_essence_cost
         where player_id = v_player_id
           and item_key = p_essence_key
           and quantity >= p_essence_cost;
        if not found then
            raise exception 'Insufficient elemental essence (%)', p_essence_key;
        end if;
    end if;

    update public.pets
       set is_ascended = true,
           traits = coalesce(p_new_traits, traits)
     where id = p_pet_id
     returning * into v_pet;

    insert into public.tribe_fusion_codex (
        tribe_id,
        result_species,
        parent_a_species,
        parent_b_species,
        discovered_by_player_id,
        ascended_discovered
    )
    values (
        p_tribe_id,
        v_pet.species,
        v_pet.species,
        v_pet.species,
        v_player_id,
        true
    )
    on conflict (tribe_id, result_species) do update
        set ascended_discovered = true;

    return v_pet;
end;
$$;

grant execute on function public.ascend_tribe_pet(uuid, uuid, text, int, int, jsonb) to authenticated;

-- 5. Atomic RPC: Socket or Unsocket an Elemental Rune on Equipped Gear
create or replace function public.set_equipment_runes(
    p_slot text,
    p_socketed_runes text[],
    p_consumed_rune_key text default null,
    p_refunded_rune_key text default null
) returns public.player_equipment language plpgsql security definer
set search_path = public as $$
declare
    v_player_id uuid := public.current_player_id();
    v_updated public.player_equipment;
begin
    if v_player_id is null then
        raise exception 'Not authenticated';
    end if;

    if p_consumed_rune_key is not null then
        update public.player_inventory
           set quantity = quantity - 1
         where player_id = v_player_id
           and item_key = p_consumed_rune_key
           and quantity >= 1;
        if not found then
            raise exception 'Rune % not found in inventory', p_consumed_rune_key;
        end if;
    end if;

    if p_refunded_rune_key is not null then
        insert into public.player_inventory (player_id, item_key, quantity)
        values (v_player_id, p_refunded_rune_key, 1)
        on conflict (player_id, item_key) do update
            set quantity = public.player_inventory.quantity + 1;
    end if;

    update public.player_equipment
       set socketed_runes = coalesce(p_socketed_runes, '{}')
     where player_id = v_player_id
       and slot = p_slot
     returning * into v_updated;

    if not found then
        raise exception 'No item equipped in slot %', p_slot;
    end if;

    return v_updated;
end;
$$;

grant execute on function public.set_equipment_runes(text, text[], text, text) to authenticated;
