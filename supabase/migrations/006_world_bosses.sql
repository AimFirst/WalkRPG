-- ============================================================================
-- KINHEARTH: Phase 4 — Weekly Co-op Tribe World Bosses & Pet Fusion
-- ============================================================================

-- 1. Weekly Co-op Tribe World Bosses
create table if not exists public.tribe_world_bosses (
    id uuid primary key default gen_random_uuid(),
    tribe_id uuid not null references public.tribes(id) on delete cascade,
    boss_key text not null,
    boss_name text not null,
    tier int not null default 1 check (tier >= 1),
    max_hp bigint not null check (max_hp > 0),
    current_hp bigint not null check (current_hp >= 0 and current_hp <= max_hp),
    week_starts_at timestamptz not null,
    week_ends_at timestamptz not null,
    defeated boolean not null default false,
    reward_claimed_by jsonb not null default '[]'::jsonb,
    created_at timestamptz not null default now(),
    check (week_ends_at > week_starts_at)
);

create unique index if not exists idx_tribe_world_bosses_tribe_week_start
    on public.tribe_world_bosses (tribe_id, week_starts_at);

create index if not exists idx_tribe_world_bosses_tribe_week_end
    on public.tribe_world_bosses (tribe_id, week_ends_at desc);

-- Enable Realtime broadcasts on tribe_world_bosses
do $$
begin
    if not exists (
        select 1
        from pg_publication_tables
        where pubname = 'supabase_realtime'
          and schemaname = 'public'
          and tablename = 'tribe_world_bosses'
    ) then
        alter publication supabase_realtime add table public.tribe_world_bosses;
    end if;
end $$;

-- ============================================================================
-- ATOMIC RPC: Deal Damage to Weekly World Boss
-- ============================================================================
create or replace function public.deal_boss_damage(
    p_boss_id uuid,
    p_damage bigint
)
returns public.tribe_world_bosses
language plpgsql
security definer
set search_path = public
as $$
declare
    v_boss public.tribe_world_bosses;
    v_new_hp bigint;
    v_now_defeated boolean;
    v_player_id uuid := public.current_player_id();
    v_player_name text;
begin
    if p_damage is null or p_damage <= 0 then
        raise exception 'Damage must be positive';
    end if;

    select *
      into v_boss
      from public.tribe_world_bosses
     where id = p_boss_id
       for update;

    if not found then
        raise exception 'World Boss not found';
    end if;

    if not public.is_tribe_member(v_boss.tribe_id) then
        raise exception 'Not a member of this tribe';
    end if;

    if v_boss.defeated or now() >= v_boss.week_ends_at then
        return v_boss;
    end if;

    v_new_hp := greatest(0::bigint, v_boss.current_hp - p_damage);
    v_now_defeated := (v_new_hp = 0);

    update public.tribe_world_bosses
       set current_hp = v_new_hp,
           defeated = v_now_defeated
     where id = p_boss_id
     returning * into v_boss;

    if v_now_defeated then
        select display_name
          into v_player_name
          from public.players
         where id = v_player_id;

        insert into public.tribe_activity_log (tribe_id, actor_player_id, event_type, summary)
        values (
            v_boss.tribe_id,
            v_player_id,
            'boss_defeated',
            coalesce(v_player_name, 'A Trailblazer') || ' dealt the final blow to Tier ' || v_boss.tier || ' ' || v_boss.boss_name || '! Claim your Boss Chest!'
        );
    end if;

    return v_boss;
end;
$$;

-- ============================================================================
-- ATOMIC RPC: Claim Weekly Boss Chest
-- ============================================================================
create or replace function public.claim_boss_reward(
    p_boss_id uuid
)
returns public.tribe_world_bosses
language plpgsql
security definer
set search_path = public
as $$
declare
    v_boss public.tribe_world_bosses;
    v_player_id uuid := public.current_player_id();
begin
    if v_player_id is null then
        raise exception 'Player profile not found';
    end if;

    select *
      into v_boss
      from public.tribe_world_bosses
     where id = p_boss_id
       for update;

    if not found then
        raise exception 'World Boss not found';
    end if;

    if not public.is_tribe_member(v_boss.tribe_id) then
        raise exception 'Not a member of this tribe';
    end if;

    if not v_boss.defeated then
        raise exception 'World Boss must be defeated before claiming the Boss Chest';
    end if;

    if v_boss.reward_claimed_by @> jsonb_build_array(v_player_id::text) then
        raise exception 'Boss Chest already claimed by this player';
    end if;

    update public.tribe_world_bosses
       set reward_claimed_by = reward_claimed_by || jsonb_build_array(v_player_id::text)
     where id = p_boss_id
     returning * into v_boss;

    return v_boss;
end;
$$;

-- ============================================================================
-- ATOMIC RPC: Fuse Two Sanctuary Guardian Pets into a Rare Hybrid Egg
-- ============================================================================
create or replace function public.fuse_tribe_pets(
    p_tribe_id uuid,
    p_pet_a_id uuid,
    p_pet_b_id uuid,
    p_new_name text,
    p_new_species text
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
    v_clean_species text := trim(coalesce(p_new_species, ''));
    v_count int := 0;
    v_pet_a_name text;
    v_pet_b_name text;
    v_rec record;
    v_new_pet public.pets;
begin
    if not public.is_tribe_member(p_tribe_id) then
        raise exception 'Not a member of this tribe';
    end if;

    if p_pet_a_id is null or p_pet_b_id is null or p_pet_a_id = p_pet_b_id then
        raise exception 'Select two distinct companions to fuse';
    end if;

    if v_clean_name = '' then
        raise exception 'Hybrid companion name cannot be blank';
    end if;

    if v_clean_species = '' then
        raise exception 'Hybrid species cannot be blank';
    end if;

    for v_rec in
        select p.id, p.name
          from public.pets p
          join public.pet_custody pc on pc.pet_id = p.id
         where p.id in (p_pet_a_id, p_pet_b_id)
           and p.origin_tribe_id = p_tribe_id
           and pc.tribe_id = p_tribe_id
           and pc.role = 'sanctuary'
           and pc.custodian_player_id is null
           and p.stage = 'guardian'
         order by p.id
         for update of p, pc
    loop
        v_count := v_count + 1;
        if v_rec.id = p_pet_a_id then
            v_pet_a_name := v_rec.name;
        elsif v_rec.id = p_pet_b_id then
            v_pet_b_name := v_rec.name;
        end if;
    end loop;

    if v_count <> 2 then
        raise exception 'Both pets must be resting in the Tribe Sanctuary and at Guardian stage to fuse';
    end if;

    delete from public.pets
     where id in (p_pet_a_id, p_pet_b_id);

    insert into public.pets (
        origin_tribe_id,
        name,
        species,
        stage,
        bond_xp,
        hatch_steps_remaining
    )
    values (
        p_tribe_id,
        v_clean_name,
        v_clean_species,
        'egg',
        0,
        3000
    )
    returning * into v_new_pet;

    insert into public.pet_custody (
        pet_id,
        tribe_id,
        custodian_player_id,
        role
    )
    values (
        v_new_pet.id,
        p_tribe_id,
        null,
        'sanctuary'
    );

    select display_name
      into v_player_name
      from public.players
     where id = v_player_id;

    insert into public.tribe_activity_log (tribe_id, actor_player_id, event_type, summary)
    values (
        p_tribe_id,
        v_player_id,
        'pet_fused',
        coalesce(v_player_name, 'A Trailblazer') || ' fused ' || coalesce(v_pet_a_name, 'Guardian') || ' & ' || coalesce(v_pet_b_name, 'Guardian') || ' into a rare ' || v_clean_species || ' Egg!'
    );

    return v_new_pet;
end;
$$;

-- ============================================================================
-- ROW-LEVEL SECURITY (RLS) POLICIES & ROLE PRIVILEGES
-- ============================================================================
alter table public.tribe_world_bosses enable row level security;

drop policy if exists "tribe_world_bosses_members" on public.tribe_world_bosses;
create policy "tribe_world_bosses_members" on public.tribe_world_bosses
    for all using (public.is_tribe_member(tribe_id))
    with check (public.is_tribe_member(tribe_id));

grant select, insert, update, delete on table public.tribe_world_bosses to authenticated;

grant execute on function public.deal_boss_damage(uuid, bigint) to authenticated;
grant execute on function public.claim_boss_reward(uuid) to authenticated;
grant execute on function public.fuse_tribe_pets(uuid, uuid, uuid, text, text) to authenticated;
