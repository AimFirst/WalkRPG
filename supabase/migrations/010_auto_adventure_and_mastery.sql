-- ============================================================================
-- KINHEARTH: Pass B — Auto-Adventure, Couch-Mode Campfire Stamina & Hex Mastery
-- ============================================================================

-- 1. Add Active Adventure Hex, Campfire Stamina, Auto-March Timer & "While You Were Out" Summary
alter table public.players
    add column if not exists active_hex_q int not null default 1,
    add column if not exists active_hex_r int not null default 0,
    add column if not exists campfire_stamina int not null default 100 check (campfire_stamina >= 0),
    add column if not exists stamina_updated_at timestamptz not null default now(),
    add column if not exists auto_march_ends_at timestamptz,
    add column if not exists last_adventure_summary jsonb;

-- 2. Add 3-Star Biome Mastery Progression to Unlocked Hex Tiles
alter table public.explored_hexes
    add column if not exists steps_invested bigint not null default 0 check (steps_invested >= 0),
    add column if not exists mastery_stars int not null default 0 check (
        mastery_stars between 0 and 3
    );

-- ============================================================================
-- ATOMIC RPC: Start a Couch-Mode Auto-March Using Campfire Stamina
-- ============================================================================
create or replace function public.start_couch_auto_march(
    p_stamina_cost int,
    p_duration_minutes int,
    p_max_stamina int
) returns timestamptz
language plpgsql
security definer
set search_path = public
as $$
declare
    v_player_id uuid := public.current_player_id();
    v_current_stamina int;
    v_last_updated timestamptz;
    v_existing_march_end timestamptz;
    v_bed_level int;
    v_max_stamina int;
    v_regen_mult double precision;
    v_regen_points int;
    v_effective_stamina int;
    v_march_end timestamptz;
begin
    if v_player_id is null then
        raise exception 'Player profile not found';
    end if;

    if p_stamina_cost <= 0 or p_duration_minutes <= 0 then
        raise exception 'Stamina cost and duration must be positive';
    end if;

    select campfire_stamina, stamina_updated_at, auto_march_ends_at
      into v_current_stamina, v_last_updated, v_existing_march_end
      from public.players
     where id = v_player_id
       for update;

    if not found then
        raise exception 'Player not found';
    end if;

    if v_existing_march_end is not null and v_existing_march_end > now() then
        raise exception 'An Auto-March is already in progress';
    end if;

    select least(5, greatest(1, coalesce(cozy_bed_level, 1)))
      into v_bed_level
      from public.player_homesteads
     where player_id = v_player_id;

    v_bed_level := coalesce(v_bed_level, 1);
    v_max_stamina := 100 + (v_bed_level - 1) * 25;
    if p_max_stamina > 0 then
        v_max_stamina := greatest(100, least(p_max_stamina, v_max_stamina));
    end if;
    v_regen_mult := 1.0 + (v_bed_level - 1) * 0.10;

    -- Regenerate 1 stamina per 6 minutes elapsed since stamina_updated_at, scaled by Cozy Bed level
    v_regen_points := floor(
        (extract(epoch from (now() - v_last_updated)) * v_regen_mult) / 360.0
    )::int;

    v_effective_stamina := least(
        v_max_stamina,
        v_current_stamina + greatest(0, v_regen_points)
    );

    if v_effective_stamina < p_stamina_cost then
        raise exception 'Insufficient Campfire Stamina (% / % required)',
            v_effective_stamina,
            p_stamina_cost;
    end if;

    v_march_end := now() + make_interval(mins => p_duration_minutes);

    update public.players
       set campfire_stamina = v_effective_stamina - p_stamina_cost,
           stamina_updated_at = now(),
           auto_march_ends_at = v_march_end
     where id = v_player_id;

    return v_march_end;
end;
$$;

-- ============================================================================
-- ATOMIC RPC: Increment Hex Mastery Steps & Recalculate 0..3 Mastery Stars
-- ============================================================================
create or replace function public.add_hex_mastery_steps(
    p_tribe_id uuid,
    p_q int,
    p_r int,
    p_steps_delta bigint
) returns table(steps_invested bigint, mastery_stars int)
language plpgsql
security definer
set search_path = public
as $$
declare
    v_new_steps bigint;
    v_new_stars int;
begin
    if not public.is_tribe_member(p_tribe_id) then
        raise exception 'Not a member of this tribe';
    end if;

    if p_steps_delta is null or p_steps_delta <= 0 then
        return query
        select eh.steps_invested, eh.mastery_stars
          from public.explored_hexes eh
         where eh.tribe_id = p_tribe_id
           and eh.q = p_q
           and eh.r = p_r;
        return;
    end if;

    update public.explored_hexes as eh
       set steps_invested = eh.steps_invested + p_steps_delta,
           mastery_stars = case
               when eh.steps_invested + p_steps_delta >= 15000 then 3
               when eh.steps_invested + p_steps_delta >= 5000 then 2
               when eh.steps_invested + p_steps_delta >= 1000 then 1
               else 0
           end
     where eh.tribe_id = p_tribe_id
       and eh.q = p_q
       and eh.r = p_r
       and eh.biome_key <> 'citadel'
     returning eh.steps_invested, eh.mastery_stars
      into v_new_steps, v_new_stars;

    if found then
        return query select v_new_steps, v_new_stars;
    end if;
end;
$$;

-- ============================================================================
-- ATOMIC RPC: Consume Trailblazer's Stew to Restore +50 Campfire Stamina
-- ============================================================================
create or replace function public.consume_campfire_stew(
    p_stew_item_key text default 'trailblazers_stew',
    p_restore_amount int default 50
) returns int
language plpgsql
security definer
set search_path = public
as $$
declare
    v_player_id uuid := public.current_player_id();
    v_current_stamina int;
    v_last_updated timestamptz;
    v_bed_level int;
    v_max_stamina int;
    v_regen_mult double precision;
    v_regen_points int;
    v_effective_stamina int;
    v_restored_stamina int;
begin
    if v_player_id is null then
        raise exception 'Player profile not found';
    end if;

    if p_restore_amount is null or p_restore_amount <= 0 then
        raise exception 'Restore amount must be positive';
    end if;

    update public.player_inventory
       set quantity = quantity - 1
     where player_id = v_player_id
       and item_key = coalesce(nullif(trim(p_stew_item_key), ''), 'trailblazers_stew')
       and quantity >= 1;

    if not found then
        raise exception 'No Trailblazer''s Stew remaining in your pack';
    end if;

    select campfire_stamina, stamina_updated_at
      into v_current_stamina, v_last_updated
      from public.players
     where id = v_player_id
       for update;

    if not found then
        raise exception 'Player not found';
    end if;

    select least(5, greatest(1, coalesce(cozy_bed_level, 1)))
      into v_bed_level
      from public.player_homesteads
     where player_id = v_player_id;

    v_bed_level := coalesce(v_bed_level, 1);
    v_max_stamina := 100 + (v_bed_level - 1) * 25;
    v_regen_mult := 1.0 + (v_bed_level - 1) * 0.10;

    v_regen_points := floor(
        (extract(epoch from (now() - v_last_updated)) * v_regen_mult) / 360.0
    )::int;

    v_effective_stamina := least(
        v_max_stamina,
        v_current_stamina + greatest(0, v_regen_points)
    );

    v_restored_stamina := least(v_max_stamina, v_effective_stamina + p_restore_amount);

    update public.players
       set campfire_stamina = v_restored_stamina,
           stamina_updated_at = now()
     where id = v_player_id;

    return v_restored_stamina;
end;
$$;

-- ============================================================================
-- ROLE PRIVILEGES FOR POSTGREST (authenticated)
-- ============================================================================
grant execute on function public.start_couch_auto_march(int, int, int) to authenticated;
grant execute on function public.add_hex_mastery_steps(uuid, int, int, bigint) to authenticated;
grant execute on function public.consume_campfire_stew(text, int) to authenticated;
