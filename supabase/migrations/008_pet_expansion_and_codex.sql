-- ============================================================================
-- KINHEARTH: Phase 5 — 14-Species Pet Expansion, Growth Stages, Traits & Codex
-- ============================================================================

-- 1. Expand public.pets with Level, Rarity, Updated Stages & Inherited Traits
alter table public.pets drop constraint if exists pets_stage_check;

-- Migrate any legacy 'hatchling' / 'juvenile' / 'guardian' stages cleanly
update public.pets
set stage = 'adolescent'
where stage = 'hatchling';

update public.pets
set stage = 'teen'
where stage = 'juvenile';

update public.pets
set stage = 'adult'
where stage = 'guardian';

alter table public.pets
    add constraint pets_stage_check check (stage in ('egg', 'adolescent', 'teen', 'adult')),
    add column if not exists level int not null default 1 check (level >= 1),
    add column if not exists rarity text not null default 'common' check (rarity in ('common', 'rare', 'mythic')),
    add column if not exists traits jsonb not null default '[]'::jsonb;

-- 2. Shared Tribe Fusion Codex (Tracks which species & recipes the Tribe has discovered)
create table if not exists public.tribe_fusion_codex (
    tribe_id uuid not null references public.tribes(id) on delete cascade,
    result_species text not null,
    parent_a_species text not null,
    parent_b_species text not null,
    discovered_by_player_id uuid references public.players(id) on delete set null,
    discovered_at timestamptz not null default now(),
    primary key (tribe_id, result_species)
);

alter table public.tribe_fusion_codex enable row level security;

drop policy if exists "tribe_fusion_codex_members" on public.tribe_fusion_codex;
create policy "tribe_fusion_codex_members" on public.tribe_fusion_codex
    for all using (public.is_tribe_member(tribe_id))
    with check (public.is_tribe_member(tribe_id));

-- Enable Realtime broadcasts on tribe_fusion_codex
do $$
begin
    if not exists (
        select 1
        from pg_publication_tables
        where pubname = 'supabase_realtime'
          and schemaname = 'public'
          and tablename = 'tribe_fusion_codex'
    ) then
        alter publication supabase_realtime add table public.tribe_fusion_codex;
    end if;
end $$;

-- ============================================================================
-- ATOMIC RPC: Fuse Two Adult Pets, Inherit Traits & Record in Fusion Codex
-- ============================================================================
drop function if exists public.fuse_tribe_pets(uuid, uuid, uuid, text, text);
drop function if exists public.fuse_tribe_pets(uuid, uuid, uuid, text, text, text, jsonb);

create or replace function public.fuse_tribe_pets(
    p_tribe_id uuid,
    p_pet_a_id uuid,
    p_pet_b_id uuid,
    p_new_name text,
    p_result_species text,
    p_result_rarity text,
    p_inherited_traits jsonb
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
    v_species_a text;
    v_species_b text;
    v_rec record;
    v_count int := 0;
    v_new_pet public.pets;
    v_codex_inserted int := 0;
    v_is_new_discovery boolean := false;
begin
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

    -- Lock both parent pets deterministically to prevent deadlocks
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

    -- Remove both parent pets
    delete from public.pets
     where id in (p_pet_a_id, p_pet_b_id);

    -- Spawn the resulting hybrid Egg in the Shared Incubator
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

    -- Record discovery in the shared Tribe Fusion Codex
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

    -- Post to Tribe Activity Log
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
-- ROLE PRIVILEGES FOR POSTGREST (authenticated)
-- ============================================================================
grant select, insert, update, delete on table public.tribe_fusion_codex to authenticated;
grant execute on function public.fuse_tribe_pets(uuid, uuid, uuid, text, text, text, jsonb) to authenticated;


-- ============================================================================
-- ROLE PRIVILEGES FOR POSTGREST (authenticated)
-- ============================================================================
grant select, insert, update, delete on table public.tribe_fusion_codex to authenticated;
grant execute on function public.fuse_tribe_pets(uuid, uuid, uuid, text, text, text, jsonb) to authenticated;