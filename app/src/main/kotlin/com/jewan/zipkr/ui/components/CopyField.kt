package com.jewan.zipkr.ui.components

import androidx.annotation.StringRes
import com.jewan.zipkr.R
import com.jewan.zipkr.analytics.CopyKind
import com.jewan.zipkr.data.Address

/** 복사 버튼의 표시 순서와 각 버튼이 복사할 값. */
enum class CopyField(
    @StringRes val shortLabel: Int,
    @StringRes val label: Int,
    val kind: CopyKind,
    val value: (Address) -> String,
) {
    English(R.string.copy_english_short, R.string.copy_english_label, CopyKind.English, Address::englishAddress),
    Jibun(R.string.copy_jibun_short, R.string.copy_jibun_label, CopyKind.Jibun, Address::jibunAddress),
    Road(R.string.copy_road_short, R.string.copy_road_label, CopyKind.Road, Address::roadAddress),
    Zip(R.string.copy_zip_short, R.string.copy_zip_label, CopyKind.Zip, Address::zipCode),
}
