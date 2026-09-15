# Architecture decision: backend stack

Together will reuse the parts of the Pi stack that fit the problem: Next.js, TypeScript, Zod, Neon Postgres, Drizzle and Vercel for web/API concerns. OpenAI-specific conversation/memory components are not applicable. Native Android remains required for MediaSession playback control. Realtime transport is deliberately undecided until playback and local sync behaviour are measured.
