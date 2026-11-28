-- ============================================================================
-- KINHEARTH: Grant table & RPC privileges to the Supabase 'authenticated' role
-- ============================================================================
-- RLS policies control row-level access, but Postgres still requires role-level
-- table/function GRANTs for PostgREST requests running as 'authenticated'.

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
