import { useCallback, useEffect, useRef, useState } from 'react';
import { fresh, games, general, mutationSchema, stored, type Game, type Profile, type Saved } from '../lib/profile';
import { boot, isAndroid, native, persist, removeProfile, recall, remember, type Boot, type Metrics } from './platform';

export type WriteState = { phase: 'ready' | 'pending' | 'saved' | 'failed'; ms?: number; error?: string };
const draftKey = 'drafts';
const snapshotKey = 'confirmed';
function readLocal(key: string) {
  try { return stored.array().max(48).parse(JSON.parse(recall(key) || '[]')); }
  catch { return []; }
}
function confirmed(rows: Saved[]) {
  if (!isAndroid()) remember(snapshotKey,JSON.stringify(rows));
}
function update(rows: Saved[], value: Saved) {
  return rows.some(r => r.game.pkg === value.game.pkg) ? rows.map(r => r.game.pkg === value.game.pkg ? value : r) : [...rows, value];
}

// Each package has a separate serial writer. A late response must not change the
// currently selected game or overwrite a slider moved while a write was pending.
export function useProfiles(onReady: (state: Boot) => void) {
  const [list, setList] = useState<Saved[]>(() => games.map(fresh));
  const [pkg, setPackage] = useState(games[0].pkg);
  const [states, setStates] = useState<Record<string, WriteState>>({});
  const [installed, setInstalled] = useState<Game[]>([]);
  const [ready, setReady] = useState(false);
  const current = useRef(list);
  const pending = useRef(new Set<string>());
  const failedUndo = useRef(new Set<string>());
  const snapshot = useRef<Saved[]>([]);
  const timers = useRef(new Map<string, ReturnType<typeof setTimeout>>());
  const busy = useRef(new Set<string>());
  const loadHandler = useRef(onReady);
  const [error, setError] = useState('');
  const set = (items: Saved[]) => { current.current = items; setList(items); };
  const select = (code: string) => { setPackage(code); remember('active13', code); };
  const mark = (code: string, value: WriteState) => setStates(s => ({ ...s, [code]: value }));
  const backup = useCallback(() => {
    remember(draftKey, JSON.stringify(current.current.filter(r => pending.current.has(r.game.pkg))));
  }, []);
  const flush = useCallback(async (code: string, rollback = false) => {
    clearTimeout(timers.current.get(code));
    timers.current.delete(code);
    if (busy.current.has(code) || (!rollback && !pending.current.has(code))) return;
    busy.current.add(code);
    try {
      do {
        const old = current.current.find(r => r.game.pkg === code);
        if (!old) return;
        mark(code, { phase: 'pending' });
        backup();
        const start = performance.now();
        const record = await persist(mutationSchema.parse({ action: rollback ? 'rollback' : 'save', game: old.game, revision: old.revision, ...(!rollback && { config: old.config }) }));
        const ms = Math.round(performance.now() - start);
        failedUndo.current.delete(code);
        snapshot.current = update(snapshot.current,record);
        confirmed(snapshot.current);
        const newer = current.current.find(r => r.game.pkg === code);
        const changed = newer && old !== newer;
        set(update(current.current, changed ? { ...record, config: newer.config } : record));
        if (!changed) {
          pending.current.delete(code);
          mark(code, { phase: 'saved', ms });
        }
        rollback = false;
        backup();
      } while (pending.current.has(code));
    } catch (e) {
      if (rollback) failedUndo.current.add(code);
      const info = e instanceof Error && e.message.length < 125 ? e.message : 'Revisa la conexión y los valores del perfil.';
      mark(code, { phase: 'failed', error: info });
      setError(info);
    } finally { busy.current.delete(code); }
  }, [backup]);

  useEffect(() => {
    let canceled = false;
    const start = async () => {
      let state: Boot;
      try {
        state = await boot();
        if (!canceled) confirmed(state.rows);
      }
      catch {
        state = { rows: isAndroid() ? [] : readLocal(snapshotKey), games: [], screen: 'panel', pkg: '' };
        if (!canceled) setError('Sin conexión al almacenamiento. Puedes editar y exportar tu copia local.');
      }
      if (canceled) return;
      snapshot.current = state.rows;
      setInstalled(state.games);
      let records = games.map(fresh);
      for (const g of state.games) if (!records.some(r => r.game.pkg === g.pkg)) records.push(fresh(g));
      for (const row of state.rows) records = update(records, row);
      for (const d of readLocal(draftKey)) {
        const last = records.find(r => r.game.pkg === d.game.pkg);
        if ((last?.revision ?? 0) !== d.revision) continue;
        records = update(records, d);
        pending.current.add(d.game.pkg);
        mark(d.game.pkg, { phase: 'failed', error: 'Borrador recuperado. Vuelve a guardar para confirmar.' });
      }
      set(records);
      // Do not implicitly select old pre-seeded games on the first 1.3 launch.
      const choice = state.pkg || recall('active13');
      if (choice && records.some(r => r.game.pkg === choice)) select(choice);
      loadHandler.current(state);
      setReady(true);
    };
    void start();
    const sync = () => {
      if (pending.current.size) {
        backup();
        // Only expedite scheduled edits. Recovered or failed writes require a deliberate retry.
        for (const key of pending.current) if (timers.current.has(key)) void flush(key);
      }
    };
    const hide = () => { if (document.hidden) sync(); };
    window.addEventListener('pagehide', sync);
    document.addEventListener('visibilitychange', hide);
    const queued = timers.current;
    return () => {
      canceled = true;
      queued.forEach(t => clearTimeout(t));
      window.removeEventListener('pagehide', sync);
      document.removeEventListener('visibilitychange', hide);
    };
  }, [backup, flush]);

  function edit(patch: Partial<Profile>, game?: Game, now = false) {
    const code = game?.pkg || pkg;
    const old = current.current.find(r => r.game.pkg === code) || fresh(game!);
    const next = { ...old, config: { ...old.config, ...patch } };
    if (!game && Object.entries(patch).every(([k, v]) => old.config[k as keyof Profile] === v)) return;
    set(update(current.current, next));
    if (game) select(code);
    failedUndo.current.delete(code);
    pending.current.add(code);
    mark(code, { phase: 'pending' });
    clearTimeout(timers.current.get(code));
    if (now) void flush(code);
    else timers.current.set(code, setTimeout(() => void flush(code), 480));
  }
  async function remove(row: Saved) {
    const code = row.game.pkg;
    if (code === general.pkg || busy.current.has(code) || timers.current.has(code)) return false;
    busy.current.add(code);
    try {
      await removeProfile(row);
      const detected = installed.find(g => g.pkg === code);
      const rest = current.current.filter(r => r.game.pkg !== code);
      if (detected) rest.push(fresh(detected));
      set(rest); pending.current.delete(code); failedUndo.current.delete(code);
      snapshot.current = snapshot.current.filter(r => r.game.pkg !== code);
      confirmed(snapshot.current); backup(); mark(code,{ phase:'ready' });
      if (pkg === code) select(general.pkg);
      setError(''); return true;
    } catch (e) {
      setError(e instanceof Error ? e.message : 'No se pudo quitar el perfil.'); return false;
    } finally { busy.current.delete(code); }
  }
  const selected = list.find(r => r.game.pkg === pkg) || list[0];
  return { list, installed, remove, row: selected, state: states[pkg] || { phase: 'ready' }, states, ready, select, edit, error, setError,
    undo: () => flush(pkg, true), retry: () => flush(pkg, failedUndo.current.has(pkg)), pending: () => timers.current.size > 0 || busy.current.size > 0 };
}
export type Store = ReturnType<typeof useProfiles>;

export function useMetrics(pkg: string, live: boolean, reload = 0, network = true) {
  const [metrics, setMetrics] = useState<Metrics>({});
  useEffect(() => {
    let dead = false, id = 0, last = 0, times: number[] = [], tick: ReturnType<typeof setTimeout>;
    const frame = (at: number) => {
      if (dead || document.hidden) return;
      if (last && at - last > 1) times.push(at - last);
      last = at;
      if (times.length === 10 || times.length >= 42) {
        const median = [...times].sort((a, b) => a - b)[Math.floor(times.length / 2)];
        const hz = Math.round(1000 / median);
        const render = Math.round(1000 * times.length / times.reduce((a, b) => a + b));
        setMetrics(m => ({ ...m, ...(!isAndroid() && { display: hz }), render }));
        if (times.length>=42) {times = [];if(!live)return;}
      }
      id = requestAnimationFrame(frame);
    };
    const poll = async () => {
      if (dead) return;
      try {
        if (!document.hidden && isAndroid()) {
          const data = await native<Metrics>('metrics', { pkg });
          if (!dead) setMetrics(m => ({ ...data, render: m.render }));
        } else if (!document.hidden && live && network) {
          const start = performance.now();
          const res = await fetch('/api/pulse', { cache: 'no-store', signal: AbortSignal.timeout(3500) });
          if (!dead) setMetrics(m => ({ ...m, ping: res.ok ? Math.round(performance.now() - start) : undefined }));
        }
      } catch { if (!dead) setMetrics(m => ({ display: m.display, render: m.render })); }
      if (!dead) tick = setTimeout(poll, live ? 3200 : 9000);
    };
    const begin = () => {
      cancelAnimationFrame(id); times = []; last = 0;
      if (!document.hidden) id = requestAnimationFrame(frame);
    };
    begin();
    if (isAndroid() || live) void poll();
    const resume = () => {
      begin();
      if (isAndroid() && !document.hidden) {clearTimeout(tick);void poll();}
    };
    document.addEventListener('visibilitychange', resume);
    return () => { dead = true; cancelAnimationFrame(id); clearTimeout(tick); document.removeEventListener('visibilitychange', resume); };
    }, [pkg, live, reload, network]);
  return network ? metrics : {...metrics, ping:undefined};
}
