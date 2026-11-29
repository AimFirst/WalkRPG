-- ============================================================================
-- KINHEARTH: Phase 2B — Tiered Hex World Map, Sanctuary Expeditions & Live Feed
-- ============================================================================

-- 1. Explored Hex Tiles on the Shared Tribe Map (Axial coordinates q, r)
create table if not exists public.explored_hexes (
    tribe_id uuid not null references public.tribes(id) on delete cascade,
    q int not null,
    r int not null,
    biome_key text not null check (
        biome_key in (
            'citadel',
            'whispering_woods',
            'mossy_quarry',
            'misty_bog',
            'crystal_cavern',
            'frostpeak_ridge'
        )
    ),
    tier int not null default 1 check (tier >= 1),
    unlocked_by_player_id uuid references public.players(id) on delete set null,
    unlocked_at timestamptz not null default now(),
    primary key (tribe_id, q, r)
);

-- 2. Timed Sanctuary Pet Expeditions ("Couch Mode" passive missions)
create table if not exists public.pet_expeditions (
    id uuid primary key default gen_random_uuid(),
    tribe_id uuid not null references public.tribes(id) on delete cascade,
    pet_id uuid not null references public.pets(id) on delete cascade,
    dispatched_by_player_id uuid not null references public.players(id) on delete cascade,
    target_q int not null,
    target_r int not null,
    started_at timestamptz not null default now(),
    finishes_at timestamptz not null,
    claimed boolean not null default false
);

create index if not exists idx_pet_expeditions_tribe_unclaimed
    on public.pet_expeditions (tribe_id, claimed);

create unique index if not exists idx_one_active_expedition_per_pet
    on public.pet_expeditions (pet_id)
    where claimed = false;

-- 3. Tribe Activity Feed (Powered by Supabase Realtime)
create table if not exists public.tribe_activity_log (
    id uuid primary key default gen_random_uuid(),
    tribe_id uuid not null references public.tribes(id) on delete cascade,
    actor_player_id uuid references public.players(id) on delete set null,
    event_type text not null,
    -- e.g., 'hex_unlocked', 'pet_hatched', 'building_upgraded', 'expedition_claimed'
    summary text not null,
    created_at timestamptz not null default now()
);

create index if not exists idx_tribe_activity_log_tribe_created
    on public.tribe_activity_log (tribe_id, created_at desc);

-- Enable Realtime broadcasts on the Tribe activity log & hex map
do $$
begin
    if not exists (
        select 1
        from pg_publication_tables
        where pubname = 'supabase_realtime'
          and schemaname = 'public'
          and tablename = 'tribe_activity_log'
    ) then
        alter publication supabase_realtime add table public.tribe_activity_log;
    end if;

    if not exists (
        select 1
        from pg_publication_tables
        where pubname = 'supabase_realtime'
          and schemaname = 'public'
          and tablename = 'explored_hexes'
    ) then
        alter publication supabase_realtime add table public.explored_hexes;
    end if;
end $$;

-- ============================================================================
-- STARTER HEX SEEDING: Citadel (0,0) + Whispering Woods (1,0) + Mossy Quarry (0,1)
-- ============================================================================
create or replace function public.seed_tribe_starter_hexes(p_tribe_id uuid)
returns void
language plpgsql
security definer
set search_path = public
as $$
begin
    insert into public.explored_hexes (tribe_id, q, r, biome_key, tier)
    values
        (p_tribe_id, 0, 0, 'citadel', 1),
        (p_tribe_id, 1, 0, 'whispering_woods', 1),
        (p_tribe_id, 0, 1, 'mossy_quarry', 1)
    on conflict (tribe_id, q, r) do nothing;
end;
$$;

create or replace function public.trg_fn_seed_tribe_starter_hexes()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
    perform public.seed_tribe_starter_hexes(new.id);
    return new;
end;
$$;

drop trigger if exists trg_seed_tribe_starter_hexes on public.tribes;
create trigger trg_seed_tribe_starter_hexes
    after insert on public.tribes
    for each row
    execute function public.trg_fn_seed_tribe_starter_hexes();

-- Backfill any existing tribes missing starter hexes
do $$
declare
    v_tribe record;
begin
    for v_tribe in select id from public.tribes loop
        perform public.seed_tribe_starter_hexes(v_tribe.id);
    end loop;
end $$;

-- ============================================================================
-- ATOMIC RPC: Unlock a Fog-Covered Adjacent Hex Using Tribe Scouting Points
-- ============================================================================
create or replace function public.unlock_tribe_hex(
    p_tribe_id uuid,
    p_q int,
    p_r int,
    p_biome_key text,
    p_tier int,
    p_scouting_cost bigint
)
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
    v_player_id uuid := public.current_player_id();
    v_player_name text;
begin
    if not public.is_tribe_member(p_tribe_id) then
        raise exception 'Not a member of this tribe';
    end if;

    if p_scouting_cost < 0 then
        raise exception 'Scouting cost cannot be negative';
    end if;

    if p_tier < 1 then
        raise exception 'Hex tier must be at least 1';
    end if;

    -- Ensure target hex is not already unlocked
    if exists (
        select 1
        from public.explored_hexes
        where tribe_id = p_tribe_id
          and q = p_q
          and r = p_r
    ) then
        raise exception 'Target hex (%, %) is already unlocked', p_q, p_r;
    end if;

    -- Ensure target hex is adjacent to at least one explored hex in this tribe
    if not exists (
        select 1
        from public.explored_hexes eh
        where eh.tribe_id = p_tribe_id
          and (
              (eh.q = p_q + 1 and eh.r = p_r) or
              (eh.q = p_q - 1 and eh.r = p_r) or
              (eh.q = p_q and eh.r = p_r + 1) or
              (eh.q = p_q and eh.r = p_r - 1) or
              (eh.q = p_q + 1 and eh.r = p_r - 1) or
              (eh.q = p_q - 1 and eh.r = p_r + 1)
          )
    ) then
        raise exception 'Target hex must be adjacent to an explored hex';
    end if;

    -- Deduct scouting_points from shared tribe_inventory
    update public.tribe_inventory
    set quantity = quantity - p_scouting_cost
    where tribe_id = p_tribe_id
      and item_key = 'scouting_points'
      and quantity >= p_scouting_cost;

    if not found then
        raise exception 'Insufficient Tribe Scouting Points';
    end if;

    -- Insert newly unlocked hex tile
    insert into public.explored_hexes (
        tribe_id,
        q,
        r,
        biome_key,
        tier,
        unlocked_by_player_id
    )
    values (
        p_tribe_id,
        p_q,
        p_r,
        p_biome_key,
        p_tier,
        v_player_id
    );

    -- Record event in live Tribe activity log
    select display_name into v_player_name
    from public.players
    where id = v_player_id;

    insert into public.tribe_activity_log (tribe_id, actor_player_id, event_type, summary)
    values (
        p_tribe_id,
        v_player_id,
        'hex_unlocked',
        coalesce(v_player_name, 'A Trailblazer') || ' cleared a Tier ' || p_tier || ' ' || replace(p_biome_key, '_', ' ') || ' hex!'
    );
end;
$$;

-- ============================================================================
-- HARDENED RPC: Protect pets on active expeditions from partner swaps
-- ============================================================================
create or replace function public.set_active_partner_pet(
    p_tribe_id uuid,
    p_pet_id uuid
)
returns void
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

    -- Return any currently equipped partner pet for this player back to the Sanctuary
    update public.pet_custody
    set custodian_player_id = null,
        role = 'sanctuary',
        assigned_at = now()
    where custodian_player_id = v_player_id
      and role = 'active_partner';

    -- Assign the requested tribe pet as this player's active partner unless it is on expedition
    update public.pet_custody
    set custodian_player_id = v_player_id,
        role = 'active_partner',
        assigned_at = now()
    where pet_id = p_pet_id
      and tribe_id = p_tribe_id
      and role <> 'expedition'
      and (custodian_player_id is null or custodian_player_id = v_player_id);

    if not found then
        raise exception 'Pet is unavailable, on an expedition, or currently held by another tribe member';
    end if;
end;
$$;

-- ============================================================================
-- ROW-LEVEL SECURITY (RLS) POLICIES
-- ============================================================================
alter table public.explored_hexes enable row level security;
alter table public.pet_expeditions enable row level security;
alter table public.tribe_activity_log enable row level security;

drop policy if exists "explored_hexes_members" on public.explored_hexes;
create policy "explored_hexes_members" on public.explored_hexes
    for all using (public.is_tribe_member(tribe_id))
    with check (public.is_tribe_member(tribe_id));

drop policy if exists "pet_expeditions_members" on public.pet_expeditions;
create policy "pet_expeditions_members" on public.pet_expeditions
    for all using (public.is_tribe_member(tribe_id))
    with check (public.is_tribe_member(tribe_id));

drop policy if exists "tribe_activity_log_members" on public.tribe_activity_log;
create policy "tribe_activity_log_members" on public.tribe_activity_log
    for all using (public.is_tribe_member(tribe_id))
    with check (public.is_tribe_member(tribe_id));

-- ============================================================================
-- ROLE PRIVILEGES FOR POSTGREST (authenticated)
-- ============================================================================
grant select, insert, update, delete on table public.explored_hexes to authenticated;
grant select, insert, update, delete on table public.pet_expeditions to authenticated;
grant select, insert, update, delete on table public.tribe_activity_log to authenticated;

grant execute on function public.unlock_tribe_hex(uuid, int, int, text, int, bigint) to authenticated;
grant execute on function public.seed_tribe_starter_hexes(uuid) to authenticated;
grant execute on function public.set_active_partner_pet(uuid, uuid) to authenticated;
