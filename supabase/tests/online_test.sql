-- Server rules. Always ends in an exception, so nothing is ever persisted.
-- Success is the error message ALL_TESTS_PASSED.
do $$
declare
  a json; b json; c json;
  aid uuid; asec text; bid uuid; bsec text; cid uuid; csec text;
  d uuid; t uuid; s json; net int; turn uuid; i int;
begin
  a := public.register('Ana'); b := public.register('Berto'); c := public.register('Cris');
  aid := a->>'id'; asec := a->>'secret'; bid := b->>'id'; bsec := b->>'secret';
  cid := c->>'id'; csec := c->>'secret';
  assert length(a->>'friend_code') = 8, 'friend code';

  begin
    perform public.sync(aid, 'wrong', 0);
    raise exception 'bad secret accepted';
  exception when others then assert sqlerrm = 'unauthorized', sqlerrm;
  end;

  begin
    perform public.create_duel(aid, asec, bid, 'coin', 5);
    raise exception 'stranger challenged';
  exception when others then assert sqlerrm = 'not_friends', sqlerrm;
  end;

  perform public.add_friend(aid, asec, b->>'friend_code');
  s := public.sync(bid, bsec, 0);
  assert json_array_length(s->'friends') = 1, 'friendship is mutual';

  begin
    perform public.create_duel(aid, asec, bid, 'coin', 61);
    raise exception 'huge stake accepted';
  exception when others then assert sqlerrm = 'bad_stake', sqlerrm;
  end;

  d := public.create_duel(aid, asec, bid, 'dice', 5);
  s := public.sync(aid, asec, 0);
  assert (s->'ledger'->0->>'amount')::int = -5, 'challenger pays on create';

  begin
    perform public.answer_duel(aid, asec, d, true);
    raise exception 'challenger accepted own duel';
  exception when others then assert sqlerrm = 'not_available', sqlerrm;
  end;

  perform public.answer_duel(bid, bsec, d, true);
  -- Whatever the dice did, the two ledgers add up to zero.
  select coalesce(sum(amount), 0) into net from app.ledger where ref = d;
  assert net = 0, 'duel money is conserved: ' || net;
  begin
    perform public.answer_duel(bid, bsec, d, true);
    raise exception 'duel resolved twice';
  exception when others then assert sqlerrm = 'not_available', sqlerrm;
  end;

  d := public.create_duel(aid, asec, bid, 'coin', 3);
  perform public.answer_duel(bid, bsec, d, false);
  select coalesce(sum(amount), 0) into net from app.ledger where ref = d and player_id = aid;
  assert net = 0, 'declined duel is refunded';

  d := public.create_duel(aid, asec, bid, 'card', 2);
  update app.duels set created_at = now() - interval '49 hours' where id = d;
  perform public.sync(aid, asec, 0);
  select coalesce(sum(amount), 0) into net from app.ledger where ref = d;
  assert net = 0, 'expired duel is refunded';

  -- Live table
  t := public.create_table(aid, asec, 4);
  begin
    perform public.join_table(cid, csec, t);
    raise exception 'stranger joined';
  exception when others then assert sqlerrm = 'not_friends', sqlerrm;
  end;
  begin
    perform public.start_table(aid, asec, t);
    raise exception 'started alone';
  exception when others then assert sqlerrm = 'need_players', sqlerrm;
  end;
  perform public.join_table(bid, bsec, t);
  perform public.start_table(aid, asec, t);

  s := public.table_state(bid, bsec, t);
  assert s->>'status' = 'playing', 'table started';
  assert (select json_array_length(p->'cards') from json_array_elements(s->'players') p
          where p->>'id' = aid::text) = 1, 'rival shows only one card';
  assert (select json_array_length(p->'cards') from json_array_elements(s->'players') p
          where p->>'id' = bid::text) = 2, 'own cards are visible';

  for i in 1..4 loop
    s := public.table_state(aid, asec, t);
    exit when s->>'status' = 'finished';
    turn := s->>'turn';
    begin
      perform public.table_action(case when turn = aid then bid else aid end,
                                  case when turn = aid then bsec else asec end, t, 'stand');
      raise exception 'acted out of turn';
    exception when others then assert sqlerrm = 'not_your_turn', sqlerrm;
    end;
    perform public.table_action(turn, case when turn = aid then asec else bsec end, t, 'stand');
  end loop;
  s := public.table_state(aid, asec, t);
  assert s->>'status' = 'finished', 'table finished';
  select coalesce(sum(amount), 0) into net from app.ledger where ref = t;
  assert net = 0, 'pot is conserved: ' || net;

  -- Timeouts stand the player, and a host can cancel before starting.
  t := public.create_table(aid, asec, 2);
  perform public.join_table(bid, bsec, t);
  perform public.start_table(aid, asec, t);
  for i in 1..2 loop
    update app.tables set turn_started_at = now() - interval '31 seconds' where id = t;
    s := public.table_state(aid, asec, t);
  end loop;
  assert s->>'status' = 'finished', 'timeouts finish the table';

  t := public.create_table(aid, asec, 2);
  perform public.join_table(bid, bsec, t);
  perform public.leave_table(aid, asec, t);
  select coalesce(sum(amount), 0) into net from app.ledger where ref = t;
  assert net = 0, 'cancelled table refunds everyone';

  raise exception 'ALL_TESTS_PASSED';
end $$;
