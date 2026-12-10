import { GlobalConfig, Tables } from './gen/schema'

const jsonModules = import.meta.glob<unknown>('./json/*.json', {
  eager: true,
  import: 'default',
})

/**
 * 通过 Vite 自动加载 Luban 导出的 client/src/config/json/*.json。
 */
export const tables = new Tables((file: string) => {
  const tableData = jsonModules[`./json/${file}.json`]
  if (tableData !== undefined) {
    return tableData
  }
  throw new Error(`未知 Luban 配置表: ${file}`)
})

export const globalConfig: GlobalConfig = tables.TbGlobalConfig.getData()
