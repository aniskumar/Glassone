package com.glassone

import android.app.Application
import com.glassone.data.Store
import com.glassone.widgets.WidgetHostMgr

class GlassApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Store.init(this)
        WidgetHostMgr.init(this)
    }
}
