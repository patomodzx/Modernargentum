import { useEffect, useRef, useState } from 'react';
import { Bot, ChevronDown, ChevronRight, Cloud, RotateCw, SendHorizontal, Sparkles, Trash2, WifiOff } from 'lucide-react';
import { localReply, nextStep, type Facts } from '../lib/hugo';
import { askAI, checkAI, consentAI, recall, type Message } from './platform';
import { Dialog, IconButton } from './controls';

const hints = ['¿Cómo mejoro los FPS?', '¿Cómo instalo plugins?', '¿Cómo calibro la pantalla?', 'No noto la sensibilidad Y', '¿Qué es stream closed?', 'Ajustar el keymap', 'Mi cel se calienta'];
export function HugoChat({ facts, close, messages, setMessages, name, open }: {
  facts: Facts; close: () => void; messages: Message[]; setMessages: (next: Message[]) => void;
  name?: string; open?: (where:string) => void;
}) {
  const [text, setText] = useState('');
  const waiting=messages.at(-1)?.role==='user';
  const [ready, setReady] = useState<boolean | null>(null);
  const [info, showInfo] = useState(false);
  const [online, switchOnline] = useState(recall('online') !== 'no');
  const [warning, setWarning] = useState('');
  const end = useRef<HTMLDivElement>(null);
  const active = useRef(true);
  const input = useRef<HTMLInputElement>(null);
  const cloud = !!ready && online;
  const action = nextStep(messages.filter(m => m.role === 'user').at(-1)?.text || '');
  function check() {
    setReady(null);
    void checkAI().then(v => { switchOnline(recall('online') !== 'no'); setReady(v); }).catch(() => setReady(false));
  }
  useEffect(() => {
    active.current = true;
    const t = setTimeout(check,0);
    return () => { clearTimeout(t); active.current = false; };
  }, []);
  useEffect(() => { end.current?.scrollIntoView({ block:'end' }); }, [messages, waiting]);
  async function choose(value: boolean) {
    try { await consentAI(value); switchOnline(value); showInfo(false); setWarning(''); }
    catch { setWarning('No se pudo confirmar el cambio.'); }
  }
  async function send(value: string) {
    const q = value.trim();
    if (!q || waiting || ready===null) return;
    const list: Message[] = [...messages.slice(-39), { role:'user', text:q, online:cloud }];
    setMessages([...list]); setText(''); showInfo(false); setWarning('');
    const local = () => localReply(q, facts, messages.filter(m => m.role === 'user').at(-1)?.text);
    let answer: string; let real = false;
    if (cloud) {
      try {
        if (recall('online') !== 'yes') await consentAI(true);
        const onlineFacts={...facts};delete onlineFacts.diagnostics;
        answer = await askAI(list, onlineFacts); real = true;
      } catch (e) {
        answer = local();
        setWarning(`${e instanceof Error && !/failed to fetch|timeout/i.test(e.message) ? e.message : 'Hugo2.0X no responde.'} Te respondió Hugo local.`);
        list[list.length-1] = {...list[list.length-1], online:false};
      }
    } else answer = local();
    setMessages([...list,{ role:'model', text: answer, online:real }]);
    if (active.current) input.current?.focus();
  }
  const label = cloud ? 'Hugo2.0X' : 'Hugo';
  return <Dialog className="hugo-dialog" title={label} icon={Bot} onClose={close}>
    <div className="chat-tools"><button className="chat-state" aria-label="Cambiar modo de Hugo" aria-expanded={info} onClick={() => showInfo(!info)}><i className={cloud ? 'cloud' : ''} />{ready === null ? 'Conectando…' : cloud ? 'En línea' : 'En tu dispositivo'}<ChevronDown size={14} /></button>
      <IconButton icon={Trash2} label="Borrar conversación" disabled={waiting || !messages.length} onClick={() => { setMessages([]); setWarning(''); }} /></div>
    {info && <div className="chat-consent">
      <div className="segments" aria-label="Modo de Hugo">
        <button disabled={waiting} aria-pressed={!cloud} onClick={() => void choose(false)}><WifiOff size={16} />Hugo</button>
        <button disabled={waiting || !ready} aria-pressed={cloud} onClick={() => void choose(true)}><Cloud size={16} />Hugo2.0X</button>
      </div>
      <p className="note">{ready ? 'Hugo responde en el dispositivo. Hugo2.0X usa tu consulta, hasta ocho mensajes anteriores en línea y los ajustes del perfil para responder con ayuda de Google. No compartas datos privados.' : 'Hugo2.0X no está disponible ahora. Hugo sigue funcionando en el dispositivo.'}</p>
      {!ready && <button className="text-button" onClick={check} disabled={ready === null}><RotateCw size={14} />Reintentar conexión</button>}
    </div>}
    <div className="messages" role="log" aria-live="polite">
      <div className="message model">¡Hola{name ? `, ${name}` : ''}! Soy Hugo. {facts.game ? `Tienes seleccionado ${facts.game}. ` : ''}¿Qué quieres hacer hoy? Puedo ayudarte con tus juegos, el rendimiento o la configuración de ARGENTUM.</div>
      {messages.map((m,i) => <div key={i} className={'message '+m.role}>{m.role === 'model' && <small className="message-origin">{m.online ? 'Hugo2.0X' : 'Hugo'}</small>}{m.text}</div>)}
      {waiting && <div className="message model typing">{label} está escribiendo…</div>}
      {warning && <small className="warning">{warning}</small>}
      {!waiting && action && open && <button className="text-button" onClick={() => open(action.id)}>{action.label}<ChevronRight size={14} /></button>}
      <div ref={end} />
    </div>
    {cloud && !info && recall('online') !== 'yes' && <p className="first-cloud">Al enviar, tu consulta y ajustes del perfil se procesan en línea con Google. <button onClick={() => void choose(false)}>Usar Hugo local</button></p>}
    <div className="suggestions">
      <button className="gemini-chip" onClick={() => showInfo(!info)}><Sparkles size={15}/>{cloud ? 'Hugo' : 'Hugo2.0X'}</button>
      {hints.map(s => <button key={s} disabled={waiting || ready===null} onClick={() => void send(s)}>{s}</button>)}
    </div>
    <form className="chat-form" onSubmit={e => { e.preventDefault(); void send(text); }}>
      <input ref={input} maxLength={1800} value={text} aria-label="Mensaje para Hugo" placeholder="Pregúntame lo que quieras…" onChange={e => setText(e.target.value)} autoComplete="off" />
      <button type="submit" disabled={!text.trim() || waiting || ready===null} aria-label="Enviar"><SendHorizontal size={22} fill="currentColor" /></button>
    </form>
  </Dialog>;
}
