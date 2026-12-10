package chat.common.classScan

import org.reflections.Reflections
import org.reflections.scanners.Scanners
import org.reflections.util.ConfigurationBuilder
import org.reflections.util.FilterBuilder
import java.lang.reflect.Modifier

/**
 * 跨模块类扫描工具（移植自 SimpleKtActor ClassScanUtil）。
 */
object ClassScanUtil {
    fun <T : Any> scanClassList(packageName: String, baseType: Class<T>): List<Class<out T>> {
        val configuration = ConfigurationBuilder()
            .forPackage(packageName, baseType.classLoader)
            .filterInputsBy(FilterBuilder().includePackage(packageName))
            .setScanners(Scanners.SubTypes)
        return Reflections(configuration).getSubTypesOf(baseType)
            .filterNot { Modifier.isAbstract(it.modifiers) }
            .sortedBy { it.name }
    }

    fun <T : Any> scanInstanceList(packageName: String, baseType: Class<T>): List<T> {
        return scanClassList(packageName, baseType).map { implementation ->
            implementation.kotlin.objectInstance ?: implementation.getDeclaredConstructor().newInstance()
        }
    }
}
