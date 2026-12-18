import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import os from 'os';

function getLanIp() {
  const interfaces = os.networkInterfaces();
  const candidates = [];
  for (const [name, addrs] of Object.entries(interfaces)) {
    if (!addrs) continue;
    const lowerName = name.toLowerCase();
    // Skip common virtual/container adapters when choosing a default LAN IP
    const isVirtual =
      lowerName.includes('virtual') ||
      lowerName.includes('vmware') ||
      lowerName.includes('vbox') ||
      lowerName.includes('hyper-v') ||
      lowerName.includes('vethernet') ||
      lowerName.includes('wsl') ||
      lowerName.includes('docker') ||
      lowerName.includes('tailscale');
    for (const addr of addrs) {
      if (addr.family === 'IPv4' && !addr.internal) {
        candidates.push({ address: addr.address, isVirtual });
      }
    }
  }
  const preferred = candidates.find(c => !c.isVirtual) || candidates[0];
  return preferred ? preferred.address : null;
}

const port = 5173;

// In development, requests starting with /api are forwarded to the api-gateway.
export default defineConfig(({ command }) => {
  const lanIp = command === 'serve' ? getLanIp() : null;
  return {
    plugins: [react()],
    define: {
      __LAN_ORIGIN__: JSON.stringify(lanIp ? `http://${lanIp}:${port}` : ''),
    },
    server: {
      host: true,
      port,
      proxy: {
        '/api': 'http://localhost:8080',
      },
    },
  };
});
