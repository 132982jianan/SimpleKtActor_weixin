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
    private var managedServiceList: List<IService> = emptyList()
    private var initialized = false
    private var started = false

    suspend fun init(vararg packageNames: String) {
        lifecycleLock.withLock {
            // 1. 校验防止重复装配并标记已初始化
            check(!initialized) { "单例组件不能重复装配" }
            initialized = true
            // 2. 扫描指定包下全部 IService 实现并注册到 SingletonFactory
            managedServiceList = ServiceRegistry.scan(*packageNames)
            SingletonFactory.register(managedServiceList)
            // 3. 按启动优先级顺序依次执行各服务的 onInit 回调
            for (service in managedServiceList) {
                service.onInit()
            }
            logger.info { "单例依赖装配完成: count=${managedServiceList.size}" }
        }
    }

    suspend fun start() {
        lifecycleLock.withLock {
            // 1. 校验装配状态防止重复启动并标记已启动
            check(initialized && !started) { "单例组件尚未装配或已启动" }
            started = true
            // 2. 按启动优先级顺序依次触发各服务的 onAfterInit 回调
            for (service in managedServiceList) {
                service.onAfterInit()
            }
            logger.info { "单例生命周期启动完成: count=${managedServiceList.size}" }
        }
    }

    suspend fun shutdown() {
        withContext(NonCancellable) {
            lifecycleLock.withLock {
                // 1. 在不可取消上下文中加锁，若未初始化且无托管服务则直接返回
                if (!initialized && managedServiceList.isEmpty()) {
                    return@withLock
                }
                // 2. 逆序遍历已装配服务依次执行 onShutdown，聚合全部关闭异常
                val closingServices = managedServiceList.asReversed()
                managedServiceList = emptyList()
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
                // 3. 重置生命周期标志并清空 SingletonFactory，若有异常则统一抛出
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
