import { cpSync, rmSync, existsSync } from 'node:fs';
const dest = 'backend/src/main/resources/static';
if (existsSync(dest)) rmSync(dest, { recursive: true });
cpSync('frontend/dist', dest, { recursive: true });
console.log(`copied frontend/dist → ${dest}`);
