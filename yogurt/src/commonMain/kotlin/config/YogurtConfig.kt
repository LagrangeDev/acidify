package org.ntqqrev.yogurt.config

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*
import org.ntqqrev.ktfs.withFs
import org.ntqqrev.yogurt.Paths
import org.ntqqrev.yogurt.util.restrictFilePermissions

@Serializable
data class YogurtConfig(
    val configVersion: Int = CURRENT_VERSION,
    val protocol: ProtocolConfig = ProtocolConfig(),
    val milky: MilkyConfig = MilkyConfig(),
    val logging: LoggingConfig = LoggingConfig(),
    val security: SecurityConfig = SecurityConfig(),
    val debug: DebugConfig = DebugConfig(),
) {
    companion object {
        const val CURRENT_VERSION: Int = 3

        @OptIn(ExperimentalSerializationApi::class)
        private val json = Json {
            prettyPrint = true
            encodeDefaults = true
            allowComments = true
            allowTrailingComma = true
            ignoreUnknownKeys = true
        }

        fun loadOrCreate(): YogurtConfig = withFs {
            if (!Paths.config.exists) {
                val defaultConfig = YogurtConfig()
                Paths.config.writeText(json.encodeToString(defaultConfig))
                restrictFilePermissions(Paths.config)
                println("配置文件已生成于 ${Paths.config.absolute}")
                println("请根据需要进行修改，修改完成后按 Enter 键继续...")
                val _ = readlnOrNull()
            } else {
                restrictFilePermissions(Paths.config)
            }

            val element = json.parseToJsonElement(Paths.config.readText())
            val version = element.jsonObject["configVersion"]?.jsonPrimitive?.intOrNull
            require(version == CURRENT_VERSION) {
                "不支持的配置版本: ${version ?: "未指定"}（当前仅支持 configVersion = $CURRENT_VERSION）"
            }

            val config = json.decodeFromJsonElement<YogurtConfig>(element)
            Paths.config.writeText(json.encodeToString(config))
            config
        }
    }
}

