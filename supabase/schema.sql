-- ParkEase cloud phase (OPTIONAL).
-- The Android app works fully offline with Room + demo seed data and needs
-- none of this. Run this in the Supabase SQL editor only when you want
-- shared lots/slots/bookings across devices.
--
-- Security model (learned from Safar):
--   * publishable (anon) key may READ lots/slots only.
--   * bookings are readable/writable only by their owner (auth.uid()).
--   * grants AND row-level security are both required — either alone is not enough.
--   * the service_role / secret key never ships in the app.

create table if not exists public.parking_lots (
    id bigint primary key,
    name text not null,
    area text not null,
    city text not null,
    latitude double precision not null,
    longitude double precision not null,
    price_per_hour_paise bigint not null check (price_per_hour_paise >= 0),
    rating double precision not null default 0,
    amenities text not null default '',
    open_24_hours boolean not null default true,
    created_at timestamptz not null default now()
);

create table if not exists public.slots (
    id bigint primary key,
    lot_id bigint not null references public.parking_lots(id) on delete cascade,
    label text not null,
    type text not null default 'Standard',
    unique (lot_id, label)
);

create table if not exists public.bookings (
    id bigint generated always as identity primary key,
    code text not null unique,
    user_id uuid not null references auth.users(id) on delete cascade,
    lot_id bigint not null references public.parking_lots(id),
    slot_id bigint not null references public.slots(id),
    vehicle_plate text not null,
    start_at timestamptz not null,
    end_at timestamptz not null check (end_at > start_at),
    amount_paise bigint not null check (amount_paise >= 0),
    status text not null check (status in ('HELD','BOOKED','ACTIVE','COMPLETED','CANCELLED')),
    created_at timestamptz not null default now()
);

-- Hard double-booking guard at the database level: two live bookings for the
-- same slot may not overlap in time. Requires the btree_gist extension.
create extension if not exists btree_gist;
alter table public.bookings
    add constraint bookings_no_overlap
    exclude using gist (
        slot_id with =,
        tstzrange(start_at, end_at) with &&
    )
    where (status in ('HELD','BOOKED','ACTIVE'));

create index if not exists bookings_user_idx on public.bookings(user_id);
create index if not exists bookings_slot_time_idx on public.bookings(slot_id, start_at, end_at);
create index if not exists slots_lot_idx on public.slots(lot_id);

alter table public.parking_lots enable row level security;
alter table public.slots enable row level security;
alter table public.bookings enable row level security;

-- Grants (table privileges) — RLS policies below still apply on top.
grant select on public.parking_lots, public.slots to anon, authenticated;
grant select, insert, update on public.bookings to authenticated;
grant all on public.parking_lots, public.slots, public.bookings to service_role;

-- Policies.
drop policy if exists "lots are public" on public.parking_lots;
create policy "lots are public" on public.parking_lots
    for select using (true);

drop policy if exists "slots are public" on public.slots;
create policy "slots are public" on public.slots
    for select using (true);

drop policy if exists "users read own bookings" on public.bookings;
create policy "users read own bookings" on public.bookings
    for select using (auth.uid() = user_id);

drop policy if exists "users create own bookings" on public.bookings;
create policy "users create own bookings" on public.bookings
    for insert with check (auth.uid() = user_id);

drop policy if exists "users update own bookings" on public.bookings;
create policy "users update own bookings" on public.bookings
    for update using (auth.uid() = user_id) with check (auth.uid() = user_id);

-- Availability check without exposing other users' bookings:
-- returns slot ids blocked in a window for one lot.
create or replace function public.blocked_slots(p_lot_id bigint, p_start timestamptz, p_end timestamptz)
returns setof bigint
language sql
security definer
set search_path = public
as $$
    select distinct slot_id
    from public.bookings
    where lot_id = p_lot_id
      and status in ('HELD','BOOKED','ACTIVE')
      and start_at < p_end
      and p_start < end_at;
$$;
grant execute on function public.blocked_slots(bigint, timestamptz, timestamptz) to anon, authenticated;
