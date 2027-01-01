package com.safekey.authenticator.ui.screens

import android.content.Context

/**
 * Texts for the LAN transfer security UI (risk notices, 24h block list).
 * This table covers Chinese, Arabic and English (fallback). Other text on
 * the transfer screen still comes from the translated resources.
 */
class LanStrings private constructor(
    val riskTitle: String,
    val riskLocalHeader: String,
    val riskPeerHeader: String,
    val riskNone: String,
    val riskContinue: String,
    val blockAction: String,
    val blockDone: String,
    val blockedByMe: String,
    val blockedByPeer: String,
    val unblockAction: String,
    val unblocked: String,
    val blockedTapHint: String,
    val sendCodeHint: String,
    val receiveCodeHint: String,
    val verifying: String,
    val cancelled: String,
    val updateBoth: String,
    val waitingSender: String,
    val scanUnavailableNote: String,
    val idleStopped: String,
    val pairingQrHint: String,
    val scanQrPair: String,
    val scanQrInstruction: String,
    val scanQrInvalid: String,
    val scanQrPaired: String,
    val scanQrCancel: String,
    val targetNotLocal: String,
    val riskCodes: Map<String, String>
) {

    /** Human text for one threat code (peer codes included). */
    fun threat(code: String): String = riskCodes[code] ?: code

    companion object {

        fun forContext(context: Context): LanStrings {
            val language = context.resources.configuration.locales[0].language
            return when (language) {
                "ar" -> arabic()
                "zh" -> chinese()
                else -> english()
            }
        }

        private fun arabic() = LanStrings(
            riskTitle = "مخاطر الشبكة المحلية",
            riskLocalHeader = "رصد هذا الجهاز:",
            riskPeerHeader = "رصد الجهاز الآخر:",
            riskNone = "لم تُرصد مخاطر على هذه الشبكة.",
            riskContinue = "المتابعة على أي حال",
            blockAction = "حظر هذا الجهاز لمدة 24 ساعة",
            blockDone = "تم حظر الجهاز لمدة 24 ساعة",
            blockedByMe = "حظرتَ هذا الجهاز (24 ساعة)",
            blockedByPeer = "حظرك الجهاز الآخر، ولا يمكن متابعة النقل",
            unblockAction = "إلغاء الحظر",
            unblocked = "تم إلغاء الحظر",
            blockedTapHint = "اضغط لمراجعة هذا الحظر",
            sendCodeHint = "أدخل رمز الاقتران من 12 خانة كما يظهر على جهاز الاستقبال",
            receiveCodeHint = "اعرض هذا الرمز على الجهاز المرسِل",
            verifying = "جارٍ التحقق…",
            cancelled = "أُلغي النقل ولم يُرسل أي حساب.",
            updateBoth = "حدّث Osmium على الجهازين قبل النقل.",
            waitingSender = "في انتظار اتصال الجهاز المرسِل…",
            scanUnavailableNote = "لا يتيح النظام قراءة جدول أجهزة الشبكة المحلية، لذا لا يمكن فحص مخاطر اعتراض الاتصال. يظل النقل محميًا برمز الاقتران.",
            idleStopped = "توقف انتظار الاتصال لعدم استخدام الشاشة. لم يعد الرمز صالحًا. اعرض رمزًا جديدًا للمتابعة.",
            pairingQrHint = "امسح هذا الرمز بالجهاز المرسِل",
            scanQrPair = "مسح رمز QR للاقتران",
            scanQrInstruction = "وجّه الكاميرا نحو رمز QR الذي يعرضه جهاز الاستقبال",
            scanQrInvalid = "هذا ليس رمز اقتران من Osmium",
            scanQrPaired = "تم العثور على جهاز الاستقبال",
            scanQrCancel = "إلغاء المسح",
            targetNotLocal = "العنوان خارج شبكتك المحلية، ولم تُرسل أي بيانات.",
            riskCodes = mapOf(
                "wifi_open" to "شبكة Wi-Fi مفتوحة. يمكن لأي شخص قريب قراءة بيانات الاتصال.",
                "wifi_wep" to "تستخدم شبكة Wi-Fi تشفير WEP غير الآمن.",
                "wifi_enterprise" to "هذه شبكة Wi-Fi تابعة لمؤسسة، ويمكن لمسؤول الشبكة فحص حركة البيانات.",
                "http_proxy" to "ضُبط خادم وكيل HTTP لهذه الشبكة وقد يُعاد توجيه حركة البيانات.",
                "vpn_active" to "هناك اتصال VPN نشط، وقد يختلف المسار الفعلي للاتصال عن المسار المحلي الظاهر.",
                "crowded_lan" to "يشارك عدد كبير من الأجهزة في هذه الشبكة.",
                "gateway_changed" to "تغيّر عنوان البوابة أثناء هذه الجلسة، وقد يشير ذلك إلى اعتراض الاتصال.",
                "gateway_virtual" to "يبدو أن البوابة جهاز افتراضي أو نقطة اتصال تُعيد تمرير البيانات.",
                "arp_mac_conflict" to "يعلن عنوان عتاد واحد أنه يملك عناوين IP متعددة (تعارض ARP).",
                "arp_ip_conflict" to "تستجيب عدة عناوين عتاد لعنوان IP واحد (انتحال ARP محتمل)."
            )
        )

        private fun english() = LanStrings(
            riskTitle = "Local network risk",
            riskLocalHeader = "This device sees:",
            riskPeerHeader = "The other device sees:",
            riskNone = "No risk detected on this network.",
            riskContinue = "Continue anyway",
            blockAction = "Refuse this device for 24 hours",
            blockDone = "Device blocked for 24 hours",
            blockedByMe = "Blocked by you (24h)",
            blockedByPeer = "You have been blocked by the other device — transfer not possible",
            unblockAction = "Remove the block",
            unblocked = "Block removed",
            blockedTapHint = "Tap to review this block",
            sendCodeHint = "Enter the 12-digit code shown on the receiving device",
            receiveCodeHint = "Show this code to the sending device",
            verifying = "Verifying…",
            cancelled = "Transfer cancelled. No accounts were sent.",
            updateBoth = "Update Osmium on both devices before transferring.",
            waitingSender = "Waiting for the sending device…",
            scanUnavailableNote = "This system hides the local device table, so man-in-the-middle risks cannot be checked. The transfer itself is still protected by the pairing code.",
            idleStopped = "Listening stopped: this screen was idle, so the code is no longer valid. Show a new code to continue.",
            pairingQrHint = "Scan this code with the sending device",
            scanQrPair = "Scan QR code to pair",
            scanQrInstruction = "Point the camera at the QR code on the receiving device",
            scanQrInvalid = "That is not an Osmium pairing code",
            scanQrPaired = "Receiver found",
            scanQrCancel = "Cancel scanning",
            targetNotLocal = "That address is not on your local network — nothing was sent.",
            riskCodes = mapOf(
                "wifi_open" to "The Wi-Fi network is open — anyone nearby can read its traffic.",
                "wifi_wep" to "The Wi-Fi network uses WEP, which is broken.",
                "wifi_enterprise" to "An enterprise Wi-Fi network is in use; its operator can inspect traffic.",
                "http_proxy" to "An HTTP proxy is configured for this network — traffic can be redirected.",
                "vpn_active" to "A VPN is active; the local network path is not what it appears to be.",
                "crowded_lan" to "Many devices share this network.",
                "gateway_changed" to "The gateway address changed during this session — a sign of interception.",
                "gateway_virtual" to "The gateway looks like a virtual machine or a hotspot relay.",
                "arp_mac_conflict" to "One hardware address claims several IP addresses (ARP conflict).",
                "arp_ip_conflict" to "One IP address answers with several hardware addresses (ARP spoofing)."
            )
        )

        private fun chinese() = LanStrings(
            riskTitle = "局域网存在风险",
            riskLocalHeader = "本机检测到：",
            riskPeerHeader = "对方设备检测到：",
            riskNone = "未在当前网络发现风险。",
            riskContinue = "仍然继续",
            blockAction = "24 小时内拒绝该设备",
            blockDone = "已拉黑该设备 24 小时",
            blockedByMe = "已被你拉黑（24 小时）",
            blockedByPeer = "你已被对方拉黑，不可传输",
            unblockAction = "解除拉黑",
            unblocked = "已解除拉黑",
            blockedTapHint = "点击查看该拉黑记录",
            sendCodeHint = "输入接收方设备上显示的 12 位验证码",
            receiveCodeHint = "把此验证码出示给发送方设备",
            verifying = "正在验证…",
            cancelled = "传输已取消，未发送任何账户。",
            updateBoth = "请先将两台设备的 Osmium 都更新到新版再传输。",
            waitingSender = "等待发送方设备连接…",
            scanUnavailableNote = "本系统不允许读取局域网设备表，无法检测中间人风险；传输本身仍受配对码校验保护。",
            idleStopped = "页面长时间无操作，已停止监听，原验证码作废。需要继续请重新显示新的验证码。",
            pairingQrHint = "用发送方设备扫描此二维码",
            scanQrPair = "扫描二维码配对",
            scanQrInstruction = "把镜头对准接收方屏幕上的二维码",
            scanQrInvalid = "这不是 Osmium 的配对二维码",
            scanQrPaired = "已识别接收方",
            scanQrCancel = "取消扫描",
            targetNotLocal = "目标地址不在局域网内，未发送任何数据。",
            riskCodes = mapOf(
                "wifi_open" to "当前 Wi-Fi 为开放网络，附近任何人都能读取流量。",
                "wifi_wep" to "当前 Wi-Fi 使用已失效的 WEP 加密。",
                "wifi_enterprise" to "当前为企业级 Wi-Fi，网络管理员可以查看流量。",
                "http_proxy" to "该网络配置了 HTTP 代理，流量可能被转发。",
                "vpn_active" to "检测到 VPN，局域网路径与显示不符。",
                "crowded_lan" to "该网络上的设备数量较多。",
                "gateway_changed" to "本次会话中网关地址发生变化，存在被中间人接管的迹象。",
                "gateway_virtual" to "网关看起来是虚拟机或热点中转。",
                "arp_mac_conflict" to "同一个硬件地址声称拥有多个 IP（ARP 冲突）。",
                "arp_ip_conflict" to "同一个 IP 回应了多个硬件地址（疑似 ARP 欺骗）。"
            )
        )
    }
}
