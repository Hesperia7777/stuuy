-- Tama Study Club：Supabase 資料表設定
-- 用法：Supabase 專案 → SQL Editor → New query → 整份貼上 → Run

-- 1. 每個人的完整資料（任務、課表、星星、房間…），只有本人能讀寫
create table if not exists public.app_state (
  user_id uuid primary key references auth.users on delete cascade,
  data jsonb not null,
  updated_at timestamptz not null default now()
);
alter table public.app_state enable row level security;
drop policy if exists "own state" on public.app_state;
create policy "own state" on public.app_state
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

-- 2. 給好友看的公開資料（暱稱、寵物、房間、今天進度）
create table if not exists public.profiles (
  user_id uuid primary key references auth.users on delete cascade,
  code text unique not null,
  nick text,
  pet jsonb,
  room jsonb,
  prog jsonb,
  updated_at timestamptz default now()
);
alter table public.profiles enable row level security;

-- 3. 好友關係（雙向各一筆）
create table if not exists public.friends (
  user_id uuid references auth.users on delete cascade,
  friend_id uuid references auth.users on delete cascade,
  created_at timestamptz default now(),
  primary key (user_id, friend_id)
);
alter table public.friends enable row level security;
drop policy if exists "see own friends" on public.friends;
create policy "see own friends" on public.friends for select using (auth.uid() = user_id);

drop policy if exists "insert own profile" on public.profiles;
create policy "insert own profile" on public.profiles for insert with check (auth.uid() = user_id);
drop policy if exists "update own profile" on public.profiles;
create policy "update own profile" on public.profiles for update using (auth.uid() = user_id) with check (auth.uid() = user_id);
drop policy if exists "read own or friends" on public.profiles;
create policy "read own or friends" on public.profiles for select using (
  auth.uid() = user_id
  or exists (select 1 from public.friends f where f.user_id = auth.uid() and f.friend_id = profiles.user_id)
);

-- 用好友代碼加好友（不用開放所有人讀取代碼）
create or replace function public.add_friend(p_code text) returns uuid
language plpgsql security definer set search_path = public as $$
declare fid uuid;
begin
  if auth.uid() is null then raise exception 'NOT_LOGGED_IN'; end if;
  select user_id into fid from profiles where code = upper(p_code);
  if fid is null then raise exception 'NOT_FOUND'; end if;
  if fid = auth.uid() then raise exception 'SELF'; end if;
  insert into friends(user_id, friend_id) values (auth.uid(), fid), (fid, auth.uid())
  on conflict do nothing;
  return fid;
end $$;

create or replace function public.remove_friend(p_fid uuid) returns void
language sql security definer set search_path = public as $$
  delete from friends
  where (user_id = auth.uid() and friend_id = p_fid) or (user_id = p_fid and friend_id = auth.uid());
$$;

revoke all on function public.add_friend(text) from public, anon;
revoke all on function public.remove_friend(uuid) from public, anon;
grant execute on function public.add_friend(text) to authenticated;
grant execute on function public.remove_friend(uuid) to authenticated;

-- 4. 送給好友的禮物（食物或星星）
create table if not exists public.gifts (
  id bigint generated always as identity primary key,
  from_id uuid not null default auth.uid() references auth.users on delete cascade,
  to_id uuid not null references auth.users on delete cascade,
  kind text not null check (kind in ('item', 'star')),
  item text,
  amount int not null default 1 check (amount between 1 and 100),
  claimed boolean not null default false,
  created_at timestamptz default now()
);
alter table public.gifts enable row level security;
drop policy if exists "send to friends" on public.gifts;
create policy "send to friends" on public.gifts for insert with check (
  from_id = auth.uid()
  and claimed = false
  and exists (select 1 from public.friends f where f.user_id = auth.uid() and f.friend_id = to_id)
);
drop policy if exists "see my gifts" on public.gifts;
create policy "see my gifts" on public.gifts for select using (to_id = auth.uid() or from_id = auth.uid());
drop policy if exists "claim my gifts" on public.gifts;
create policy "claim my gifts" on public.gifts for update using (to_id = auth.uid()) with check (to_id = auth.uid());

-- 5. 讓登入的使用者可以透過 API 存取（實際能讀寫哪些資料仍由上面的規則限制）
grant usage on schema public to authenticated;
grant select, insert, update, delete on public.app_state, public.profiles, public.friends, public.gifts to authenticated;
