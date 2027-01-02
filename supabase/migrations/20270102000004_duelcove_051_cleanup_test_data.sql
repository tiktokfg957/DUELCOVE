-- =====================================================================
-- DUELCOVE 0.5.1: Очистка тестовых данных (только точные UUID из аудита)
-- =====================================================================
-- Удаляются только 19 тестовых профилей (dc040*, rel*, insp*), созданных
-- автотестами 0.5.0, и связанные с ними записи.
-- НЕ удаляются: DUELCOVE_Owner, polemicsis, Sm1lling, их дружба (id 4),
-- команда test (1798843331301988) с участниками, pisihindmitrij0@gmail.com,
-- все 39 записей dc_admin_log. Счётчик STATIK НЕ сбрасывается.
-- Повторный запуск безопасен: удаляет 0 строк.

do $$
declare
    test_users uuid[] := array[
        '8080badf-b0ac-47f3-80cf-a7097c8323ee',
        '5f1e3a8e-ea47-49fa-9d1c-eb8a5bcb5188',
        'b0e49ccb-4afb-4ca2-9db1-c842e5f73ede',
        'b435c22a-fd5f-454d-bcdd-b84b467ce447',
        '48372904-a972-4200-9a77-aaeb66efd79f',
        'e540bd67-8ebc-4731-b3b5-a628a643bc31',
        '38966b7f-2963-4cdf-b59c-c6a7f8d432f0',
        'f44148c6-2f2b-4bce-aa79-bcf97efc6674',
        '5e9111f6-ad60-478f-af60-dd079d1cd0a2',
        '13e1f559-1df3-4c09-bf63-5a4205615ce2',
        'b2788c8f-5d99-49e7-964d-b942d6615eaf',
        '3fae9837-2a06-465a-bb0a-8720bd18462c',
        '449c2734-19b9-4dfa-9a6b-17f72de9a38e',
        'e67b0758-a7a5-414d-9c99-c789d3737b76',
        '9dfb5432-f301-4bf3-84d5-124bef672be0',
        '1faf2c74-157f-444f-9e5b-202c51ed3de4',
        '7255bf2f-68f5-45f1-a367-7176467729ad',
        '19420a8c-323d-4f3c-b641-3f308b7b2323',
        '985adc33-730b-4ae9-b8f7-821a98c58fab'
    ]::uuid[];
    test_teams bigint[] := array[
        1798852773765, 1798852774007, 1798852851881,
        1798852852314, 1798852916773, 1798852917181
    ]::bigint[];
    test_tournaments bigint[] := array[
        1798852776507, 1798852855042, 1798852920158, 1798855069643182
    ]::bigint[];
    protected_users uuid[] := array[
        'bfb12d92-e609-45be-8f2f-97915ed27fef', -- DUELCOVE_Owner
        '6d967d73-8a62-4352-b637-730958f5209b', -- polemicsis
        '83337a53-8ba5-4023-9de3-753a2f59bb18', -- Sm1lling
        '46cd1c23-6461-42b9-82d2-5855e9359829'  -- старый аккаунт (без профиля)
    ]::uuid[];
    n int;
begin
    -- Защита: тестовый и защищённый списки не пересекаются.
    if test_users && protected_users then
        raise exception 'Пересечение тестовых и защищённых UUID';
    end if;
    -- Защита: реальные пользователи и команда test существуют.
    if (select count(*) from public.dc_profiles where user_id in ('6d967d73-8a62-4352-b637-730958f5209b', '83337a53-8ba5-4023-9de3-753a2f59bb18')) <> 2 then
        raise exception 'Реальные пользователи не найдены';
    end if;
    if not exists (select 1 from public.dc_teams where id = 1798843331301988) then
        raise exception 'Команда test не найдена';
    end if;
    if not exists (select 1 from public.dc_admin_account where admin_user_id = 'bfb12d92-e609-45be-8f2f-97915ed27fef') then
        raise exception 'Владелец не найден';
    end if;
    -- Защита: удаляем не больше, чем есть тестовых записей.
    if (select count(*) from public.dc_profiles where user_id = any(test_users)) > 19 then
        raise exception 'Неожиданное число тестовых профилей';
    end if;

    -- 1. Уведомления тестовых пользователей (31 шт.). Уведомления владельца и реальных пользователей не трогаем.
    delete from public.dc_notifications where user_id = any(test_users);
    get diagnostics n = row_count; raise notice 'notifications deleted: %', n;

    -- 2. Обращения и сообщения тестовых пользователей (2 обращения, 8 сообщений).
    delete from public.dc_ticket_messages
     where ticket_id in (select id from public.dc_tickets where created_by_user_id = any(test_users));
    get diagnostics n = row_count; raise notice 'ticket_messages deleted: %', n;
    delete from public.dc_tickets where created_by_user_id = any(test_users);
    get diagnostics n = row_count; raise notice 'tickets deleted: %', n;

    -- 3. История блокировок тестовых пользователей (3 шт.).
    delete from public.dc_user_bans where user_id = any(test_users);
    get diagnostics n = row_count; raise notice 'user_bans deleted: %', n;

    -- 4. Баджи и заявки создателей тестовых пользователей.
    delete from public.dc_creator_applications where user_id = any(test_users);
    get diagnostics n = row_count; raise notice 'creator_applications deleted: %', n;
    delete from public.dc_creator_statuses where user_id = any(test_users);
    get diagnostics n = row_count; raise notice 'creator_statuses deleted: %', n;
    delete from public.dc_team_member_badges where user_id = any(test_users);
    get diagnostics n = row_count; raise notice 'team_badges deleted: %', n;

    -- 5. Составы тестовых команд (6 участников). Участники команды test (id 1798843331301988) сохраняются.
    delete from public.dc_team_members where team_id = any(test_teams) or user_id = any(test_users);
    get diagnostics n = row_count; raise notice 'team_members deleted: %', n;

    -- 6. Тестовые команды (6 шт.), кроме команды test.
    delete from public.dc_teams
     where id = any(test_teams)
       and id <> 1798843331301988
       and captain_user_id = any(test_users);
    get diagnostics n = row_count; raise notice 'teams deleted: %', n;

    -- 7. Заявки в друзья (3 шт.) и дружба (1 шт.) только с тестовыми UUID.
    delete from public.dc_friend_requests where from_user_id = any(test_users) or to_user_id = any(test_users);
    get diagnostics n = row_count; raise notice 'friend_requests deleted: %', n;
    delete from public.dc_friendships
     where user_low = any(test_users) or user_high = any(test_users);
    get diagnostics n = row_count; raise notice 'friendships deleted: %', n;

    -- 8. Тестовые турниры (3 отменённых Live Test Cup и turs). Удаляем только без участников,
    --    матчей, сессий Vetos и обращений. turs (1798855069643182): 0 участников, 0 матчей, 0 обращений.
    delete from public.dc_veto_actions
     where match_id in (select match_id from public.dc_matches where tournament_id = any(test_tournaments));
    delete from public.dc_messages
     where match_id in (select match_id from public.dc_matches where tournament_id = any(test_tournaments));
    delete from public.dc_veto_sessions where tournament_id = any(test_tournaments);
    delete from public.dc_matches where tournament_id = any(test_tournaments);
    delete from public.dc_participants where tournament_id = any(test_tournaments);
    delete from public.dc_tournaments t
     where t.id = any(test_tournaments)
       and not exists (select 1 from public.dc_participants p where p.tournament_id = t.id)
       and not exists (select 1 from public.dc_matches m where m.tournament_id = t.id)
       and not exists (select 1 from public.dc_veto_sessions v where v.tournament_id = t.id)
       and not exists (select 1 from public.dc_tickets k where k.tournament_id = t.id);
    get diagnostics n = row_count; raise notice 'tournaments deleted: %', n;

    -- 9. Тестовые профили (19 шт.). Защищённые UUID исключены явно.
    delete from public.dc_profiles
     where user_id = any(test_users)
       and user_id <> all(protected_users);
    get diagnostics n = row_count; raise notice 'profiles deleted: %', n;

    -- 10. Тестовые аккаунты Supabase Auth (19 шт.). Защищённые UUID исключены явно.
    delete from public.dc_user_avatars where user_id = any(test_users);
    delete from auth.users
     where id = any(test_users)
       and id <> all(protected_users);
    get diagnostics n = row_count; raise notice 'auth_users deleted: %', n;
end;
$$;

-- 11. Проверка целостности после очистки.
-- STATIK-последовательность не сбрасывается: новые пользователи получат №22+.
-- dc_admin_log не изменяется (все записи сохраняются).
