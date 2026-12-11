import { readFileSync, writeFileSync } from 'node:fs'

const versionPath = process.env.TEMLY_VERSION_FILE ?? new URL('../../VERSION', import.meta.url)
const version = process.env.TEMLY_VERSION ?? readFileSync(versionPath, 'utf8').trim()

for (const file of ['package.json', 'package-lock.json']) {
  const path = new URL(`../${file}`, import.meta.url)
  const data = JSON.parse(readFileSync(path, 'utf8'))
  data.version = version
  if (file === 'package-lock.json') data.packages[''].version = version
  writeFileSync(path, `${JSON.stringify(data, null, 2)}\n`)
}
