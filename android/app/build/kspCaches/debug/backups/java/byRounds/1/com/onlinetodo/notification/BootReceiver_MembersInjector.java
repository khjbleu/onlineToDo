package com.onlinetodo.notification;

import com.onlinetodo.sync.SyncManager;
import dagger.MembersInjector;
import dagger.internal.DaggerGenerated;
import dagger.internal.InjectedFieldSignature;
import dagger.internal.Provider;
import dagger.internal.Providers;
import dagger.internal.QualifierMetadata;
import javax.annotation.processing.Generated;

@QualifierMetadata
@DaggerGenerated
@Generated(
    value = "dagger.internal.codegen.ComponentProcessor",
    comments = "https://dagger.dev"
)
@SuppressWarnings({
    "unchecked",
    "rawtypes",
    "KotlinInternal",
    "KotlinInternalInJava",
    "cast",
    "deprecation",
    "nullness:initialization.field.uninitialized"
})
public final class BootReceiver_MembersInjector implements MembersInjector<BootReceiver> {
  private final Provider<NotificationScheduler> notificationSchedulerProvider;

  private final Provider<SyncManager> syncManagerProvider;

  public BootReceiver_MembersInjector(Provider<NotificationScheduler> notificationSchedulerProvider,
      Provider<SyncManager> syncManagerProvider) {
    this.notificationSchedulerProvider = notificationSchedulerProvider;
    this.syncManagerProvider = syncManagerProvider;
  }

  public static MembersInjector<BootReceiver> create(
      Provider<NotificationScheduler> notificationSchedulerProvider,
      Provider<SyncManager> syncManagerProvider) {
    return new BootReceiver_MembersInjector(notificationSchedulerProvider, syncManagerProvider);
  }

  public static MembersInjector<BootReceiver> create(
      javax.inject.Provider<NotificationScheduler> notificationSchedulerProvider,
      javax.inject.Provider<SyncManager> syncManagerProvider) {
    return new BootReceiver_MembersInjector(Providers.asDaggerProvider(notificationSchedulerProvider), Providers.asDaggerProvider(syncManagerProvider));
  }

  @Override
  public void injectMembers(BootReceiver instance) {
    injectNotificationScheduler(instance, notificationSchedulerProvider.get());
    injectSyncManager(instance, syncManagerProvider.get());
  }

  @InjectedFieldSignature("com.onlinetodo.notification.BootReceiver.notificationScheduler")
  public static void injectNotificationScheduler(BootReceiver instance,
      NotificationScheduler notificationScheduler) {
    instance.notificationScheduler = notificationScheduler;
  }

  @InjectedFieldSignature("com.onlinetodo.notification.BootReceiver.syncManager")
  public static void injectSyncManager(BootReceiver instance, SyncManager syncManager) {
    instance.syncManager = syncManager;
  }
}
