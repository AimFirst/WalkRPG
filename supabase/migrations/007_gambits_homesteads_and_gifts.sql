-- ============================================================================
-- KINHEARTH: Phase 5 — Combat Gambits, Personal Homesteads & Tribe Gift Mailbox
-- ============================================================================

-- 1. Combat Gambits configuration on Players
alter table public.players
    add column if not exists combat_gambit jsonb not null default '{"healThresholdPercent": 40, "prioritizeElementalAdvantage": true, "autoDrinkPotion": true}'::jsonb;

-- 2. Personal Homestead Plots
create table if not exists public.player_homesteads (
    player_id uuid primary key references public.players(id) on delete cascade,
    cabin_tier int not null default 1 check (cabin_tier >= 1 and cabin_tier <= 5),
    placed_trophies jsonb not null default '[]'::jsonb,
    updated_at timestamptz not null default now()
);

alter table public.player_homesteads enable row level security;

drop policy if exists "player_homesteads_select" on public.player_homesteads;
create policy "player_homesteads_select" on public.player_homesteads
    for select using (
        player_id = public.current_player_id()
        or exists (
            select 1
            from public.tribe_members tm1
            join public.tribe_members tm2 on tm1.tribe_id = tm2.tribe_id
            where tm1.player_id = public.player_homesteads.player_id
              and tm2.player_id = public.current_player_id()
        )
    );

drop policy if exists "player_homesteads_insert_self" on public.player_homesteads;
create policy "player_homesteads_insert_self" on public.player_homesteads
    for insert with check (player_id = public.current_player_id());

drop policy if exists "player_homesteads_update_self" on public.player_homesteads;
create policy "player_homesteads_update_self" on public.player_homesteads
    for update using (player_id = public.current_player_id())
    with check (player_id = public.current_player_id());

drop policy if exists "player_homesteads_delete_self" on public.player_homesteads;
create policy "player_homesteads_delete_self" on public.player_homesteads
    for delete using (player_id = public.current_player_id());

grant select, insert, update, delete on table public.player_homesteads to authenticated;

-- 3. Tribe Gift / Trade Mailbox
create table if not exists public.tribe_gifts (
    id uuid primary key default gen_random_uuid(),
    tribe_id uuid not null references public.tribes(id) on delete cascade,
    sender_player_id uuid not null references public.players(id) on delete cascade,
    recipient_player_id uuid not null references public.players(id) on delete cascade,
    item_key text not null,
    quantity bigint not null check (quantity > 0),
    message text not null default '',
    claimed boolean not null default false,
    created_at timestamptz not null default now(),
    check (sender_player_id <> recipient_player_id)
);

create index if not exists idx_tribe_gifts_recipient_unclaimed
    on public.tribe_gifts (recipient_player_id, claimed, created_at desc);

create index if not exists idx_tribe_gifts_tribe_created
    on public.tribe_gifts (tribe_id, created_at desc);

alter table public.tribe_gifts enable row level security;

drop policy if exists "tribe_gifts_select_participants" on public.tribe_gifts;
create policy "tribe_gifts_select_participants" on public.tribe_gifts
    for select using (
        public.is_tribe_member(tribe_id)
        and (
            sender_player_id = public.current_player_id()
            or recipient_player_id = public.current_player_id()
        )
    );

-- Enable Realtime broadcasts on tribe_gifts
do $$
begin
    if not exists (
        select 1
        from pg_publication_tables
        where pubname = 'supabase_realtime'
          and schemaname = 'public'
          and tablename = 'tribe_gifts'
    ) then
        alter publication supabase_realtime add table public.tribe_gifts;
    end if;
end $$;

-- ============================================================================
-- ATOMIC RPC: Send a Wrapped Gift to a Fellow Tribe Member
-- ============================================================================
create or replace function public.send_tribe_gift(
    p_tribe_id uuid,
    p_recipient_id uuid,
    p_item_key text,
    p_quantity bigint,
    p_message text default ''
)
returns public.tribe_gifts
language plpgsql
security definer
set search_path = public
as $$
declare
    v_sender_id uuid := public.current_player_id();
    v_clean_item_key text := trim(coalesce(p_item_key, ''));
    v_clean_message text := left(trim(coalesce(p_message, '')), 160);
    v_remaining bigint;
    v_sender_name text;
    v_recipient_name text;
    v_gift public.tribe_gifts;
begin
    if v_sender_id is null then
        raise exception 'Player profile not found';
    end if;

    if p_quantity is null or p_quantity <= 0 then
        raise exception 'Gift quantity must be positive';
    end if;

    if v_clean_item_key = '' or v_clean_item_key = 'scouting_points' then
        raise exception 'Invalid item for gifting';
    end if;

    if p_recipient_id is null or p_recipient_id = v_sender_id then
        raise exception 'Select another tribe member as the gift recipient';
    end if;

    if not public.is_tribe_member(p_tribe_id) then
        raise exception 'Not a member of this tribe';
    end if;

    if not exists (
        select 1
        from public.tribe_members
        where tribe_id = p_tribe_id
          and player_id = p_recipient_id
    ) then
        raise exception 'Recipient is not a member of this tribe';
    end if;

    update public.player_inventory
       set quantity = quantity - p_quantity
     where player_id = v_sender_id
       and item_key = v_clean_item_key
       and quantity >= p_quantity
     returning quantity into v_remaining;

    if not found then
        raise exception 'Insufficient personal inventory for %', v_clean_item_key;
    end if;

    if v_remaining = 0 then
        delete from public.player_equipment
         where player_id = v_sender_id
           and item_key = v_clean_item_key;
    end if;

    insert into public.tribe_gifts (
        tribe_id,
        sender_player_id,
        recipient_player_id,
        item_key,
        quantity,
        message,
        claimed
    )
    values (
        p_tribe_id,
        v_sender_id,
        p_recipient_id,
        v_clean_item_key,
        p_quantity,
        v_clean_message,
        false
    )
    returning * into v_gift;

    select display_name into v_sender_name
      from public.players
     where id = v_sender_id;

    select display_name into v_recipient_name
      from public.players
     where id = p_recipient_id;

    insert into public.tribe_activity_log (tribe_id, actor_player_id, event_type, summary)
    values (
        p_tribe_id,
        v_sender_id,
        'gift_sent',
        coalesce(v_sender_name, 'A Trailblazer') || ' sent a wrapped gift (' || p_quantity || 'x ' || replace(v_clean_item_key, '_', ' ') || ') to ' || coalesce(v_recipient_name, 'a tribe mate') || '!'
    );

    return v_gift;
end;
$$;

-- ============================================================================
-- ATOMIC RPC: Claim a Received Gift from the Tribe Mailbox
-- ============================================================================
create or replace function public.claim_tribe_gift(
    p_gift_id uuid
)
returns public.tribe_gifts
language plpgsql
security definer
set search_path = public
as $$
declare
    v_player_id uuid := public.current_player_id();
    v_gift public.tribe_gifts;
begin
    if v_player_id is null then
        raise exception 'Player profile not found';
    end if;

    select *
      into v_gift
      from public.tribe_gifts
     where id = p_gift_id
       for update;

    if not found then
        raise exception 'Gift not found';
    end if;

    if v_gift.recipient_player_id <> v_player_id then
        raise exception 'Only the recipient can claim this gift';
    end if;

    if v_gift.claimed then
        raise exception 'Gift has already been claimed';
    end if;

    if not public.is_tribe_member(v_gift.tribe_id) then
        raise exception 'Not a member of this tribe';
    end if;

    update public.tribe_gifts
       set claimed = true
     where id = p_gift_id
     returning * into v_gift;

    insert into public.player_inventory (player_id, item_key, quantity)
    values (v_player_id, v_gift.item_key, v_gift.quantity)
    on conflict (player_id, item_key)
    do update set quantity = public.player_inventory.quantity + excluded.quantity;

    return v_gift;
end;
$$;

grant select on table public.tribe_gifts to authenticated;
grant execute on function public.send_tribe_gift(uuid, uuid, text, bigint, text) to authenticated;
grant execute on function public.claim_tribe_gift(uuid) to authenticated;
