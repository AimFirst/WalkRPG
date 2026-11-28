-- ============================================================================
-- KINHEARTH: Phase 1 Database Schema & Row-Level Security
-- ============================================================================

-- 1. Core Player Profile (1:1 with Supabase auth.users)
create table public.players (
  id uuid primary key default gen_random_uuid(),
  user_id uuid unique not null references auth.users(id) on delete cascade,
  display_name text not null,
  level int not null default 1,
  xp bigint not null default 0,
  last_step_sync_at timestamptz not null default now(),
  boots_tier int not null default 1,
  weapon_tier int not null default 1,
  created_at timestamptz not null default now()
);

-- 2. Tribes (Shared Settlements)
create table public.tribes (
  id uuid primary key default gen_random_uuid(),
  name text not null,
  invite_code text unique not null,
  citadel_tier int not null default 1,
  created_at timestamptz not null default now()
);

-- 3. Player <-> Tribe Membership Mapping
create table public.tribe_members (
  tribe_id uuid not null references public.tribes(id) on delete cascade,
  player_id uuid not null references public.players(id) on delete cascade,
  role text not null default 'member' check (role in ('leader', 'member')),
  contributed_scouting_steps bigint not null default 0,
  joined_at timestamptz not null default now(),
  primary key (tribe_id, player_id)
);

-- 4. Extensible Inventories (Personal & Shared Tribe Storehouse)
create table public.player_inventory (
  player_id uuid not null references public.players(id) on delete cascade,
  item_key text not null, -- e.g., 'oak_wood', 'river_stone', 'sunberry'
  quantity bigint not null default 0 check (quantity >= 0),
  primary key (player_id, item_key)
);

create table public.tribe_inventory (
  tribe_id uuid not null references public.tribes(id) on delete cascade,
  item_key text not null, -- e.g., 'oak_wood', 'river_stone', 'scouting_points'
  quantity bigint not null default 0 check (quantity >= 0),
  primary key (tribe_id, item_key)
);

-- 5. Pure Pet Entity (Biological/RPG state only—no ownership coupling)
create table public.pets (
  id uuid primary key default gen_random_uuid(),
  origin_tribe_id uuid not null references public.tribes(id) on delete cascade,
  name text not null,
  species text not null,
  stage text not null default 'egg' check (stage in ('egg', 'hatchling', 'juvenile', 'guardian')),
  bond_xp bigint not null default 0,
  hatch_steps_remaining int not null default 2000,
  created_at timestamptz not null default now()
);

-- 6. Pet Custody & Role Assignment (1:1 active custody per pet)
create table public.pet_custody (
  pet_id uuid primary key references public.pets(id) on delete cascade,
  tribe_id uuid not null references public.tribes(id) on delete cascade,
  custodian_player_id uuid references public.players(id) on delete set null, -- NULL = in Tribe Sanctuary/Incubator
  role text not null default 'sanctuary' check (role in ('active_partner', 'sanctuary', 'expedition')),
  assigned_at timestamptz not null default now()
);

-- Ensure a player can only have ONE 'active_partner' pet at a time
create unique index idx_one_active_partner_per_player
  on public.pet_custody (custodian_player_id)
  where role = 'active_partner' and custodian_player_id is not null;

-- ============================================================================
-- HELPER FUNCTIONS & ATOMIC RPCs
-- ============================================================================

-- Resolve current auth user's player_id
create or replace function public.current_player_id()
returns uuid
language sql
stable
security definer
set search_path = public
as $$
  select id from public.players where user_id = auth.uid() limit 1;
$$;

-- Check if current auth user belongs to a given tribe
create or replace function public.is_tribe_member(target_tribe_id uuid)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (
    select 1
    from public.tribe_members tm
    join public.players p on p.id = tm.player_id
    where tm.tribe_id = target_tribe_id
      and p.user_id = auth.uid()
  );
$$;

-- Atomic donation from player_inventory -> tribe_inventory
create or replace function public.donate_to_tribe(
  p_tribe_id uuid,
  p_item_key text,
  p_amount bigint
)
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
  v_player_id uuid := public.current_player_id();
begin
  if p_amount <= 0 then
    raise exception 'Donation amount must be positive';
  end if;

  if not public.is_tribe_member(p_tribe_id) then
    raise exception 'Not a member of this tribe';
  end if;

  update public.player_inventory
     set quantity = quantity - p_amount
   where player_id = v_player_id
     and item_key = p_item_key
     and quantity >= p_amount;

  if not found then
    raise exception 'Insufficient personal inventory for %', p_item_key;
  end if;

  insert into public.tribe_inventory (tribe_id, item_key, quantity)
  values (p_tribe_id, p_item_key, p_amount)
  on conflict (tribe_id, item_key)
  do update set quantity = public.tribe_inventory.quantity + excluded.quantity;
end;
$$;

-- Atomic partner pet swap (returns previous partner to sanctuary, assigns new one)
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

  -- Assign the requested tribe pet as this player's active partner
  update public.pet_custody
     set custodian_player_id = v_player_id,
         role = 'active_partner',
         assigned_at = now()
   where pet_id = p_pet_id
     and tribe_id = p_tribe_id
     and (custodian_player_id is null or custodian_player_id = v_player_id);

  if not found then
    raise exception 'Pet is unavailable or currently held by another tribe member';
  end if;
end;
$$;

-- ============================================================================
-- ROW-LEVEL SECURITY (RLS) POLICIES
-- ============================================================================

alter table public.players enable row level security;
alter table public.tribes enable row level security;
alter table public.tribe_members enable row level security;
alter table public.player_inventory enable row level security;
alter table public.tribe_inventory enable row level security;
alter table public.pets enable row level security;
alter table public.pet_custody enable row level security;

-- Players: read self or fellow tribe members; insert/update self only
create policy "players_select_self_or_tribemates" on public.players
  for select using (
    user_id = auth.uid()
    or exists (
      select 1 from public.tribe_members tm1
      join public.tribe_members tm2 on tm1.tribe_id = tm2.tribe_id
      where tm1.player_id = public.players.id
        and tm2.player_id = public.current_player_id()
    )
  );

create policy "players_insert_self" on public.players
  for insert with check (user_id = auth.uid());

create policy "players_update_self" on public.players
  for update using (user_id = auth.uid());

-- Tribes: authenticated users can create or look up by invite code; members can update
create policy "tribes_select_authenticated" on public.tribes
  for select using (auth.role() = 'authenticated');

create policy "tribes_insert_authenticated" on public.tribes
  for insert with check (auth.role() = 'authenticated');

create policy "tribes_update_members" on public.tribes
  for update using (public.is_tribe_member(id));

-- Tribe Members: members see their tribe roster; players can join themselves
create policy "tribe_members_select" on public.tribe_members
  for select using (public.is_tribe_member(tribe_id));

create policy "tribe_members_insert_self" on public.tribe_members
  for insert with check (player_id = public.current_player_id());

create policy "tribe_members_update_self" on public.tribe_members
  for update using (player_id = public.current_player_id());

-- Player Inventory: strictly private to the owning player
create policy "player_inventory_all_self" on public.player_inventory
  for all using (player_id = public.current_player_id())
  with check (player_id = public.current_player_id());

-- Tribe Inventory: readable and updatable by tribe members
create policy "tribe_inventory_select_members" on public.tribe_inventory
  for select using (public.is_tribe_member(tribe_id));

create policy "tribe_inventory_insert_members" on public.tribe_inventory
  for insert with check (public.is_tribe_member(tribe_id));

create policy "tribe_inventory_update_members" on public.tribe_inventory
  for update using (public.is_tribe_member(tribe_id));

-- Pets & Pet Custody: shared across all members of the tribe
create policy "pets_all_tribe_members" on public.pets
  for all using (public.is_tribe_member(origin_tribe_id))
  with check (public.is_tribe_member(origin_tribe_id));

create policy "pet_custody_all_tribe_members" on public.pet_custody
  for all using (public.is_tribe_member(tribe_id))
  with check (public.is_tribe_member(tribe_id));

-- ============================================================================
-- ROLE PRIVILEGES FOR POSTGREST (authenticated)
-- ============================================================================

grant usage on schema public to anon, authenticated;

grant select, insert, update, delete on table public.players to authenticated;
grant select, insert, update, delete on table public.tribes to authenticated;
grant select, insert, update, delete on table public.tribe_members to authenticated;
grant select, insert, update, delete on table public.player_inventory to authenticated;
grant select, insert, update, delete on table public.tribe_inventory to authenticated;
grant select, insert, update, delete on table public.pets to authenticated;
grant select, insert, update, delete on table public.pet_custody to authenticated;

grant execute on function public.current_player_id() to authenticated;
grant execute on function public.is_tribe_member(uuid) to authenticated;
grant execute on function public.donate_to_tribe(uuid, text, bigint) to authenticated;
grant execute on function public.set_active_partner_pet(uuid, uuid) to authenticated;