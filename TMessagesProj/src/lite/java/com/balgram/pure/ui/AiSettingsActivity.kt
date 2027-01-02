package com.balgram.pure.ui

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import org.telegram.ui.ActionBar.BaseFragment

/**
 * `lite`-tier no-op stub for [AiSettingsActivity]. Gated out by `BalgramFeatureRegistry.ai()`.
 */
class AiSettingsActivity : BaseFragment() {
    override fun createView(context: Context): View {
        fragmentView = FrameLayout(context)
        return fragmentView
    }

    override fun onResume() {
        super.onResume()
        finishFragment()
    }
}
