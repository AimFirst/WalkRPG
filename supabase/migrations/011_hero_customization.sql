-- ============================================================================
-- KINHEARTH: Hero Customization (Body Preset & Cloak Accent)
-- ============================================================================
alter table public.players
add column if not exists hero_body_type text not null default 'boy' check (hero_body_type in ('boy', 'girl')),
    add column if not exists hero_accent_hex text not null default '#3B82F6';
