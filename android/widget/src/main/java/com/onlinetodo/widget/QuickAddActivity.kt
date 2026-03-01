package com.onlinetodo.widget

import android.app.Activity
import android.content.Intent
import android.os.Bundle

/**
 * 위젯에서 + 버튼을 탭하면 실행되는 Activity.
 * 메인 앱의 할 일 추가 화면으로 딥링크한다.
 * Hilt 주입 불필요 - 단순 인텐트 전달만 수행.
 */
class QuickAddActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 메인 앱 실행 + 할 일 추가 화면으로 이동
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
            putExtra("action", "quick_add")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        if (launchIntent != null) startActivity(launchIntent)
        finish()
    }
}
