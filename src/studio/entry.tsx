// BrowserView entry point for the offline Android editor; Next renders Studio directly.
import { createRoot } from 'react-dom/client';
import Studio from './studio';

const el = document.getElementById('argentum-root');
if (el) createRoot(el).render(<Studio />);
