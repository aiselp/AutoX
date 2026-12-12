import { execSync } from 'child_process'

execSync('npx pnpm install', { stdio: 'inherit' })
try {
  execSync('npm run build', { stdio: 'inherit' })
} catch (_) {
  execSync('npx pnpm build', { stdio: 'inherit' })
}
