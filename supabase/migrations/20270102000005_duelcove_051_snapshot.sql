-- =====================================================================
-- DUELCOVE 0.5.1: обновлённый dc_snapshot (публичные аватары и галочки,
-- каталог магазина, заявки создателей контента)
-- =====================================================================
create or replace function public.dc_snapshot() returns jsonb
language sql stable security definer set search_path = public as $$
    select jsonb_build_object(
        'is_admin', public.dc_is_admin(),
        'admin_name', case when public.dc_is_admin() then coalesce((select admin_name from public.dc_admin_account limit 1), '') else '' end,
        'me', coalesce((select jsonb_agg(to_jsonb(p) || jsonb_build_object('is_admin', public.dc_is_admin(), 'statik_code', public.dc_statik_code(p.statik))) from public.dc_profiles p where p.user_id = auth.uid()), '[]'::jsonb),
        'profiles_public', coalesce((select jsonb_agg(jsonb_build_object('user_id', p.user_id, 'nickname', p.nickname, 'player_id', p.player_id, 'avatar_url', p.avatar_url, 'creator_status', coalesce(cs.status, 'NONE'), 'creator_badge_color', coalesce(cs.badge_color, ''), 'team_badge', coalesce(tb.badge_type, 'NONE')) order by p.statik asc) from public.dc_profiles p left join public.dc_creator_statuses cs on cs.user_id = p.user_id left join public.dc_team_member_badges tb on tb.user_id = p.user_id), '[]'::jsonb),
        'store_items', coalesce((select jsonb_agg(to_jsonb(i) order by i.sort_order, i.id) from public.dc_store_items i where i.is_active = true or public.dc_is_admin()), '[]'::jsonb),
        'creator_applications', case when public.dc_is_admin() then coalesce((select jsonb_agg(to_jsonb(a) order by a.applied_at desc, a.id desc) from public.dc_creator_applications a), '[]'::jsonb) else coalesce((select jsonb_agg(to_jsonb(a) order by a.applied_at desc, a.id desc) from public.dc_creator_applications a where a.user_id = auth.uid()), '[]'::jsonb) end,
        'tournaments', coalesce((select jsonb_agg(to_jsonb(t) order by t.id) from public.dc_tournaments t), '[]'::jsonb),
        'participants', coalesce((select jsonb_agg(to_jsonb(p) order by p.id) from public.dc_participants p), '[]'::jsonb),
        'matches', coalesce((select jsonb_agg(to_jsonb(m) order by m.match_id) from public.dc_matches m), '[]'::jsonb),
        'veto_sessions', coalesce((select jsonb_agg(to_jsonb(s)) from public.dc_veto_sessions s), '[]'::jsonb),
        'veto_actions', coalesce((select jsonb_agg(to_jsonb(a) order by a.id) from public.dc_veto_actions a), '[]'::jsonb),
        'messages', coalesce((select jsonb_agg(to_jsonb(m) order by m.id) from public.dc_messages m), '[]'::jsonb),
        'teams', coalesce((select jsonb_agg(to_jsonb(t) order by t.id) from public.dc_teams t), '[]'::jsonb),
        'team_members', coalesce((select jsonb_agg(to_jsonb(m) order by m.id) from public.dc_team_members m), '[]'::jsonb),
        'tickets', case when public.dc_is_admin() then coalesce((select jsonb_agg(to_jsonb(t) order by t.last_message_at desc, t.id desc) from public.dc_tickets t), '[]'::jsonb) else coalesce((select jsonb_agg(to_jsonb(t) order by t.last_message_at desc, t.id desc) from public.dc_tickets t where t.created_by_user_id = auth.uid()), '[]'::jsonb) end,
        'ticket_messages', case when public.dc_is_admin() then coalesce((select jsonb_agg(to_jsonb(m) order by m.id) from public.dc_ticket_messages m), '[]'::jsonb) else coalesce((select jsonb_agg(to_jsonb(m) order by m.id) from public.dc_ticket_messages m join public.dc_tickets t on t.id = m.ticket_id where t.created_by_user_id = auth.uid()), '[]'::jsonb) end,
        'notifications', coalesce((select jsonb_agg(to_jsonb(n) order by n.id desc) from (select * from public.dc_notifications where user_id = auth.uid() order by id desc limit 100) n), '[]'::jsonb),
        'friends', public.dc_friends_list(),
        'friend_requests', public.dc_friend_requests_list(),
        'admin_users', case when public.dc_is_admin() then coalesce((select jsonb_agg(jsonb_build_object(
            'user_id', p.user_id, 'statik', p.statik, 'statik_code', public.dc_statik_code(p.statik), 'nickname', p.nickname, 'player_id', p.player_id, 'avatar_url', p.avatar_url, 'created_at', p.created_at,
            'is_blocked', (p.is_blocked and (p.blocked_until = 0 or p.blocked_until > public.dc_now_ms())), 'blocked_reason', p.blocked_reason, 'blocked_at', p.blocked_at, 'blocked_until', p.blocked_until,
            'creator_status', coalesce(cs.status, 'NONE'), 'creator_badge_color', coalesce(cs.badge_color, ''), 'team_badge', coalesce(tb.badge_type, 'NONE'),
            'teams', coalesce((select jsonb_agg(jsonb_build_object('id', t.id, 'name', t.name, 'wins', t.wins, 'matches', t.matches, 'is_deleted', t.is_deleted)) from public.dc_team_members m join public.dc_teams t on t.id = m.team_id where m.user_id = p.user_id), '[]'::jsonb),
            'bans', coalesce((select jsonb_agg(jsonb_build_object('id', b.id, 'reason', b.reason, 'banned_at', b.banned_at, 'expires_at', b.expires_at, 'lifted_at', b.lifted_at, 'admin_name', b.admin_name) order by b.id desc) from public.dc_user_bans b where b.user_id = p.user_id), '[]'::jsonb)
        ) order by p.statik asc) from public.dc_profiles p left join public.dc_creator_statuses cs on cs.user_id = p.user_id left join public.dc_team_member_badges tb on tb.user_id = p.user_id), '[]'::jsonb) else '[]'::jsonb end,
        'admin_log', case when public.dc_is_admin() then coalesce((select jsonb_agg(to_jsonb(l) order by l.id desc) from (select * from public.dc_admin_log order by id desc limit 200) l), '[]'::jsonb) else '[]'::jsonb end
    );
$$;
revoke all on function public.dc_snapshot() from public, anon;
grant execute on function public.dc_snapshot() to authenticated;
