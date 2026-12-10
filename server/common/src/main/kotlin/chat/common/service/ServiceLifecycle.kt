package chat.common.service

import chat.common.service.registry.ServiceRegistry
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * 单例组件生命周期调度器（移植自 SimpleKtActor ServiceLifecycle）：
 * 统一扫描并登记到 SingletonFactory，顺序执行 onInit / onAfterInit，停服时逆序执行 onShutdown。
 */
object ServiceLifecycle {
    private val logger = KotlinLogging.logger {}
    private val lifecycleLock = Mutex()
    private var managedServices: List<IService> = emptyList()
    private var initialized = false
    private var started = false

    suspend fun init(vararg packageNames: String) {
        lifecycleLock.withLock {
            check(!initialized) { "单例组件不能重复装配" }
            initialized = true
            managedServices = ServiceRegistry.scan(*packageNames)
            SingletonFactory.register(managedServices)
            for (service in managedServices) {
                service.onInit()
            }
            logger.info { "单例依赖装配完成: count=${managedServices.size}" }
        }
    }

    suspend fun start() {
        lifecycleLock.withLock {
            check(initialized && !started) { "单例组件尚未装配或已启动" }
            started = true
            for (service in managedServices) {
                service.onAfterInit()
            }
            logger.info { "单例生命周期启动完成: count=${managedServices.size}" }
        }
    }

    suspend fun shutdown() {
        withContext(NonCancellable) {
            lifecycleLock.withLock {
                if (!initialized && managedServices.isEmpty()) {
                    return@withLock
                }
                val closingServices = managedServices.asReversed()
                managedServices = emptyList()
                var failure: Throwable? = null
                for (service in closingServices) {
                    try {
                        service.onShutdown()
                    } catch (ex: Throwable) {
                        logger.error(ex) { "单例组件关闭失败: ${service.javaClass.name}" }
                        if (failure == null) {
                            failure = ex
                        } else {
                            failure.addSuppressed(ex)
                        }
                    }
                }
                initialized = false
                started = false
                SingletonFactory.clear()
                logger.info { "单例组件已全部关闭: count=${closingServices.size}" }
                if (failure != null) {
                    throw failure
                }
            }
        }
    }
}
