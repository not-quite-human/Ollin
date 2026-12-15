package dev.ollin.feature.alerts

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.ollin.core.data.alerts.AlertNotifier

@Module
@InstallIn(SingletonComponent::class)
abstract class AlertsModule {
    @Binds
    abstract fun notifier(impl: NotificationAlertNotifier): AlertNotifier
}
