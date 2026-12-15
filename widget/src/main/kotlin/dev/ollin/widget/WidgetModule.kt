package dev.ollin.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import dev.ollin.core.data.refresh.RefreshListener
import javax.inject.Inject

/** Redraws every placed widget after a refresh; the widget never calls services itself. */
class WidgetRefreshListener
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : RefreshListener {
        override suspend fun onRefreshed() = UsageWidget().updateAll(context)
    }

@Module
@InstallIn(SingletonComponent::class)
abstract class WidgetModule {
    @Binds
    @IntoSet
    abstract fun refreshListener(impl: WidgetRefreshListener): RefreshListener
}
