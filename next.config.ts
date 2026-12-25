import type { NextConfig } from 'next';

const nextConfig: NextConfig = {
  poweredByHeader: false,
  async headers() {
    return [
      ['ARGENTUM-1.4.apk', 'application/vnd.android.package-archive'],
      ['ARGENTUM-1.4-fuentes.zip', 'application/zip'],
      ['ARGENTUM-1.4-GitHub.zip', 'application/zip'],
    ].map(([name, mime]) => ({
      source: `/downloads/${name}`,
      headers: [
        { key: 'Content-Type', value: mime },
        { key: 'X-Content-Type-Options', value: 'nosniff' },
        { key: 'Content-Disposition', value: `attachment; filename="${name}"` },
      ],
    }));
  },
};
export default nextConfig;
