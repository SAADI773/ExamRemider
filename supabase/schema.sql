-- =============================================================================
-- Exam Reminder — Supabase Phase 1 Database Schema & Row Level Security (RLS)
-- Run this entire script once in your Supabase Dashboard -> SQL Editor -> New Query
-- =============================================================================

-- 1. Profiles table linked to Supabase Auth users
create table if not exists public.profiles (
    id uuid primary key references auth.users (id) on delete cascade,
    full_name text not null default '',
    email text not null default '',
    department text not null default '',
    created_at timestamptz not null default timezone('utc', now()),
    updated_at timestamptz not null default timezone('utc', now())
);

-- 2. Exams table (mirrors Android Exam model 1:1)
create table if not exists public.exams (
    id text primary key,
    user_id uuid not null references auth.users (id) on delete cascade,
    title text not null check (char_length(trim(title)) between 1 and 80),
    course_code text not null default '' check (char_length(course_code) <= 24),
    subject_key text not null default 'general',
    exam_time_millis bigint not null,
    duration_minutes integer not null default 90 check (duration_minutes between 1 and 1440),
    room text not null default '' check (char_length(room) <= 80),
    seat text not null default '' check (char_length(seat) <= 32),
    notes text not null default '' check (char_length(notes) <= 500),
    remind_3_days boolean not null default true,
    remind_2_days boolean not null default true,
    remind_1_day boolean not null default true,
    remind_1_hour boolean not null default true,
    completed boolean not null default false,
    created_at_millis bigint not null default (extract(epoch from now()) * 1000)::bigint,
    updated_at_millis bigint not null default (extract(epoch from now()) * 1000)::bigint
);

create index if not exists idx_exams_user_time
    on public.exams (user_id, exam_time_millis asc);

-- 3. User Preferences table (default reminder stages + theme settings)
create table if not exists public.user_preferences (
    user_id uuid primary key references auth.users (id) on delete cascade,
    default_remind_3_days boolean not null default true,
    default_remind_2_days boolean not null default true,
    default_remind_1_day boolean not null default true,
    default_remind_1_hour boolean not null default true,
    theme_mode text not null default 'system' check (theme_mode in ('light', 'dark', 'system')),
    accent_palette text not null default 'cobalt' check (accent_palette in ('cobalt', 'emerald', 'indigo', 'amber', 'rose', 'teal')),
    updated_at timestamptz not null default timezone('utc', now())
);

-- =============================================================================
-- Enable Row Level Security (RLS) on every table
-- =============================================================================
alter table public.profiles enable row level security;
alter table public.exams enable row level security;
alter table public.user_preferences enable row level security;

-- Profiles policies: users can only view/edit their own profile
drop policy if exists "profiles_select_own" on public.profiles;
create policy "profiles_select_own"
    on public.profiles for select
    using (auth.uid() = id);

drop policy if exists "profiles_insert_own" on public.profiles;
create policy "profiles_insert_own"
    on public.profiles for insert
    with check (auth.uid() = id);

drop policy if exists "profiles_update_own" on public.profiles;
create policy "profiles_update_own"
    on public.profiles for update
    using (auth.uid() = id)
    with check (auth.uid() = id);

-- Exams policies: users can only access their own exams
drop policy if exists "exams_select_own" on public.exams;
create policy "exams_select_own"
    on public.exams for select
    using (auth.uid() = user_id);

drop policy if exists "exams_insert_own" on public.exams;
create policy "exams_insert_own"
    on public.exams for insert
    with check (auth.uid() = user_id);

drop policy if exists "exams_update_own" on public.exams;
create policy "exams_update_own"
    on public.exams for update
    using (auth.uid() = user_id)
    with check (auth.uid() = user_id);

drop policy if exists "exams_delete_own" on public.exams;
create policy "exams_delete_own"
    on public.exams for delete
    using (auth.uid() = user_id);

-- User preferences policies: users can only access their own preferences
drop policy if exists "prefs_select_own" on public.user_preferences;
create policy "prefs_select_own"
    on public.user_preferences for select
    using (auth.uid() = user_id);

drop policy if exists "prefs_insert_own" on public.user_preferences;
create policy "prefs_insert_own"
    on public.user_preferences for insert
    with check (auth.uid() = user_id);

drop policy if exists "prefs_update_own" on public.user_preferences;
create policy "prefs_update_own"
    on public.user_preferences for update
    using (auth.uid() = user_id)
    with check (auth.uid() = user_id);

-- =============================================================================
-- Trigger: automatically create profile & default preferences row on signup
-- =============================================================================
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
    insert into public.profiles (id, full_name, email, department)
    values (
        new.id,
        coalesce(new.raw_user_meta_data ->> 'full_name', ''),
        coalesce(new.email, ''),
        coalesce(new.raw_user_meta_data ->> 'department', '')
    )
    on conflict (id) do nothing;

    insert into public.user_preferences (user_id)
    values (new.id)
    on conflict (user_id) do nothing;

    return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
    after insert on auth.users
    for each row execute procedure public.handle_new_user();
