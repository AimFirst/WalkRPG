-- ============================================================================
-- KINHEARTH: Phase 3 — Workout Overdrive Steps on Players
-- ============================================================================

alter table public.players
    add column if not exists overdrive_steps_remaining int not null default 0;

do $$
begin
    if not exists (
        select 1
        from pg_constraint
        where conname = 'players_overdrive_steps_remaining_nonnegative'
    ) then
        alter table public.players
            add constraint players_overdrive_steps_remaining_nonnegative
            check (overdrive_steps_remaining >= 0);
    end if;
end $$;
