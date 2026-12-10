package chat.common.service.registry

import chat.common.classScan.ClassScanUtil
import chat.common.service.IService

/**
 * 发现指定包中的 IService 实现并按 order + 类名稳定排序（移植自 SimpleKtActor ServiceRegistry）。
 */
object ServiceRegistry {
    fun scan(vararg packageNames: String): List<IService> {
        require(packageNames.isNotEmpty() && packageNames.none { it.isBlank() }) {
            "服务扫描包不能为空"
        }
        return packageNames.flatMap { packageName ->
            ClassScanUtil.scanInstanceList(packageName, IService::class.java)
        }.distinctBy {
            it.javaClass
        }.sortedWith(
            compareBy<IService> { it.getOrder() }.thenBy { it.javaClass.name },
        )
    }
}
