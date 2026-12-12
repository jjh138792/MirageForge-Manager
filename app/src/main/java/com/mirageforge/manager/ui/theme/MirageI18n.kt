package com.mirageforge.manager.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import java.util.Locale

enum class AppLang {
    ZH_CN,
    ZH_TW,
    EN
}

val LocalAppLang = staticCompositionLocalOf { AppLang.ZH_CN }

fun resolveAppLang(pref: String): AppLang {
    return when (pref) {
        "zh-CN" -> AppLang.ZH_CN
        "zh-TW" -> AppLang.ZH_TW
        "en-US", "en" -> AppLang.EN
        else -> {
            val locale = Locale.getDefault()
            if (locale.language.equals("zh", ignoreCase = true)) {
                val country = locale.country.uppercase(Locale.US)
                val script = locale.script
                if (script.equals("Hant", ignoreCase = true) || country in setOf("TW", "HK", "MO")) {
                    AppLang.ZH_TW
                } else {
                    AppLang.ZH_CN
                }
            } else {
                AppLang.EN
            }
        }
    }
}

private val s2tMap: Map<Char, Char> = mapOf(
    '概' to '概', '览' to '覽', '应' to '應', '用' to '用', '模' to '模', '板' to '板',
    '设' to '設', '置' to '置', '幻' to '幻', '境' to '境', '探' to '探', '针' to '針',
    '化' to '化', '虚' to '虛', '拟' to '擬', '备' to '備', '机' to '機', '架' to '架',
    '语' to '語', '言' to '言', '简' to '簡', '体' to '體', '随' to '隨', '系' to '係',
    '统' to '統', '主' to '主', '题' to '題', '界' to '界', '面' to '面', '风' to '風',
    '格' to '格', '开' to '開', '关' to '關', '启' to '啟', '动' to '動', '重' to '重',
    '热' to '熱', '刷' to '刷', '新' to '新', '清' to '清', '空' to '空', '删' to '刪',
    '除' to '除', '编' to '編', '辑' to '輯', '保' to '保', '存' to '存', '取' to '取',
    '消' to '消', '确' to '確', '认' to '認', '返' to '返', '回' to '回', '退' to '退',
    '出' to '出', '搜' to '搜', '索' to '索', '全' to '全', '部' to '部', '仅' to '僅',
    '已' to '已', '绑' to '綁', '定' to '定', '伪' to '偽', '装' to '裝', '实' to '實',
    '时' to '時', '流' to '流', '冷' to '冷', '会' to '會', '话' to '話', '红' to '紅',
    '队' to '隊', '内' to '內', '核' to '核', '检' to '檢', '波' to '波', '形' to '形',
    '点' to '點', '阵' to '陣', '示' to '示', '遥' to '遙', '测' to '測', '日' to '日',
    '志' to '誌', '事' to '事', '件' to '件', '警' to '警', '告' to '告', '错' to '錯',
    '误' to '誤', '异' to '異', '常' to '常', '阻' to '阻', '断' to '斷', '项' to '項',
    '零' to '零', '驻' to '駐', '留' to '留', '运' to '運', '行' to '行', '态' to '態',
    '在' to '在', '线' to '線', '离' to '離', '连' to '連', '接' to '接', '守' to '守',
    '护' to '護', '进' to '進', '程' to '程', '引' to '引', '擎' to '擎', '策' to '策',
    '略' to '略', '属' to '屬', '性' to '性', '隐' to '隱', '蔽' to '蔽', '验' to '驗',
    '通' to '通', '过' to '過', '率' to '率', '优' to '優', '建' to '建', '议' to '議',
    '备' to '備', '份' to '份', '还' to '還', '原' to '原', '导' to '導', '入' to '入',
    '诊' to '診', '包' to '包', '更' to '更', '关' to '關', '于' to '於', '版' to '版',
    '本' to '本', '自' to '自', '托' to '託', '管' to '管', '批' to '批', '量' to '量',
    '操' to '操', '作' to '作', '选' to '選', '择' to '擇', '目' to '目', '标' to '標',
    '硅' to '矽', '基' to '基', '芯' to '晶', '片' to '片', '铭' to '銘', '牌' to '牌',
    '库' to '庫', '规' to '規', '图' to '圖', '谱' to '譜', '光' to '光', '学' to '學',
    '玻' to '玻', '璃' to '璃', '棱' to '稜', '镜' to '鏡', '切' to '切', '边' to '邊',
    '触' to '觸', '陀' to '陀', '螺' to '螺', '仪' to '儀', '视' to '視', '差' to '差',
    '壁' to '桌', '纸' to '布', '透' to '透', '明' to '明', '度' to '度', '暗' to '暗',
    '浅' to '淺', '色' to '色', '深' to '深', '单' to '單', '双' to '雙', '列' to '列',
    '表' to '表', '网' to '網', '卡' to '卡', '电' to '電', '量' to '量', '温' to '溫',
    '频' to '頻', '执' to '執', '暂' to '暫', '停' to '停', '继' to '繼', '续' to '續',
    '获' to '獲', '捕' to '捕', '厂' to '廠', '商' to '商', '型' to '型', '号' to '號',
    '处' to '處', '理' to '理', '器' to '器', '显' to '顯', '示' to '示', '详' to '詳',
    '情' to '情', '配' to '配', '款' to '款', '无' to '無', '当' to '當', '前' to '前',
    '级' to '級', '别' to '別', '高' to '高', '低' to '低', '价' to '價', '值' to '值',
    '未' to '未', '映' to '映', '射' to '射', '噪' to '噪', '音' to '音', '折' to '折',
    '叠' to '疊', '均' to '均', '扫' to '掃', '描' to '描', '挂' to '掛', '载' to '載',
    '宿' to '宿', '泄' to '洩', '漏' to '漏', '残' to '殘', '活' to '活', '跃' to '躍',
    '矩' to '矩', '蜃' to '蜃', '楼' to '樓', '工' to '工', '坊' to '坊', '指' to '指',
    '挥' to '揮', '台' to '台', '快' to '快', '捷' to '捷', '动' to '動', '发' to '發',
    '布' to '佈', '同' to '同', '步' to '步', '云' to '雲', '端' to '端', '复' to '複',
    '制' to '製', '享' to '享', '码' to '碼', '克' to '克', '隆' to '隆', '解' to '解',
    '析' to '析', '创' to '創', '呼' to '呼', '吸' to '吸', '整' to '整', '键' to '鍵',
    '仅' to '僅', '切' to '切', '换' to '換', '多' to '多', '栏' to '欄', '底' to '底',
    '悬' to '懸', '浮' to '浮', '折' to '折', '射' to '射', '模' to '模', '糊' to '糊',
    '动' to '動', '效' to '效', '触' to '觸', '感' to '感', '反' to '反', '馈' to '饋',
    '预' to '預', '案' to '案', '专' to '專', '属' to '屬', '生' to '生', '成' to '成'
)

fun autoZhTw(zhCn: String): String {
    val sb = StringBuilder(zhCn.length)
    for (ch in zhCn) {
        sb.append(s2tMap[ch] ?: ch)
    }
    return sb.toString()
}

fun trText(
    lang: AppLang,
    zhCn: String,
    en: String,
    zhTw: String = autoZhTw(zhCn)
): String = when (lang) {
    AppLang.ZH_CN -> zhCn
    AppLang.ZH_TW -> zhTw
    AppLang.EN -> en
}

@Composable
fun tr(
    zhCn: String,
    en: String,
    zhTw: String = autoZhTw(zhCn)
): String = trText(LocalAppLang.current, zhCn, en, zhTw)
