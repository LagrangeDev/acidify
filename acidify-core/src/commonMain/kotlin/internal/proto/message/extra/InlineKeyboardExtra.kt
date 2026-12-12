package org.ntqqrev.acidify.internal.proto.message.extra

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal class InlineKeyboardExtra(
    @ProtoNumber(1) val content: Content? = null,
) {
    @Serializable
    internal class Content(
        @ProtoNumber(1) val rows: List<Row> = emptyList(),
        @ProtoNumber(2) val botAppId: Long = 0L,
        @ProtoNumber(3) val style: KeyboardStyle? = null,
        @ProtoNumber(5) val opaqueDataForAi: String = "",
        @ProtoNumber(6) val commonReportData: ByteArray = byteArrayOf(),
    )

    @Serializable
    internal class KeyboardStyle(
        @ProtoNumber(1) val fontSize: String = "",
        @ProtoNumber(2) val col: Int = 0,
    )

    @Serializable
    internal class Row(
        @ProtoNumber(1) val buttons: List<Button> = emptyList(),
    )

    @Serializable
    internal class Button(
        @ProtoNumber(1) val id: String = "",
        @ProtoNumber(2) val renderData: RenderData = RenderData(),
        @ProtoNumber(3) val action: Action = Action(),
        @ProtoNumber(4) val groupId: String = "",
        @ProtoNumber(5) val reportInfo: ReportInfo? = null,
        @ProtoNumber(6) val opaqueData: ByteArray = byteArrayOf(),
    )

    @Serializable
    internal class RenderData(
        @ProtoNumber(1) val label: String = "",
        @ProtoNumber(2) val visitedLabel: String = "",
        @ProtoNumber(3) val style: Int = 0,
    )

    @Serializable
    internal class Action(
        @ProtoNumber(1) val type: Int = 0,
        @ProtoNumber(2) val permission: Permission = Permission(),
        @ProtoNumber(3) val clickLimit: Int = 0,
        @ProtoNumber(4) val unsupportTips: String = "",
        @ProtoNumber(5) val data: String = "",
        @ProtoNumber(6) val atBotShowChannelList: Boolean = false,
        @ProtoNumber(7) val reply: Boolean = false,
        @ProtoNumber(8) val enter: Boolean = false,
        @ProtoNumber(9) val anchor: Int = 0,
        @ProtoNumber(10) val subscribeData: SubscribeData? = null,
        @ProtoNumber(11) val feedBackData: FeedBackData? = null,
        @ProtoNumber(12) val modal: Modal? = null,
        @ProtoNumber(14) val hideSeconds: Long = 0L,
    )

    @Serializable
    internal class Permission(
        @ProtoNumber(1) val type: Int = 0,
        @ProtoNumber(2) val specifyRoleIds: List<String> = emptyList(),
        @ProtoNumber(3) val specifyTinyIds: List<String> = emptyList(),
    )

    @Serializable
    internal class SubscribeData(
        @ProtoNumber(1) val templateIds: List<TemplateId> = emptyList(),
    ) {
        @Serializable
        internal class TemplateId(
            @ProtoNumber(1) val templateId: Int = 0,
            @ProtoNumber(2) val customTemplateId: String = "",
        )
    }

    @Serializable
    internal class FeedBackData(
        @ProtoNumber(1) val opt: Int = 0,
        @ProtoNumber(2) val optStatus: Int = 0,
    )

    @Serializable
    internal class Modal(
        @ProtoNumber(1) val content: String = "",
        @ProtoNumber(2) val confirmText: String = "",
        @ProtoNumber(3) val cancelText: String = "",
    )

    @Serializable
    internal class ReportInfo(
        @ProtoNumber(1) val hintSource: Int = 0,
        @ProtoNumber(2) val promptVer: String = "",
        @ProtoNumber(3) val itemReportData: ByteArray = byteArrayOf(),
    )
}
