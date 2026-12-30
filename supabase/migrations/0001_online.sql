-- Friends and time bets. Tables live in a schema the API does not expose;
-- the only way in is the functions in public, which check the player secret.
create schema if not exists app;

create table app.players (
  id uuid primary key default gen_random_uuid(),
  nickname text not null,
  friend_code text not null unique,
  secret_hash bytea not null,
  created_at timestamptz not null default now()
);
create table app.friendships (
  player_id uuid not null references app.players on delete cascade,
  friend_id uuid not null references app.players on delete cascade,
  primary key (player_id, friend_id)
);
-- Append-only: each phone applies the entries it has not seen yet.
create table app.ledger (
  id bigint generated always as identity primary key,
  player_id uuid not null references app.players on delete cascade,
  amount int not null,
  reason text not null,
  ref uuid not null,
  created_at timestamptz not null default now()
);
create index on app.ledger (player_id, id);
create table app.duels (
  id uuid primary key default gen_random_uuid(),
  challenger uuid not null references app.players on delete cascade,
  opponent uuid not null references app.players on delete cascade,
  game text not null check (game in ('coin', 'dice', 'card')),
  stake int not null,
  status text not null default 'pending'
    check (status in ('pending', 'done', 'declined', 'cancelled', 'expired')),
  winner uuid,
  detail text not null default '',
  created_at timestamptz not null default now()
);
create table app.tables (
  id uuid primary key default gen_random_uuid(),
  host uuid not null references app.players on delete cascade,
  stake int not null,
  status text not null default 'waiting'
    check (status in ('waiting', 'playing', 'finished', 'cancelled')),
  deck int[] not null default '{}',
  turn_seat int not null default 0,
  turn_started_at timestamptz,
  created_at timestamptz not null default now()
);
create table app.seats (
  table_id uuid not null references app.tables on delete cascade,
  player_id uuid not null references app.players on delete cascade,
  seat int not null,
  cards int[] not null default '{}',
  done boolean not null default false,
  won int not null default 0,
  primary key (table_id, player_id)
);

alter table app.players enable row level security;
alter table app.friendships enable row level security;
alter table app.ledger enable row level security;
alter table app.duels enable row level security;
alter table app.tables enable row level security;
alter table app.seats enable row level security;

create function app.auth(p_id uuid, p_secret text) returns void
language plpgsql set search_path = '' as $$
begin
  if not exists (select 1 from app.players
                 where id = p_id and secret_hash = sha256(convert_to(p_secret, 'UTF8'))) then
    raise exception 'unauthorized';
  end if;
end $$;

create function app.pay(p_player uuid, p_amount int, p_reason text, p_ref uuid) returns void
language sql set search_path = '' as $$
  insert into app.ledger (player_id, amount, reason, ref) values (p_player, p_amount, p_reason, p_ref);
$$;

create function app.check_stake(p_stake int) returns void
language plpgsql set search_path = '' as $$
begin
  if p_stake is null or p_stake < 1 or p_stake > 60 then raise exception 'bad_stake'; end if;
end $$;

create function app.are_friends(a uuid, b uuid) returns boolean
language sql set search_path = '' as $$
  select exists (select 1 from app.friendships where player_id = a and friend_id = b);
$$;

create function app.card_name(c int) returns text
language sql immutable set search_path = '' as $$
  select (array['A','2','3','4','5','6','7','8','9','10','J','Q','K'])[c % 13 + 1]
      || (array['♠','♥','♦','♣'])[c / 13 + 1];
$$;

create function app.hand_value(cards int[]) returns int
language plpgsql immutable set search_path = '' as $$
declare total int := 0; aces int := 0; c int;
begin
  foreach c in array cards loop
    if c % 13 = 0 then total := total + 11; aces := aces + 1;
    else total := total + least(c % 13 + 1, 10);
    end if;
  end loop;
  while total > 21 and aces > 0 loop total := total - 10; aces := aces - 1; end loop;
  return total;
end $$;

create function public.register(p_nickname text) returns json
language plpgsql security definer set search_path = '' as $$
declare
  v_name text := btrim(p_nickname);
  v_secret text := replace(gen_random_uuid()::text || gen_random_uuid()::text, '-', '');
  v_code text := upper(substr(replace(gen_random_uuid()::text, '-', ''), 1, 8));
  v_id uuid;
begin
  if v_name is null or length(v_name) < 2 or length(v_name) > 20 then raise exception 'bad_nickname'; end if;
  insert into app.players (nickname, friend_code, secret_hash)
  values (v_name, v_code, sha256(convert_to(v_secret, 'UTF8'))) returning id into v_id;
  return json_build_object('id', v_id, 'secret', v_secret, 'friend_code', v_code, 'nickname', v_name);
end $$;

create function public.add_friend(p_id uuid, p_secret text, p_code text) returns json
language plpgsql security definer set search_path = '' as $$
declare v_friend app.players;
begin
  perform app.auth(p_id, p_secret);
  select * into v_friend from app.players where friend_code = upper(btrim(p_code));
  if v_friend.id is null or v_friend.id = p_id then raise exception 'unknown_code'; end if;
  insert into app.friendships values (p_id, v_friend.id), (v_friend.id, p_id) on conflict do nothing;
  return json_build_object('id', v_friend.id, 'nickname', v_friend.nickname);
end $$;

create function public.create_duel(p_id uuid, p_secret text, p_opponent uuid, p_game text, p_stake int)
returns uuid language plpgsql security definer set search_path = '' as $$
declare v_duel uuid;
begin
  perform app.auth(p_id, p_secret);
  perform app.check_stake(p_stake);
  if not app.are_friends(p_id, p_opponent) then raise exception 'not_friends'; end if;
  if (select count(*) from app.duels where challenger = p_id and status = 'pending') >= 10 then
    raise exception 'too_many_pending';
  end if;
  insert into app.duels (challenger, opponent, game, stake)
  values (p_id, p_opponent, p_game, p_stake) returning id into v_duel;
  perform app.pay(p_id, -p_stake, 'duel_stake', v_duel);
  return v_duel;
end $$;

create function public.answer_duel(p_id uuid, p_secret text, p_duel uuid, p_accept boolean)
returns void language plpgsql security definer set search_path = '' as $$
declare
  d app.duels;
  v_mine int; v_theirs int; v_winner uuid; v_detail text;
begin
  perform app.auth(p_id, p_secret);
  select * into d from app.duels where id = p_duel for update;
  if d.id is null or d.status <> 'pending' or d.opponent <> p_id
     or d.created_at < now() - interval '48 hours' then
    raise exception 'not_available';
  end if;
  if not p_accept then
    update app.duels set status = 'declined' where id = d.id;
    perform app.pay(d.challenger, d.stake, 'duel_refund', d.id);
    return;
  end if;

  perform app.pay(p_id, -d.stake, 'duel_stake', d.id);
  if d.game = 'coin' then
    v_mine := floor(random() * 2);
    v_winner := case when v_mine = 0 then d.challenger else d.opponent end;
    v_detail := case when v_mine = 0 then 'Sale cara' else 'Sale cruz' end;
  else
    if d.game = 'dice' then
      v_mine := floor(random() * 6) + 1; v_theirs := floor(random() * 6) + 1;
      v_detail := 'Dados: ' || v_mine || ' contra ' || v_theirs;
    else
      -- Two different cards of one deck; aces are high.
      v_mine := floor(random() * 52); v_theirs := floor(random() * 51);
      if v_theirs >= v_mine then v_theirs := v_theirs + 1; end if;
      v_detail := 'Cartas: ' || app.card_name(v_mine) || ' contra ' || app.card_name(v_theirs);
      v_mine := (v_mine % 13 + 12) % 13; v_theirs := (v_theirs % 13 + 12) % 13;
    end if;
    v_winner := case when v_mine > v_theirs then d.challenger
                     when v_theirs > v_mine then d.opponent end;
  end if;

  update app.duels set status = 'done', winner = v_winner, detail = v_detail where id = d.id;
  if v_winner is null then
    perform app.pay(d.challenger, d.stake, 'duel_refund', d.id);
    perform app.pay(d.opponent, d.stake, 'duel_refund', d.id);
  else
    perform app.pay(v_winner, 2 * d.stake, 'duel_win', d.id);
  end if;
end $$;

create function public.cancel_duel(p_id uuid, p_secret text, p_duel uuid)
returns void language plpgsql security definer set search_path = '' as $$
declare d app.duels;
begin
  perform app.auth(p_id, p_secret);
  select * into d from app.duels where id = p_duel for update;
  if d.id is null or d.status <> 'pending' or d.challenger <> p_id then raise exception 'not_available'; end if;
  update app.duels set status = 'cancelled' where id = d.id;
  perform app.pay(p_id, d.stake, 'duel_refund', d.id);
end $$;

create function app.cancel_table(p_table uuid) returns void
language plpgsql set search_path = '' as $$
declare t app.tables;
begin
  select * into t from app.tables where id = p_table for update;
  if t.status <> 'waiting' then return; end if;
  update app.tables set status = 'cancelled' where id = p_table;
  perform app.pay(s.player_id, t.stake, 'table_refund', t.id) from app.seats s where s.table_id = p_table;
end $$;

create function app.finish_table(p_table uuid) returns void
language plpgsql set search_path = '' as $$
declare t app.tables; v_best int; v_winners int; v_pot int; v_share int;
begin
  select * into t from app.tables where id = p_table;
  update app.tables set status = 'finished' where id = p_table;
  select max(app.hand_value(cards)) into v_best from app.seats
   where table_id = p_table and app.hand_value(cards) <= 21;
  if v_best is null then
    perform app.pay(s.player_id, t.stake, 'table_refund', t.id) from app.seats s where s.table_id = p_table;
    return;
  end if;
  select count(*) into v_winners from app.seats where table_id = p_table and app.hand_value(cards) = v_best;
  select count(*) * t.stake into v_pot from app.seats where table_id = p_table;
  v_share := v_pot / v_winners;
  update app.seats set won = v_share where table_id = p_table and app.hand_value(cards) = v_best;
  perform app.pay(s.player_id, s.won, 'table_win', t.id) from app.seats s where s.table_id = p_table and s.won > 0;
end $$;

-- Moves the turn to the next player who still has to act.
create function app.advance(p_table uuid) returns void
language plpgsql set search_path = '' as $$
declare v_next int;
begin
  select min(seat) into v_next from app.seats where table_id = p_table and not done;
  if v_next is null then perform app.finish_table(p_table);
  else update app.tables set turn_seat = v_next, turn_started_at = now() where id = p_table;
  end if;
end $$;

-- A player who does not act in 30 seconds stands.
create function app.apply_timeout(p_table uuid) returns void
language plpgsql set search_path = '' as $$
declare t app.tables;
begin
  select * into t from app.tables where id = p_table for update;
  if t.status <> 'playing' or t.turn_started_at > now() - interval '30 seconds' then return; end if;
  update app.seats set done = true where table_id = p_table and seat = t.turn_seat;
  perform app.advance(p_table);
end $$;

create function public.create_table(p_id uuid, p_secret text, p_stake int) returns uuid
language plpgsql security definer set search_path = '' as $$
declare v_table uuid;
begin
  perform app.auth(p_id, p_secret);
  perform app.check_stake(p_stake);
  perform app.cancel_table(id) from app.tables where host = p_id and status = 'waiting';
  insert into app.tables (host, stake) values (p_id, p_stake) returning id into v_table;
  insert into app.seats (table_id, player_id, seat) values (v_table, p_id, 0);
  perform app.pay(p_id, -p_stake, 'table_stake', v_table);
  return v_table;
end $$;

create function public.join_table(p_id uuid, p_secret text, p_table uuid) returns void
language plpgsql security definer set search_path = '' as $$
declare t app.tables; v_seats int;
begin
  perform app.auth(p_id, p_secret);
  select * into t from app.tables where id = p_table for update;
  if t.id is null or t.status <> 'waiting' then raise exception 'not_available'; end if;
  if exists (select 1 from app.seats where table_id = t.id and player_id = p_id) then return; end if;
  if not app.are_friends(p_id, t.host) then raise exception 'not_friends'; end if;
  select coalesce(max(seat), -1) + 1 into v_seats from app.seats where table_id = t.id;
  if (select count(*) from app.seats where table_id = t.id) >= 4 then raise exception 'table_full'; end if;
  insert into app.seats (table_id, player_id, seat) values (t.id, p_id, v_seats);
  perform app.pay(p_id, -t.stake, 'table_stake', t.id);
end $$;

create function public.leave_table(p_id uuid, p_secret text, p_table uuid) returns void
language plpgsql security definer set search_path = '' as $$
declare t app.tables;
begin
  perform app.auth(p_id, p_secret);
  select * into t from app.tables where id = p_table for update;
  if t.id is null or t.status <> 'waiting'
     or not exists (select 1 from app.seats where table_id = t.id and player_id = p_id) then
    raise exception 'not_available';
  end if;
  if t.host = p_id then
    perform app.cancel_table(t.id);
  else
    delete from app.seats where table_id = t.id and player_id = p_id;
    perform app.pay(p_id, t.stake, 'table_refund', t.id);
  end if;
end $$;

create function public.start_table(p_id uuid, p_secret text, p_table uuid) returns void
language plpgsql security definer set search_path = '' as $$
declare t app.tables; v_deck int[]; s record;
begin
  perform app.auth(p_id, p_secret);
  select * into t from app.tables where id = p_table for update;
  if t.id is null or t.status <> 'waiting' or t.host <> p_id then raise exception 'not_available'; end if;
  if (select count(*) from app.seats where table_id = t.id) < 2 then raise exception 'need_players'; end if;
  select array_agg(c order by gen_random_uuid()) into v_deck from generate_series(0, 51) c;
  for s in select player_id from app.seats where table_id = t.id order by seat loop
    update app.seats set cards = v_deck[1:2], done = app.hand_value(v_deck[1:2]) = 21
     where table_id = t.id and player_id = s.player_id;
    v_deck := v_deck[3:];
  end loop;
  update app.tables set status = 'playing', deck = v_deck where id = t.id;
  perform app.advance(t.id);
end $$;

create function public.table_action(p_id uuid, p_secret text, p_table uuid, p_action text) returns void
language plpgsql security definer set search_path = '' as $$
declare t app.tables; s app.seats; v_cards int[];
begin
  perform app.auth(p_id, p_secret);
  perform app.apply_timeout(p_table);
  select * into t from app.tables where id = p_table for update;
  select * into s from app.seats where table_id = p_table and player_id = p_id;
  if s.player_id is null or t.status <> 'playing' or s.seat <> t.turn_seat then
    raise exception 'not_your_turn';
  end if;
  if p_action = 'hit' then
    v_cards := s.cards || t.deck[1];
    update app.tables set deck = deck[2:], turn_started_at = now() where id = t.id;
    update app.seats set cards = v_cards, done = app.hand_value(v_cards) >= 21
     where table_id = t.id and player_id = p_id;
  elsif p_action = 'stand' then
    update app.seats set done = true where table_id = t.id and player_id = p_id;
  else
    raise exception 'bad_action';
  end if;
  if (select done from app.seats where table_id = t.id and player_id = p_id) then
    perform app.advance(t.id);
  end if;
end $$;

-- What one seated player may see: rivals show their first card until the end.
create function public.table_state(p_id uuid, p_secret text, p_table uuid) returns json
language plpgsql security definer set search_path = '' as $$
declare t app.tables;
begin
  perform app.auth(p_id, p_secret);
  if not exists (select 1 from app.seats where table_id = p_table and player_id = p_id) then
    raise exception 'not_available';
  end if;
  perform app.apply_timeout(p_table);
  select * into t from app.tables where id = p_table;
  return json_build_object(
    'status', t.status,
    'stake', t.stake,
    'host', t.host,
    'turn', case when t.status = 'playing' then
      (select player_id from app.seats where table_id = t.id and seat = t.turn_seat) end,
    'seconds_left', greatest(0, 30 - floor(extract(epoch from now() - t.turn_started_at)))::int,
    'players', (
      select json_agg(json_build_object(
        'id', s.player_id,
        'nickname', p.nickname,
        'won', s.won,
        'done', s.done,
        'total', case when s.player_id = p_id or t.status = 'finished'
                      then app.hand_value(s.cards) end,
        'hidden', case when s.player_id = p_id or t.status = 'finished' then 0
                       else greatest(cardinality(s.cards) - 1, 0) end,
        'cards', (select coalesce(json_agg(app.card_name(c) order by n), '[]'::json)
                    from unnest(s.cards) with ordinality as u(c, n)
                   where n = 1 or s.player_id = p_id or t.status = 'finished')
      ) order by s.seat)
      from app.seats s join app.players p on p.id = s.player_id
      where s.table_id = t.id));
end $$;

-- Everything a phone needs, after settling anything that expired.
create function public.sync(p_id uuid, p_secret text, p_after bigint) returns json
language plpgsql security definer set search_path = '' as $$
declare d record; v_table uuid;
begin
  perform app.auth(p_id, p_secret);
  for d in select * from app.duels
            where status = 'pending' and (challenger = p_id or opponent = p_id)
              and created_at < now() - interval '48 hours' for update loop
    update app.duels set status = 'expired' where id = d.id;
    perform app.pay(d.challenger, d.stake, 'duel_refund', d.id);
  end loop;
  perform app.cancel_table(t.id) from app.tables t
   where t.status = 'waiting' and t.created_at < now() - interval '1 hour';
  for v_table in select t.id from app.tables t join app.seats s on s.table_id = t.id
                  where s.player_id = p_id and t.status = 'playing' loop
    perform app.apply_timeout(v_table);
  end loop;

  return json_build_object(
    'friends', (select coalesce(json_agg(json_build_object('id', p.id, 'nickname', p.nickname)
                                         order by p.nickname), '[]'::json)
                  from app.friendships f join app.players p on p.id = f.friend_id
                 where f.player_id = p_id),
    'duels', (select coalesce(json_agg(x), '[]'::json) from (
                select d2.id, d2.game, d2.stake, d2.status, d2.detail, d2.winner,
                       d2.challenger = p_id as mine,
                       case when d2.challenger = p_id then o.nickname else c.nickname end as rival
                  from app.duels d2
                  join app.players c on c.id = d2.challenger
                  join app.players o on o.id = d2.opponent
                 where d2.challenger = p_id or d2.opponent = p_id
                 order by d2.created_at desc limit 20) x),
    'tables', (select coalesce(json_agg(x), '[]'::json) from (
                 select t.id, t.stake, t.status, h.nickname as host,
                        exists (select 1 from app.seats s where s.table_id = t.id and s.player_id = p_id) as seated,
                        (select count(*) from app.seats s where s.table_id = t.id) as players
                   from app.tables t join app.players h on h.id = t.host
                  where (t.status = 'waiting' and (t.host = p_id or app.are_friends(p_id, t.host)))
                     or (t.status = 'playing'
                         and exists (select 1 from app.seats s where s.table_id = t.id and s.player_id = p_id))
                  order by t.created_at desc limit 20) x),
    'ledger', (select coalesce(json_agg(json_build_object('id', l.id, 'amount', l.amount) order by l.id), '[]'::json)
                 from app.ledger l where l.player_id = p_id and l.id > p_after));
end $$;

-- Nothing is callable unless listed here.
revoke all on schema app from public, anon, authenticated;
revoke execute on all functions in schema app from public, anon, authenticated;
do $$
declare f regprocedure;
begin
  for f in select p.oid::regprocedure from pg_proc p join pg_namespace n on n.oid = p.pronamespace
            where n.nspname = 'public' and p.proname in
              ('register','add_friend','create_duel','answer_duel','cancel_duel','create_table',
               'join_table','leave_table','start_table','table_action','table_state','sync') loop
    execute format('revoke execute on function %s from public, authenticated', f);
    execute format('grant execute on function %s to anon', f);
  end loop;
end $$;
