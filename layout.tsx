import type { Metadata, Viewport } from 'next';
import type { ReactNode } from 'react';
import './globals.css';
import '../studio/studio.css';
import '../studio/views.css';
import '../studio/responsive.css';
import '../studio/home.css';
import '../studio/sections.css';
import '../studio/performance.css';

export const viewport: Viewport = {
  colorScheme: 'dark', themeColor: '#0d0d11', width: 'device-width', initialScale: 1, viewportFit: 'cover',
};
export const metadata: Metadata = {
  title: 'ARGENTUM · Game Space',
  description: 'Tus juegos y perfiles en un solo panel. Calibra el tacto, personaliza tu keymap y pregunta a Hugo en ARGENTUM de PatoModzX.',
};
export default function RootLayout({ children }: { children: ReactNode }) {
  return <html lang="es"><body>{children}</body></html>;
}
