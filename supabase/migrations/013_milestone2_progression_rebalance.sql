-- ============================================================================
-- KINHEARTH: Milestone 2 — Progression Tiers, 4-Material Economy,
-- Camp Foraging Slots, Shared Daily Tribe Quests & Trading Lock
-- ============================================================================

-- 1. Expand tribe_buildings to allow 'central_campfire'
alter table public.tribe_buildings drop constraint if exists tribe_buildings_building_key_check;
alter table public.tribe_buildings
    add constraint tribe_buildings_building_key_check check (
        building_key in (
            'blacksmith',
            'alchemy_lab',
            'pet_sanctuary',
            'watchtower',
            'storehouse',
            'central_campfire'
        )
    );

-- 2. Expand pet_custody roles to support 'camp_foraging'
alter table public.pet_custody drop constraint if exists pet_custody_role_check;
alter table public.pet_custody
    add constraint pet_custody_role_check check (
        role in ('active_partner', 'sanctuary', 'expedition', 'camp_foraging')
    );

-- ============================================================================
-- ATOMIC RPC: Upgrade a Tribe Building (Timber, Stone, Iron Ore, Herbs & Shards)
-- ============================================================================
drop function if exists public.upgrade_tribe_building(uuid, text, bigint, bigint, bigint);
drop function if exists public.upgrade_tribe_building(uuid, text, bigint, bigint, bigint, bigint, bigint);

create or replace function public.upgrade_tribe_building(
    p_tribe_id uuid,
    p_building_key text,
    p_wood_cost bigint,
    p_stone_cost bigint,
    p_ore_cost bigint default 0,
    p_berry_cost bigint default 0,
    p_starlight_shard_cost bigint default 0
) returns int
language plpgsql
security definer
set search_path = public
as $$
declare
    v_new_level int;
begin
    if not public.is_tribe_member(p_tribe_id) then
        raise exception 'Not a member of this tribe';
    end if;

    if coalesce(p_wood_cost, 0) < 0
        or coalesce(p_stone_cost, 0) < 0
        or coalesce(p_ore_cost, 0) < 0
        or coalesce(p_berry_cost, 0) < 0
        or coalesce(p_starlight_shard_cost, 0) < 0 then
        raise exception 'Upgrade costs cannot be negative';
    end if;

    if coalesce(p_wood_cost, 0) > 0 then
        update public.tribe_inventory
           set quantity = quantity - p_wood_cost
         where tribe_id = p_tribe_id
           and item_key = 'oak_wood'
           and quantity >= p_wood_cost;
        if not found then
            raise exception 'Insufficient Tribe Oak Wood';
        end if;
    end if;

    if coalesce(p_stone_cost, 0) > 0 then
        update public.tribe_inventory
           set quantity = quantity - p_stone_cost
         where tribe_id = p_tribe_id
           and item_key = 'river_stone'
           and quantity >= p_stone_cost;
        if not found then
            raise exception 'Insufficient Tribe River Stone';
        end if;
    end if;

    if coalesce(p_ore_cost, 0) > 0 then
        update public.tribe_inventory
           set quantity = quantity - p_ore_cost
         where tribe_id = p_tribe_id
           and item_key = 'iron_ore'
           and quantity >= p_ore_cost;
        if not found then
            raise exception 'Insufficient Tribe Iron Ore';
        end if;
    end if;

    if coalesce(p_berry_cost, 0) > 0 then
        update public.tribe_inventory
           set quantity = quantity - p_berry_cost
         where tribe_id = p_tribe_id
           and item_key = 'sunberry'
           and quantity >= p_berry_cost;
        if not found then
            raise exception 'Insufficient Tribe Sunberries';
        end if;
    end if;

    if coalesce(p_starlight_shard_cost, 0) > 0 then
        update public.tribe_inventory
           set quantity = quantity - p_starlight_shard_cost
         where tribe_id = p_tribe_id
           and item_key = 'starlight_shard'
           and quantity >= p_starlight_shard_cost;
        if not found then
            raise exception 'Insufficient Tribe Starlight Shards';
        end if;
    end if;

    insert into public.tribe_buildings (tribe_id, building_key, level, upgraded_at)
    values (p_tribe_id, p_building_key, 2, now())
    on conflict (tribe_id, building_key)
    do update
       set level = public.tribe_buildings.level + 1,
           upgraded_at = now()
    returning level into v_new_level;

    return v_new_level;
end;
$$;

-- ============================================================================
-- ATOMIC RPCs: Camp Foraging Slot Assignment & Partner Guard
-- ============================================================================
create or replace function public.set_active_partner_pet(
    p_tribe_id uuid,
    p_pet_id uuid
) returns void
language plpgsql
security definer
set search_path = public
as $$
declare
    v_player_id uuid := public.current_player_id();
begin
    if not public.is_tribe_member(p_tribe_id) then
        raise exception 'Not a member of this tribe';
    end if;

    update public.pet_custody
       set custodian_player_id = null,
           role = 'sanctuary',
           assigned_at = now()
     where custodian_player_id = v_player_id
       and role = 'active_partner';

    update public.pet_custody
       set custodian_player_id = v_player_id,
           role = 'active_partner',
           assigned_at = now()
     where pet_id = p_pet_id
       and tribe_id = p_tribe_id
       and role not in ('expedition', 'camp_foraging')
       and (custodian_player_id is null or custodian_player_id = v_player_id);

    if not found then
        raise exception 'Pet is unavailable, on an expedition/foraging slot, or held by another member';
    end if;
end;
$$;

create or replace function public.assign_pet_camp_foraging(
    p_tribe_id uuid,
    p_pet_id uuid
) returns void
language plpgsql
security definer
set search_path = public
as $$
declare
    v_player_id uuid := public.current_player_id();
    v_sanctuary_level int := 1;
    v_max_slots int := 2;
    v_used_slots int := 0;
    v_stage text;
begin
    if v_player_id is null then
        raise exception 'Player profile not found';
    end if;

    if not public.is_tribe_member(p_tribe_id) then
        raise exception 'Not a member of this tribe';
    end if;

    select coalesce(level, 1)
      into v_sanctuary_level
      from public.tribe_buildings
     where tribe_id = p_tribe_id
       and building_key = 'pet_sanctuary';

    v_sanctuary_level := coalesce(v_sanctuary_level, 1);
    v_max_slots := case
        when v_sanctuary_level >= 5 then 4
        when v_sanctuary_level >= 3 then 3
        else 2
    end;

    select count(*)
      into v_used_slots
      from public.pet_custody
     where tribe_id = p_tribe_id
       and custodian_player_id = v_player_id
       and role = 'camp_foraging';

    if v_used_slots >= v_max_slots then
        raise exception 'All % Camp Foraging slots are occupied. Upgrade Pet Sanctuary to unlock more!', v_max_slots;
    end if;

    select p.stage
      into v_stage
      from public.pets p
      join public.pet_custody pc on pc.pet_id = p.id
     where p.id = p_pet_id
       and p.origin_tribe_id = p_tribe_id
       and pc.tribe_id = p_tribe_id
       and pc.role = 'sanctuary'
       and pc.custodian_player_id is null
       for update of p, pc;

    if not found then
        raise exception 'Only resting Sanctuary pets can be assigned to Camp Foraging';
    end if;

    if v_stage = 'egg' then
        raise exception 'Hatch this egg before assigning it to Camp Foraging';
    end if;

    update public.pet_custody
       set custodian_player_id = v_player_id,
           role = 'camp_foraging',
           assigned_at = now()
     where pet_id = p_pet_id
       and tribe_id = p_tribe_id;
end;
$$;

create or replace function public.remove_pet_camp_foraging(
    p_tribe_id uuid,
    p_pet_id uuid
) returns void
language plpgsql
security definer
set search_path = public
as $$
declare
    v_player_id uuid := public.current_player_id();
begin
    if v_player_id is null then
        raise exception 'Player profile not found';
    end if;

    if not public.is_tribe_member(p_tribe_id) then
        raise exception 'Not a member of this tribe';
    end if;

    update public.pet_custody
       set custodian_player_id = null,
           role = 'sanctuary',
           assigned_at = now()
     where pet_id = p_pet_id
       and tribe_id = p_tribe_id
       and role = 'camp_foraging'
       and custodian_player_id = v_player_id;
end;
$$;

-- ============================================================================
-- ATOMIC RPC: Pet Fusion with Starlight Shard & Essence Sinks
-- ============================================================================
drop function if exists public.fuse_tribe_pets(uuid, uuid, uuid, text, text, text, jsonb);
drop function if exists public.fuse_tribe_pets(uuid, uuid, uuid, text, text, text, jsonb, bigint, text, bigint);

create or replace function public.fuse_tribe_pets(
    p_tribe_id uuid,
    p_pet_a_id uuid,
    p_pet_b_id uuid,
    p_new_name text,
    p_result_species text,
    p_result_rarity text,
    p_inherited_traits jsonb,
    p_starlight_shard_cost bigint default 0,
    p_essence_item_key text default null,
    p_essence_cost bigint default 0
)
returns public.pets
language plpgsql
security definer
set search_path = public
as $$
declare
    v_player_id uuid := public.current_player_id();
    v_player_name text;
    v_clean_name text := trim(coalesce(p_new_name, ''));
    v_clean_species text := trim(coalesce(p_result_species, ''));
    v_clean_rarity text := lower(trim(coalesce(p_result_rarity, '')));
    v_clean_essence text := nullif(trim(coalesce(p_essence_item_key, '')), '');
    v_species_a text;
    v_species_b text;
    v_rec record;
    v_count int := 0;
    v_new_pet public.pets;
    v_codex_inserted int := 0;
    v_is_new_discovery boolean := false;
begin
    if v_player_id is null then
        raise exception 'Player profile not found';
    end if;

    if not public.is_tribe_member(p_tribe_id) then
        raise exception 'Not a member of this tribe';
    end if;

    if p_pet_a_id is null or p_pet_b_id is null or p_pet_a_id = p_pet_b_id then
        raise exception 'Cannot fuse a pet with itself';
    end if;

    if v_clean_name = '' then
        raise exception 'Hybrid companion name cannot be blank';
    end if;

    if v_clean_species = '' then
        raise exception 'Result species cannot be blank';
    end if;

    if v_clean_rarity not in ('common', 'rare', 'mythic') then
        raise exception 'Invalid result rarity: %', p_result_rarity;
    end if;

    if coalesce(p_starlight_shard_cost, 0) > 0 then
        update public.player_inventory
           set quantity = quantity - p_starlight_shard_cost
         where player_id = v_player_id
           and item_key = 'starlight_shard'
           and quantity >= p_starlight_shard_cost;
        if not found then
            raise exception 'Insufficient Starlight Shards for Pet Fusion';
        end if;
    end if;

    if v_clean_essence is not null and coalesce(p_essence_cost, 0) > 0 then
        update public.player_inventory
           set quantity = quantity - p_essence_cost
         where player_id = v_player_id
           and item_key = v_clean_essence
           and quantity >= p_essence_cost;
        if not found then
            raise exception 'Insufficient % for Pet Fusion', replace(v_clean_essence, '_', ' ');
        end if;
    end if;

    for v_rec in
        select p.id, p.species
          from public.pets p
          join public.pet_custody pc on pc.pet_id = p.id
         where p.id in (p_pet_a_id, p_pet_b_id)
           and p.origin_tribe_id = p_tribe_id
           and pc.tribe_id = p_tribe_id
           and pc.role = 'sanctuary'
           and pc.custodian_player_id is null
           and p.stage = 'adult'
         order by p.id
         for update of p, pc
    loop
        v_count := v_count + 1;
        if v_rec.id = p_pet_a_id then
            v_species_a := v_rec.species;
        elsif v_rec.id = p_pet_b_id then
            v_species_b := v_rec.species;
        end if;
    end loop;

    if v_count <> 2 or v_species_a is null or v_species_b is null then
        raise exception 'Both pets must be Adult companions resting in the Tribe Sanctuary to fuse';
    end if;

    delete from public.pets
     where id in (p_pet_a_id, p_pet_b_id);

    insert into public.pets (
        origin_tribe_id,
        name,
        species,
        stage,
        level,
        rarity,
        traits,
        bond_xp,
        hatch_steps_remaining
    )
    values (
        p_tribe_id,
        v_clean_name,
        v_clean_species,
        'egg',
        1,
        v_clean_rarity,
        coalesce(p_inherited_traits, '[]'::jsonb),
        0,
        case v_clean_rarity
            when 'mythic' then 5000
            when 'rare' then 3500
            else 2000
        end
    )
    returning * into v_new_pet;

    insert into public.pet_custody (pet_id, tribe_id, custodian_player_id, role)
    values (v_new_pet.id, p_tribe_id, null, 'sanctuary');

    insert into public.tribe_fusion_codex (
        tribe_id,
        result_species,
        parent_a_species,
        parent_b_species,
        discovered_by_player_id
    )
    values (
        p_tribe_id,
        v_clean_species,
        v_species_a,
        v_species_b,
        v_player_id
    )
    on conflict (tribe_id, result_species) do nothing;

    get diagnostics v_codex_inserted = row_count;
    v_is_new_discovery := (v_codex_inserted > 0);

    select display_name into v_player_name
      from public.players
     where id = v_player_id;

    insert into public.tribe_activity_log (tribe_id, actor_player_id, event_type, summary)
    values (
        p_tribe_id,
        v_player_id,
        'pet_fused',
        coalesce(v_player_name, 'A Beast-Tamer') || case
            when v_is_new_discovery then ' discovered a mysterious new hybrid egg via Pet Fusion!'
            else ' fused two Adult pets into a ' || replace(v_clean_species, '_', ' ') || ' egg!'
        end
    );

    return v_new_pet;
end;
$$;

-- ============================================================================
-- DISABLE DIRECT PLAYER-TO-PLAYER ITEM TRADING
-- ============================================================================
create or replace function public.send_tribe_gift(
    p_tribe_id uuid,
    p_recipient_id uuid,
    p_item_key text,
    p_quantity bigint,
    p_message text default ''
)
returns public.tribe_gifts
language plpgsql
security definer
set search_path = public
as $$
begin
    raise exception 'Direct player-to-player item trading is disabled to preserve progression pacing';
end;
$$;

-- ============================================================================
-- SHARED DAILY TRIBE QUESTS (2 Cooperative Tribe-Wide Daily Goals)
-- ============================================================================
create table if not exists public.tribe_daily_quests (
    id uuid primary key default gen_random_uuid(),
    tribe_id uuid not null references public.tribes(id) on delete cascade,
    quest_date date not null default current_date,
    slot int not null check (slot in (1, 2)),
    quest_key text not null,
    progress bigint not null default 0 check (progress >= 0),
    target bigint not null check (target > 0),
    claimed_by_player_ids jsonb not null default '[]'::jsonb,
    unique (tribe_id, quest_date, slot)
);

create index if not exists idx_tribe_daily_quests_tribe_date
    on public.tribe_daily_quests (tribe_id, quest_date);

alter table public.tribe_daily_quests enable row level security;

drop policy if exists "tribe_daily_quests_members" on public.tribe_daily_quests;
create policy "tribe_daily_quests_members" on public.tribe_daily_quests
    for all using (public.is_tribe_member(tribe_id))
    with check (public.is_tribe_member(tribe_id));

do $$
begin
    if not exists (
        select 1
        from pg_publication_tables
        where pubname = 'supabase_realtime'
          and schemaname = 'public'
          and tablename = 'tribe_daily_quests'
    ) then
        alter publication supabase_realtime add table public.tribe_daily_quests;
    end if;
end $$;

create or replace function public.ensure_tribe_daily_quests(
    p_tribe_id uuid,
    p_quest_date date default current_date
) returns setof public.tribe_daily_quests
language plpgsql
security definer
set search_path = public
as $$
begin
    if not public.is_tribe_member(p_tribe_id) then
        raise exception 'Not a member of this tribe';
    end if;

    insert into public.tribe_daily_quests (tribe_id, quest_date, slot, quest_key, progress, target)
    values
        (p_tribe_id, p_quest_date, 1, 'tribe_walk_10000_steps', 0, 10000),
        (p_tribe_id, p_quest_date, 2, 'tribe_win_6_bounties', 0, 6)
    on conflict (tribe_id, quest_date, slot) do nothing;

    return query
    select *
      from public.tribe_daily_quests
     where tribe_id = p_tribe_id
       and quest_date = p_quest_date
     order by slot;
end;
$$;

create or replace function public.contribute_tribe_daily_quest(
    p_tribe_id uuid,
    p_quest_date date,
    p_quest_key text,
    p_delta bigint
) returns public.tribe_daily_quests
language plpgsql
security definer
set search_path = public
as $$
declare
    v_quest public.tribe_daily_quests;
begin
    if not public.is_tribe_member(p_tribe_id) then
        raise exception 'Not a member of this tribe';
    end if;

    perform public.ensure_tribe_daily_quests(p_tribe_id, p_quest_date);

    update public.tribe_daily_quests
       set progress = least(target, progress + greatest(0, coalesce(p_delta, 0)))
     where tribe_id = p_tribe_id
       and quest_date = p_quest_date
       and quest_key = p_quest_key
     returning * into v_quest;

    if not found then
        raise exception 'Tribe daily quest % not found', p_quest_key;
    end if;

    return v_quest;
end;
$$;

create or replace function public.claim_tribe_daily_quest_reward(
    p_quest_id uuid,
    p_reward_items jsonb
) returns public.tribe_daily_quests
language plpgsql
security definer
set search_path = public
as $$
declare
    v_player_id uuid := public.current_player_id();
    v_quest public.tribe_daily_quests;
    v_item record;
begin
    if v_player_id is null then
        raise exception 'Player profile not found';
    end if;

    select *
      into v_quest
      from public.tribe_daily_quests
     where id = p_quest_id
       for update;

    if not found then
        raise exception 'Shared daily quest not found';
    end if;

    if not public.is_tribe_member(v_quest.tribe_id) then
        raise exception 'Not a member of this tribe';
    end if;

    if v_quest.progress < v_quest.target then
        raise exception 'Shared Tribe Quest is not yet complete';
    end if;

    if v_quest.claimed_by_player_ids ? (v_player_id::text) then
        raise exception 'You have already claimed this Shared Tribe Quest reward';
    end if;

    update public.tribe_daily_quests
       set claimed_by_player_ids = claimed_by_player_ids || to_jsonb(v_player_id::text)
     where id = p_quest_id
     returning * into v_quest;

    for v_item in
        select key as item_key, (value)::bigint as qty
          from jsonb_each_text(coalesce(p_reward_items, '{}'::jsonb))
    loop
        if coalesce(v_item.qty, 0) > 0 then
            insert into public.player_inventory (player_id, item_key, quantity)
            values (v_player_id, v_item.item_key, v_item.qty)
            on conflict (player_id, item_key)
            do update set quantity = public.player_inventory.quantity + excluded.quantity;
        end if;
    end loop;

    return v_quest;
end;
$$;

-- ============================================================================
-- UPDATE STAMINA RPCs FOR CENTRAL CAMPFIRE, CABIN TIER 3+ & MASTERY PERKS
-- ============================================================================
create or replace function public.spend_campfire_stamina(
    p_cost int,
    p_max_stamina int
) returns int
language plpgsql
security definer
set search_path = public
as $$
declare
    v_player_id uuid := public.current_player_id();
    v_current_stamina int;
    v_last_updated timestamptz;
    v_bed_level int := 1;
    v_cabin_tier int := 1;
    v_cabin_bonus int := 0;
    v_campfire_level int := 1;
    v_max_stamina int;
    v_regen_mult double precision;
    v_exact_interval_secs double precision;
    v_regen_points int;
    v_effective_stamina int;
    v_remaining_stamina int;
    v_new_updated_at timestamptz;
begin
    if v_player_id is null then
        raise exception 'Player profile not found';
    end if;

    if p_cost is null or p_cost <= 0 then
        raise exception 'Stamina cost must be positive';
    end if;

    select campfire_stamina, stamina_updated_at
      into v_current_stamina, v_last_updated
      from public.players
     where id = v_player_id
       for update;

    if not found then
        raise exception 'Player not found';
    end if;

    select least(5, greatest(1, coalesce(cozy_bed_level, 1))),
           least(5, greatest(1, coalesce(cabin_tier, 1)))
      into v_bed_level, v_cabin_tier
      from public.player_homesteads
     where player_id = v_player_id;

    v_bed_level := coalesce(v_bed_level, 1);
    v_cabin_tier := coalesce(v_cabin_tier, 1);
    v_cabin_bonus := case
        when v_cabin_tier >= 5 then 50
        when v_cabin_tier = 4 then 30
        when v_cabin_tier = 3 then 15
        else 0
    end;

    select coalesce(max(tb.level), 1)
      into v_campfire_level
      from public.tribe_buildings tb
      join public.tribe_members tm on tm.tribe_id = tb.tribe_id
     where tm.player_id = v_player_id
       and tb.building_key = 'central_campfire';

    v_max_stamina := 100 + (v_bed_level - 1) * 25 + v_cabin_bonus + greatest(0, coalesce(v_campfire_level, 1) - 1) * 10;
    if p_max_stamina > 0 then
        v_max_stamina := greatest(v_max_stamina, p_max_stamina);
    end if;

    v_regen_mult := 1.0 + (v_bed_level - 1) * 0.10;
    v_exact_interval_secs := 360.0 / v_regen_mult;

    v_regen_points := floor(
        greatest(0.0, extract(epoch from (now() - v_last_updated))) / v_exact_interval_secs
    )::int;

    v_effective_stamina := least(
        v_max_stamina,
        v_current_stamina + greatest(0, v_regen_points)
    );

    if v_effective_stamina < p_cost then
        raise exception 'Insufficient Campfire Stamina (% / % required)',
            v_effective_stamina,
            p_cost;
    end if;

    v_remaining_stamina := v_effective_stamina - p_cost;
    if v_effective_stamina >= v_max_stamina then
        v_new_updated_at := now();
    else
        v_new_updated_at := v_last_updated + make_interval(secs => (v_regen_points * v_exact_interval_secs));
    end if;

    update public.players
       set campfire_stamina = v_remaining_stamina,
           stamina_updated_at = v_new_updated_at
     where id = v_player_id;

    return v_remaining_stamina;
end;
$$;

-- ============================================================================
-- ROLE PRIVILEGES FOR POSTGREST (authenticated)
-- ============================================================================
grant select, insert, update, delete on table public.tribe_daily_quests to authenticated;

grant execute on function public.upgrade_tribe_building(uuid, text, bigint, bigint, bigint, bigint, bigint) to authenticated;
grant execute on function public.set_active_partner_pet(uuid, uuid) to authenticated;
grant execute on function public.assign_pet_camp_foraging(uuid, uuid) to authenticated;
grant execute on function public.remove_pet_camp_foraging(uuid, uuid) to authenticated;
grant execute on function public.fuse_tribe_pets(uuid, uuid, uuid, text, text, text, jsonb, bigint, text, bigint) to authenticated;
grant execute on function public.ensure_tribe_daily_quests(uuid, date) to authenticated;
grant execute on function public.contribute_tribe_daily_quest(uuid, date, text, bigint) to authenticated;
grant execute on function public.claim_tribe_daily_quest_reward(uuid, jsonb) to authenticated;
grant execute on function public.spend_campfire_stamina(int, int) to authenticated;
