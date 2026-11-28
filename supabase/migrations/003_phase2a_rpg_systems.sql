-- ============================================================================
-- KINHEARTH: Phase 2A — Skills, Multi-Choice Equipment & Tribe Buildings
-- ============================================================================
-- 1. Usage-Based Player Skills (Woodcutting, Mining, Herbalism, Combat, Beast-Taming, Crafting)
create table public.player_skills (
    player_id uuid not null references public.players(id) on delete cascade,
    skill_key text not null check (
        skill_key in (
            'woodcutting',
            'mining',
            'herbalism',
            'combat',
            'beast_taming',
            'crafting'
        )
    ),
    level int not null default 1 check (level >= 1),
    xp bigint not null default 0 check (xp >= 0),
    primary key (player_id, skill_key)
);
-- 2. Equipped Gear per Slot (Distinct craftable items with stat trade-offs)
create table public.player_equipment (
    player_id uuid not null references public.players(id) on delete cascade,
    slot text not null check (slot in ('weapon', 'armor', 'boots', 'relic')),
    item_key text not null,
    -- e.g., 'swiftleaf_boots', 'ironshod_greaves', 'sunfire_blade'
    enhance_level int not null default 1 check (enhance_level >= 1),
    equipped_at timestamptz not null default now(),
    primary key (player_id, slot)
);
-- 3. Individual Upgradeable Tribe Village Buildings
create table public.tribe_buildings (
    tribe_id uuid not null references public.tribes(id) on delete cascade,
    building_key text not null check (
        building_key in (
            'blacksmith',
            'alchemy_lab',
            'pet_sanctuary',
            'watchtower',
            'storehouse'
        )
    ),
    level int not null default 1 check (level >= 1),
    upgraded_at timestamptz not null default now(),
    primary key (tribe_id, building_key)
);
-- 4. Real-Time "Couch Mode" Crafting Queue
create table public.crafting_queue (
    id uuid primary key default gen_random_uuid(),
    player_id uuid not null references public.players(id) on delete cascade,
    recipe_key text not null,
    started_at timestamptz not null default now(),
    finishes_at timestamptz not null,
    claimed boolean not null default false
);
create index if not exists idx_crafting_queue_player_unclaimed
    on public.crafting_queue (player_id, claimed);
-- Drop legacy flat Phase 1 columns now replaced by normalized tables
alter table public.players drop column if exists boots_tier,
    drop column if exists weapon_tier;
alter table public.tribes drop column if exists citadel_tier;
-- ============================================================================
-- ATOMIC RPC: Upgrade a Tribe Building Using Tribe Storehouse Resources
-- ============================================================================
create or replace function public.upgrade_tribe_building(
        p_tribe_id uuid,
        p_building_key text,
        p_wood_cost bigint,
        p_stone_cost bigint,
        p_berry_cost bigint
    ) returns int language plpgsql security definer
set search_path = public as $$
declare v_new_level int;
begin if not public.is_tribe_member(p_tribe_id) then raise exception 'Not a member of this tribe';
end if;
if p_wood_cost < 0 or p_stone_cost < 0 or p_berry_cost < 0 then
    raise exception 'Upgrade costs cannot be negative';
end if;
-- Verify & deduct required materials from tribe_inventory
if p_wood_cost > 0 then
update public.tribe_inventory
set quantity = quantity - p_wood_cost
where tribe_id = p_tribe_id
    and item_key = 'oak_wood'
    and quantity >= p_wood_cost;
if not found then raise exception 'Insufficient Tribe Oak Wood';
end if;
end if;
if p_stone_cost > 0 then
update public.tribe_inventory
set quantity = quantity - p_stone_cost
where tribe_id = p_tribe_id
    and item_key = 'river_stone'
    and quantity >= p_stone_cost;
if not found then raise exception 'Insufficient Tribe River Stone';
end if;
end if;
if p_berry_cost > 0 then
update public.tribe_inventory
set quantity = quantity - p_berry_cost
where tribe_id = p_tribe_id
    and item_key = 'sunberry'
    and quantity >= p_berry_cost;
if not found then raise exception 'Insufficient Tribe Sunberries';
end if;
end if;
-- Upsert building level
insert into public.tribe_buildings (tribe_id, building_key, level, upgraded_at)
values (p_tribe_id, p_building_key, 2, now()) on conflict (tribe_id, building_key) do
update
set level = public.tribe_buildings.level + 1,
    upgraded_at = now()
returning level into v_new_level;
return v_new_level;
end;
$$;
-- ============================================================================
-- ROW-LEVEL SECURITY (RLS) POLICIES
-- ============================================================================
alter table public.player_skills enable row level security;
alter table public.player_equipment enable row level security;
alter table public.tribe_buildings enable row level security;
alter table public.crafting_queue enable row level security;
-- Player Skills: readable by tribe members, writable by owner
create policy "player_skills_select" on public.player_skills for
select using (
        player_id = public.current_player_id()
        or exists (
            select 1
            from public.tribe_members tm1
                join public.tribe_members tm2 on tm1.tribe_id = tm2.tribe_id
            where tm1.player_id = public.player_skills.player_id
                and tm2.player_id = public.current_player_id()
        )
    );
create policy "player_skills_modify_self" on public.player_skills for all using (player_id = public.current_player_id()) with check (player_id = public.current_player_id());
-- Player Equipment: readable by tribe members, writable by owner
create policy "player_equipment_select" on public.player_equipment for
select using (
        player_id = public.current_player_id()
        or exists (
            select 1
            from public.tribe_members tm1
                join public.tribe_members tm2 on tm1.tribe_id = tm2.tribe_id
            where tm1.player_id = public.player_equipment.player_id
                and tm2.player_id = public.current_player_id()
        )
    );
create policy "player_equipment_modify_self" on public.player_equipment for all using (player_id = public.current_player_id()) with check (player_id = public.current_player_id());
-- Tribe Buildings: readable and upgradable by tribe members
create policy "tribe_buildings_select" on public.tribe_buildings for
select using (public.is_tribe_member(tribe_id));
create policy "tribe_buildings_insert" on public.tribe_buildings for
insert with check (public.is_tribe_member(tribe_id));
create policy "tribe_buildings_update" on public.tribe_buildings for
update using (public.is_tribe_member(tribe_id));
-- Crafting Queue: strictly private to owning player
create policy "crafting_queue_all_self" on public.crafting_queue for all using (player_id = public.current_player_id()) with check (player_id = public.current_player_id());

-- ============================================================================
-- ROLE PRIVILEGES FOR POSTGREST (authenticated)
-- ============================================================================
grant select, insert, update, delete on table public.player_skills to authenticated;
grant select, insert, update, delete on table public.player_equipment to authenticated;
grant select, insert, update, delete on table public.tribe_buildings to authenticated;
grant select, insert, update, delete on table public.crafting_queue to authenticated;

grant execute on function public.upgrade_tribe_building(uuid, text, bigint, bigint, bigint) to authenticated;


-- ============================================================================
-- ROLE PRIVILEGES FOR POSTGREST (authenticated)
-- ============================================================================
grant select, insert, update, delete on table public.player_skills to authenticated;
grant select, insert, update, delete on table public.player_equipment to authenticated;
grant select, insert, update, delete on table public.tribe_buildings to authenticated;
grant select, insert, update, delete on table public.crafting_queue to authenticated;

grant execute on function public.upgrade_tribe_building(uuid, text, bigint, bigint, bigint) to authenticated;