-- ============================================================================
-- KINHEARTH: Pass A — Trailblazer's Path, Daily Challenges, Achievements & Homestead
-- ============================================================================
-- 1. Guided Onboarding Quest Chain ("Trailblazer's Path")
create table if not exists public.player_onboarding_progress (
    player_id uuid primary key references public.players(id) on delete cascade,
    current_step_index int not null default 1 check (current_step_index >= 1),
    step_progress bigint not null default 0 check (step_progress >= 0),
    completed boolean not null default false,
    updated_at timestamptz not null default now()
);

-- 2. Daily Challenges (3 rotating goals per day + Daily Supply Chest)
create table if not exists public.player_daily_challenges (
    id uuid primary key default gen_random_uuid(),
    player_id uuid not null references public.players(id) on delete cascade,
    challenge_date date not null default current_date,
    slot int not null check (slot in (1, 2, 3)),
    -- 1: Walking, 2: Crafting/Pet Care, 3: Tribe Co-op
    challenge_key text not null,
    progress bigint not null default 0 check (progress >= 0),
    target bigint not null check (target > 0),
    claimed boolean not null default false,
    unique (player_id, challenge_date, slot)
);

create index if not exists idx_daily_challenges_player_date
    on public.player_daily_challenges (player_id, challenge_date);

-- Track whether the player claimed the 3/3 Daily Supply Chest for a given date
create table if not exists public.player_daily_chest_claims (
    player_id uuid not null references public.players(id) on delete cascade,
    challenge_date date not null default current_date,
    claimed_at timestamptz not null default now(),
    primary key (player_id, challenge_date)
);

-- 3. Multi-Tier Personal & Tribe Achievements
create table if not exists public.achievements_unlocked (
    id uuid primary key default gen_random_uuid(),
    scope text not null check (scope in ('player', 'tribe')),
    owner_id uuid not null,
    -- references players.id when 'player', or tribes.id when 'tribe'
    achievement_key text not null,
    tier int not null default 1 check (
        tier between 1 and 4
    ),
    -- 1=Bronze, 2=Silver, 3=Gold, 4=Mythic
    unlocked_at timestamptz not null default now(),
    unique (scope, owner_id, achievement_key, tier)
);

create index if not exists idx_achievements_scope_owner
    on public.achievements_unlocked (scope, owner_id);

-- 4. Reworked Functional Homestead (Replaces clunky trophy placement with 4 upgradeable perk furnishings)
alter table public.player_homesteads drop column if exists placed_trophies,
    add column if not exists achievement_points int not null default 0 check (achievement_points >= 0),
    add column if not exists cozy_bed_level int not null default 1 check (cozy_bed_level >= 1),
    add column if not exists alchemist_shelf_level int not null default 1 check (alchemist_shelf_level >= 1),
    add column if not exists explorers_desk_level int not null default 1 check (explorers_desk_level >= 1),
    add column if not exists pet_cushion_level int not null default 1 check (pet_cushion_level >= 1);

-- ============================================================================
-- ATOMIC RPC: Upgrade a Homestead Furnishing Using Achievement Points
-- ============================================================================
create or replace function public.upgrade_homestead_furniture(p_furniture_key text, p_point_cost int)
returns int
language plpgsql
security definer
set search_path = public
as $$
declare
    v_player_id uuid := public.current_player_id();
    v_new_level int;
begin
    if v_player_id is null then
        raise exception 'Player profile not found';
    end if;

    if p_point_cost is null or p_point_cost <= 0 then
        raise exception 'Point cost must be positive';
    end if;

    if p_furniture_key not in ('cozy_bed', 'alchemist_shelf', 'explorers_desk', 'pet_cushion') then
        raise exception 'Unknown furniture key: %', p_furniture_key;
    end if;

    -- Ensure homestead row exists
    insert into public.player_homesteads (player_id)
    values (v_player_id)
    on conflict (player_id) do nothing;

    -- Deduct achievement points atomically
    update public.player_homesteads
       set achievement_points = achievement_points - p_point_cost,
           updated_at = now()
     where player_id = v_player_id
       and achievement_points >= p_point_cost;

    if not found then
        raise exception 'Insufficient Achievement Points';
    end if;

    -- Increment requested furniture level up to max level 5
    case p_furniture_key
        when 'cozy_bed' then
            update public.player_homesteads
               set cozy_bed_level = cozy_bed_level + 1
             where player_id = v_player_id
               and cozy_bed_level < 5
            returning cozy_bed_level into v_new_level;
        when 'alchemist_shelf' then
            update public.player_homesteads
               set alchemist_shelf_level = alchemist_shelf_level + 1
             where player_id = v_player_id
               and alchemist_shelf_level < 5
            returning alchemist_shelf_level into v_new_level;
        when 'explorers_desk' then
            update public.player_homesteads
               set explorers_desk_level = explorers_desk_level + 1
             where player_id = v_player_id
               and explorers_desk_level < 5
            returning explorers_desk_level into v_new_level;
        when 'pet_cushion' then
            update public.player_homesteads
               set pet_cushion_level = pet_cushion_level + 1
             where player_id = v_player_id
               and pet_cushion_level < 5
            returning pet_cushion_level into v_new_level;
    end case;

    if v_new_level is null then
        raise exception 'Furnishing is already at maximum level';
    end if;

    return v_new_level;
end;
$$;

-- ============================================================================
-- ROW-LEVEL SECURITY (RLS) POLICIES
-- ============================================================================
alter table public.player_onboarding_progress enable row level security;
alter table public.player_daily_challenges enable row level security;
alter table public.player_daily_chest_claims enable row level security;
alter table public.achievements_unlocked enable row level security;

drop policy if exists "onboarding_all_self" on public.player_onboarding_progress;
create policy "onboarding_all_self" on public.player_onboarding_progress
    for all using (player_id = public.current_player_id())
    with check (player_id = public.current_player_id());

drop policy if exists "daily_challenges_all_self" on public.player_daily_challenges;
create policy "daily_challenges_all_self" on public.player_daily_challenges
    for all using (player_id = public.current_player_id())
    with check (player_id = public.current_player_id());

drop policy if exists "daily_chest_all_self" on public.player_daily_chest_claims;
create policy "daily_chest_all_self" on public.player_daily_chest_claims
    for all using (player_id = public.current_player_id())
    with check (player_id = public.current_player_id());

drop policy if exists "achievements_select_player_or_tribe" on public.achievements_unlocked;
create policy "achievements_select_player_or_tribe" on public.achievements_unlocked
    for select using (
        (scope = 'player' and owner_id = public.current_player_id())
        or (scope = 'tribe' and public.is_tribe_member(owner_id))
    );

drop policy if exists "achievements_insert_player_or_tribe" on public.achievements_unlocked;
create policy "achievements_insert_player_or_tribe" on public.achievements_unlocked
    for insert with check (
        (scope = 'player' and owner_id = public.current_player_id())
        or (scope = 'tribe' and public.is_tribe_member(owner_id))
    );

-- ============================================================================
-- ROLE PRIVILEGES FOR POSTGREST (authenticated)
-- ============================================================================
grant select, insert, update, delete on table public.player_onboarding_progress to authenticated;
grant select, insert, update, delete on table public.player_daily_challenges to authenticated;
grant select, insert, update, delete on table public.player_daily_chest_claims to authenticated;
grant select, insert, update, delete on table public.achievements_unlocked to authenticated;
grant execute on function public.upgrade_homestead_furniture(text, int) to authenticated;
