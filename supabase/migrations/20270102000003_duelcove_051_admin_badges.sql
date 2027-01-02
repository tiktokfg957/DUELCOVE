-- =====================================================================
-- DUELCOVE 0.5.1: Административная панель — галочки, статусы, снимок
-- =====================================================================
-- Все операции изменения статусов доступны только администратору
-- (dc_is_admin) и пишут запись в dc_admin_log.

create or replace function public.dc_find_user_by_statik_or_pid(p_search text) returns jsonb
language plpgsql stable security definer set search_path = public as $$
declare
    raw text := trim(coalesce(p_search, ''));
    digits text;
    statik_num bigint;
    result jsonb;
begin
    if not public.dc_is_admin() then raise exception 'Только администратор'; end if;
    if raw = '' then return null; end if;

    digits := regexp_replace(upper(raw), '^STATIK#', '');
    if digits ~ '^[0-9]+$' then
        statik_num := digits::bigint;
    end if;

    select jsonb_build_object(
        'user_id', p.user_id,
        'statik', p.statik,
        'statik_code', public.dc_statik_code(p.statik),
        'nickname', p.nickname,
        'player_id', p.player_id,
        'avatar_url', p.avatar_url,
        'is_blocked', (p.is_blocked and (p.blocked_until = 0 or p.blocked_until > public.dc_now_ms())),
        'creator_status', coalesce((select cs.status from public.dc_creator_statuses cs where cs.user_id = p.user_id), 'NONE'),
        'creator_platform', coalesce((select cs.platform from public.dc_creator_statuses cs where cs.user_id = p.user_id), ''),
        'creator_subscribers', coalesce((select cs.subscriber_count from public.dc_creator_statuses cs where cs.user_id = p.user_id), 0),
        'creator_badge_color', coalesce((select cs.badge_color from public.dc_creator_statuses cs where cs.user_id = p.user_id), ''),
        'team_badge', coalesce((select b.badge_type from public.dc_team_member_badges b where b.user_id = p.user_id), 'NONE')
    ) into result
    from public.dc_profiles p
    where p.player_id = raw
       or lower(p.nickname) = lower(raw)
       or (statik_num is not null and p.statik = statik_num)
    limit 1;
    return result;
end;
$$;

create or replace function public.dc_admin_set_creator_status(
    p_user_id uuid, p_platform text, p_status text, p_subscriber_count bigint
) returns boolean
language plpgsql volatile security definer set search_path = public as $$
declare
    plat text := upper(trim(coalesce(p_platform, '')));
    st text := upper(trim(coalesce(p_status, '')));
    cnt bigint := coalesce(p_subscriber_count, 0);
    need bigint;
    prof public.dc_profiles;
    now_ms bigint := public.dc_now_ms();
    label text;
begin
    if not public.dc_is_admin() then raise exception 'Только администратор'; end if;
    if plat not in ('YOUTUBE', 'TWITCH', 'TIKTOK') then raise exception 'Некорректная платформа'; end if;
    if st not in ('RISING', 'VERIFIED', 'ELITE') then raise exception 'Некорректный статус'; end if;
    need := public.dc_creator_threshold(plat, st);
    if cnt < need then
        raise exception 'Для статуса % на % нужно минимум % подписчиков', st, plat, need;
    end if;
    select * into prof from public.dc_profiles where user_id = p_user_id;
    if not found then raise exception 'Пользователь не найден'; end if;

    insert into public.dc_creator_statuses(user_id, platform, subscriber_count, status, badge_color, verified_at, created_at, updated_at)
    values (p_user_id, plat, cnt, st, public.dc_creator_badge_color(st), now_ms, now_ms, now_ms)
    on conflict (user_id) do update set
        platform = excluded.platform,
        subscriber_count = excluded.subscriber_count,
        status = excluded.status,
        badge_color = excluded.badge_color,
        verified_at = now_ms,
        updated_at = now_ms;

    -- Одобряем ожидающую заявку на эту платформу, если она есть.
    update public.dc_creator_applications
       set status = 'APPROVED', admin_responded_at = now_ms,
           admin_notes = 'Статус назначен администратором: ' || st
     where user_id = p_user_id and platform = plat and status = 'PENDING';

    label := case st when 'RISING' then 'Rising Creator' when 'VERIFIED' then 'Verified Creator' else 'Elite Creator' end;
    perform public.dc_notify(p_user_id, 'SYSTEM', 'Статус создателя контента',
        'Администрация DUELCOVE присвоила статус «' || label || '».');
    perform public.dc_admin_log('CREATOR_STATUS_SET', 'user', p_user_id::text,
        'Пользователь «' || prof.nickname || '»: статус ' || st || ' (' || plat || ', ' || cnt || ' подписчиков)');
    return true;
end;
$$;

create or replace function public.dc_admin_clear_creator_status(p_user_id uuid) returns boolean
language plpgsql volatile security definer set search_path = public as $$
declare
    prof public.dc_profiles;
begin
    if not public.dc_is_admin() then raise exception 'Только администратор'; end if;
    select * into prof from public.dc_profiles where user_id = p_user_id;
    if not found then raise exception 'Пользователь не найден'; end if;
    delete from public.dc_creator_statuses where user_id = p_user_id;
    perform public.dc_notify(p_user_id, 'SYSTEM', 'Статус создателя контента',
        'Статус создателя контента снят администрацией DUELCOVE.');
    perform public.dc_admin_log('CREATOR_STATUS_CLEAR', 'user', p_user_id::text,
        'Пользователь «' || prof.nickname || '»: статус создателя снят');
    return true;
end;
$$;

create or replace function public.dc_admin_review_creator_application(
    p_app_id bigint, p_approve boolean, p_status text default null, p_notes text default ''
) returns boolean
language plpgsql volatile security definer set search_path = public as $$
declare
    app public.dc_creator_applications;
    prof public.dc_profiles;
    st text := upper(trim(coalesce(p_status, '')));
    need bigint;
    now_ms bigint := public.dc_now_ms();
begin
    if not public.dc_is_admin() then raise exception 'Только администратор'; end if;
    select * into app from public.dc_creator_applications where id = p_app_id;
    if not found then raise exception 'Заявка не найдена'; end if;
    if app.status <> 'PENDING' then raise exception 'Заявка уже рассмотрена'; end if;
    select * into prof from public.dc_profiles where user_id = app.user_id;
    if not found then raise exception 'Пользователь не найден'; end if;

    if coalesce(p_approve, false) then
        if st = '' then
            st := case
                when app.subscriber_count >= public.dc_creator_threshold(app.platform, 'ELITE') then 'ELITE'
                when app.subscriber_count >= public.dc_creator_threshold(app.platform, 'VERIFIED') then 'VERIFIED'
                when app.subscriber_count >= public.dc_creator_threshold(app.platform, 'RISING') then 'RISING'
                else null end;
        end if;
        if st is null or st not in ('RISING', 'VERIFIED', 'ELITE') then
            raise exception 'Недостаточно подписчиков для статуса создателя';
        end if;
        need := public.dc_creator_threshold(app.platform, st);
        if app.subscriber_count < need then
            raise exception 'Для статуса % на % нужно минимум % подписчиков', st, app.platform, need;
        end if;
        insert into public.dc_creator_statuses(user_id, platform, subscriber_count, status, badge_color, verified_at, created_at, updated_at)
        values (app.user_id, app.platform, app.subscriber_count, st, public.dc_creator_badge_color(st), now_ms, now_ms, now_ms)
        on conflict (user_id) do update set
            platform = excluded.platform, subscriber_count = excluded.subscriber_count,
            status = excluded.status, badge_color = excluded.badge_color,
            verified_at = now_ms, updated_at = now_ms;
        update public.dc_creator_applications
           set status = 'APPROVED', admin_responded_at = now_ms, admin_notes = left(trim(coalesce(p_notes, '')), 300)
         where id = p_app_id;
        perform public.dc_notify(app.user_id, 'SYSTEM', 'Заявка создателя одобрена',
            'Администрация DUELCOVE присвоила статус «' || st || '».');
        perform public.dc_admin_log('CREATOR_APPLICATION_APPROVE', 'application', p_app_id::text,
            'Заявка «' || prof.nickname || '» одобрена: ' || st || ' (' || app.platform || ')');
    else
        update public.dc_creator_applications
           set status = 'REJECTED', admin_responded_at = now_ms, admin_notes = left(trim(coalesce(p_notes, '')), 300)
         where id = p_app_id;
        perform public.dc_notify(app.user_id, 'SYSTEM', 'Заявка создателя отклонена',
            'Заявка на статус создателя контента отклонена администрацией DUELCOVE.');
        perform public.dc_admin_log('CREATOR_APPLICATION_REJECT', 'application', p_app_id::text,
            'Заявка «' || prof.nickname || '» отклонена');
    end if;
    return true;
end;
$$;

create or replace function public.dc_admin_set_team_badge(p_user_id uuid, p_badge_type text) returns boolean
language plpgsql volatile security definer set search_path = public as $$
declare
    bt text := upper(trim(coalesce(p_badge_type, '')));
    prof public.dc_profiles;
    now_ms bigint := public.dc_now_ms();
    label text;
begin
    if not public.dc_is_admin() then raise exception 'Только администратор'; end if;
    if bt not in ('MODERATOR', 'TESTER', 'CREATOR') then raise exception 'Некорректный бадж'; end if;
    select * into prof from public.dc_profiles where user_id = p_user_id;
    if not found then raise exception 'Пользователь не найден'; end if;

    insert into public.dc_team_member_badges(user_id, badge_type, assigned_at, assigned_by)
    values (p_user_id, bt, now_ms, auth.uid())
    on conflict (user_id) do update set
        badge_type = excluded.badge_type, assigned_at = now_ms, assigned_by = auth.uid();

    label := case bt when 'MODERATOR' then 'Moderator' when 'TESTER' then 'Tester' else 'Creator' end;
    perform public.dc_notify(p_user_id, 'SYSTEM', 'Статус Team DUELCOVE',
        'Администрация DUELCOVE присвоила статус «' || label || '».');
    perform public.dc_admin_log('TEAM_BADGE_SET', 'user', p_user_id::text,
        'Пользователь «' || prof.nickname || '»: бадж ' || bt);
    return true;
end;
$$;

create or replace function public.dc_admin_clear_team_badge(p_user_id uuid) returns boolean
language plpgsql volatile security definer set search_path = public as $$
declare
    prof public.dc_profiles;
begin
    if not public.dc_is_admin() then raise exception 'Только администратор'; end if;
    select * into prof from public.dc_profiles where user_id = p_user_id;
    if not found then raise exception 'Пользователь не найден'; end if;
    delete from public.dc_team_member_badges where user_id = p_user_id;
    perform public.dc_notify(p_user_id, 'SYSTEM', 'Статус Team DUELCOVE',
        'Статус Team DUELCOVE снят администрацией DUELCOVE.');
    perform public.dc_admin_log('TEAM_BADGE_CLEAR', 'user', p_user_id::text,
        'Пользователь «' || prof.nickname || '»: бадж Team DUELCOVE снят');
    return true;
end;
$$;

revoke all on function public.dc_find_user_by_statik_or_pid(text) from public, anon;
revoke all on function public.dc_admin_set_creator_status(uuid, text, text, bigint) from public, anon;
revoke all on function public.dc_admin_clear_creator_status(uuid) from public, anon;
revoke all on function public.dc_admin_review_creator_application(bigint, boolean, text, text) from public, anon;
revoke all on function public.dc_admin_set_team_badge(uuid, text) from public, anon;
revoke all on function public.dc_admin_clear_team_badge(uuid) from public, anon;
grant execute on function public.dc_find_user_by_statik_or_pid(text) to authenticated, service_role;
grant execute on function public.dc_admin_set_creator_status(uuid, text, text, bigint) to authenticated, service_role;
grant execute on function public.dc_admin_clear_creator_status(uuid) to authenticated, service_role;
grant execute on function public.dc_admin_review_creator_application(bigint, boolean, text, text) to authenticated, service_role;
grant execute on function public.dc_admin_set_team_badge(uuid, text) to authenticated, service_role;
grant execute on function public.dc_admin_clear_team_badge(uuid) to authenticated, service_role;

-- Снимок 0.5.1: публичные данные профилей (аватар, галочки), магазин,
-- заявки создателей. dc_snapshot читает только авторизованный пользователь.
create or replace function public.dc_snapshot() returns jsonb
language sql stable security definer set search_path = public as $$
    select jsonb_build_object(
        'is_admin', public.dc_is_admin(),
        'admin_name', case when public.dc_is_admin()
            then coalesce((select admin_name from public.dc_admin_account limit 1), '') else '' end,
        'me', coalesce((
            select jsonb_agg(
                to_jsonb(p) || jsonb_build_object(
                    'is_admin', public.dc_is_admin(),
                    'statik_code', public.dc_statik_code(p.statik)
                )
            )
              from public.dc_profiles p where p.user_id = auth.uid()
        ), '[]'::jsonb),
        'profiles_public', coalesce((
            select jsonb_agg(jsonb_build_object(
                'user_id', p.user_id,
                'nickname', p.nickname,
                'player_id', p.player_id,
                'avatar_url', p.avatar_url,
                'creator_status', coalesce(cs.status, 'NONE'),
                'creator_badge_color', coalesce(cs.badge_color, ''),
                'team_badge', coalesce(tb.badge_type, 'NONE')
            ) order by p.statik asc)
              from public.dc_profiles p
              left join public.dc_creator_statuses cs on cs.user_id = p.user_id
              left join public.dc_team_member_badges tb on tb.user_id = p.user_id
        ), '[]'::jsonb),
        'store_items', coalesce((
            select jsonb_agg(to_jsonb(i) order by i.sort_order, i.id)
              from public.dc_store_items i where i.is_active = true or public.dc_is_admin()
        ), '[]'::jsonb),
        'creator_applications', case when public.dc_is_admin() then coalesce((
            select jsonb_agg(to_jsonb(a) order by a.applied_at desc, a.id desc)
              from public.dc_creator_applications a
        ), '[]'::jsonb) else coalesce((
            select jsonb_agg(to_jsonb(a) order by a.applied_at desc, a.id desc)
              from public.dc_creator_applications a where a.user_id = auth.uid()
        ), '[]'::jsonb) end,
        'tournaments', coalesce((select jsonb_agg(to_jsonb(t) order by t.id) from public.dc_tournaments t), '[]'::jsonb),
        'participants', coalesce((select jsonb_agg(to_jsonb(p) order by p.id) from public.dc_participants p), '[]'::jsonb),
        'matches', coalesce((select jsonb_agg(to_jsonb(m) order by m.match_id) from public.dc_matches m), '[]'::jsonb),
        'veto_sessions', coalesce((select jsonb_agg(to_jsonb(s)) from public.dc_veto_sessions s), '[]'::jsonb),
        'veto_actions', coalesce((select jsonb_agg(to_jsonb(a) order by a.id) from public.dc_veto_actions a), '[]'::jsonb),
        'messages', coalesce((select jsonb_agg(to_jsonb(m) order by m.id) from public.dc_messages m), '[]'::jsonb),
        'teams', coalesce((select jsonb_agg(to_jsonb(t) order by t.id) from public.dc_teams t), '[]'::jsonb),
        'team_members', coalesce((select jsonb_agg(to_jsonb(m) order by m.id) from public.dc_team_members m), '[]'::jsonb),
        'tickets', case when public.dc_is_admin() then coalesce((
            select jsonb_agg(to_jsonb(t) order by t.last_message_at desc, t.id desc) from public.dc_tickets t
        ), '[]'::jsonb) else coalesce((
            select jsonb_agg(to_jsonb(t) order by t.last_message_at desc, t.id desc)
              from public.dc_tickets t where t.created_by_user_id = auth.uid()
        ), '[]'::jsonb) end,
        'ticket_messages', case when public.dc_is_admin() then coalesce((
            select jsonb_agg(to_jsonb(m) order by m.id) from public.dc_ticket_messages m
        ), '[]'::jsonb) else coalesce((
            select jsonb_agg(to_jsonb(m) order by m.id)
              from public.dc_ticket_messages m join public.dc_tickets t on t.id = m.ticket_id
             where t.created_by_user_id = auth.uid()
        ), '[]'::jsonb) end,
        'notifications', coalesce((
            select jsonb_agg(to_jsonb(n) order by n.id desc)
              from (select * from public.dc_notifications where user_id = auth.uid() order by id desc limit 100) n
        ), '[]'::jsonb),
        'friends', public.dc_friends_list(),
        'friend_requests', public.dc_friend_requests_list(),
        'admin_users', case when public.dc_is_admin() then coalesce((
            select jsonb_agg(jsonb_build_object(
                'user_id', p.user_id,
                'statik', p.statik,
                'statik_code', public.dc_statik_code(p.statik),
                'nickname', p.nickname,
                'player_id', p.player_id,
                'avatar_url', p.avatar_url,
                'created_at', p.created_at,
                'is_blocked', (p.is_blocked and (p.blocked_until = 0 or p.blocked_until > public.dc_now_ms())),
                'blocked_reason', p.blocked_reason,
                'blocked_at', p.blocked_at,
                'blocked_until', p.blocked_until,
                'creator_status', coalesce(cs.status, 'NONE'),
                'creator_badge_color', coalesce(cs.badge_color, ''),
                'team_badge', coalesce(tb.badge_type, 'NONE'),
                'teams', coalesce((
                    select jsonb_agg(jsonb_build_object('id', t.id, 'name', t.name, 'wins', t.wins, 'matches', t.matches, 'is_deleted', t.is_deleted))
                      from public.dc_team_members m join public.dc_teams t on t.id = m.team_id
                     where m.user_id = p.user_id
                ), '[]'::jsonb),
                'bans', coalesce((
                    select jsonb_agg(jsonb_build_object(
                        'id', b.id, 'reason', b.reason, 'banned_at', b.banned_at,
                        'expires_at', b.expires_at, 'lifted_at', b.lifted_at, 'admin_name', b.admin_name
                    ) order by b.id desc)
                      from public.dc_user_bans b where b.user_id = p.user_id
                ), '[]'::jsonb)
            ) order by p.statik asc)
              from public.dc_profiles p
              left join public.dc_creator_statuses cs on cs.user_id = p.user_id
              left join public.dc_team_member_badges tb on tb.user_id = p.user_id
        ), '[]'::jsonb) else '[]'::jsonb end,
        'admin_log', case when public.dc_is_admin() then coalesce((
            select jsonb_agg(to_jsonb(l) order by l.id desc)
              from (select * from public.dc_admin_log order by id desc limit 200) l
        ), '[]'::jsonb) else '[]'::jsonb end
    );
$$;

revoke all on function public.dc_snapshot() from public, anon;
grant execute on function public.dc_snapshot() to authenticated;
