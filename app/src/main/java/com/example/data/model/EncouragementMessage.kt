package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "encouragement_messages")
data class EncouragementMessage(
    @PrimaryKey val id: Int,
    val text: String,
    val isEnabled: Boolean = true,
)

object EncouragementMessageDefaults {
    private val openings = listOf(
        "今天也为自己积累一点点",
        "你已经在慢慢变得更强",
        "HOHO 看见你的认真啦",
        "每一次答题都算数",
        "别急，稳稳地学最厉害",
        "今天的你也值得一个赞",
        "把大目标拆成几道小题",
        "再迈出一小步就很好",
        "专注当下这一题就够了",
        "你的坚持正在悄悄发光",
        "知识正在一点点住进脑海",
        "保持现在的节奏就很好",
        "认真刷题的你很酷",
        "今天也来和 HOHO 打个卡",
        "不怕慢，只怕没有开始",
        "每个错题都是升级提示",
        "愿意继续就是很棒的能力",
        "你的进步比想象中更稳定",
        "给自己十分钟专注时间",
        "现在开始，今天就有收获",
    )

    private val endings = listOf(
        "完成几道题，就比昨天更进一步！",
        "和 HOHO 一起专注一会儿吧。",
        "不必追求完美，开始就是胜利。",
        "稳稳刷下去，知识会留下来。",
        "给今天的自己一个小小的赞！",
    )

    val all: List<EncouragementMessage> = openings.flatMapIndexed { openingIndex, opening ->
        endings.mapIndexed { endingIndex, ending ->
            EncouragementMessage(
                id = openingIndex * endings.size + endingIndex + 1,
                text = "$opening，$ending",
            )
        }
    }
}
