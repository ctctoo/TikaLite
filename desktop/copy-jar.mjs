import fs from 'fs';
import path from 'path';
import { fileURLToPath } from 'url';
import { execSync } from 'child_process';

const root = path.dirname(fileURLToPath(import.meta.url));
const src = path.join(root, '..', 'backend', 'target', 'tikalite-backend-0.1.0.jar');
const dst = path.join(root, 'tikalite-backend-0.1.0.jar');

if (!fs.existsSync(src)) {
  console.log('jar not found, running mvn package...');
  execSync('mvn -q -f ../backend/pom.xml package', { stdio: 'inherit' });
}
if (!fs.existsSync(src)) {
  console.error('still missing: ' + src);
  process.exit(1);
}
fs.copyFileSync(src, dst);
console.log('copied backend jar -> ' + dst);
