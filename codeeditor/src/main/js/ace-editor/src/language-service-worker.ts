import { ServiceManager } from 'ace-linters/build/service-manager'
import { JsonService } from 'ace-linters/build/json-service'
import { TypescriptService, type TsServiceOptions } from 'ace-linters/build/typescript-service'

const manager = new ServiceManager(self)

const typescriptOptions: TsServiceOptions = {
  compilerOptions: {
    lib: ['esnext'],
    target: 'esnext',
    module: 'esnext',
    moduleResolution: 'node10',
    baseUrl: '/types/v6',
    paths: {
      '@/*': ['*'],
    },
    allowSyntheticDefaultImports: true,
    esModuleInterop: true,
    skipLibCheck: true,
  },
}

manager.registerService('typescript', {
  module: () => ({ TypescriptService }),
  className: 'TypescriptService',
  modes: 'typescript|javascript',
  options: typescriptOptions,
})

manager.registerService('json', {
  module: () => ({ JsonService }),
  className: 'JsonService',
  modes: 'json',
})
