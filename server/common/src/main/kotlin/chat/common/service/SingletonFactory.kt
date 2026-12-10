package chat.common.service

/**
 * 单例组件注册与依赖注入工厂（移植自 SimpleKtActor SingletonFactory）。
 */
object SingletonFactory {
    @Volatile
    private var serviceClass2InstanceMap: Map<Class<out IService>, IService> = emptyMap()

    fun register(instances: List<IService>) {
        val discoveredServiceMap = linkedMapOf<Class<out IService>, IService>()
        for (instance in instances) {
            check(discoveredServiceMap.putIfAbsent(instance.javaClass, instance) == null) {
                "单例类型重复登记：${instance.javaClass.name}"
            }
        }
        serviceClass2InstanceMap = discoveredServiceMap.toMap()
    }

    fun <T : IService> getInst(serviceClass: Class<T>): T {
        val instance = serviceClass2InstanceMap[serviceClass]
        if (instance == null) {
            throw IllegalStateException("单例未登记，请检查扫描范围和装配时机：${serviceClass.name}")
        }
        return serviceClass.cast(instance)
    }

    fun <T : IService> getInstances(type: Class<T>): List<T> {
        return serviceClass2InstanceMap.values.filterIsInstance(type)
    }

    fun clear() {
        serviceClass2InstanceMap = emptyMap()
    }
}
