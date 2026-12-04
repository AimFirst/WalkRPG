-- ============================================================================
-- KINHEARTH: Milestone 1 — Arena Skirmishes, Persistent Wardens & Stamina Overhaul
-- ============================================================================

-- 1. Add Arena progression & step stamina recharge remainder to players
alter table public.players
    add column if not exists arena_progress jsonb not null default '{}'::jsonb,
    add column if not exists stamina_step_remainder int not null default 0 check (stamina_step_remainder >= 0);

-- ============================================================================
-- ATOMIC RPC: Spend Campfire Stamina for an Arena Bounty or Apex Warden Skirmish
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
    v_bed_level int;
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
grant execute on function public.spend_campfire_stamina(int, int) to authenticated;
