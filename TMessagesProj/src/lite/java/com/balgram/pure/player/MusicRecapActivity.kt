package com.balgram.pure.player

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import org.telegram.ui.ActionBar.BaseFragment

/**
 * `lite`-tier no-op stub for [MusicRecapActivity]. Gated out by `BalgramFeatureRegistry.musicRecap()`.
 */
class MusicRecapActivity : BaseFragment() {
    override fun createView(context: Context): View {
        fragmentView = FrameLayout(context)
        return fragmentView
    }

    override fun onResume() {
        super.onResume()
        finishFragment()
    }
}
