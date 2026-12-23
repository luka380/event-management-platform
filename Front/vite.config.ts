import {defineConfig} from 'vitest/config'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'

export default defineConfig({
    plugins: [react(), tailwindcss()],
    server: {
        // The browser talks to one address only, in development as well as behind nginx.
        proxy: {'/api': process.env.API_URL ?? 'http://localhost:8088'},
    },
    test: {
        environment: 'jsdom',
        include: ['src/**/*.test.{ts,tsx}'],
        setupFiles: './src/test/setup.ts',
        restoreMocks: true,
        unstubGlobals: true,
    },
})
